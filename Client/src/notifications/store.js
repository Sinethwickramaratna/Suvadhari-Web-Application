// The signed-in user's notifications (every type: family invitations and their replies today,
// access requests, appointments… later), from notification_api. Shared by the top-bar bell, the
// dashboard card and any page that reacts to new notifications.
//
// Loaded when first needed, again when the window regains focus, and every 30 seconds while the
// tab is visible.
import { useEffect, useSyncExternalStore } from 'react';
import {
    clearNotifications, dismissNotification, getNotifications, markAllNotificationsRead, markNotificationRead,
} from '../api/notifications';
import logger from '../utils/logger';

const POLL_MS = 30_000;
const PAGE = 20;

const EMPTY = { userId: null, items: [], unreadCount: 0, nextCursor: null, loaded: false, error: false };
let state = EMPTY;
const listeners = new Set();
let inFlight = null;
let pollers = 0;
let pollTimer = null;

function setState(next) {
    state = { ...state, ...next };
    listeners.forEach((listener) => listener());
}

const subscribe = (listener) => {
    listeners.add(listener);
    return () => listeners.delete(listener);
};
const getSnapshot = () => state;

const unreadOf = (items) => items.filter((n) => !n.isRead).length;

/** Reloads the newest page (keeps older pages already loaded). Concurrent callers share one request. */
export function refreshNotifications() {
    if (!inFlight) {
        const userId = state.userId;
        inFlight = getNotifications({ limit: PAGE })
            .then((page) => {
                if (state.userId !== userId) return; // another user signed in meanwhile
                const fresh = page.items ?? [];
                const freshIds = new Set(fresh.map((n) => n.id));
                const lastFresh = fresh[fresh.length - 1];
                // Keep older items loaded with "Show older", below the refreshed first page.
                const older = lastFresh
                    ? state.items.filter((n) => !freshIds.has(n.id) && Date.parse(n.createdAt) < Date.parse(lastFresh.createdAt))
                    : [];
                setState({
                    items: [...fresh, ...older],
                    unreadCount: page.unreadCount ?? 0,
                    nextCursor: older.length ? state.nextCursor : page.nextCursor ?? null,
                    loaded: true,
                    error: false,
                });
            })
            .catch((err) => {
                logger.error('Notifications', 'Could not load notifications', err);
                if (state.userId === userId) setState({ loaded: true, error: true });
            })
            .finally(() => {
                inFlight = null;
            });
    }
    return inFlight;
}

export async function loadOlderNotifications() {
    if (!state.nextCursor) return;
    const page = await getNotifications({ limit: PAGE, before: state.nextCursor });
    const known = new Set(state.items.map((n) => n.id));
    setState({
        items: [...state.items, ...(page.items ?? []).filter((n) => !known.has(n.id))],
        unreadCount: page.unreadCount ?? state.unreadCount,
        nextCursor: page.nextCursor ?? null,
    });
}

function patch(id, change) {
    const items = state.items.map((n) => (n.id === id ? { ...n, ...change } : n));
    setState({ items, unreadCount: Math.max(0, state.unreadCount - (unreadOf(state.items) - unreadOf(items))) });
}

export async function markRead(id) {
    const before = state.items.find((n) => n.id === id);
    if (!before || before.isRead) return;
    patch(id, { isRead: true });
    try {
        await markNotificationRead(id);
    } catch (err) {
        logger.error('Notifications', 'Could not mark as read', err);
        refreshNotifications();
    }
}

export async function markAllRead() {
    setState({ items: state.items.map((n) => ({ ...n, isRead: true })), unreadCount: 0 });
    try {
        await markAllNotificationsRead();
    } finally {
        refreshNotifications();
    }
}

export async function dismiss(id) {
    const removed = state.items.find((n) => n.id === id);
    setState({
        items: state.items.filter((n) => n.id !== id),
        unreadCount: Math.max(0, state.unreadCount - (removed && !removed.isRead ? 1 : 0)),
    });
    try {
        await dismissNotification(id);
    } catch (err) {
        logger.error('Notifications', 'Could not remove the notification', err);
        refreshNotifications();
    }
}

export async function clearAll() {
    setState({ items: [], unreadCount: 0, nextCursor: null });
    try {
        await clearNotifications();
    } finally {
        refreshNotifications();
    }
}

/**
 * Shows a notification as dealt with right away (e.g. its invitation was just answered here);
 * the server marks it the same way a moment later.
 */
export function markResolvedLocally(id) {
    patch(id, { isResolved: true, isRead: true });
}

function onWake() {
    if (document.visibilityState === 'visible') refreshNotifications();
}

function startPolling() {
    if (pollers++ > 0) return;
    pollTimer = setInterval(onWake, POLL_MS);
    window.addEventListener('focus', onWake);
    document.addEventListener('visibilitychange', onWake);
}

function stopPolling() {
    if (--pollers > 0) return;
    clearInterval(pollTimer);
    window.removeEventListener('focus', onWake);
    document.removeEventListener('visibilitychange', onWake);
}

/**
 * {items, unreadCount, nextCursor, loaded, error} for the signed-in user. Pass the user id, so a
 * different user signing in never sees the previous user's notifications.
 */
export function useNotifications(userId) {
    const snapshot = useSyncExternalStore(subscribe, getSnapshot);

    useEffect(() => {
        if (!userId) return undefined;
        if (state.userId !== userId) setState({ ...EMPTY, userId });
        refreshNotifications();
        startPolling();
        return stopPolling;
    }, [userId]);

    return snapshot.userId === userId ? snapshot : EMPTY;
}
