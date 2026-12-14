import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import AuthShell, { AuthHeading } from '../../components/AuthShell';
import { useAuth } from '../../auth/AuthContext';
import logger from '../../utils/logger';

/**
 * One login for every role. The user enters their username or email; the backend finds
 * the account and its role, and the route guard (RedirectIfAuthenticated) then opens that
 * role's view.
 */
export default function Login() {
    const { login } = useAuth();
    const [identifier, setIdentifier] = useState('');
    const [password, setPassword] = useState('');
    const [rememberMe, setRememberMe] = useState(false);
    const [error, setError] = useState('');
    const [isLoading, setIsLoading] = useState(false);
    const [showPassword, setShowPassword] = useState(false);

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError('');
        setIsLoading(true);
        logger.user('Login Attempt', { identifier, rememberMe });

        try {
            const user = await login({ identifier: identifier.trim(), password, rememberMe });
            logger.info('Login', 'Login successful', { username: user.username, role: user.role });
            // No navigate() here: RedirectIfAuthenticated re-renders and sends the user on.
        } catch (err) {
            logger.error('Login', 'Login failed', err);
            setError(err.message);
            setIsLoading(false);
        }
    };

    return (
        <AuthShell>
            <AuthHeading title="Log in to your account">
                Welcome back! Patients, doctors, pharmacies and admins all sign in here.
            </AuthHeading>

            {error && (
                <div className="notice notice-error mb-6 animate-shake" role="alert">
                    <span className="material-symbols-outlined" aria-hidden="true">error</span>
                    {error}
                </div>
            )}

            <form onSubmit={handleSubmit} className="space-y-5">
                <div>
                    <label className="field-label" htmlFor="identifier">Username or Email</label>
                    <input
                        className="field"
                        id="identifier"
                        placeholder="your.username or name@example.com"
                        type="text"
                        autoComplete="username"
                        autoCapitalize="none"
                        spellCheck="false"
                        value={identifier}
                        onChange={(e) => setIdentifier(e.target.value)}
                        required
                    />
                </div>

                <div>
                    <div className="flex justify-between items-baseline gap-4">
                        <label className="field-label" htmlFor="password">Password</label>
                        <Link className="text-[0.9375rem] font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary" to="/forgot-password">Forgot Password?</Link>
                    </div>
                    <div className="relative">
                        <input
                            className="field pr-12"
                            id="password"
                            placeholder="••••••••"
                            type={showPassword ? 'text' : 'password'}
                            autoComplete="current-password"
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
                            <span className="material-symbols-outlined text-xl" aria-hidden="true">
                                {showPassword ? 'visibility_off' : 'visibility'}
                            </span>
                        </button>
                    </div>
                </div>

                <div>
                    <div className="flex items-center gap-2.5">
                        <input
                            className="w-5 h-5 rounded border-slate-300 text-electric-blue focus:ring-primary/30"
                            id="remember"
                            type="checkbox"
                            checked={rememberMe}
                            onChange={(e) => setRememberMe(e.target.checked)}
                            aria-describedby="remember-hint"
                        />
                        <label className="text-slate-700" htmlFor="remember">Remember me for 30 days</label>
                    </div>
                    <p id="remember-hint" className="mt-1 ml-[1.875rem] text-sm text-slate-500">
                        {rememberMe
                            ? 'You’ll stay signed in on this device for 30 days.'
                            : 'Otherwise you’re signed out after an hour of inactivity or when you close the browser.'}
                    </p>
                </div>

                <button className="btn btn-primary btn-lg w-full" type="submit" disabled={isLoading}>
                    {isLoading ? (
                        <>
                            <span className="spinner" aria-hidden="true"></span>
                            <span>Signing in…</span>
                        </>
                    ) : (
                        <span>Sign in</span>
                    )}
                </button>
            </form>

            <p className="mt-8 pt-6 border-t border-slate-200 text-slate-600">
                Don&apos;t have an account?{' '}
                <Link to="/register" className="font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary">Create an account</Link>
            </p>
        </AuthShell>
    );
}
