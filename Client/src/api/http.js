// API client + session store.
//
// - Access token (JWT, 15 min): kept in memory only, sent as `Authorization: Bearer …`.
// - Refresh token: an HttpOnly cookie the browser sends to /api/auth; JavaScript never sees it.
// - The access token is refreshed shortly before it expires, and also when a request
//   comes back 401, after which that request is retried once.
import logger from '../utils/logger';

export const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:5000/api').replace(/\/+$/, '');
// The family network microservice (family_api). Same access token; sessions are still refreshed by admin_api.
export const FAMILY_API_BASE_URL = (import.meta.env.VITE_FAMILY_API_BASE_URL || 'http://localhost:5001/api').replace(/\/+$/, '');
// The notification microservice (notification_api): every user's notification feed.
export const NOTIFICATION_API_BASE_URL = (import.meta.env.VITE_NOTIFICATION_API_BASE_URL || 'http://localhost:5002/api').replace(/\/+$/, '');

// Remembers that this browser may hold a refresh cookie, so a visitor who never signed in
// is not sent to /auth/refresh on every page load. Also lets other tabs see sign-out.
const SESSION_HINT_KEY = 'suvadhari.session';
const REFRESH_LOCK = 'suvadhari-auth-refresh';
const EXPIRY_MARGIN_MS = 60_000;

export class ApiError extends Error {
    constructor(message, status, data) {
        super(message);
        this.name = 'ApiError';
        this.status = status;
        this.data = data;
    }
}

// --- session store (read by AuthContext through useSyncExternalStore) -------------

let snapshot = { status: 'loading', user: null };
let accessToken = null;
let accessTokenExpiresAt = 0;
let refreshTimer = null;
const listeners = new Set();

export function subscribe(listener) {
    listeners.add(listener);
    return () => listeners.delete(listener);
}

export function getSnapshot() {
    return snapshot;
}

function setSnapshot(next) {
    snapshot = next;
    listeners.forEach((listener) => listener());
}

function applyAuthResponse(data) {
    accessToken = data.accessToken;
    accessTokenExpiresAt = Date.now() + data.expiresIn * 1000;
    try {
        localStorage.setItem(SESSION_HINT_KEY, '1');
    } catch {
        // storage unavailable (private mode): the session still works for this tab
    }
    scheduleProactiveRefresh();
    setSnapshot({ status: 'authenticated', user: data.user });
}

function clearSession({ broadcast = true } = {}) {
    accessToken = null;
    accessTokenExpiresAt = 0;
    clearTimeout(refreshTimer);
    if (broadcast) {
        try {
            localStorage.removeItem(SESSION_HINT_KEY);
        } catch {
            // ignore
        }
    }
    setSnapshot({ status: 'anonymous', user: null });
}

function scheduleProactiveRefresh() {
    clearTimeout(refreshTimer);
    const delay = Math.max(accessTokenExpiresAt - Date.now() - EXPIRY_MARGIN_MS, 5_000);
    refreshTimer = setTimeout(() => {
        refreshSession().catch((err) => {
            // 401: clearSession already ran and the route guards send the user to /login.
            // Network error: try again shortly.
            if (err.status === 0) {
                refreshTimer = setTimeout(() => refreshSession().catch(() => {}), 15_000);
            }
        });
    }, delay);
}

// Another tab signed out: drop this tab's session too.
if (typeof window !== 'undefined') {
    window.addEventListener('storage', (event) => {
        if (event.key === SESSION_HINT_KEY && event.newValue === null && snapshot.status === 'authenticated') {
            logger.info('Auth', 'Signed out in another tab');
            clearSession({ broadcast: false });
        }
    });
}

// --- refresh -------------------------------------------------------------------------

let refreshInFlight = null;

/**
 * Exchanges the refresh cookie for a new access token (the cookie is rotated too).
 * Concurrent callers share one request; across tabs a Web Lock serialises refreshes,
 * because each refresh token can be used exactly once.
 */
