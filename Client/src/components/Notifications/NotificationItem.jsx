import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { answerInvitation } from '../../notifications/familyInvitations';
import { dismiss, markRead, markResolvedLocally, refreshNotifications } from '../../notifications/store';
import { fullTime, needsInvitationAnswer, timeAgo, visualFor } from './visuals';

/**
 * One notification on the timeline. Its node is solid while the notification is new and soft once
 * read. Clicking it marks it read and opens its page; family invitations that still need an answer
 * can be accepted or declined right here.
 */
// Where the node's centre is: row padding + half the node (2.25rem).
const RAIL = {
    compact: { left: 'left-[1.875rem]', above: 'h-[1.875rem]', below: 'top-[1.875rem]' },
    roomy: { left: 'left-[1.625rem]', above: 'h-[2rem]', below: 'top-[2rem]' },
};

/** first / last: its place in the day's group, so the timeline rail starts and ends at a node. */
export default function NotificationItem({ notification: n, compact = false, first = true, last = true, onNavigate, onAnswered }) {
    const navigate = useNavigate();
    const [busy, setBusy] = useState(false);
    const [error, setError] = useState('');
    const { icon, solid, soft } = visualFor(n);
    const unread = !n.isRead;
    const rail = compact ? RAIL.compact : RAIL.roomy;

    const open = () => {
        markRead(n.id);
        if (n.link) {
            onNavigate?.();
            navigate(n.link);
        }
    };

    const answer = async (accept) => {
        setBusy(true);
        setError('');
        try {
            const joined = await answerInvitation({ id: n.referenceId }, accept);
            markResolvedLocally(n.id);
            onAnswered?.(accept
                ? { kind: 'joined', text: `You joined “${joined?.familyName ?? 'the family network'}”.` }
                : { kind: 'declined', text: 'Invitation declined. Nothing was linked to your account.' });
            // family_api tells notification_api a moment later; pick that (and the new state) up.
            setTimeout(refreshNotifications, 4000);
        } catch (err) {
            setError(err.message);
            refreshNotifications();
        } finally {
            setBusy(false);
        }
    };

    return (
        <div className={`group relative grid grid-cols-[2.25rem_1fr] gap-x-3 rounded-xl transition-colors hover:bg-paper ${compact ? 'px-3 py-3' : 'px-2 py-3.5'}`}>
            {/* the timeline rail: up to this node from the one above, and down to the one below */}
            {!first && <span className={`absolute top-0 w-px -translate-x-1/2 bg-slate-200 ${rail.left} ${rail.above}`} aria-hidden="true"></span>}
            {!last && <span className={`absolute bottom-0 w-px -translate-x-1/2 bg-slate-200 ${rail.left} ${rail.below}`} aria-hidden="true"></span>}
            {/* node on the timeline rail */}
            <span
                className={`relative z-[1] w-9 h-9 rounded-full flex items-center justify-center ring-4 ring-white group-hover:ring-paper transition-colors ${unread ? solid : soft}`}
                aria-hidden="true"
            >
                <span className="material-symbols-outlined text-[19px]">{icon}</span>
            </span>

            <div className="min-w-0">
                <div className="flex items-start gap-3">
                    <button
                        type="button"
                        onClick={open}
                        className="min-w-0 flex-1 text-left rounded-md focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-electric-blue"
                    >
                        <span className={`block leading-snug ${unread ? 'font-bold text-ink' : 'font-semibold text-slate-700'}`}>
                            {n.title}
                            {unread && <span className="sr-only"> (new)</span>}
                        </span>
                        {n.body && (
                            <span className={`mt-0.5 text-[0.9375rem] leading-snug ${unread ? 'text-slate-600' : 'text-slate-500'} ${compact ? 'line-clamp-2' : 'block'}`}>
                                {n.body}
                            </span>
                        )}
                    </button>

                    {/* time, swapped for "remove" while the row is hovered or focused */}
                    <span className="relative shrink-0 h-7 min-w-[3.25rem] flex items-start justify-end">
                        <time
                            dateTime={n.createdAt}
                            title={fullTime(n.createdAt)}
                            className={`text-sm tabular-nums pt-0.5 transition-opacity group-hover:opacity-0 group-focus-within:opacity-0 ${unread ? 'text-electric-blue font-semibold' : 'text-slate-400'}`}
                        >
                            {timeAgo(n.createdAt)}
                        </time>
                        <button
                            type="button"
                            onClick={() => dismiss(n.id)}
                            className="absolute right-0 top-0 w-7 h-7 rounded-lg flex items-center justify-center text-slate-400 hover:text-ink hover:bg-slate-200/70 opacity-0 group-hover:opacity-100 focus:opacity-100 transition-opacity"
                            aria-label={`Remove notification: ${n.title}`}
                            title="Remove"
                        >
                            <span className="material-symbols-outlined text-lg" aria-hidden="true">close</span>
                        </button>
                    </span>
                </div>

                {needsInvitationAnswer(n) && (
                    <div className="flex flex-wrap gap-2 mt-2.5">
                        <button type="button" className="btn btn-primary !min-h-0 !py-1.5 !px-4 text-sm" disabled={busy} onClick={() => answer(true)}>
                            {busy ? <span className="spinner" aria-hidden="true"></span> : <span className="material-symbols-outlined text-lg" aria-hidden="true">check</span>}
                            Accept
                        </button>
                        <button type="button" className="btn btn-secondary !min-h-0 !py-1.5 !px-4 text-sm" disabled={busy} onClick={() => answer(false)}>
                            Decline
                        </button>
                    </div>
                )}
                {n.type === 'FAMILY_INVITATION_RECEIVED' && n.isResolved && (
                    <p className="mt-1.5 text-sm text-slate-500 flex items-center gap-1">
                        <span className="material-symbols-outlined text-base" aria-hidden="true">task_alt</span>
                        This invitation is closed.
                    </p>
                )}
                {error && <p className="text-sm text-danger mt-2" role="alert">{error}</p>}
            </div>
        </div>
    );
}
