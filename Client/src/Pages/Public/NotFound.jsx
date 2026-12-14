import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import Navbar from '../../components/Navbar';
import Footer from '../../components/Footer';

export default function NotFound() {
    const navigate = useNavigate();

    return (
        <div className="min-h-screen flex flex-col">
            <Navbar />
            <main id="main-content" className="flex-grow pt-32 md:pt-40 pb-20">
                <div className="page-wrap grid md:grid-cols-[auto_1fr] gap-8 md:gap-16 items-center">
                    <p className="font-display font-medium text-electric-blue leading-none text-[8rem] md:text-[12rem]" aria-hidden="true">404</p>
                    <div className="max-w-xl">
                        <h1 className="text-4xl md:text-5xl text-ink mb-4">We couldn&apos;t find that page</h1>
                        <p className="text-slate-600 text-lg mb-8">
                            The link may be broken or the page may have moved. Let&apos;s get you back on track.
                        </p>
                        <div className="flex flex-col sm:flex-row gap-3">
                            <Link to="/" className="btn btn-primary btn-lg">Home page</Link>
                            <button type="button" onClick={() => navigate(-1)} className="btn btn-secondary btn-lg">Go back</button>
                        </div>
                    </div>
                </div>
            </main>
            <Footer />
        </div>
    );
}
