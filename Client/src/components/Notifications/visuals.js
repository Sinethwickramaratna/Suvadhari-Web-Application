// How each kind of notification looks. New types only need an entry here (or fall back to their category).
// solid: the node on the timeline while the notification is new; soft: once it has been read.
// Full class names, so Tailwind can find them at build time.
const BY_TYPE = {
    FAMILY_INVITATION_RECEIVED: { icon: 'family_history', solid: 'bg-electric-blue text-white', soft: 'bg-accent text-electric-blue' },
    FAMILY_INVITATION_ACCEPTED: { icon: 'how_to_reg', solid: 'bg-emerald-600 text-white', soft: 'bg-emerald-50 text-emerald-700' },
    FAMILY_INVITATION_DECLINED: { icon: 'person_off', solid: 'bg-amber-500 text-white', soft: 'bg-amber-50 text-amber-800' },
    FAMILY_INVITATION_EXPIRED: { icon: 'hourglass_bottom', solid: 'bg-slate-500 text-white', soft: 'bg-slate-100 text-slate-600' },
    FAMILY_MEMBER_REMOVED: { icon: 'group_remove', solid: 'bg-danger text-white', soft: 'bg-danger-soft text-danger' },
    FAMILY_NETWORK_DELETED: { icon: 'delete_forever', solid: 'bg-danger text-white', soft: 'bg-danger-soft text-danger' },
};

const BY_CATEGORY = {
    FAMILY: { icon: 'groups', solid: 'bg-electric-blue text-white', soft: 'bg-accent text-electric-blue' },
    ACCESS: { icon: 'verified_user', solid: 'bg-amber-500 text-white', soft: 'bg-amber-50 text-amber-800' },
    APPOINTMENT: { icon: 'calendar_today', solid: 'bg-electric-blue text-white', soft: 'bg-accent text-electric-blue' },
    RECORDS: { icon: 'description', solid: 'bg-navy text-white', soft: 'bg-slate-100 text-navy' },
    PHARMACY: { icon: 'medication', solid: 'bg-emerald-600 text-white', soft: 'bg-emerald-50 text-emerald-700' },
    ACCOUNT: { icon: 'manage_accounts', solid: 'bg-slate-600 text-white', soft: 'bg-slate-100 text-slate-600' },
    SYSTEM: { icon: 'info', solid: 'bg-slate-600 text-white', soft: 'bg-slate-100 text-slate-600' },
};

export const visualFor = (n) => BY_TYPE[n.type] ?? BY_CATEGORY[n.category] ?? BY_CATEGORY.SYSTEM;

const startOfDay = (t) => {
    const d = new Date(t);
    d.setHours(0, 0, 0, 0);
    return d.getTime();
};

/** "Just now", "5 min", "3 h", "Yesterday", "Mon", then the date. */
export function timeAgo(iso, now = Date.now()) {
    const then = Date.parse(iso);
    if (Number.isNaN(then)) return '';
    const minutes = Math.round((now - then) / 60_000);
    if (minutes < 1) return 'Just now';
    if (minutes < 60) return `${minutes} min`;
    const days = Math.round((startOfDay(now) - startOfDay(then)) / 86_400_000);
    if (days === 0) return `${Math.round(minutes / 60)} h`;
    if (days === 1) return 'Yesterday';
    if (days < 7) return new Date(then).toLocaleDateString(undefined, { weekday: 'short' });
    return new Date(then).toLocaleDateString(undefined, { day: 'numeric', month: 'short' });
}

/** Full date and time, for the tooltip on the relative time. */
export const fullTime = (iso) => new Date(iso).toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });

/** Groups newest-first notifications into "Today", "Yesterday", "Earlier this week" and "Older". */
export function groupByDay(items, now = Date.now()) {
    const groups = [];
    for (const n of items) {
        const days = Math.round((startOfDay(now) - startOfDay(Date.parse(n.createdAt))) / 86_400_000);
        const label = days <= 0 ? 'Today' : days === 1 ? 'Yesterday' : days < 7 ? 'Earlier this week' : 'Older';
        const last = groups[groups.length - 1];
        if (last?.label === label) last.items.push(n);
        else groups.push({ label, items: [n] });
    }
    return groups;
}

/** Invitation notifications that still need an answer show Accept / Decline. */
export const needsInvitationAnswer = (n) =>
    n.type === 'FAMILY_INVITATION_RECEIVED' && !n.isResolved && n.referenceType === 'FAMILY_INVITATION' && !!n.referenceId;
