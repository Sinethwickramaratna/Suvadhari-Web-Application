import React, { createContext, useContext, useEffect, useMemo, useSyncExternalStore } from 'react';
import { getSnapshot, login, logout, restoreSession, subscribe } from '../api/http';

const AuthContext = createContext(null);

/**
 * Provides `{ status, user, login, logout }` to the app.
 * status: 'loading' (restoring the session on start-up) | 'authenticated' | 'anonymous'.
 * user:   { id, username, email, role, profileId, isFirstLogin? }
 */
export function AuthProvider({ children }) {
    const session = useSyncExternalStore(subscribe, getSnapshot);

    useEffect(() => {
        restoreSession();
    }, []);

    const value = useMemo(() => ({ ...session, login, logout }), [session]);
    return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
    const context = useContext(AuthContext);
    if (!context) throw new Error('useAuth must be used inside <AuthProvider>');
    return context;
}
