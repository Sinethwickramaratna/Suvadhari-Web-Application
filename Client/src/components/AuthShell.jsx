import React from 'react';
import Navbar from './Navbar';
import Footer from './Footer';

/**
 * Layout for sign-in / sign-up / recovery screens: a single "file" on the
 * paper background. `tabs` (optional) renders above the panel as index tabs.
 */
export default function AuthShell({ children, tabs, width = 'max-w-[34rem]', panelClassName = '' }) {
    return (
        <div className="min-h-screen flex flex-col">
            <Navbar />
            <main id="main-content" className="relative isolate overflow-hidden flex-grow flex items-start justify-center px-4 pt-28 md:pt-36 pb-20">
                <div className="absolute inset-0 -z-10 dot-grid" aria-hidden="true"></div>
                <div className="absolute -z-10 -top-40 right-[-10rem] w-[36rem] h-[36rem] rounded-full bg-[radial-gradient(circle,rgba(13,127,242,0.18),transparent_65%)] animate-drift" aria-hidden="true"></div>
                <div className="absolute -z-10 bottom-[-12rem] -left-40 w-[30rem] h-[30rem] rounded-full bg-[radial-gradient(circle,rgba(96,165,250,0.16),transparent_65%)] animate-drift" style={{ animationDelay: '-8s' }} aria-hidden="true"></div>
                <div className={`w-full ${width} animate-rise`}>
                    <div className={`bg-white border border-slate-200 shadow-[var(--shadow-lift)] rounded-[2rem] p-6 sm:p-10 ${panelClassName}`}>
                        {tabs && <div className="mb-8">{tabs}</div>}
                        {children}
                    </div>
                </div>
            </main>
            <Footer />
        </div>
    );
}

export function AuthHeading({ icon, title, children, tone = 'primary' }) {
    const tile = tone === 'success' ? 'bg-emerald-50 text-emerald-600' : 'bg-accent text-electric-blue';
    return (
        <div className="mb-8">
            {icon && (
                <span className={`inline-flex w-14 h-14 rounded-2xl items-center justify-center mb-5 animate-[stamp-pop_0.6s_cubic-bezier(0.34,1.56,0.64,1)_0.25s_both] ${tile}`}>
                    <span className="material-symbols-outlined text-[32px]" aria-hidden="true">{icon}</span>
                </span>
            )}
            <h1 className="font-light text-[2.25rem] sm:text-[2.6rem] leading-[1.05] tracking-[-0.04em] text-ink mb-2">{title}</h1>
            {children && <div className="text-slate-600 text-lg leading-relaxed">{children}</div>}
        </div>
    );
}

export function RoleTabs({ roles, value, onChange, label = 'Select Role' }) {
    return (
        <div role="group" aria-label={label} className="tab-row">
            {roles.map((role) => (
                <button
                    key={role}
                    type="button"
                    aria-pressed={value === role}
                    onClick={() => onChange(role)}
                    className="tab-option"
                >
                    {role}
                </button>
            ))}
        </div>
    );
}
