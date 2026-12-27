import React, { useId } from 'react';

const ROLES = [
    {
        value: 'VIEWER',
        title: 'Viewer',
        icon: 'visibility',
        can: 'Sees the family tree and how everyone is related.',
    },
    {
        value: 'MANAGER',
        title: 'Manager',
        icon: 'edit_note',
        can: 'Also adds, edits and connects relatives, and sends invitations.',
    },
];

/**
 * How much a linked person may do in this family network, as two selectable cards (a radio group:
 * arrow keys move between them). The owner chooses; the change is saved straight away.
 * saving: the role being saved, shown with a spinner on its card.
 */
export default function AccessRolePicker({ name, value, saving, disabled, onChange }) {
    const groupName = useId();
    const busy = disabled || !!saving;

    return (
        <fieldset disabled={busy}>
            <legend className="field-label">Access to this network</legend>
            <p className="field-hint -mt-1 mb-3">What {name} can do in this family network.</p>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                {ROLES.map((role) => {
                    const selected = (saving ?? value) === role.value;
                    return (
                        <label
                            key={role.value}
                            className={`relative flex gap-3 rounded-2xl border-2 p-4 cursor-pointer transition-colors
                                has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-electric-blue
                                ${selected ? 'border-electric-blue bg-accent/60' : 'border-slate-200 bg-white hover:border-slate-300'}
                                ${busy ? 'cursor-wait' : ''}`}
                        >
                            <input
                                type="radio"
                                className="sr-only"
                                name={groupName}
                                value={role.value}
                                checked={selected}
                                onChange={() => role.value !== value && onChange(role.value)}
                            />
                            <span
                                className={`w-10 h-10 shrink-0 rounded-xl flex items-center justify-center transition-colors ${selected ? 'bg-electric-blue text-white' : 'bg-paper text-slate-500'}`}
                                aria-hidden="true"
                            >
                                <span className="material-symbols-outlined text-[22px]">{role.icon}</span>
                            </span>
                            <span className="min-w-0 pr-6">
                                <span className={`block font-bold ${selected ? 'text-navy' : 'text-ink'}`}>{role.title}</span>
                                <span className="block text-sm text-slate-600 leading-snug mt-0.5">{role.can}</span>
                            </span>
                            <span className="absolute top-3 right-3" aria-hidden="true">
                                {saving === role.value
                                    ? <span className="spinner"></span>
                                    : selected && <span className="material-symbols-outlined text-electric-blue text-[22px]">check_circle</span>}
                            </span>
                        </label>
                    );
                })}
            </div>

            <p className="mt-3 text-sm text-slate-500 flex items-start gap-1.5">
                <span className="material-symbols-outlined text-base mt-0.5" aria-hidden="true">lock</span>
                Access is to the family tree only, never to anyone&apos;s medical records.
            </p>
        </fieldset>
    );
}
