import React, { useEffect, useRef, useState } from 'react';

/**
 * Pop-up for correcting the e-mail address of a sign-up that is waiting for its code.
 * Mount it to open it. `onSave(newEmail)` may throw; its message is shown in the dialog.
 */
export default function ChangeEmailDialog({ currentEmail, onSave, onClose }) {
    const dialogRef = useRef(null);
    const [newEmail, setNewEmail] = useState('');
    const [saving, setSaving] = useState(false);
    const [error, setError] = useState('');

    useEffect(() => {
        const dialog = dialogRef.current;
        dialog.showModal();
        return () => dialog.close();
    }, []);

    const handleSubmit = async (e) => {
        e.preventDefault();
        if (saving) return;
        const email = newEmail.trim();
        if (email.toLowerCase() === currentEmail.toLowerCase()) {
            setError('This is already your current email address.');
            return;
        }

        setSaving(true);
        setError('');
        try {
            await onSave(email);
        } catch (err) {
            setError(err.message);
            setSaving(false);
        }
    };

    return (
        <dialog
            ref={dialogRef}
            aria-labelledby="change-email-title"
            onCancel={(e) => {
                // Escape: let React unmount the dialog, but never in the middle of saving.
                e.preventDefault();
                if (!saving) onClose();
            }}
            className="m-auto w-[calc(100%-2rem)] max-w-md rounded-[2rem] border border-slate-200 bg-white p-6 sm:p-8 shadow-[var(--shadow-lift)] backdrop:bg-slate-900/50"
        >
            <h2 id="change-email-title" className="text-2xl font-semibold text-ink mb-2">Change email address</h2>
            <p className="text-slate-600 mb-6 break-words">
                Your current email is <span className="font-bold text-ink">{currentEmail}</span>. We&apos;ll send a new code to the new address. The rest of your registration details are kept.
            </p>

            <form onSubmit={handleSubmit}>
                <label className="field-label" htmlFor="new-email">New email address</label>
                <input
                    id="new-email"
                    className="field"
                    type="email"
                    autoComplete="email"
                    maxLength={254}
                    required
                    autoFocus
                    value={newEmail}
                    onChange={(e) => {
                        setNewEmail(e.target.value);
                        setError('');
                    }}
                    aria-invalid={Boolean(error)}
                    aria-describedby={error ? 'new-email-error' : undefined}
                />

                {error && (
                    <div id="new-email-error" className="notice notice-error mt-4" role="alert">
                        <span className="material-symbols-outlined" aria-hidden="true">error</span>
                        {error}
                    </div>
                )}

                <div className="mt-6 flex flex-col-reverse sm:flex-row sm:justify-end gap-3">
                    <button type="button" className="btn btn-secondary" onClick={onClose} disabled={saving}>Cancel</button>
                    <button type="submit" className="btn btn-primary" disabled={!newEmail.trim() || saving}>
                        {saving ? (
                            <>
                                <span className="spinner" aria-hidden="true"></span>
                                Saving...
                            </>
                        ) : (
                            'Save'
                        )}
                    </button>
                </div>
            </form>
        </dialog>
    );
}
