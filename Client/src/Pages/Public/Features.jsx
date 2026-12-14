import React from 'react';
import { Link } from 'react-router-dom';
import Navbar from '../../components/Navbar';
import Footer from '../../components/Footer';
import PageHero from '../../components/PageHero';

const FEATURES = [
    { icon: 'lock', title: 'Patient Controlled Data Access', quote: 'Your Medical Data Belongs to You.', text: 'Grant/deny access, approve duration, revoke access, and maintain full visibility over who sees your records.' },
    { icon: 'folder_shared', title: 'Centralized Medical Records', quote: 'All Your Healthcare Information, In One Secure Place.', text: 'Store data from multiple hospitals in a secure cloud with high-level encryption for reliable access anytime.' },
    { icon: 'psychology', title: 'AI-Powered Medical Assistant', quote: 'Find Information Faster With Intelligent Support.', text: 'Natural language search helps locate diagnoses/meds instantly, reducing review time and providing clinical decision support.' },
    { icon: 'group', title: 'Role Based Access Management', quote: 'Right Access for The Right People.', text: 'Separate dashboards with strict permissions prevent unauthorized access while ensuring total accountability.' },
    { icon: 'family_history', title: 'Family Health History', quote: 'Support Preventive and Genetic Healthcare.', text: 'Link family histories to identify hereditary conditions, providing long-term insights and continuity of care.' },
    { icon: 'search', title: 'Smart Search & Summaries', quote: 'Critical Details in Seconds.', text: 'Intelligent filtering and quick summaries reduce data overload, significantly improving clinical efficiency.' },
    { icon: 'assignment', title: 'Transparent Audit Log', quote: 'Complete Visibility and Accountability.', text: 'Track every access point and modification with timestamped logs to increase trust and ethical data handling.' },
    { icon: 'cloud_done', title: 'Secure & Scalable Architecture', quote: 'Built to Grow With Your Network.', text: 'Cloud-based infrastructure designed to support any size network with reliable performance and future-ready tech.' },
    { icon: 'notifications_active', title: 'Intelligent Alerts', quote: 'Stay Informed When It Matters Most.', text: 'Allergy/risk alerts and access request notifications provide real-time updates for better patient safety.' },
    { icon: 'eco', title: 'Sustainable & Paperless', quote: 'A Step Toward Environmentally Responsible Healthcare.', text: 'Reducing paper records and repeated tests through eco-friendly digital practices for a greener future.' },
];

export default function Features() {
    return (
        <div className="min-h-screen flex flex-col">
            <Navbar />
            <main id="main-content" className="flex-1">
                <PageHero
                    icon="star"
                    label="Powerful capabilities"
                    title={<>Features built for <span className="text-blue-200/90">smarter healthcare</span></>}
                    intro="SUVADHARI offers a complete set of tools designed to simplify healthcare data management while maintaining the highest standards of privacy, security, and efficiency."
                />

                {/* Features — a two-column ruled index rather than a card grid */}
                <section className="py-20 md:py-28" data-purpose="features-grid">
                    <div className="page-wrap">
                        <ul className="grid md:grid-cols-2 gap-4" data-stagger="up" data-stagger-step="70">
                            {FEATURES.map((f) => (
                                <li key={f.title} className="group hover-lift rounded-3xl border border-slate-200 bg-white p-6 sm:p-8 grid grid-cols-[auto_1fr] gap-5">
                                    <span className="icon-tile">
                                        <span className="material-symbols-outlined" aria-hidden="true">{f.icon}</span>
                                    </span>
                                    <div>
                                        <h2 className="text-xl md:text-2xl text-ink mb-2 transition-colors duration-300 group-hover:text-electric-blue">{f.title}</h2>
                                        <p className="text-[0.9375rem] font-semibold text-electric-blue mb-2">&ldquo;{f.quote}&rdquo;</p>
                                        <p className="text-slate-600">{f.text}</p>
                                    </div>
                                </li>
                            ))}
                        </ul>
                    </div>
                </section>

                {/* Final CTA */}
                <section className="pb-20 md:pb-28">
                    <div className="page-wrap">
                        <div className="relative isolate overflow-hidden rounded-[2rem] bg-navy text-white p-8 md:p-14 grid md:grid-cols-[1fr_auto] gap-8 items-center" data-reveal="zoom">
                            <div className="absolute inset-0 -z-10 grid-lines" aria-hidden="true"></div>
                            <div className="absolute -z-10 -right-32 -bottom-48 w-[36rem] h-[28rem] rounded-full bg-[radial-gradient(circle,rgba(13,127,242,0.45),transparent_65%)] animate-drift" aria-hidden="true"></div>
                            <div>
                                <h2 className="font-light text-3xl md:text-[2.75rem] tracking-[-0.04em] mb-3">See these features in action</h2>
                                <p className="text-white/75 text-lg">Create a free account or learn how SUVADHARI fits into your care.</p>
                            </div>
                            <div className="flex flex-col sm:flex-row gap-3">
                                <Link to="/register" className="btn btn-primary btn-lg">Get Started</Link>
                                <Link to="/how-it-works" className="btn btn-on-dark btn-lg">How It Works</Link>
                            </div>
                        </div>
                    </div>
                </section>
            </main>
            <Footer />
        </div>
    );
}
