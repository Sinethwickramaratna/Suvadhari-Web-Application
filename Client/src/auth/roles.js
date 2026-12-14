// Roles as the backend sends them (in the JWT and in `user.role`).
export const ROLES = Object.freeze({
    PATIENT: 'PATIENT',
    DOCTOR: 'DOCTOR',
    ADMIN: 'ADMIN',
    PHARMACY: 'PHARMACY',
});

export const ROLE_LABELS = Object.freeze({
    PATIENT: 'Patient',
    DOCTOR: 'Doctor',
    ADMIN: 'Admin',
    PHARMACY: 'Pharmacy',
});

/** Each role's home view after signing in. */
export const ROLE_HOME = Object.freeze({
    PATIENT: '/patient-dashboard',
    DOCTOR: '/doctor-dashboard',
    ADMIN: '/admin-dashboard',
    PHARMACY: '/pharmacy-dashboard',
});

export function homePathFor(user) {
    if (!user) return '/login';
    if (user.role === ROLES.PATIENT && user.isFirstLogin) return '/family-members';
    return ROLE_HOME[user.role] ?? '/';
}
