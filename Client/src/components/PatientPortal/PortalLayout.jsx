import React, { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import Sidebar from './Sidebar';
import Header from './Header';
import { LogoMark } from '../Logo';

/**
 * Shared shell for every patient-portal page: sidebar (drawer on small
 * screens), sticky header, page content and footer.
 */
export default function PortalLayout({ user, healthData, children }) {
    const [sidebarOpen, setSidebarOpen] = useState(false);
    const location = useLocation();

    // Close the drawer when navigating
    useEffect(() => {
        setSidebarOpen(false);
    }, [location.pathname]);

    // Close on Escape and stop the page scrolling behind the drawer
    useEffect(() => {
        if (!sidebarOpen) return undefined;
        const onKey = (e) => e.key === 'Escape' && setSidebarOpen(false);
        document.addEventListener('keydown', onKey);
        const prevOverflow = document.body.style.overflow;
        document.body.style.overflow = 'hidden';
        return () => {
            document.removeEventListener('keydown', onKey);
            document.body.style.overflow = prevOverflow;
        };
    }, [sidebarOpen]);

    return (
        <div className="flex min-h-screen w-full overflow-x-hidden bg-paper">
            <Sidebar open={sidebarOpen} onClose={() => setSidebarOpen(false)} />

            <div className="flex-1 min-w-0 lg:ml-72 flex flex-col min-h-screen">
                <Header
                    user={user}
                    healthData={healthData}
                    onMenuClick={() => setSidebarOpen(true)}
                    menuOpen={sidebarOpen}
                />

                <main id="main-content" className="p-4 sm:p-6 lg:p-8 max-w-7xl mx-auto w-full space-y-6 lg:space-y-8" data-stagger="up" data-stagger-step="110">
                    {children}
                </main>

                <footer className="mt-auto border-t border-slate-200 px-4 sm:px-8 py-6">
                    <div className="max-w-7xl mx-auto flex flex-col md:flex-row items-center justify-between gap-4 text-center">
                        <span className="group"><LogoMark className="w-7 h-7 opacity-70" /></span>
                        <div className="flex flex-wrap items-center justify-center gap-x-6 gap-y-2">
                            <Link className="text-sm font-bold text-electric-blue hover:underline underline-offset-4" to="/contact">Help Center</Link>
                            <Link className="text-sm font-bold text-electric-blue hover:underline underline-offset-4" to="/contact#message-form">Contact Support</Link>
                        </div>
                        <p className="text-sm text-slate-500">© {new Date().getFullYear()} SUVADHARI. All rights reserved.</p>
                    </div>
                </footer>
            </div>
        </div>
    );
}
