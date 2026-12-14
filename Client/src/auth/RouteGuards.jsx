import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from './AuthContext';
import { homePathFor } from './roles';

function SessionLoading() {
    return (
        <div className="min-h-screen grid place-items-center bg-paper" role="status" aria-live="polite">
            <div className="flex flex-col items-center gap-4 text-slate-600">
                <span className="spinner w-8! h-8! border-[3px]! border-slate-200! border-t-electric-blue!" aria-hidden="true"></span>
                <span>Checking your session…</span>
            </div>
        </div>
    );
}

/**
 * Only signed-in users whose role is in `roles` see `children`.
 * Signed out -> /login (and back here after signing in). Wrong role -> that role's own home view.
 */
export function RequireRole({ roles, children }) {
    const { status, user } = useAuth();
    const location = useLocation();

    if (status === 'loading') return <SessionLoading />;
    if (status !== 'authenticated') {
        return <Navigate to="/login" replace state={{ from: location.pathname, roles }} />;
    }
    if (roles && !roles.includes(user.role)) {
        return <Navigate to={homePathFor(user)} replace />;
    }
    return children;
}

/**
 * For /login and /register: a signed-in user is sent on, either to the page they were
 * trying to open (if their role may see it) or to their role's home view.
 */
export function RedirectIfAuthenticated({ children }) {
    const { status, user } = useAuth();
    const location = useLocation();

    if (status === 'authenticated') {
        const from = location.state?.from;
        const allowed = location.state?.roles;
        const target = from && (!allowed || allowed.includes(user.role)) ? from : homePathFor(user);
        return <Navigate to={target} replace />;
    }
    return children;
}
