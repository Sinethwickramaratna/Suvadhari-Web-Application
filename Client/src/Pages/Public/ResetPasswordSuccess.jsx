import React from 'react';
import { Link } from 'react-router-dom';
import AuthShell, { AuthHeading } from '../../components/AuthShell';

export default function ResetPasswordSuccess() {
    return (
        <AuthShell>
            <AuthHeading icon="check_circle" title="Password Reset Successful">
                Your password has been updated. You can now log in with your new credentials to access the SUVADHARI platform.
            </AuthHeading>
            <Link className="btn btn-primary btn-lg w-full" to="/login">Back to Login</Link>
        </AuthShell>
    );
}