export function refreshSession() {
    if (!refreshInFlight) {
        const run = async () => {
            let response;
            try {
                response = await fetch(`${API_BASE_URL}/auth/refresh`, { method: 'POST', credentials: 'include' });
            } catch (err) {
                // Server unreachable: keep the session; the next request or timer tries again.
                logger.error('Auth', 'Token refresh failed (network)', err);
                throw new ApiError('Unable to reach the server. Please check your connection and try again.', 0);
            }
            const data = await readJson(response);
            logger.api('POST', `${API_BASE_URL}/auth/refresh`, response.status);
            if (!response.ok) {
                clearSession();
                throw new ApiError(data?.message || 'Your session has expired. Please sign in again.', response.status, data);
            }
            applyAuthResponse(data);
            return data;
        };
        const locked = typeof navigator !== 'undefined' && navigator.locks
            ? navigator.locks.request(REFRESH_LOCK, run)
            : run();
        refreshInFlight = locked.finally(() => {
            refreshInFlight = null;
        });
    }
    return refreshInFlight;
}

/** On app start: restore the session from the refresh cookie, if this browser has one. */
export async function restoreSession() {
    let hinted = true;
    try {
        hinted = localStorage.getItem(SESSION_HINT_KEY) === '1';
    } catch {
        // assume there may be a session
    }
    if (!hinted) {
        setSnapshot({ status: 'anonymous', user: null });
        return null;
    }
    try {
        const data = await refreshSession();
        return data.user;
    } catch {
        // Rejected (clearSession already ran) or unreachable: either way, not signed in for now.
        if (snapshot.status === 'loading') {
            setSnapshot({ status: 'anonymous', user: null });
        }
        return null;
    }
}

// --- requests ------------------------------------------------------------------------

async function readJson(response) {
    const text = await response.text();
    if (!text) return null;
    try {
        return JSON.parse(text);
    } catch {
        return null;
    }
}

/**
 * fetch wrapper for the Suvadhari API.
 * @param {string} path  e.g. '/patient/dashboard'
 * @param {{method?: string, body?: unknown, auth?: boolean, baseUrl?: string}} options
 *        auth=false for public endpoints (login, register…): no token, no refresh on 401.
 *        baseUrl: another Suvadhari service (e.g. FAMILY_API_BASE_URL); defaults to admin_api.
 * @returns parsed JSON (or null), throws ApiError with the server's message on failure.
 */
export async function apiFetch(path, { method = 'GET', body, auth = true, baseUrl = API_BASE_URL } = {}, isRetry = false) {
    if (auth && accessToken && Date.now() > accessTokenExpiresAt - 10_000) {
        await refreshSession().catch(() => {});
    }

    const headers = { Accept: 'application/json' };
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    if (auth && accessToken) headers.Authorization = `Bearer ${accessToken}`;

    const url = `${baseUrl}${path}`;
    let response;
    try {
        response = await fetch(url, {
            method,
            headers,
            body: body === undefined ? undefined : JSON.stringify(body),
            credentials: 'include',
        });
    } catch (err) {
        logger.error('API', `Network error on ${method} ${path}`, err);
        throw new ApiError('Unable to reach the server. Please check your connection and try again.', 0);
    }
    logger.api(method, url, response.status);

    if (response.status === 401 && auth && !isRetry) {
        try {
            await refreshSession();
        } catch {
            throw new ApiError('Your session has expired. Please sign in again.', 401);
        }
        return apiFetch(path, { method, body, auth, baseUrl }, true);
    }

    const data = await readJson(response);
    if (!response.ok) {
        throw new ApiError(data?.message || `Request failed (${response.status})`, response.status, data);
    }
    return data;
}

// --- session actions -----------------------------------------------------------------

/** One login for every role: identifier = username or e-mail. The server decides the role. */
export async function login({ identifier, password, rememberMe }) {
    const data = await apiFetch('/auth/login', {
        method: 'POST',
        body: { identifier, password, rememberMe },
        auth: false,
    });
    applyAuthResponse(data);
    return data.user;
}

export async function logout() {
    try {
        await apiFetch('/auth/logout', { method: 'POST', auth: false });
    } catch (err) {
        logger.warn('Auth', 'Logout request failed; clearing the local session anyway', { error: err.message });
    } finally {
        clearSession();
    }
}
