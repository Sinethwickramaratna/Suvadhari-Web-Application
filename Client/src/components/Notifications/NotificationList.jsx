import React from 'react';
import NotificationItem from './NotificationItem';
import { groupByDay } from './visuals';

/**
 * Notifications grouped by day, each group threaded on a thin timeline rail (like the history of a
 * record): the nodes are the notifications, solid while new.
 * stickyHeadings: keep the day label visible while scrolling (inside the top-bar panel).
 */
export default function NotificationList({ items, compact = false, stickyHeadings = false, onNavigate, onAnswered }) {
    return (
        <div className="space-y-2">
            {groupByDay(items).map((group) => (
                <section key={group.label} aria-label={group.label}>
                    <h3 className={`px-3 pt-2 pb-1 text-sm font-semibold text-slate-500 ${stickyHeadings ? 'sticky top-0 z-[2] bg-white/95 backdrop-blur-sm' : ''}`}>
                        {group.label}
                    </h3>
                    <ul>
                        {group.items.map((n, i) => (
                            <li key={n.id}>
                                <NotificationItem notification={n} compact={compact} first={i === 0} last={i === group.items.length - 1}
                                    onNavigate={onNavigate} onAnswered={onAnswered} />
                            </li>
                        ))}
                    </ul>
                </section>
            ))}
        </div>
    );
}
