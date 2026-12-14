import React from 'react';
import { Link } from 'react-router-dom';
import Navbar from '../../components/Navbar';
import Footer from '../../components/Footer';
import PageHero from '../../components/PageHero';

const STEPS = [
    { icon: 'person_add', title: 'Create an Account', text: 'Sign up as a patient, doctor, or medical staff and access a personalized dashboard designed for your specific needs.', who: 'Everyone' },
    { icon: 'shield_locked', title: 'Store & Manage Records', text: 'Medical records are securely stored in one centralized system and updated by authorized professionals, ensuring data integrity.', who: 'Medical staff' },
    { icon: 'vpn_key', title: 'Request & Grant Access', text: 'Doctors request access to patient records. Patients approve access for a limited time, maintaining full control over their privacy.', who: 'Patients & doctors' },
    { icon: 'visibility', title: 'Access Information Instantly', text: 'Authorized users can securely view medical histories, reports, and summaries when needed, facilitating faster treatment.', who: 'Doctors' },
    { icon: 'smart_toy', title: 'Get Smart Assistance', text: 'Use intelligent search and AI tools to quickly find critical health information and identify patterns in medical history.', who: 'Doctors' },
    { icon: 'notifications_active', title: 'Track & Stay Informed', text: 'All data access is logged, and users receive notifications for requests and updates to ensure complete transparency.', who: 'Everyone' },
];

export default function HowItWorks() {
    return (
        <div className="min-h-screen flex flex-col">
            <Navbar />
            <main id="main-content" className="flex-1">
                <PageHero
                    icon="info"
                    label="How it works"
                    title={<>Simple. Secure.<br /><span className="text-blue-200/90">Patient-Controlled.</span></>}
                    intro="SUVADHARI makes managing healthcare information easy for everyone involved — in six straightforward steps."
                >
                    <Link to="/register" className="btn btn-primary btn-lg">Get Started Now</Link>
                    <a href="#steps" className="btn btn-on-dark btn-lg">See the steps</a>
                </PageHero>

                {/* Steps: a real sequence, so large numerals carry the structure */}
                <section id="steps" className="py-20 md:py-28" aria-labelledby="steps-heading">
                    <div className="page-wrap">
                        <h2 id="steps-heading" className="sr-only">The six steps</h2>
                        <ol className="grid gap-4" data-stagger="up" data-stagger-step="100">
                            {STEPS.map((step, i) => (
                                <li key={step.title} className="group hover-lift rounded-3xl border border-slate-200 bg-white p-6 sm:p-8 md:p-10 grid grid-cols-[3rem_1fr] sm:grid-cols-[5.5rem_1fr] md:grid-cols-[7rem_1fr_14rem] gap-x-4 sm:gap-x-8 gap-y-3">
                                    <span className="font-display font-light text-primary leading-[0.8] tracking-[-0.05em] text-6xl sm:text-7xl md:text-8xl transition-transform duration-500 ease-[cubic-bezier(0.34,1.56,0.64,1)] origin-bottom-left group-hover:scale-110 group-hover:text-electric-blue" aria-hidden="true">
                                        {i + 1}
                                    </span>
                                    <div className="max-w-2xl">
                                        <h3 className="text-2xl md:text-3xl text-ink mb-2">
                                            <span className="sr-only">Step {i + 1}: </span>{step.title}
                                        </h3>
                                        <p className="text-slate-600 text-lg leading-relaxed">{step.text}</p>
                                    </div>
                                    <div className="col-start-2 md:col-start-3 md:justify-self-end flex md:flex-col items-center md:items-end gap-3">
                                        <span className="icon-tile">
                                            <span className="material-symbols-outlined" aria-hidden="true">{step.icon}</span>
                                        </span>
                                        <span className="chip">{step.who}</span>
                                    </div>
                                </li>
                            ))}
                        </ol>
                    </div>
                </section>

                {/* Final CTA */}
                <section className="pb-20 md:pb-28">
                    <div className="page-wrap">
                        <div className="relative isolate overflow-hidden rounded-[2rem] bg-navy text-white p-8 md:p-14 grid md:grid-cols-[1fr_auto] gap-8 items-center" data-reveal="zoom">
                            <div className="absolute inset-0 -z-10 grid-lines" aria-hidden="true"></div>
                            <div className="absolute -z-10 -right-32 -bottom-48 w-[36rem] h-[28rem] rounded-full bg-[radial-gradient(circle,rgba(13,127,242,0.45),transparent_65%)] animate-drift" aria-hidden="true"></div>
                            <div>
                                <h2 className="font-light text-3xl md:text-[2.75rem] tracking-[-0.04em] mb-3">Ready to take control of your healthcare?</h2>
                                <p className="text-white/70 text-lg">Create your account and start managing your records securely with SUVADHARI.</p>
                            </div>
                            <div className="flex flex-col sm:flex-row gap-3">
                                <Link to="/register" className="btn btn-primary btn-lg">Create Your Account</Link>
                                <Link to="/contact" className="btn btn-on-dark btn-lg">Ask a Question</Link>
                            </div>
                        </div>
                    </div>
                </section>
            </main>
            <Footer />
        </div>
    );
}
