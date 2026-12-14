import React from 'react';
import { NavLink } from 'react-router-dom';
import Logo from '../Logo';

// Items without a path are not built yet; they are shown as "Soon" instead of dead links.
const NAV_ITEMS = [
    { icon: 'dashboard', label: 'Overview', path: '/patient-dashboard' },
    { icon: 'description', label: 'Medical Records' },
    { icon: 'history', label: 'My History' },
    { icon: 'calendar_today', label: 'Appointments' },
    { icon: 'groups', label: 'Family Members', path: '/family-members' },
    { icon: 'medication', label: 'Pharmacy' },
    { icon: 'verified_user', label: 'Doctor Access' },
];

const itemBase = 'group flex items-center gap-3 px-4 py-3 rounded-xl transition-all duration-300 font-bold text-[0.9375rem]';

function NavItem({ item, onNavigate }) {
    if (!item.path) {
        return (
            <span className={`${itemBase} mr-4 text-white/40 cursor-not-allowed`} aria-disabled="true" title="Coming soon">
                <span className="material-symbols-outlined" aria-hidden="true">{item.icon}</span>
                <span className="flex-1">{item.label}</span>
                <span className="text-xs font-bold rounded-full border border-white/20 px-2 py-0.5 text-white/55">Soon</span>
            </span>
        );
    }
    return (
        <NavLink
            to={item.path}
            onClick={onNavigate}
            className={({ isActive }) =>
                `${itemBase} ${isActive
                    ? 'bg-paper text-electric-blue rounded-r-none shadow-[inset_4px_0_0_var(--color-primary)]'
                    : 'mr-4 text-white/80 hover:text-white hover:bg-white/10 hover:pl-5'
                }`
            }
        >
            <span className="material-symbols-outlined transition-transform duration-500 ease-[cubic-bezier(0.34,1.56,0.64,1)] group-hover:scale-115 group-hover:-rotate-6" aria-hidden="true">{item.icon}</span>
            <span>{item.label}</span>
        </NavLink>
    );
}

/**
 * Patient portal navigation.
 * - lg and up: always-visible fixed sidebar.
 * - below lg: off-canvas drawer controlled by `open` / `onClose`.
 */
const Sidebar = ({ open = false, onClose = () => { } }) => {
    return (
        <>
            {/* Backdrop (mobile/tablet only) */}
            <div
                className={`lg:hidden fixed inset-0 z-40 bg-ink/50 transition-opacity ${open ? 'opacity-100' : 'opacity-0 pointer-events-none'}`}
                onClick={onClose}
                aria-hidden="true"
            />

            <aside
                id="portal-sidebar"
                className={`w-72 navy-glow text-white flex flex-col fixed inset-y-0 left-0 z-50 transition-transform duration-300 lg:translate-x-0 ${open ? 'translate-x-0' : '-translate-x-full'}`}
                aria-label="Patient portal"
            >
                <div className="px-6 pt-6 pb-4 flex items-start gap-3">
                    <div className="flex-1">
                        <Logo tone="light" />
                        <p className="mt-2 inline-block rounded-full bg-sky text-navy text-xs font-bold px-2.5 py-0.5">Patient Portal</p>
                    </div>
                    <button
                        type="button"
                        onClick={onClose}
                        className="lg:hidden w-10 h-10 rounded-lg flex items-center justify-center text-white/70 hover:text-white hover:bg-white/10"
                        aria-label="Close menu"
                    >
                        <span className="material-symbols-outlined" aria-hidden="true">close</span>
                    </button>
                </div>

                <nav className="flex-1 pl-4 py-4 space-y-1 overflow-y-auto customize-scrollbar animate-slide-in-left" style={{ animationDelay: '0.1s' }}>
                    {NAV_ITEMS.map((item) => (
                        <NavItem key={item.label} item={item} onNavigate={onClose} />
                    ))}

                    <div className="pt-6 pb-4">
                        <p className="px-4 text-sm text-white/55 font-bold mb-2">Account</p>
                        <NavItem item={{ icon: 'settings', label: 'Settings' }} />
                    </div>
                </nav>

                <div className="p-6">
                    {/* Real action: dials Sri Lanka's free Suwa Seriya ambulance service */}
                    <a
                        href="tel:1990"
                        className="group w-full py-3.5 px-4 bg-danger hover:bg-danger-deep rounded-xl text-white font-bold flex flex-col items-center justify-center transition-all duration-300 hover:-translate-y-0.5 hover:shadow-[0_14px_30px_-12px_rgba(220,38,38,0.8)] ring-1 ring-white/10"
                    >
                        <span className="flex items-center gap-2">
                            <span className="relative flex" aria-hidden="true">
                                <span className="absolute inset-0 rounded-full bg-white/40 animate-ping"></span>
                                <span className="material-symbols-outlined relative">emergency</span>
                            </span>
                            Emergency SOS
                        </span>
                        <span className="text-sm font-normal text-white/80">Call 1990 ambulance</span>
                    </a>
                </div>
            </aside>
        </>
    );
};

export default Sidebar;
