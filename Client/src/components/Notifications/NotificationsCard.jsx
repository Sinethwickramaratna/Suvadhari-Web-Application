import React, { useState } from 'react';
import NotificationList from './NotificationList';
import { clearAll, markAllRead, useNotifications } from '../../notifications/store';
import useConfirm from '../useConfirm';

/** Dashboard card: the latest notifications on the same timeline as the top-bar bell. */
export default function NotificationsCard({ userId, limit = 5 }) {
    const { items, unreadCount, loaded, error } = useNotifications(userId);
    const [result, setResult] = useState(null);
    const [confirm, confirmDialog] = useConfirm();
    const latest = items.slice(0, limit);

    const clear = async () => {
        const ok = await confirm({
            title: 'Clear all notifications?',
            message: 'This only empties your notification list. Nothing else changes, and invitations stay on the Family Members page.',
            confirmLabel: 'Clear all',
            icon: 'notifications_off',
        });
        if (ok) clearAll();
    };

    return (
        <div className="panel p-5 sm:p-7">
            <div className="flex items-start justify-between gap-3 mb-3">
                <div>
                    <h2 className="text-2xl text-ink flex items-center gap-2">
                        <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">notifications_active</span>
                        Notifications
                    </h2>
                    <p className="text-sm text-slate-500 mt-1">{unreadCount ? `${unreadCount} new` : 'Nothing new'}</p>
                </div>
                {unreadCount > 0 && (
                    <button type="button" className="text-sm font-semibold text-electric-blue hover:underline underline-offset-4 mt-1.5 rounded-md focus-visible:outline-2 focus-visible:outline-electric-blue"
                        onClick={markAllRead}>
                        Mark all as read
                    </button>
                )}
            </div>

            {result && (
                <div className="notice notice-success mb-3" role="status">
                    <span className="material-symbols-outlined text-lg" aria-hidden="true">check_circle</span>
                    {result.text}
                </div>
            )}

            {latest.length > 0 ? (
                <div className="-mx-2">
                    <NotificationList items={latest} onAnswered={setResult} />
                </div>
            ) : (
                <div className="py-8 text-center">
                    <span className="mx-auto w-14 h-14 rounded-full bg-paper border border-slate-200 flex items-center justify-center" aria-hidden="true">
                        <span className="material-symbols-outlined text-3xl text-slate-400">{error ? 'cloud_off' : 'notifications_paused'}</span>
                    </span>
                    <p className="mt-3 font-semibold text-ink">
                        {!loaded ? 'Loading notifications…' : error ? 'Notifications can’t be loaded right now' : 'You’re all caught up'}
                    </p>
                    <p className="mt-1 text-sm text-slate-500">Family invitations and replies will show up here.</p>
                </div>
            )}

            {items.length > 0 && (
                <div className="mt-4 pt-4 border-t border-slate-100 flex items-center justify-between gap-3 text-sm">
                    <span className="text-slate-500">
                        {items.length > limit ? `The latest ${limit}. Open the bell for the rest.` : ''}
                    </span>
                    <button type="button" className="font-semibold text-slate-600 hover:text-ink hover:underline underline-offset-4 rounded-md focus-visible:outline-2 focus-visible:outline-electric-blue"
                        onClick={clear}>
                        Clear history
                    </button>
                </div>
            )}
            {confirmDialog}
        </div>
    );
}
