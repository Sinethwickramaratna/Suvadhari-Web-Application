import React from 'react';
import { Link } from 'react-router-dom';
import Logo from './Logo';

const linkClass = 'inline-block text-white/75 hover:text-white hover:translate-x-1 transition-[color,translate] duration-300';
const headingClass = 'eyebrow font-sans text-blue-200/70 mb-5';

const Footer = () => {
    return (
        <footer className="navy-glow text-white" data-purpose="site-footer">
            <div className="absolute inset-0 -z-10 grid-lines" aria-hidden="true"></div>
            <div className="page-wrap pt-16 pb-8">
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-[1.4fr_1fr_1fr_1.2fr] gap-10 mb-14" data-stagger="up" data-stagger-step="100">
                    <div>
                        <Link to="/" className="inline-block mb-5" aria-label="SUVADHARI home">
                            <Logo tone="light" />
                        </Link>
                        <p className="text-white/75 leading-relaxed max-w-xs">
                            Secure. Intelligent. Patient-Centered Healthcare. Your data is protected with industry-standard encryption, role-based access, and continuous monitoring.
                        </p>
                    </div>

                    <nav aria-label="Quick links">
                        <h2 className={headingClass}>Quick Links</h2>
                        <ul className="space-y-2.5">
                            <li><Link className={linkClass} to="/">Home</Link></li>
                            <li><Link className={linkClass} to="/features">Features</Link></li>
                            <li><Link className={linkClass} to="/how-it-works">How It Works</Link></li>
                            <li><Link className={linkClass} to="/about">About Us</Link></li>
                            <li><Link className={linkClass} to="/contact">Contact Us</Link></li>
                        </ul>
                    </nav>

                    <nav aria-label="For users">
                        <h2 className={headingClass}>For Users</h2>
                        <ul className="space-y-2.5">
                            <li><Link className={linkClass} to="/login">Patient Portal</Link></li>
                            <li><Link className={linkClass} to="/login">Doctor Portal</Link></li>
                            <li><Link className={linkClass} to="/login">Medical Staff Access</Link></li>
                            <li><Link className={linkClass} to="/register">Create an Account</Link></li>
                            <li><Link className={linkClass} to="/forgot-password">Forgot Password</Link></li>
                        </ul>
                    </nav>

                    <div>
                        <h2 className={headingClass}>Support</h2>
                        <ul className="space-y-2.5 mb-8">
                            <li><Link className={linkClass} to="/contact">Help Center</Link></li>
                            <li><Link className={linkClass} to="/contact#message-form">Send us a message</Link></li>
                        </ul>
                        <h2 className={headingClass}>Contact</h2>
                        <ul className="space-y-2.5">
                            <li className="flex items-center gap-2.5">
                                <span className="material-symbols-outlined text-sky text-xl" aria-hidden="true">mail</span>
                                <a className={`${linkClass} break-all`} href="mailto:suvadhari.support@gmail.com">suvadhari.support@gmail.com</a>
                            </li>
                            <li className="flex items-center gap-2.5">
                                <span className="material-symbols-outlined text-sky text-xl" aria-hidden="true">call</span>
                                <a className={linkClass} href="tel:+94722105684">+94 72 210 5684</a>
                            </li>
                            <li className="flex items-center gap-2.5 text-white/75">
                                <span className="material-symbols-outlined text-sky text-xl" aria-hidden="true">location_on</span>
                                Sri Lanka
                            </li>
                        </ul>
                    </div>
                </div>
                <div className="pt-6 border-t border-white/15 flex flex-col sm:flex-row items-center justify-between gap-2 text-sm text-white/60">
                    <p>© {new Date().getFullYear()} SUVADHARI. All Rights Reserved.</p>
                    <p>Developed by NetNinjas</p>
                </div>
            </div>
        </footer>
    );
};

export default Footer;
