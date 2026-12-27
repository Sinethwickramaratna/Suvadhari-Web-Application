// Pending family-network invitations of the signed-in patient, shared by the top-bar
// notifications menu and the Family Members page, so answering in one place updates both.
//
// Loaded from family_api (GET /family-invitations/my-invitations) when first needed, again when
// the window regains focus, and every minute while the tab is visible.
import { useEffect, useSyncExternalStore } from 'react';
import { acceptInvitation, myInvitations, rejectInvitation } from '../api/family';
import logger from '../utils/logger';

const POLL_MS = 60_000;

let state = { userId: null, invitations: [], loaded: false, lastJoined: null };
const listeners = new Set();
let inFlight = null;
let pollers = 0;
let pollTimer = null;

function setState(next) {
    state = { ...state, ...next };
    listeners.forEach((listener) => listener());
}

function subscribe(listener) {
    listeners.add(listener);
    return () => listeners.delete(listener);
}

const getSnapshot = () => state;

/** Reloads the invitations; concurrent callers share one request. */
export function refreshInvitations() {
    if (!inFlight) {
        const userId = state.userId;
        inFlight = myInvitations()
            .then((list) => {
                // Ignore a response that arrives after another user signed in.
                if (state.userId === userId) setState({ invitations: list ?? [], loaded: true });
            })
            .catch((err) => {
                logger.error('Notifications', 'Could not load family invitations', err);
                if (state.userId === userId) setState({ loaded: true });
            })
            .finally(() => {
                inFlight = null;
            });
    }
    return inFlight;
}

/**
 * Accepts or declines an invitation ({id}, plus familyGroupId / familyName when known, e.g. from the
 * invitations list). Returns the joined network (accept) or null (decline). `lastJoined` lets the
 * Family Members page open the network that was just joined.
 */
export async function answerInvitation(invitation, accept) {
    const result = accept ? await acceptInvitation(invitation.id) : await rejectInvitation(invitation.id);
    setState({
        invitations: state.invitations.filter((i) => i.id !== invitation.id),
        lastJoined: accept
            ? { groupId: result?.id ?? invitation.familyGroupId, familyName: result?.familyName ?? invitation.familyName, at: Date.now() }
            : state.lastJoined,
    });
    refreshInvitations();
    return accept ? result : null;
}

/** Returns the network joined most recently and forgets it, so it is opened only once. */
export function takeJoined() {
    const joined = state.lastJoined;
    if (joined) setState({ lastJoined: null });
    return joined;
}

function onWake() {
    if (document.visibilityState === 'visible') refreshInvitations();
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
 * The signed-in patient's pending invitations: {invitations, loaded, lastJoined}.
 * Pass the user id, so a different user signing in never sees the previous user's invitations.
 */
export function useFamilyInvitations(userId) {
    const snapshot = useSyncExternalStore(subscribe, getSnapshot);

    useEffect(() => {
        if (!userId) return undefined;
        if (state.userId !== userId) {
            setState({ userId, invitations: [], loaded: false, lastJoined: null });
        }
        refreshInvitations();
        startPolling();
        return stopPolling;
    }, [userId]);

    return snapshot.userId === userId ? snapshot : { invitations: [], loaded: false, lastJoined: null };
}
