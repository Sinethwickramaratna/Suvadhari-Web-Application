import React, { useState, useRef, useEffect } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import AuthShell, { AuthHeading } from '../../components/AuthShell';
import ChangeEmailDialog from '../../components/ChangeEmailDialog';
import logger from '../../utils/logger';
import { apiFetch } from '../../api/http';

export default function VerifyEmail() {
    // Array of 6 empty strings for the 6 boxes
    const [code, setCode] = useState(['', '', '', '', '', '']);
    const inputRefs = useRef([]);
    const navigate = useNavigate();
    const location = useLocation();

    // Get email from navigation state, fallback if directly navigated
    const email = location.state?.email || 'user@email.com';

    // Timer state
    const [timer, setTimer] = useState(30);
    const [canResend, setCanResend] = useState(false);

    useEffect(() => {
        // Redirect to forgot password if no email is provided
        if (!location.state?.email) {
            navigate('/forgot-password', { replace: true });
        }
    }, [location, navigate]);

    useEffect(() => {
        let interval = null;
        if (timer > 0) {
            interval = setInterval(() => {
                setTimer((prev) => prev - 1);
            }, 1000);
        } else {
            setCanResend(true);
        }
        return () => {
            if (interval) clearInterval(interval);
        };
    }, [timer]);

    const handleResend = () => {
        // Logic to actually resend the code would go here
        logger.user('Resend Code', { email });

        // Reset timer
        setTimer(30);
        setCanResend(false);
    };

    const handleChange = (index, value) => {
        // Only allow numbers
        if (!/^\d*$/.test(value)) return;

        const newCode = [...code];
        newCode[index] = value;
        setCode(newCode);

        // Move to next input automatically
        if (value && index < 5) {
            inputRefs.current[index + 1].focus();
        }
    };

    const handleKeyDown = (index, e) => {
        // Handle backspace to move to previous input
        if (e.key === 'Backspace' && !code[index] && index > 0) {
            inputRefs.current[index - 1].focus();
        }
    };

    const handlePaste = (e) => {
        e.preventDefault();
        const pastedData = e.clipboardData.getData('text').slice(0, 6).replace(/\D/g, '');
        if (pastedData) {
            const newCode = [...code];
            for (let i = 0; i < pastedData.length; i++) {
                newCode[i] = pastedData[i];
            }
            setCode(newCode);
            // Focus the last filled input or the very last one
            const focusIndex = Math.min(pastedData.length, 5);
            inputRefs.current[focusIndex].focus();
        }
    };

    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const [changingEmail, setChangingEmail] = useState(false);
    const [notice, setNotice] = useState('');

    // Registration only: move the pending sign-up to a new address, which gets a new code.
    // Errors are shown by the dialog.
    const handleChangeEmail = async (newEmail) => {
        const data = await apiFetch('/auth/register/change-email', {
            method: 'POST',
            body: { registrationId: location.state?.registrationId, newEmail },
            auth: false,
        });
        logger.info('VerifyEmail', 'Registration email changed');

        navigate('/verify-email', { state: { ...location.state, email: data.email }, replace: true });
        setCode(['', '', '', '', '', '']);
        setError('');
        setNotice(`Email updated. We've sent a new code to ${data.email}.`);
        setTimer(30);
        setCanResend(false);
        setChangingEmail(false);
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        const fullCode = code.join('');
        if (fullCode.length !== 6) return;

        setLoading(true);
        setError('');

        logger.user('Verify Email Code', { email, codeLength: fullCode.length });

        try {
            const isResetFlow = location.state?.source !== 'registration';

            // Registration: the code confirms the e-mail and creates the account.
            // Password reset: the code is only checked here and used up by the reset step.
            await apiFetch(isResetFlow ? '/auth/password/verify-code' : '/auth/register/verify', {
                method: 'POST',
                body: { email, code: fullCode },
                auth: false,
            });

            logger.info('VerifyEmail', 'Verification successful', { email });

            // Success redirection
            if (location.state?.source === 'registration') {
                logger.user('Redirect', { to: 'registration-success' });
                navigate('/registration-success', { replace: true });
            } else {
                // For forgot password flow
                logger.user('Redirect', { to: 'reset-password' });
                // Pass BOTH email and verified code to the reset password page
                navigate('/reset-password', { state: { email, code: fullCode }, replace: true });
            }
        } catch (err) {
            logger.error('VerifyEmail', 'Verification error', err);
            setError(err.message);
        } finally {
            setLoading(false);
        }
    };

    return (
        <AuthShell>
            <AuthHeading icon="mark_email_read" title="Check Your Email">
                <p>
                    We&apos;ve sent a 6-digit verification code to <span className="font-bold text-ink">{email}</span>.{' '}
                    {location.state?.source === 'registration' ? (
                        <button type="button" onClick={() => setChangingEmail(true)} className="cursor-pointer font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary text-base">Change</button>
                    ) : (
                        <Link to="/forgot-password" state={{ email }} className="font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary text-base">Change</Link>
                    )}.
                </p>
                <p className="text-base mt-1">Please enter it below to {location.state?.source === 'registration' ? 'verify your account' : 'reset your password'}.</p>
            </AuthHeading>

            {changingEmail && (
                <ChangeEmailDialog
                    currentEmail={email}
                    onSave={handleChangeEmail}
                    onClose={() => setChangingEmail(false)}
                />
            )}

            {notice && !error && (
                <div className="notice notice-success mb-6" role="status">
                    <span className="material-symbols-outlined" aria-hidden="true">check_circle</span>
                    {notice}
                </div>
            )}

            {error && (
                <div className="notice notice-error mb-6 animate-shake" role="alert">
                    <span className="material-symbols-outlined" aria-hidden="true">error</span>
                    {error}
                </div>
            )}

            <form onSubmit={handleSubmit}>
                <fieldset className="mb-8">
                    <legend className="field-label mb-3">Verification code</legend>
                    <div className="grid grid-cols-6 gap-2 sm:gap-3">
                        {code.map((digit, index) => (
                            <input
                                key={index}
                                ref={(el) => inputRefs.current[index] = el}
                                className="field !px-0 h-14 sm:h-16 text-center font-display text-3xl font-semibold text-electric-blue"
                                maxLength="1"
                                type="text"
                                inputMode="numeric"
                                autoComplete={index === 0 ? 'one-time-code' : 'off'}
                                aria-label={`Digit ${index + 1}`}
                                value={digit}
                                onChange={(e) => handleChange(index, e.target.value)}
                                onKeyDown={(e) => handleKeyDown(index, e)}
                                onPaste={handlePaste}
                            />
                        ))}
                    </div>
                </fieldset>

                <div className="space-y-3">
                    <button
                        className="btn btn-primary btn-lg w-full"
                        type="submit"
                        disabled={code.join('').length !== 6 || loading}
                    >
                        {loading ? (
                            <>
                                <span className="spinner" aria-hidden="true"></span>
                                Verifying...
                            </>
                        ) : (
                            'Verify PIN'
                        )}
                    </button>

                    <button
                        className="btn btn-secondary btn-lg w-full"
                        type="button"
                        onClick={handleResend}
                        disabled={!canResend}
                    >
                        <span className="material-symbols-outlined text-xl" aria-hidden="true">refresh</span>
                        {canResend ? 'Resend Code' : `Resend Code (${timer}s)`}
                    </button>

                    {!canResend && (
                        <p className="field-hint">
                            The button will be re-enabled once the timer reaches zero.
                        </p>
                    )}
                </div>

                <div className="mt-8 pt-6 border-t border-slate-200">
                    <Link className="inline-flex items-center gap-1.5 font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary" to={location.state?.source === 'registration' ? '/register' : '/login'}>
                        <span className="material-symbols-outlined text-lg" aria-hidden="true">arrow_back</span>
                        Return to {location.state?.source === 'registration' ? 'Registration' : 'Login'}
                    </Link>
                </div>
            </form>
        </AuthShell>
    );
}
