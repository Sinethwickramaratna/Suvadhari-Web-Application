import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import AuthShell, { AuthHeading } from '../../components/AuthShell';
import logger from '../../utils/logger';
import { apiFetch } from '../../api/http';

export default function ResetPassword() {
    const location = useLocation();
    const navigate = useNavigate();

    const [email, setEmail] = useState(location.state?.email || '');
    const [code, setCode] = useState(location.state?.code || '');
    const [showPassword, setShowPassword] = useState(false);
    const [showConfirmPassword, setShowConfirmPassword] = useState(false);
    const [password, setPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');
    const [isLoading, setIsLoading] = useState(false);
    const [error, setError] = useState('');

    const validations = {
        length: password.length >= 8,
        special: /[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]+/.test(password),
        uppercase: /[A-Z]/.test(password),
        number: /[0-9]/.test(password)
    };

    const handleSubmit = async (e) => {
        e.preventDefault();

        if (!validations.length || !validations.special || !validations.uppercase || !validations.number) {
            setError('Please meet all password requirements');
            return;
        }

        if (password !== confirmPassword) {
            setError('Passwords do not match');
            return;
        }

        if (!code) {
            logger.warn('ResetPassword', 'Attempted reset without code', { email });
            setError('Verification code is missing. Please restart the reset process from the "Forgot Password" page.');
            return;
        }

        setIsLoading(true);
        setError('');

        logger.user('Update Password Submit', { email });

        try {
            await apiFetch('/auth/password/reset', {
                method: 'POST',
                body: { email, code, newPassword: password },
                auth: false,
            });
            logger.info('ResetPassword', 'Password reset successful', { email });
            navigate('/reset-password-success');
        } catch (err) {
            logger.error('ResetPassword', 'Reset failed', err);
            setError(err.message || 'Error resetting password');
        } finally {
            setIsLoading(false);
        }
    };

    return (
        <AuthShell>
            <AuthHeading icon="lock_reset" title="Final Step">
                Identity verified for <strong className="text-ink">{email}</strong>. Please set your new password.
            </AuthHeading>

            <form onSubmit={handleSubmit} className="space-y-5">
                {error && (
                    <div className="notice notice-error" role="alert">
                        <span className="material-symbols-outlined" aria-hidden="true">error</span>
                        {error}
                    </div>
                )}

                <div>
                    <label className="field-label" htmlFor="email">Email Address</label>
                    <input className="field" id="email" type="email" value={email} readOnly />
                </div>

                {!location.state?.code && (
                    <div>
                        <label className="field-label" htmlFor="code">Verification Code</label>
                        <input
                            className="field text-center tracking-[0.5em] font-display font-medium text-2xl"
                            id="code"
                            placeholder="000000"
                            type="text"
                            inputMode="numeric"
                            maxLength="6"
                            value={code}
                            onChange={(e) => setCode(e.target.value)}
                            required
                        />
                        <p className="field-hint mt-1.5">Enter the 6-digit code sent to your email</p>
                    </div>
                )}

                <div>
                    <label className="field-label" htmlFor="new-password">New Password</label>
                    <div className="relative">
                        <input
                            className="field pr-12"
                            id="new-password"
                            name="new-password"
                            placeholder="Enter new password"
                            type={showPassword ? "text" : "password"}
                            autoComplete="new-password"
                            value={password}
                            onChange={(e) => setPassword(e.target.value)}
                            required
                        />
                        <button
                            className="absolute right-1.5 top-1/2 -translate-y-1/2 w-9 h-9 rounded-lg flex items-center justify-center text-slate-500 hover:text-electric-blue hover:bg-accent"
                            type="button"
                            onClick={() => setShowPassword(!showPassword)}
                            aria-label={showPassword ? 'Hide password' : 'Show password'}
                            aria-pressed={showPassword}
                        >
                            <span className="material-symbols-outlined text-xl" aria-hidden="true">{showPassword ? 'visibility_off' : 'visibility'}</span>
                        </button>
                    </div>
                </div>

                <div>
                    <label className="field-label" htmlFor="confirm-password">Confirm New Password</label>
                    <div className="relative">
                        <input
                            className="field pr-12"
                            id="confirm-password"
                            name="confirm-password"
                            placeholder="Confirm new password"
                            type={showConfirmPassword ? "text" : "password"}
                            autoComplete="new-password"
                            value={confirmPassword}
                            onChange={(e) => setConfirmPassword(e.target.value)}
                            required
                        />
                        <button
                            className="absolute right-1.5 top-1/2 -translate-y-1/2 w-9 h-9 rounded-lg flex items-center justify-center text-slate-500 hover:text-electric-blue hover:bg-accent"
                            type="button"
                            onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                            aria-label={showConfirmPassword ? 'Hide password' : 'Show password'}
                            aria-pressed={showConfirmPassword}
                        >
                            <span className="material-symbols-outlined text-xl" aria-hidden="true">{showConfirmPassword ? 'visibility_off' : 'visibility'}</span>
                        </button>
                    </div>
                </div>

                <div className="bg-paper p-4 rounded-xl border border-slate-200 space-y-2">
                    <p className="text-[0.9375rem] font-bold text-ink">Password Requirements:</p>
                    <div className="grid sm:grid-cols-2 gap-2">
                        <div className={`flex items-center gap-2 text-sm ${validations.length ? 'text-navy font-bold' : 'text-slate-600'}`}>
                            <span className={`material-symbols-outlined text-[18px] ${validations.length ? 'text-primary' : 'text-slate-400'}`} aria-hidden="true">{validations.length ? 'check_circle' : 'radio_button_unchecked'}</span>
                                    At least 8 characters
                        </div>
                        <div className={`flex items-center gap-2 text-sm ${validations.special ? 'text-navy font-bold' : 'text-slate-600'}`}>
                            <span className={`material-symbols-outlined text-[18px] ${validations.special ? 'text-primary' : 'text-slate-400'}`} aria-hidden="true">{validations.special ? 'check_circle' : 'radio_button_unchecked'}</span>
                                    One special character
                        </div>
                        <div className={`flex items-center gap-2 text-sm ${validations.uppercase ? 'text-navy font-bold' : 'text-slate-600'}`}>
                            <span className={`material-symbols-outlined text-[18px] ${validations.uppercase ? 'text-primary' : 'text-slate-400'}`} aria-hidden="true">{validations.uppercase ? 'check_circle' : 'radio_button_unchecked'}</span>
                                    One uppercase letter
                        </div>
                        <div className={`flex items-center gap-2 text-sm ${validations.number ? 'text-navy font-bold' : 'text-slate-600'}`}>
                            <span className={`material-symbols-outlined text-[18px] ${validations.number ? 'text-primary' : 'text-slate-400'}`} aria-hidden="true">{validations.number ? 'check_circle' : 'radio_button_unchecked'}</span>
                                    One number
                        </div>
                    </div>
                </div>

                <button
                    className="btn btn-primary btn-lg w-full"
                    type="submit"
                    disabled={isLoading || !validations.length || !validations.special || !validations.uppercase || !validations.number}
                >
                    {isLoading ? (
                        <>
                            <span className="spinner" aria-hidden="true"></span>
                            <span>Updating...</span>
                        </>
                    ) : (
                        <span>Update Password</span>
                    )}
                </button>
            </form>

            <div className="mt-8 pt-6 border-t border-slate-200">
                <Link to="/login" className="inline-flex items-center gap-1.5 font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary">
                    <span className="material-symbols-outlined text-lg" aria-hidden="true">arrow_back</span>
                    Back to Login
                </Link>
            </div>
        </AuthShell>
    );
}
