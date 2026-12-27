import React, { useEffect, useId, useRef, useState } from 'react';

/**
 * Small confirmation window (instead of the browser's confirm / prompt boxes). Mount it to open it;
 * same look and behaviour as ChangeEmailDialog: a native modal <dialog>, so focus stays inside,
 * Escape and a click on the backdrop cancel, and focus returns to the button that opened it.
 *
 * tone: 'danger' (red confirm button) or 'primary'. input: {label, defaultValue, maxLength, match} turns
 * it into a small form whose value is passed to onConfirm; with `match`, confirming is only possible once
 * exactly that text is typed (for actions that cannot be undone).
 */
export default function ConfirmDialog({
    title, message, details, confirmLabel = 'Confirm', cancelLabel = 'Cancel', tone = 'danger', icon,
    input, onConfirm, onCancel,
}) {
    const dialogRef = useRef(null);
    const titleId = useId();
    const messageId = useId();
    const inputId = useId();
    const [value, setValue] = useState(input?.defaultValue ?? '');

    useEffect(() => {
        const dialog = dialogRef.current;
        const opener = document.activeElement;
        dialog.showModal();
        return () => {
            dialog.close();
            if (opener instanceof HTMLElement) opener.focus();
        };
    }, []);

    const submit = (e) => {
        e.preventDefault();
        if (input && !canConfirm) return;
        onConfirm(input ? value.trim() : true);
    };

    const danger = tone === 'danger';
    const canConfirm = !input || (input.match ? value.trim() === input.match : !!value.trim());

    return (
        <dialog
            ref={dialogRef}
            aria-labelledby={titleId}
            aria-describedby={message ? messageId : undefined}
            onCancel={(e) => {
                e.preventDefault(); // Escape: let React unmount the dialog
                onCancel();
            }}
            onClick={(e) => {
                if (e.target === dialogRef.current) onCancel(); // click on the backdrop
            }}
            className="m-auto w-[calc(100%-2rem)] max-w-md rounded-[2rem] border border-slate-200 bg-white p-6 sm:p-8 shadow-[var(--shadow-lift)] backdrop:bg-slate-900/50"
        >
            <form onSubmit={submit}>
                <div className="flex items-start gap-4">
                    <span className={`w-11 h-11 shrink-0 rounded-full flex items-center justify-center ${danger ? 'bg-danger-soft text-danger' : 'bg-accent text-electric-blue'}`} aria-hidden="true">
                        <span className="material-symbols-outlined">{icon ?? (danger ? 'warning' : 'help')}</span>
                    </span>
                    <div className="min-w-0">
                        <h2 id={titleId} className="text-2xl font-semibold text-ink mb-2">{title}</h2>
                        {message && <p id={messageId} className="text-slate-600 break-words">{message}</p>}
                        {details && <p className="mt-3 rounded-xl bg-paper border border-slate-200 px-3 py-2 text-ink font-semibold break-words">{details}</p>}
                    </div>
                </div>

                {input && (
                    <div className="mt-5">
                        <label className="field-label" htmlFor={inputId}>{input.label}</label>
                        <input id={inputId} className="field" value={value} maxLength={input.maxLength}
                            onChange={(e) => setValue(e.target.value)} autoFocus required autoComplete="off"
                            placeholder={input.match ?? undefined} />
                    </div>
                )}

                <div className="mt-6 flex flex-col-reverse sm:flex-row sm:justify-end gap-3">
                    {/* Cancel first in the DOM, so it gets the focus when the window opens. */}
                    <button type="button" className="btn btn-secondary" onClick={onCancel} autoFocus={!input}>{cancelLabel}</button>
                    <button type="submit" className={`btn ${danger ? 'btn-danger' : 'btn-primary'}`} disabled={!canConfirm}>
                        {confirmLabel}
                    </button>
                </div>
            </form>
        </dialog>
    );
}
