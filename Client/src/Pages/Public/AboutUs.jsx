import React from 'react';
import { Link } from 'react-router-dom';
import Navbar from '../../components/Navbar';
import Footer from '../../components/Footer';
import PageHero from '../../components/PageHero';

const TEAM = [
    { name: 'Sineth Wickramaratna', role: 'Co-Founder', alt: 'Sineth Wickramaratna Co-Founder Portrait', img: 'https://lh3.googleusercontent.com/aida-public/AB6AXuD6iVKgKGN_aBHku_teSrmj5cqKpHjIaNsjLzZpXRnRk8wF8SXUGo-EQ4Dp-QwCHZWN0GO9BCvMMwWJAB3IFiTh2q2DYitwnlS2LI83Qjl7RwJ3hXybo7LcBRmixn0vSe7GFNS9CxYKyPgklTnALvcbao7KfAY8bjGJ0AAfnEPP7qTcgzV59OcaJNFn0IoLkS8CItg9JjS68lJiETW89SKoA9LkTefe151pkUuplzHNSujmgow6KPcAKRVXXHx_7q6wgn9ZflZcFeTq' },
    { name: 'Nimsika Bosilu', role: 'Lead Developer', alt: 'Nimsika Bosilu Lead Developer Portrait', img: 'https://lh3.googleusercontent.com/aida-public/AB6AXuB3AN7esfg41hRb11H2w1wG8PCMXHYBfwTNjrHKADCRNcrI_MkqFDRNuZb0SHnmXJyekTvE0j4wUxM8ealzcpLXajVDZEjxP5r4yfrodnXszz6zoe3jZls98ruGVLG_F36xoJdafVza7jEjWI4rG19k9wOwel2LOKYmyijlJe3iXnDe9PaBQQ5xUK3hkT1ib4H8uIqxdWMZgTDkklX_YcIwmnABNgM8Mp9vSC9RRiZVyW2uFI-6Kjs7x5WQYw7Pp5kVOaTr8Yn5eARw' },
    { name: 'Thashira Devinda', role: 'UI/UX Designer', alt: 'Thashira Devinda UI/UX Designer Portrait', img: 'https://lh3.googleusercontent.com/aida-public/AB6AXuA-9X12zec_hPQxF5J69KC-CRReeX9LsOnJzbneTpN43zDZgpCBDP27ZwdKNeXuhkCNXph2fL1rAdTZd4_o2uJzXcAILV_zT8MR98lD4dr5UPBphb5YdwhHB2DAghcW8fHpKzFIjzR5BFYnT1eSDCd2d8bNO9HRZf13AHVtbem2c4JlGZZ56x57CODX7VcVwZsAawZ1fYkihNI58TDeGkn0yw7WoabZ9k_FSWIQWDjadg3-XhdgHzLOXxHBbdOo-7VH-awfDgWEaXpw' },
    { name: 'Gimsara Bulagala', role: 'Systems Architect', alt: 'Gimsara Bulagala Systems Architect Portrait', img: 'https://lh3.googleusercontent.com/aida-public/AB6AXuAnai564UzoPTfgd-Ul1538mCAcKTILWgmaSqVZH9LYA7_0UdmRCLWDm9FJsY5JolHNJClyLDrLTc1Ylb2wcYUDU6VaLiySx3GnX4ofc2xXK-BJaju3v5JWKXa2IbqUBzmwZC493AKLl6ldN5lbWLEEgn-HR_VU5BdDkrUpTFjmuy_nKki7eFys8ZP4_uhwlDyy2fJ1cW0o5JLgUaTk_qsJWtthGl94e61U67lqfaLUu7MLxxj9NtphLvDS0L7JAq5vn2COct2PMIrD' },
];

export default function AboutUs() {
    return (
        <div className="min-h-screen flex flex-col">
            <Navbar />
            <main id="main-content" className="flex-1">
                <PageHero
                    icon="security"
                    label="Secure & patient-centered"
                    title={<>About <span className="text-blue-200/90">SUVADHARI</span></>}
                    intro="A secure, patient-centered healthcare platform dedicated to modernizing medical experiences with technology. We bridge the gap between innovation and compassion."
                >
                    <a href="#team" className="btn btn-primary btn-lg">Meet the Team</a>
                    <Link to="/features" className="btn btn-on-dark btn-lg">Explore Features</Link>
                </PageHero>

                {/* Team */}
                <section id="team" className="py-20 md:py-28">
                    <div className="page-wrap">
                        <div className="grid lg:grid-cols-[1fr_2fr] gap-6 lg:gap-16 mb-12 items-end" data-reveal="up">
                            <h2 className="font-light text-4xl md:text-[3.5rem] tracking-[-0.04em] text-ink">Our Team</h2>
                            <p className="text-lg text-slate-600 max-w-xl lg:pt-2">
                                The brilliant minds dedicated to reshaping the healthcare landscape through innovative engineering and design.
                            </p>
                        </div>

                        <ul className="grid grid-cols-1 min-[480px]:grid-cols-2 lg:grid-cols-4 gap-x-6 gap-y-12" data-stagger="up" data-stagger-step="120">
                            {TEAM.map((m) => (
                                <li key={m.name} className="group">
                                    <div className="hover-lift aspect-[4/5] rounded-3xl overflow-hidden bg-accent mb-5">
                                        <img className="w-full h-full object-cover transition-transform duration-700 ease-out group-hover:scale-110" loading="lazy" alt={m.alt} src={m.img} />
                                    </div>
                                    <h3 className="text-xl text-ink transition-colors duration-300 group-hover:text-electric-blue">{m.name}</h3>
                                    <p className="font-semibold text-electric-blue mt-1">{m.role}</p>
                                    <p className="text-slate-500 text-[0.9375rem]">NetNinjas Team</p>
                                </li>
                            ))}
                        </ul>
                    </div>
                </section>

                {/* Developer recognition */}
                <section className="pb-20 md:pb-28">
                    <div className="page-wrap">
                        <div className="relative isolate overflow-hidden rounded-[2rem] bg-navy text-white p-8 md:p-14 grid md:grid-cols-[1fr_auto] gap-8 items-center" data-reveal="zoom">
                            <div className="absolute inset-0 -z-10 grid-lines" aria-hidden="true"></div>
                            <div className="absolute -z-10 -right-32 -bottom-48 w-[36rem] h-[28rem] rounded-full bg-[radial-gradient(circle,rgba(13,127,242,0.45),transparent_65%)] animate-drift" aria-hidden="true"></div>
                            <div>
                                <h2 className="font-light text-3xl md:text-[2.75rem] tracking-[-0.04em] mb-3">Developed by <span className="text-blue-200">NetNinjas</span></h2>
                                <p className="text-white/75 text-lg">The powerhouse team behind Suvadhari&apos;s innovation. Building the future of health-tech.</p>
                            </div>
                            <Link className="btn btn-primary btn-lg" to="/contact">Contact the Team</Link>
                        </div>
                    </div>
                </section>
            </main>
            <Footer />
        </div>
    );
}
