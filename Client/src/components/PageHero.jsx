import React from 'react';

/**
 * Opening band for inner public pages: dark gridded stage (matching the
 * home hero) with a pill badge, a light headline, intro and actions.
 */
export default function PageHero({ icon, label, title, intro, children, aside }) {
    return (
        <section className="relative isolate overflow-hidden bg-navy text-white pt-36 md:pt-44 pb-20 md:pb-28">
            <div className="absolute inset-0 -z-10 grid-lines" aria-hidden="true"></div>
            <div
                className="absolute -z-10 -top-48 right-[-12rem] w-[44rem] h-[44rem] rounded-full bg-[radial-gradient(circle,rgba(13,127,242,0.35),transparent_65%)] animate-drift"
                aria-hidden="true"
            ></div>
            <div
                className="absolute -z-10 -bottom-64 -left-48 w-[34rem] h-[34rem] rounded-full bg-[radial-gradient(circle,rgba(96,165,250,0.18),transparent_65%)] animate-drift"
                style={{ animationDelay: '-8s' }}
                aria-hidden="true"
            ></div>
            <div className="page-wrap">
                <div className="section-tab section-tab-light animate-rise">
                    <span>
                        {icon && <span className="material-symbols-outlined text-[16px] -my-1" aria-hidden="true">{icon}</span>}
                        {label}
                    </span>
                </div>
                <div className={`grid gap-10 ${aside ? 'lg:grid-cols-[1fr_22rem] lg:items-end' : ''}`}>
                    <div className="max-w-3xl">
                        <h1 className="font-light text-[2.75rem] sm:text-6xl lg:text-[4.75rem] leading-[1] tracking-[-0.045em] mb-6 animate-rise" style={{ animationDelay: '0.08s' }}>
                            {title}
                        </h1>
                        {intro && (
                            <p className="text-lg text-white/70 leading-relaxed max-w-2xl animate-rise" style={{ animationDelay: '0.2s' }}>
                                {intro}
                            </p>
                        )}
                        {children && (
                            <div className="mt-9 flex flex-col sm:flex-row gap-3 animate-rise" style={{ animationDelay: '0.32s' }}>
                                {children}
                            </div>
                        )}
                    </div>
                    {aside}
                </div>
            </div>
        </section>
    );
}
