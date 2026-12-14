import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import AuthShell, { AuthHeading } from '../../components/AuthShell';
import { useAuth } from '../../auth/AuthContext';
import { ROLE_LABELS } from '../../auth/roles';

const ROLE_ICONS = { DOCTOR: 'stethoscope', ADMIN: 'admin_panel_settings', PHARMACY: 'local_pharmacy' };

/**
 * Signed-in home for the Doctor, Admin and Pharmacy roles until their dashboards are built.
 * The route guard has already checked the role.
 */
export default function RolePortalHome() {
    const { user, logout } = useAuth();
    const navigate = useNavigate();
    const [signingOut, setSigningOut] = useState(false);
    const roleLabel = ROLE_LABELS[user.role] ?? user.role;

    const handleLogout = async () => {
        setSigningOut(true);
        await logout();
        navigate('/login', { replace: true });
    };

    return (
        <AuthShell>
            <AuthHeading icon={ROLE_ICONS[user.role] ?? 'person'} title={`Welcome, ${user.username}`}>
                You&apos;re signed in to the {roleLabel} portal. The {roleLabel.toLowerCase()} dashboard is on its way.
            </AuthHeading>

            <dl className="rounded-2xl border border-slate-200 divide-y divide-slate-200 mb-8">
                {[
                    ['Username', user.username],
                    ['Email', user.email],
                    ['Role', roleLabel],
                    ['Profile ID', user.profileId],
                ].map(([label, value]) => (
                    <div key={label} className="flex justify-between gap-4 px-4 py-3">
                        <dt className="text-slate-500">{label}</dt>
                        <dd className="font-semibold text-ink text-right break-all">{value}</dd>
                    </div>
                ))}
            </dl>

            <button type="button" className="btn btn-secondary w-full" onClick={handleLogout} disabled={signingOut}>
                <span className="material-symbols-outlined text-[20px]" aria-hidden="true">logout</span>
                {signingOut ? 'Signing out…' : 'Sign out'}
            </button>
        </AuthShell>
    );
}
