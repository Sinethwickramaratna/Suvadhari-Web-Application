import React from 'react';

/** Brand mark: a rounded blue tile carrying a medical cross. */
export function LogoMark({ className = 'w-9 h-9', tone = 'primary' }) {
    const tile = tone === 'light' ? '#FFFFFF' : 'url(#sv-logo-fill)';
    const cross = tone === 'light' ? '#0A1A3A' : '#FFFFFF';
    return (
        <svg
            className={`${className} transition-transform duration-500 ease-[cubic-bezier(0.34,1.56,0.64,1)] group-hover:rotate-90`}
            viewBox="0 0 36 36"
            aria-hidden="true"
        >
            <defs>
                <linearGradient id="sv-logo-fill" x1="0" y1="0" x2="1" y2="1">
                    <stop offset="0" stopColor="#0D7FF2" />
                    <stop offset="1" stopColor="#2563EB" />
                </linearGradient>
            </defs>
            <rect x="1" y="1" width="34" height="34" rx="10" fill={tile} />
            <path d="M15.5 9h5v6.5H27v5h-6.5V27h-5v-6.5H9v-5h6.5V9Z" fill={cross} />
        </svg>
    );
}

export default function Logo({ tone = 'primary', className = '' }) {
    return (
        <span className={`group inline-flex items-center gap-2.5 ${className}`}>
            <LogoMark tone={tone} />
            <span
                className={`font-display text-[1.35rem] leading-none font-semibold tracking-[-0.02em] ${tone === 'light' ? 'text-white' : 'text-navy'}`}
            >
                SUVADHARI
            </span>
        </span>
    );
}
