import React, { useEffect, useRef, useState } from 'react';
import { Link, NavLink, useLocation } from 'react-router-dom';
import Logo from './Logo';
import { useAuth } from '../auth/AuthContext';
import { homePathFor } from '../auth/roles';

const NAV_LINKS = [
    { to: '/', label: 'Home', icon: 'home', end: true },
    { to: '/features', label: 'Features', icon: 'auto_awesome' },
    { to: '/how-it-works', label: 'How It Works', icon: 'route' },
    { to: '/about', label: 'About Us', icon: 'info' },
    { to: '/contact', label: 'Contact', icon: 'mail' },
];

const Navbar = () => {
    const location = useLocation();
    const { status, user } = useAuth();
    const signedIn = status === 'authenticated';
    const [menuOpen, setMenuOpen] = useState(false);
    const [scrolled, setScrolled] = useState(false);
    const menuButtonRef = useRef(null);

    // Close the mobile menu whenever the route changes
    useEffect(() => {
        setMenuOpen(false);
    }, [location.pathname]);

    useEffect(() => {
        const onScroll = () => setScrolled(window.scrollY > 8);
        onScroll();
        window.addEventListener('scroll', onScroll, { passive: true });
        return () => window.removeEventListener('scroll', onScroll);
    }, []);

    // Close the mobile menu if the window grows to the desktop layout
    useEffect(() => {
        const mq = window.matchMedia('(min-width: 1024px)');
        const onChange = (e) => e.matches && setMenuOpen(false);
        mq.addEventListener('change', onChange);
        return () => mq.removeEventListener('change', onChange);
    }, []);

    // While the mobile menu is open: Escape closes it and the page behind stays put
    useEffect(() => {
        if (!menuOpen) return undefined;
        const onKey = (e) => {
            if (e.key === 'Escape') {
                setMenuOpen(false);
                menuButtonRef.current?.focus();
            }
        };
        document.addEventListener('keydown', onKey);
        const prevOverflow = document.body.style.overflow;
        document.body.style.overflow = 'hidden';
        return () => {
            document.removeEventListener('keydown', onKey);
            document.body.style.overflow = prevOverflow;
        };
    }, [menuOpen]);

    // Links sit in a soft rounded track; the current page gets a raised white pill
    const desktopLinkClass = ({ isActive }) =>
        `px-3.5 xl:px-4 py-2 rounded-full text-sm xl:text-[0.9375rem] font-medium whitespace-nowrap transition-all duration-300 ${isActive
            ? 'bg-white text-electric-blue shadow-[0_2px_8px_-2px_rgba(15,23,42,0.18)]'
            : 'text-slate-600 hover:text-ink hover:bg-white/70'
        }`;

    const mobileLinkClass = ({ isActive }) =>
        `group/link flex items-center gap-3.5 px-3 py-2.5 rounded-2xl text-base font-medium transition-colors duration-200 ${isActive ? 'bg-accent text-electric-blue' : 'text-ink hover:bg-slate-100'
        }`;

    const elevated = scrolled || menuOpen;

    return (
        <nav
            className={`fixed inset-x-0 top-0 z-50 pointer-events-none transition-[padding] duration-300 ${elevated ? 'pt-2 sm:pt-3' : 'pt-3 sm:pt-5'}`}
            aria-label="Main navigation"
        >
            <a
                href="#main-content"
                className="pointer-events-auto sr-only focus:not-sr-only focus:absolute focus:left-4 focus:top-3 focus:z-[60] focus:rounded-full focus:bg-primary focus:px-4 focus:py-2 focus:text-white"
            >
                Skip to content
            </a>

            {menuOpen && (
                <div
                    className="lg:hidden pointer-events-auto fixed inset-0 -z-10 bg-ink/40 backdrop-blur-sm animate-[page-in_0.3s_ease-out]"
                    onClick={() => setMenuOpen(false)}
                    aria-hidden="true"
                />
            )}

            <div className="page-wrap">
                {/* The floating rounded bar */}
                <div
                    className={`pointer-events-auto relative flex items-center justify-between gap-4 h-16 pl-4 pr-2 sm:pl-5 rounded-full border backdrop-blur-xl transition-[background-color,box-shadow,border-color] duration-300 ${elevated
                        ? 'bg-white/90 border-slate-200/80 shadow-[0_12px_32px_-12px_rgba(15,23,42,0.35)]'
                        : 'bg-white/95 border-white/70 shadow-[0_8px_24px_-12px_rgba(15,23,42,0.25)]'
                        }`}
                >
                    <Link to="/" className="shrink-0 flex items-center self-stretch rounded-full" aria-label="SUVADHARI home">
                        <Logo />
                    </Link>

                    <div className="hidden lg:flex items-center gap-1 p-1 rounded-full bg-slate-100/80 absolute left-1/2 -translate-x-1/2">
                        {NAV_LINKS.map((link) => (
                            <NavLink key={link.to} to={link.to} end={link.end} className={desktopLinkClass}>
                                {link.label}
                            </NavLink>
                        ))}
                    </div>

                    <div className="hidden lg:flex items-center gap-1.5">
                        {signedIn ? (
                            <Link to={homePathFor(user)} className="btn btn-primary group/cta min-h-11">
                                <span className="material-symbols-outlined text-[18px]" aria-hidden="true">dashboard</span>
                                My dashboard
                            </Link>
                        ) : (
                            <>
                                <Link
                                    to="/login"
                                    className="px-4 py-2.5 rounded-full text-[0.9375rem] font-medium text-slate-700 hover:text-electric-blue hover:bg-slate-100 transition-colors"
                                >
                                    Log In
                                </Link>
                                <Link to="/register" className="btn btn-primary group/cta min-h-11">
                                    Register
                                    <span className="material-symbols-outlined text-[18px] transition-transform duration-300 group-hover/cta:translate-x-0.5 group-hover/cta:-translate-y-0.5" aria-hidden="true">arrow_outward</span>
                                </Link>
                            </>
                        )}
                    </div>

                    <button
                        ref={menuButtonRef}
                        type="button"
                        className={`lg:hidden inline-flex items-center gap-1.5 h-12 pl-3.5 pr-4 rounded-full font-semibold transition-colors ${menuOpen ? 'bg-ink text-white' : 'bg-slate-100 text-ink hover:bg-slate-200'}`}
                        aria-controls="mobile-menu"
                        aria-expanded={menuOpen}
                        onClick={() => setMenuOpen((open) => !open)}
                    >
                        <span className="material-symbols-outlined text-[22px]" aria-hidden="true">
                            {menuOpen ? 'close' : 'menu'}
                        </span>
                        <span>{menuOpen ? 'Close' : 'Menu'}</span>
                    </button>

                    {/* Reading progress, tucked inside the bar's lower edge */}
                    <div className="absolute inset-x-10 bottom-0 h-[2px] overflow-hidden rounded-full" aria-hidden="true">
                        <div className="scroll-progress"></div>
                    </div>
                </div>

                {/* Mobile menu: a rounded card that drops from the bar */}
                {menuOpen && (
                    <div
                        id="mobile-menu"
                        className="lg:hidden pointer-events-auto mt-2 rounded-[1.75rem] bg-white border border-slate-200 shadow-[0_24px_48px_-16px_rgba(15,23,42,0.45)] animate-fade-in-down max-h-[calc(100dvh-6.5rem)] overflow-y-auto"
                    >
                        <div className="p-2 space-y-0.5">
                            {NAV_LINKS.map((link, i) => (
                                <NavLink
                                    key={link.to}
                                    to={link.to}
                                    end={link.end}
                                    className={(state) => `${mobileLinkClass(state)} animate-slide-in-left`}
                                    style={{ animationDelay: `${40 + i * 40}ms` }}
                                >
                                    {({ isActive }) => (
                                        <>
                                            <span
                                                className={`grid place-items-center w-10 h-10 rounded-full shrink-0 transition-colors ${isActive ? 'bg-white text-electric-blue' : 'bg-slate-100 text-slate-600 group-hover/link:bg-white'}`}
                                                aria-hidden="true"
                                            >
                                                <span className="material-symbols-outlined text-[20px]">{link.icon}</span>
                                            </span>
                                            <span className="flex-1">{link.label}</span>
                                            <span
                                                className={`material-symbols-outlined text-[20px] transition-transform duration-200 group-hover/link:translate-x-0.5 ${isActive ? 'text-electric-blue' : 'text-slate-400'}`}
                                                aria-hidden="true"
                                            >
                                                chevron_right
                                            </span>
                                        </>
                                    )}
                                </NavLink>
                            ))}
                        </div>
                        {signedIn ? (
                            <div className="p-3 pt-3 border-t border-slate-100">
                                <Link to={homePathFor(user)} className="btn btn-primary w-full">My dashboard</Link>
                            </div>
                        ) : (
                            <div className="grid grid-cols-2 gap-2.5 p-3 pt-3 border-t border-slate-100">
                                <Link to="/login" className="btn btn-secondary">Log In</Link>
                                <Link to="/register" className="btn btn-primary">Register</Link>
                            </div>
                        )}
                    </div>
                )}
            </div>
        </nav>
    );
};

export default Navbar;
