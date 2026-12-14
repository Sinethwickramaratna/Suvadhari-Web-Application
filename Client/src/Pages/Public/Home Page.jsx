import { Link } from 'react-router-dom';
import Navbar from '../../components/Navbar';
import Footer from '../../components/Footer';
import heroDoctor from '../../assets/images/hero-doctor.webp';
import rolePatient from '../../assets/images/role-patient.webp';
import roleDoctor from '../../assets/images/role-doctor.webp';
import roleStaff from '../../assets/images/role-staff.webp';
import { CountUp } from '../../components/MotionEffects';

const IMG = {
    patient: rolePatient,
    doctor: roleDoctor,
    staff: roleStaff,
};

const ROLES = [
    {
        role: 'PATIENT', img: IMG.patient, alt: 'Patient', tab: 'bg-electric-blue text-white',
        points: ['Stay In Control Of Your Medical Data.', 'Share Records Only When You Choose.', 'Access Your Health History Anytime, Anywhere.'],
    },
    {
        role: 'DOCTOR', img: IMG.doctor, alt: 'Doctor', tab: 'bg-sky text-ink',
        points: ['View Complete Patient Histories Instantly.', 'Reduce Time Spent Searching Through Records.', 'Make Informed Decisions With Intelligent Insights.'],
    },
    {
        role: 'MEDICAL STAFF', img: IMG.staff, alt: 'Medical Staff', tab: 'bg-accent text-navy',
        points: ['Manage Verified Medical Records Securely.', 'Ensure Data Accuracy And Accountability.'],
    },
];

const FEATURES = [
    { icon: 'manage_accounts', title: 'Patient-Controlled Data Sharing', text: 'You decide who can access your records and for how long. Total privacy control at your fingertips.' },
    { icon: 'lock_person', title: 'Secure & Encrypted Storage', text: 'Industry-grade AES-256 protection for all sensitive medical information, compliant with global standards.' },
    { icon: 'query_stats', title: 'Smart Search & AI Assistance', text: 'Find critical details in seconds, not minutes. AI-driven insights help you navigate complex medical data.' },
    { icon: 'hub', title: 'Connected Healthcare Network', text: "Access records across hospitals without duplication. A unified view of the patient's entire journey." },
    { icon: 'history_edu', title: 'Transparent Access Logs', text: 'Know exactly when and how your data is used with immutable audit logs that ensure total transparency.' },
];

const INFRA = [
    { title: 'High Availability and Performance', text: 'Uptime you can rely on for critical medical emergencies.' },
    { title: 'Scalability from Local Clinics to National Systems', text: 'Flexible infrastructure that grows with your organization.' },
    { title: 'Secure Authentication and Role-Based Access', text: 'Multi-factor security ensures only authorized eyes see the data.' },
];

const HERO_CHIPS = [
    { icon: 'verified_user', label: 'Access Records Instantly' },
    { icon: 'encrypted', label: 'Share Data Safely' },
    { icon: 'insights', label: 'Smarter Healthcare' },
];

const ROLE_ICONS = { PATIENT: 'person', DOCTOR: 'stethoscope', 'MEDICAL STAFF': 'medical_services' };

