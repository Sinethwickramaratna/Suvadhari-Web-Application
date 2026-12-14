import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import AuthShell, { AuthHeading } from '../../components/AuthShell';
import logger from '../../utils/logger';
import { apiFetch } from '../../api/http';

export default function ForgotPassword() {
    const navigate = useNavigate();
    const [email, setEmail] = useState('');
    const [isLoading, setIsLoading] = useState(false);
    const [error, setError] = useState('');

    const handleSubmit = async (e) => {
        e.preventDefault();
        setIsLoading(true);
        setError('');

        logger.user('Forgot Password Request', { email });

        try {
            // The server answers the same way whether or not the e-mail is registered.
            await apiFetch('/auth/password/forgot', { method: 'POST', body: { email: email.trim() }, auth: false });
            logger.info('ForgotPassword', 'Reset code requested', { email });
            navigate('/verify-email', { state: { email: email.trim(), source: 'forgot-password' } });
        } catch (err) {
            logger.error('ForgotPassword', 'Request failed', err);
            setError(err.message || 'Something went wrong');
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <AuthShell>
            <AuthHeading icon="lock_reset" title="Forgot Password?">
                Enter your email to receive a password reset link
            </AuthHeading>

            <form className="space-y-5" onSubmit={handleSubmit}>
                {error && (
                    <div className="notice notice-error" role="alert">
                        <span className="material-symbols-outlined" aria-hidden="true">error</span>
                        {error}
                    </div>
                )}
                <div>
                    <label className="field-label" htmlFor="email">Email Address</label>
                    <input
                        className="field"
                        id="email"
                        placeholder="name@email.com"
                        type="email"
                        autoComplete="email"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        required
                        disabled={isLoading}
                    />
                </div>
                <button className="btn btn-primary btn-lg w-full" type="submit" disabled={isLoading}>
                    {isLoading ? (
                        <>
                            <span className="spinner" aria-hidden="true"></span>
                            <span>Sending...</span>
                        </>
                    ) : (
                        <span>Send Reset Code</span>
                    )}
                </button>
            </form>

            <div className="mt-8 pt-6 border-t border-slate-200 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
                <Link to="/login" className="inline-flex items-center gap-1.5 font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary">
                    <span className="material-symbols-outlined text-lg no-underline" aria-hidden="true">arrow_back</span>
                    Back to Login
                </Link>
                <p className="text-slate-500 text-sm">
                    © {new Date().getFullYear()} SUVADHARI Medical Systems. All rights reserved.
                </p>
            </div>
        </AuthShell>
    );
}
