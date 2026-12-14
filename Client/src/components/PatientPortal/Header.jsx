import React from 'react';
import { useNavigate } from 'react-router-dom';
import logger from '../../utils/logger';
import { useAuth } from '../../auth/AuthContext';

const iconBtn = 'w-10 h-10 shrink-0 flex items-center justify-center rounded-lg text-slate-600 hover:bg-accent hover:text-electric-blue transition-all duration-300 hover:-translate-y-0.5';

const Header = ({ user, healthData, onMenuClick, menuOpen = false }) => {
    const navigate = useNavigate();
    const { logout } = useAuth();
    const displayName = healthData?.name || user?.username || 'Patient';

    const handleLogout = async () => {
        logger.user('Logout', { username: user?.username });
        await logout(); // ends the server session and clears the refresh cookie
        navigate('/login', { replace: true });
    };

    return (
        <header className="sticky top-0 z-30 bg-white/80 backdrop-blur-xl border-b border-slate-200 px-4 sm:px-6 lg:px-8 h-[4.25rem] flex items-center gap-3 sm:gap-4">
            {/* Menu toggle (below lg, where the sidebar is a drawer) */}
            {onMenuClick && (
                <button
                    type="button"
                    onClick={onMenuClick}
                    className={`${iconBtn} lg:hidden`}
                    aria-label="Open navigation menu"
                    aria-controls="portal-sidebar"
                    aria-expanded={menuOpen}
                >
                    <span className="material-symbols-outlined" aria-hidden="true">menu</span>
                </button>
            )}

            <div className="relative flex-1 max-w-md hidden sm:block">
                <label htmlFor="portal-search" className="sr-only">Search records, doctors, or results</label>
                <span className="material-symbols-outlined absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" aria-hidden="true">search</span>
                <input
                    id="portal-search"
                    className="field !min-h-[2.6rem] pl-10 text-[0.9375rem]"
                    placeholder="Search records, doctors, or results..."
                    type="search"
                />
            </div>

            <div className="flex items-center gap-2 sm:gap-3 ml-auto">
                <button type="button" className={`${iconBtn} relative`} aria-label="Notifications (new)">
                    <span className="material-symbols-outlined" aria-hidden="true">notifications</span>
                    <span className="absolute top-2 right-2 flex w-2.5 h-2.5" aria-hidden="true">
                        <span className="absolute inset-0 rounded-full bg-primary opacity-60 animate-ping"></span>
                        <span className="relative w-2.5 h-2.5 rounded-full bg-primary border-2 border-white"></span>
                    </span>
                </button>
                <button type="button" className={`${iconBtn} hidden sm:flex`} aria-label="Messages">
                    <span className="material-symbols-outlined" aria-hidden="true">chat</span>
                </button>

                <div className="h-8 w-px bg-slate-200 mx-1 hidden sm:block" aria-hidden="true"></div>

                <div className="flex items-center gap-3">
                    <div className="text-right hidden md:block">
                        <p className="font-bold text-slate-900 leading-tight">{displayName}</p>
                        <p className="text-sm text-slate-500">
                            Patient ID: {healthData?.patientId || user?.profileId || 'SV-NEW'}
                        </p>
                    </div>
                    <div className="w-10 h-10 shrink-0 rounded-full bg-gradient-to-br from-primary to-electric-blue flex items-center justify-center ring-2 ring-white shadow-[var(--shadow-glow)] transition-transform duration-300 hover:scale-110" aria-hidden="true">
                        <span className="text-white font-display font-medium text-xl leading-none">{displayName.charAt(0).toUpperCase()}</span>
                    </div>
                </div>

                <button
                    type="button"
                    className="group h-10 shrink-0 flex items-center gap-2 px-3 rounded-lg text-slate-600 hover:text-danger hover:bg-danger-soft transition-colors"
                    onClick={handleLogout}
                    aria-label="Log out"
                >
                    <span className="material-symbols-outlined transition-transform duration-300 group-hover:translate-x-1" aria-hidden="true">logout</span>
                    <span className="hidden xl:inline text-sm font-semibold">Log out</span>
                </button>
            </div>
        </header>
    );
};

export default Header;
