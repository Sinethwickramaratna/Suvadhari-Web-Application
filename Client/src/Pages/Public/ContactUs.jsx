import React, { useState } from 'react';
import Navbar from '../../components/Navbar';
import Footer from '../../components/Footer';
import PageHero from '../../components/PageHero';

const SUPPORT_EMAIL = 'support@suvadhari.lk';
const SUPPORT_PHONE_DISPLAY = '+94 72 210 5684';
const SUPPORT_PHONE_TEL = '+94722105684';

const inputClass = 'field';

const CONTACT_CARDS = [
    { icon: 'mail', title: 'Email', sub: 'Drop us a line anytime', value: SUPPORT_EMAIL, href: `mailto:${SUPPORT_EMAIL}` },
    { icon: 'call', title: 'Phone', sub: 'Mon–Fri, 8am to 5pm', value: SUPPORT_PHONE_DISPLAY, href: `tel:${SUPPORT_PHONE_TEL}` },
    { icon: 'location_on', title: 'Location', sub: 'Our main headquarters', value: 'Sri Lanka' },
];

export default function ContactUs() {
    const [form, setForm] = useState({ firstName: '', lastName: '', email: '', phone: '', message: '' });
    const [submitted, setSubmitted] = useState(false);

    const update = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.value }));

    // There is no contact API yet, so hand the message to the user's email app,
    // pre-filled, instead of pretending it was sent.
    const handleSubmit = (e) => {
        e.preventDefault();
        const name = `${form.firstName} ${form.lastName}`.trim();
        const subject = `Website enquiry from ${name}`;
        const body = [
            form.message,
            '',
            '---',
            `Name: ${name}`,
            `Email: ${form.email}`,
            form.phone ? `Phone: ${form.phone}` : null,
        ].filter((line) => line !== null).join('\n');
        window.location.href = `mailto:${SUPPORT_EMAIL}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
        setSubmitted(true);
    };

    return (
        <div className="min-h-screen flex flex-col">
            <Navbar />
            <main id="main-content" className="flex-1">
                <PageHero
                    icon="support_agent"
                    label="Contact us"
                    title={<>We&apos;re here to <span className="text-blue-200/90">help</span></>}
                    intro="Reach out for questions, support, or collaboration opportunities. We usually reply within one working day."
                />

                {/* Contact details — three columns divided by rules */}
                <section className="pt-20 md:pt-28 pb-12 md:pb-16" aria-label="Contact details">
                    <div className="page-wrap">
                        <dl className="grid md:grid-cols-3 gap-4" data-stagger="up" data-stagger-step="120">
                            {CONTACT_CARDS.map((card, i) => (
                                <div key={card.title} className="group hover-lift rounded-3xl border border-slate-200 bg-white p-6 sm:p-7 flex gap-4">
                                    <span className="icon-tile">
                                        <span className="material-symbols-outlined" aria-hidden="true">{card.icon}</span>
                                    </span>
                                    <div className="min-w-0">
                                        <dt className="font-display text-xl font-medium text-ink leading-tight">{card.title}</dt>
                                        <dd className="text-slate-600 text-[0.9375rem] mb-1">{card.sub}</dd>
                                        <dd>
                                            {card.href ? (
                                                <a className="font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary break-all" href={card.href}>{card.value}</a>
                                            ) : (
                                                <span className="font-bold text-ink">{card.value}</span>
                                            )}
                                        </dd>
                                    </div>
                                </div>
                            ))}
                        </dl>
                    </div>
                </section>

                {/* Message form & support */}
                <section className="pb-20 md:pb-28" id="message-form">
                    <div className="page-wrap grid grid-cols-1 lg:grid-cols-[1.25fr_1fr] gap-12 lg:gap-16 items-start">
                        <div data-reveal="left">
                            <div className="panel !rounded-[2rem] p-6 sm:p-10">
                                <div className="section-tab"><span>Message</span></div>
                                <h2 className="font-light text-3xl md:text-[2.6rem] tracking-[-0.04em] text-ink mb-3">Send us a message</h2>
                                <p className="text-slate-600 mb-8 max-w-md">
                                    Have a specific question or want to partner with us? Fill out the form and our team will get back to you within 24 hours.
                                </p>

                                {submitted && (
                                    <div className="notice notice-success mb-6" role="status">
                                        <span className="material-symbols-outlined" aria-hidden="true">mark_email_read</span>
                                        <p>
                                            Your email app should now be open with your message ready to send. If nothing opened, email us directly at{' '}
                                            <a className="font-bold underline" href={`mailto:${SUPPORT_EMAIL}`}>{SUPPORT_EMAIL}</a>.
                                        </p>
                                    </div>
                                )}

                                <form className="space-y-5" onSubmit={handleSubmit}>
                                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-5">
                                        <div>
                                            <label htmlFor="contact-first-name" className="field-label">First name</label>
                                            <input id="contact-first-name" autoComplete="given-name" className={inputClass} placeholder="John" type="text" value={form.firstName} onChange={update('firstName')} required />
                                        </div>
                                        <div>
                                            <label htmlFor="contact-last-name" className="field-label">Last name</label>
                                            <input id="contact-last-name" autoComplete="family-name" className={inputClass} placeholder="Doe" type="text" value={form.lastName} onChange={update('lastName')} />
                                        </div>
                                    </div>
                                    <div>
                                        <label htmlFor="contact-email" className="field-label">Email address</label>
                                        <input id="contact-email" autoComplete="email" className={inputClass} placeholder="john@example.com" type="email" value={form.email} onChange={update('email')} required />
                                    </div>
                                    <div>
                                        <label htmlFor="contact-phone" className="field-label">
                                            Phone number <span className="font-normal text-slate-500">(optional)</span>
                                        </label>
                                        <input id="contact-phone" autoComplete="tel" className={inputClass} placeholder="+94 7X XXX XXXX" type="tel" value={form.phone} onChange={update('phone')} />
                                    </div>
                                    <div>
                                        <label htmlFor="contact-message" className="field-label">Message</label>
                                        <textarea id="contact-message" className={`${inputClass} resize-y min-h-36`} placeholder="How can we help you?" rows="5" value={form.message} onChange={update('message')} required></textarea>
                                    </div>
                                    <button className="btn btn-primary btn-lg w-full" type="submit">Send Message</button>
                                    <p className="field-hint text-center">Please don&apos;t include sensitive medical details in this form.</p>
                                </form>
                            </div>
                        </div>

                        <div className="space-y-4" data-stagger="right" data-stagger-step="150">
                            <div className="relative isolate overflow-hidden rounded-[2rem] bg-navy text-white p-6 sm:p-8">
                                <div className="absolute inset-0 -z-10 grid-lines" aria-hidden="true"></div>
                                <h2 className="text-2xl md:text-3xl mb-3 flex items-center gap-3">
                                    <span className="material-symbols-outlined text-sky" aria-hidden="true">support_agent</span>
                                    Support &amp; Assistance
                                </h2>
                                <p className="mb-6 text-white/75 leading-relaxed">
                                    Having trouble with the SUVADHARI platform? Our technical support team can help with account access, medical records synchronization, or any app-related issues.
                                </p>
                                <ul className="space-y-2.5 mb-8">
                                    {['24/7 server monitoring', 'Secure data encryption support', 'Patient portal troubleshooting'].map((item) => (
                                        <li key={item} className="flex items-center gap-3">
                                            <span className="material-symbols-outlined text-xl text-sky" aria-hidden="true">check_circle</span>
                                            {item}
                                        </li>
                                    ))}
                                </ul>
                                <a href={`tel:${SUPPORT_PHONE_TEL}`} className="btn btn-primary">
                                    <span className="material-symbols-outlined" aria-hidden="true">call</span>
                                    Call support: {SUPPORT_PHONE_DISPLAY}
                                </a>
                            </div>
                            <div className="rounded-[2rem] bg-danger-soft border border-danger/20 p-6 sm:p-8">
                                <h2 className="text-2xl mb-2 flex items-center gap-2 text-danger">
                                    <span className="material-symbols-outlined" aria-hidden="true">emergency</span>
                                    Medical emergency?
                                </h2>
                                <p className="text-ink/80 leading-relaxed">
                                    This form is not monitored for emergencies. Call <a href="tel:1990" className="font-bold text-danger underline">1990</a> (Suwa Seriya ambulance) or go to your nearest hospital.
                                </p>
                            </div>
                        </div>
                    </div>
                </section>
            </main>
            <Footer />
        </div>
    );
}
