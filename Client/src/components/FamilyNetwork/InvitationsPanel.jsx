import React, { useState } from 'react';
import { acceptInvitation, rejectInvitation } from '../../api/family';

/** Invitations the signed-in patient has received: their account is linked only if they accept. */
export default function InvitationsPanel({ invitations, onAnswered, onError }) {
    const [busyId, setBusyId] = useState(null);
    if (!invitations.length) return null;

    const answer = async (invitation, accept) => {
        setBusyId(invitation.id);
        try {
            const group = accept ? await acceptInvitation(invitation.id) : await rejectInvitation(invitation.id);
            onAnswered(accept
                ? { message: `You joined “${invitation.familyName}”.`, groupId: group?.id ?? invitation.familyGroupId }
                : { message: 'Invitation declined. Nothing was linked to your account.' });
        } catch (err) {
            onError(err.message);
        } finally {
            setBusyId(null);
        }
    };

    return (
        <section className="mb-8 rounded-2xl border-2 border-electric-blue/40 bg-accent p-5" aria-labelledby="invitations-heading">
            <h2 id="invitations-heading" className="text-2xl text-ink flex items-center gap-2 mb-3">
                <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">mail</span>
                Family invitations ({invitations.length})
            </h2>
            <ul className="space-y-3">
                {invitations.map((inv) => (
                    <li key={inv.id} className="bg-white rounded-xl border border-slate-200 p-4 flex flex-col md:flex-row md:items-center justify-between gap-3">
                        <div>
                            <p className="text-ink">
                                <span className="font-bold">{inv.invitedByName}</span> added you to <span className="font-bold">“{inv.familyName}”</span>
                                {inv.relationToInviter ? <> as their <span className="font-bold">{inv.relationToInviter.toLowerCase()}</span></> : null}
                                {inv.memberName ? <span className="text-slate-600"> (recorded as {inv.memberName})</span> : null}.
                            </p>
                            <p className="field-hint mt-1">
                                Accepting links your account to this person in their family tree and lets you view the tree.
                                It does not share your medical records. Expires {new Date(inv.expiresAt).toLocaleDateString()}.
                            </p>
                        </div>
                        <div className="flex gap-2 shrink-0">
                            <button type="button" className="btn btn-primary" disabled={busyId === inv.id} onClick={() => answer(inv, true)}>
                                <span className="material-symbols-outlined text-xl" aria-hidden="true">check</span>Accept
                            </button>
                            <button type="button" className="btn btn-secondary" disabled={busyId === inv.id} onClick={() => answer(inv, false)}>
                                Decline
                            </button>
                        </div>
                    </li>
                ))}
            </ul>
        </section>
    );
}
