import React from 'react';
import { Link } from 'react-router-dom';
import AuthShell, { AuthHeading } from '../../components/AuthShell';

export default function RegistrationSuccess() {
    return (
        <AuthShell>
            <AuthHeading icon="verified" title="Registration Successful!">
                Your account has been created successfully. You can now log in to access your secure healthcare dashboard and manage your appointments.
            </AuthHeading>

            <div className="notice notice-info mb-8">
                <span className="material-symbols-outlined" aria-hidden="true">info</span>
                <div>
                    <p className="font-bold mb-0.5">Next Step</p>
                    <p>Proceed to login using your username or email address and your password to begin your healthcare journey.</p>
                </div>
            </div>

            <Link to="/login" className="btn btn-primary btn-lg w-full">Proceed to Login</Link>

            <p className="mt-8 pt-6 border-t border-slate-200 text-slate-600">
                Need assistance?{' '}
                <Link to="/contact" className="font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary">Contact Support Center</Link>
            </p>
        </AuthShell>
    );
}