export default function HomePage() {
    return (
        <>
            <Navbar />
            <main id="main-content">
                {/* Hero: dark gridded stage, photo fading in from the right */}
                <header className="relative isolate overflow-hidden bg-navy text-white" data-purpose="hero-header">
                    <div className="absolute inset-0 -z-10 grid-lines" aria-hidden="true"></div>
                    {/* Doctor portrait fading into the navy stage from the left */}
                    <div className="absolute inset-y-0 right-0 -z-20 w-full lg:w-[52%] overflow-hidden" aria-hidden="true">
                        <img src={heroDoctor} alt="" fetchPriority="high" className="w-full h-full object-cover object-[50%_15%] scale-105 animate-[hero-zoom_14s_ease-out_both]" />
                        <div className="absolute inset-0 bg-gradient-to-r from-navy via-navy/85 to-navy/10 lg:via-navy/25 lg:to-transparent"></div>
                        <div className="absolute inset-0 bg-gradient-to-t from-navy via-transparent to-navy/20"></div>
                        <div className="absolute inset-0 bg-electric-blue/10 mix-blend-multiply"></div>
                    </div>
                    <div className="absolute -z-10 -left-40 top-1/3 w-[36rem] h-[36rem] rounded-full bg-[radial-gradient(circle,rgba(13,127,242,0.28),transparent_65%)] animate-drift" aria-hidden="true"></div>

                    <div className="page-wrap relative min-h-[100svh] lg:min-h-[54rem] flex flex-col justify-center pt-32 pb-36">
                        <div className="max-w-[42rem]">
                            <p className="inline-flex items-center gap-2 rounded-full border border-white/20 bg-white/5 backdrop-blur px-3.5 py-1.5 eyebrow text-blue-100 mb-8 animate-rise">
                                <span className="relative flex w-1.5 h-1.5" aria-hidden="true">
                                    <span className="absolute inset-0 rounded-full bg-sky animate-ping"></span>
                                    <span className="relative w-1.5 h-1.5 rounded-full bg-sky"></span>
                                </span>
                                Trusted. Secure. Patient-First.
                            </p>
                            <h1 className="font-display font-light text-[3.1rem] sm:text-7xl lg:text-[5.4rem] leading-[0.98] tracking-[-0.045em] mb-7">
                                <span className="block animate-rise" style={{ animationDelay: '0.08s' }}>Your Health.</span>
                                <span className="block animate-rise" style={{ animationDelay: '0.18s' }}>Your Data.</span>
                                <span className="block animate-rise text-blue-200/90" style={{ animationDelay: '0.28s' }}>One Secure Platform.</span>
                            </h1>
                            <p className="text-lg text-white/75 leading-relaxed max-w-[32rem] mb-9 animate-rise" style={{ animationDelay: '0.4s' }}>
                                SUVADHARI brings hospitals, doctors, and patients together through a secure, intelligent healthcare platform designed for fast decisions and complete data control.
                            </p>
                            <div className="flex flex-col sm:flex-row gap-3 mb-10 animate-rise" style={{ animationDelay: '0.5s' }}>
                                <Link to="/register" className="btn btn-primary btn-lg group/cta">
                                    Get Started — It&apos;s Free
                                    <span className="material-symbols-outlined text-[20px] transition-transform duration-300 group-hover/cta:translate-x-1" aria-hidden="true">arrow_forward</span>
                                </Link>
                                <Link to="/features" className="btn btn-on-dark btn-lg">
                                    Explore Features
                                    <span className="material-symbols-outlined text-[20px]" aria-hidden="true">apps</span>
                                </Link>
                            </div>
                            <ul className="grid grid-cols-1 sm:grid-cols-3 gap-2.5 mb-5" data-stagger="up" data-stagger-step="90">
                                {HERO_CHIPS.map((chip) => (
                                    <li key={chip.label} className="glass-chip">
                                        <span className="material-symbols-outlined text-[20px] text-sky shrink-0" aria-hidden="true">{chip.icon}</span>
                                        <span className="text-sm font-medium leading-snug">{chip.label}</span>
                                    </li>
                                ))}
                            </ul>
                            <p className="flex items-center gap-2 text-sm text-white/60 animate-rise" style={{ animationDelay: '0.7s' }}>
                                <span className="material-symbols-outlined text-[18px] text-sky" aria-hidden="true">check</span>
                                100% Secure &amp; Encrypted Data
                            </p>
                        </div>

                        {/* Floating status card */}
                        <div className="hidden md:flex absolute right-5 sm:right-8 bottom-24 lg:bottom-28 w-[22rem] items-center gap-4 rounded-2xl bg-white text-ink p-4 pr-5 shadow-[0_30px_60px_-24px_rgba(0,0,0,0.6)] animate-rise" style={{ animationDelay: '0.9s' }}>
                            <span className="w-11 h-11 shrink-0 rounded-full bg-accent text-electric-blue flex items-center justify-center">
                                <span className="material-symbols-outlined" aria-hidden="true">monitor_heart</span>
                            </span>
                            <span className="min-w-0 flex-1">
                                <span className="flex items-center gap-1.5 eyebrow text-slate-500 mb-0.5">
                                    <span className="w-1.5 h-1.5 rounded-full bg-emerald-500" aria-hidden="true"></span>
                                    System Uptime
                                </span>
                                <span className="block text-sm font-semibold leading-snug">Reliable Infrastructure for Life-Critical Services</span>
                            </span>
                            <span className="font-display text-2xl font-medium text-electric-blue tracking-tight">99.9%</span>
                        </div>

                        <a href="#about" className="absolute left-1/2 -translate-x-1/2 bottom-8 flex items-center gap-1.5 eyebrow text-white/55 hover:text-white transition-colors">
                            What we do?
                            <span className="material-symbols-outlined text-[16px] animate-bounce" aria-hidden="true">arrow_downward</span>
                        </a>
                    </div>
                </header>

                {/* Trust bar */}
                <section className="border-b border-slate-200 bg-white" data-purpose="trust-bar">
                    <div className="page-wrap py-10 md:py-12 grid md:grid-cols-[1fr_auto] gap-8 items-center">
                        <p className="font-display text-xl md:text-2xl font-light text-slate-700 leading-snug tracking-[-0.02em] max-w-2xl" data-reveal="blur">
                            &ldquo;Built with Modern Security Standards and Intelligent Tools to Protect Sensitive Health Data While Improving Clinical Efficiency.&rdquo;
                        </p>
                        <ul className="flex flex-wrap gap-2.5" data-stagger="up" data-stagger-step="120">
                            {[
                                { icon: 'verified', label: 'Trusted' },
                                { icon: 'lock', label: 'Secure' },
                                { icon: 'person_search', label: 'Patient-First' },
                            ].map((item) => (
                                <li key={item.label} className="group flex items-center gap-2 rounded-full border border-slate-200 bg-paper px-4 py-2 text-sm font-semibold text-navy transition-colors hover:border-primary/40 hover:bg-accent">
                                    <span className="material-symbols-outlined text-[20px] text-electric-blue transition-transform duration-500 ease-[cubic-bezier(0.34,1.56,0.64,1)] group-hover:scale-125 group-hover:-rotate-12" aria-hidden="true">{item.icon}</span>
                                    {item.label}
                                </li>
                            ))}
                        </ul>
                    </div>
                </section>

                {/* Mission */}
                <section className="py-24 md:py-32 bg-white" data-purpose="mission-section" id="about">
                    <div className="page-wrap">
                        <div className="section-tab"><span>What we do?</span></div>
                        <h2 className="font-light text-[2rem] sm:text-5xl md:text-[3.5rem] leading-[1.08] tracking-[-0.04em] text-ink max-w-5xl" data-reveal="blur">
                            SUVADHARI is a unified digital healthcare platform for managing and sharing medical records securely—connecting patients and professionals in one place.
                        </h2>
                    </div>
                </section>

                {/* Benefits: one card per role */}
                <section className="pb-24 md:pb-32 bg-white" data-purpose="benefits-section" id="how-it-works">
                    <div className="page-wrap">
                        <div className="flex flex-col md:flex-row md:items-end md:justify-between gap-6 mb-12">
                            <div>
                                <div className="section-tab"><span>How it helps?</span></div>
                                <h2 className="text-3xl md:text-5xl text-ink" data-reveal="up">Designed for Everyone in Healthcare</h2>
                            </div>
                        </div>
                        <div className="grid md:grid-cols-3 gap-5" data-stagger="up" data-stagger-step="150">
                            {ROLES.map((r) => (
                                <article key={r.role} className="group">
                                    <div className="hover-lift h-full rounded-3xl border border-slate-200 bg-paper p-3 flex flex-col">
                                        <div className="relative aspect-[4/3] overflow-hidden rounded-[1.25rem] bg-accent">
                                            <img alt={r.alt} loading="lazy" className="w-full h-full object-cover transition-transform duration-700 ease-out group-hover:scale-110" src={r.img} />
                                            <div className="absolute inset-0 bg-gradient-to-t from-navy/50 via-transparent to-transparent" aria-hidden="true"></div>
                                            <h3 className="absolute left-3 bottom-3 inline-flex items-center gap-2 rounded-full bg-white/95 backdrop-blur pl-2 pr-4 py-1.5 font-sans text-[0.9375rem] font-semibold tracking-normal text-navy">
                                                <span className="w-7 h-7 rounded-full bg-electric-blue text-white flex items-center justify-center">
                                                    <span className="material-symbols-outlined text-[16px]" aria-hidden="true">{ROLE_ICONS[r.role]}</span>
                                                </span>
                                                {r.role.charAt(0) + r.role.slice(1).toLowerCase()}
                                            </h3>
                                        </div>
                                        <ul className="space-y-3 text-slate-700 p-4 pt-5">
                                            {r.points.map((p) => (
                                                <li key={p} className="flex items-start gap-3 text-[0.9375rem]">
                                                    <span className="material-symbols-outlined text-electric-blue text-[20px] shrink-0 mt-0.5" aria-hidden="true">check_circle</span>
                                                    {p}
                                                </li>
                                            ))}
                                        </ul>
                                    </div>
                                </article>
                            ))}
                        </div>
                    </div>
                </section>

                {/* Features: dark gridded band */}
                <section className="relative isolate overflow-hidden bg-navy text-white py-24 md:py-32" data-purpose="features-grid" id="features">
                    <div className="absolute inset-0 -z-10 grid-lines" aria-hidden="true"></div>
                    <div className="absolute -z-10 -right-40 -top-40 w-[40rem] h-[40rem] rounded-full bg-[radial-gradient(circle,rgba(13,127,242,0.3),transparent_65%)] animate-drift" aria-hidden="true"></div>
                    <div className="page-wrap grid lg:grid-cols-[24rem_1fr] gap-12 lg:gap-20">
                        <div>
                            <div className="section-tab section-tab-light"><span>Why choose SUVADHARI?</span></div>
                            <h2 className="font-light text-4xl md:text-[3.25rem] leading-[1.05] tracking-[-0.04em] lg:sticky lg:top-28" data-reveal="left">Cutting-edge features for modern care</h2>
                        </div>
                        <ul className="grid gap-3" data-stagger="right" data-stagger-step="110">
                            {FEATURES.map((f) => (
                                <li key={f.title} className="group glass-chip !items-start !p-5 sm:!p-6 !rounded-3xl gap-5">
                                    <span className="w-12 h-12 shrink-0 rounded-2xl bg-white/10 text-sky flex items-center justify-center transition-all duration-500 ease-[cubic-bezier(0.34,1.56,0.64,1)] group-hover:bg-sky group-hover:text-navy group-hover:-rotate-6">
                                        <span className="material-symbols-outlined" aria-hidden="true">{f.icon}</span>
                                    </span>
                                    <div>
                                        <h3 className="text-xl md:text-2xl mb-1.5 transition-colors duration-300 group-hover:text-blue-200">{f.title}</h3>
                                        <p className="text-white/70 max-w-xl text-[0.9375rem]">{f.text}</p>
                                    </div>
                                </li>
                            ))}
                        </ul>
                    </div>
                </section>

                {/* Infrastructure */}
                <section className="py-24 md:py-32 bg-white" data-purpose="infrastructure-highlights">
                    <div className="page-wrap grid lg:grid-cols-[1.15fr_1fr] gap-14 items-center">
                        <div>
                            <h2 className="text-3xl md:text-[2.6rem] leading-[1.1] text-ink mb-10 max-w-xl" data-reveal="up">
                                SUVADHARI is Powered By Modern Cloud Technologies and Intelligent Systems to Ensure:
                            </h2>
                            <ul className="space-y-3" data-stagger="left" data-stagger-step="120">
                                {INFRA.map((item) => (
                                    <li key={item.title} className="group flex gap-4 rounded-2xl border border-slate-200 bg-paper p-5 transition-colors hover:border-primary/40 hover:bg-accent/60">
                                        <span className="icon-tile !rounded-full">
                                            <span className="material-symbols-outlined text-[20px]" aria-hidden="true">check</span>
                                        </span>
                                        <div>
                                            <h3 className="font-sans text-base font-semibold text-ink tracking-normal mb-0.5">{item.title}</h3>
                                            <p className="text-slate-600 text-[0.9375rem]">{item.text}</p>
                                        </div>
                                    </li>
                                ))}
                            </ul>
                        </div>
                        <div className="relative isolate overflow-hidden rounded-[2rem] bg-gradient-to-br from-primary via-electric-blue to-[#1D4ED8] text-white p-8 sm:p-12 shadow-[var(--shadow-lift)]" data-reveal="zoom">
                            <div className="absolute inset-0 -z-10 grid-lines opacity-70" aria-hidden="true"></div>
                            <p className="inline-flex items-center gap-2 rounded-full border border-white/25 bg-white/10 px-3 py-1 eyebrow mb-10">
                                <span className="material-symbols-outlined text-[16px]" aria-hidden="true">check_circle</span>
                                System Uptime
                            </p>
                            <p className="font-display font-light leading-none text-[6rem] sm:text-[8.5rem] tracking-[-0.05em]">
                                <CountUp value={99.9} decimals={1} /><span className="text-[0.4em] align-top ml-1">%</span>
                            </p>
                            <p className="mt-6 text-white/85 text-lg max-w-xs">Reliable Infrastructure for Life-Critical Services</p>
                        </div>
                    </div>
                </section>

                {/* Final CTA */}
                <section className="pb-24 md:pb-32 bg-white" data-purpose="final-cta">
                    <div className="page-wrap">
                        <div className="relative isolate overflow-hidden rounded-[2rem] bg-navy text-white px-6 py-14 sm:p-16 text-center" data-reveal="zoom">
                            <div className="absolute inset-0 -z-10 grid-lines" aria-hidden="true"></div>
                            <div className="absolute -z-10 left-1/2 -translate-x-1/2 -bottom-60 w-[48rem] h-[30rem] rounded-full bg-[radial-gradient(circle,rgba(13,127,242,0.45),transparent_65%)] animate-drift" aria-hidden="true"></div>
                            <h2 className="font-light text-3xl sm:text-5xl tracking-[-0.04em] mb-4 max-w-2xl mx-auto">Ready to take control of your health records?</h2>
                            <p className="text-white/70 text-lg max-w-xl mx-auto mb-9">Create your free account in a few minutes. You decide who sees your data — always.</p>
                            <div className="flex flex-col sm:flex-row gap-3 justify-center">
                                <Link to="/register" className="btn btn-primary btn-lg group/cta">
                                    Create Your Account
                                    <span className="material-symbols-outlined text-[20px] transition-transform duration-300 group-hover/cta:translate-x-1" aria-hidden="true">arrow_forward</span>
                                </Link>
                                <Link to="/how-it-works" className="btn btn-on-dark btn-lg">See How It Works</Link>
                            </div>
                        </div>
                    </div>
                </section>
            </main>
            <Footer />
        </>
    );
}
