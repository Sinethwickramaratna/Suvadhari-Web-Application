import React, { useEffect, useId, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import NotificationList from '../Notifications/NotificationList';
import { loadOlderNotifications, markAllRead, useNotifications } from '../../notifications/store';

const iconBtn = 'w-10 h-10 shrink-0 flex items-center justify-center rounded-lg text-slate-600 hover:bg-accent hover:text-electric-blue transition-all duration-300 hover:-translate-y-0.5';

/** Top-bar notifications: every type, from notification_api, on a timeline grouped by day. */
export default function NotificationsMenu({ userId }) {
    const { items, unreadCount, nextCursor, loaded, error } = useNotifications(userId);
    const [open, setOpen] = useState(false);
    const [filter, setFilter] = useState('all'); // 'all' | 'unread'
    const [result, setResult] = useState(null); // after answering an invitation here
    const [loadingOlder, setLoadingOlder] = useState(false);
    const containerRef = useRef(null);
    const buttonRef = useRef(null);
    const panelId = useId();
    const shown = filter === 'unread' ? items.filter((n) => !n.isRead) : items;

    useEffect(() => {
        if (!open) return undefined;
        const onPointer = (e) => {
            if (containerRef.current && !containerRef.current.contains(e.target)) setOpen(false);
        };
        const onKey = (e) => {
            if (e.key === 'Escape') {
                setOpen(false);
                buttonRef.current?.focus();
            }
        };
        document.addEventListener('mousedown', onPointer);
        document.addEventListener('keydown', onKey);
        return () => {
            document.removeEventListener('mousedown', onPointer);
            document.removeEventListener('keydown', onKey);
        };
    }, [open]);

    const toggle = () => {
        setResult(null);
        setOpen((o) => !o);
    };

    const older = async () => {
        setLoadingOlder(true);
        try {
            await loadOlderNotifications();
        } finally {
            setLoadingOlder(false);
        }
    };

    const label = unreadCount ? `Notifications, ${unreadCount} unread` : 'Notifications';

    return (
        <div className="relative" ref={containerRef}>
            <button
                ref={buttonRef}
                type="button"
                className={`${iconBtn} relative ${open ? 'bg-accent text-electric-blue' : ''}`}
                aria-label={label}
                title={label}
                aria-haspopup="dialog"
                aria-expanded={open}
                aria-controls={panelId}
                onClick={toggle}
            >
                <span className="material-symbols-outlined" aria-hidden="true">{unreadCount ? 'notifications_unread' : 'notifications'}</span>
                {unreadCount > 0 && (
                    <span className="absolute -top-0.5 -right-0.5 min-w-[1.25rem] h-5 px-1 rounded-full bg-primary text-white text-[11px] font-bold leading-5 text-center border-2 border-white tabular-nums" aria-hidden="true">
                        {unreadCount > 9 ? '9+' : unreadCount}
                    </span>
                )}
            </button>

            {open && (
                <div
                    id={panelId}
                    role="dialog"
                    aria-label="Notifications"
                    className="z-40 motion-safe:animate-fade-in-down fixed inset-x-3 top-[4.75rem] sm:absolute sm:inset-x-auto sm:right-0 sm:top-[3.25rem] sm:w-[26rem] origin-top-right"
                >
                    <div className="relative bg-white rounded-2xl border border-slate-200 shadow-[var(--shadow-file)] overflow-hidden">
                        <div className="px-5 pt-4 pb-3 flex items-end justify-between gap-3">
                            <div>
                                <h2 className="font-display text-xl font-semibold text-ink leading-tight">Notifications</h2>
                                <p className="text-sm text-slate-500 mt-0.5">
                                    {unreadCount ? `${unreadCount} new` : 'Nothing new'}
                                </p>
                            </div>
                            {unreadCount > 0 && (
                                <button type="button" className="text-sm font-semibold text-electric-blue hover:underline underline-offset-4 rounded-md focus-visible:outline-2 focus-visible:outline-electric-blue"
                                    onClick={markAllRead}>
                                    Mark all as read
                                </button>
                            )}
                        </div>

                        <div className="px-5 pb-3">
                            <div className="tab-row !p-1" role="tablist" aria-label="Show">
                                {[['all', 'All'], ['unread', unreadCount ? `Unread (${unreadCount})` : 'Unread']].map(([value, text]) => (
                                    <button key={value} type="button" role="tab" aria-selected={filter === value}
                                        className="tab-option !py-1.5 text-sm" onClick={() => setFilter(value)}>
                                        {text}
                                    </button>
                                ))}
                            </div>
                        </div>

                        {result && (
                            <div className="mx-4 mb-2 notice notice-success" role="status">
                                <span className="material-symbols-outlined text-lg" aria-hidden="true">check_circle</span>
                                <span>
                                    {result.text}{' '}
                                    {result.kind === 'joined' && (
                                        <Link to="/family-members" className="font-bold underline underline-offset-2" onClick={() => setOpen(false)}>View family tree</Link>
                                    )}
                                </span>
                            </div>
                        )}

                        <div className="border-t border-slate-100 max-h-[min(28rem,calc(100vh-12rem))] overflow-y-auto overscroll-contain px-2 py-2">
                            {shown.length > 0 ? (
                                <>
                                    <NotificationList items={shown} compact stickyHeadings onNavigate={() => setOpen(false)} onAnswered={setResult} />
                                    {nextCursor && filter === 'all' && (
                                        <div className="pt-2 pb-1 text-center">
                                            <button type="button" className="btn btn-quiet !min-h-0 !py-1.5 text-sm" onClick={older} disabled={loadingOlder}>
                                                {loadingOlder ? 'Loading…' : 'Show older notifications'}
                                            </button>
                                        </div>
                                    )}
                                </>
                            ) : (
                                <div className="px-6 py-10 text-center">
                                    <span className="mx-auto w-14 h-14 rounded-full bg-paper border border-slate-200 flex items-center justify-center" aria-hidden="true">
                                        <span className="material-symbols-outlined text-3xl text-slate-400">
                                            {error ? 'cloud_off' : 'notifications_paused'}
                                        </span>
                                    </span>
                                    <p className="mt-3 font-semibold text-ink">
                                        {!loaded ? 'Loading notifications…'
                                            : error ? 'Notifications can’t be loaded right now'
                                                : filter === 'unread' && items.length ? 'No unread notifications' : 'You’re all caught up'}
                                    </p>
                                    <p className="mt-1 text-sm text-slate-500">
                                        {error ? 'They will appear here again as soon as the service is back.'
                                            : 'Family invitations and replies will show up here.'}
                                    </p>
                                </div>
                            )}
                        </div>
                    </div>
                    {/* caret pointing at the bell, drawn over the panel's top border */}
                    <span className="hidden sm:block absolute -top-1.5 right-3.5 z-[1] w-3 h-3 rotate-45 bg-white border-l border-t border-slate-200" aria-hidden="true"></span>
                </div>
            )}
        </div>
    );
}
