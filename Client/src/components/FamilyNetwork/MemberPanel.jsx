import React, { useCallback, useEffect, useState } from 'react';
import {
    cancelInvitation, memberRelationships, PATIENT_ID_PATTERN, removeMember, removeRelationship, sendInvitation, updateMember,
} from '../../api/family';
import logger from '../../utils/logger';
import AccessRolePicker from './AccessRolePicker';
import useConfirm from '../useConfirm';

const describe = (rel, nameOf) => (rel.relationshipType === 'PARENT_OF'
    ? `${nameOf(rel.memberAId)} is the ${rel.label.toLowerCase()} of ${nameOf(rel.memberBId)}`
    : `${nameOf(rel.memberAId)} & ${nameOf(rel.memberBId)}: ${rel.label.toLowerCase()}`);

/** Details of one person, their connections and what the current user may do with them. */
export default function MemberPanel({ member, node, myAccessRole, nameOf, onViewFrom, onChanged, onError }) {
    const [relations, setRelations] = useState(null);
    const [patientId, setPatientId] = useState('');
    const [busy, setBusy] = useState(false);
    const [confirm, confirmDialog] = useConfirm();
    const [savingRole, setSavingRole] = useState(null);
    const canEdit = myAccessRole === 'OWNER' || myAccessRole === 'MANAGER';
    const isOwner = myAccessRole === 'OWNER';

    const load = useCallback(async () => {
        try {
            setRelations(await memberRelationships(member.id));
        } catch (err) {
            logger.error('FamilyNetwork', 'Could not load relationships', err);
            setRelations(null);
        }
    }, [member.id]);

    useEffect(() => {
        setPatientId('');
        load();
    }, [load]);

    const run = async (action, message) => {
        setBusy(true);
        try {
            await action();
            onChanged(message);
        } catch (err) {
            onError(err.message);
        } finally {
            setBusy(false);
        }
    };

    const invite = (e) => {
        e.preventDefault();
        const id = patientId.trim();
        if (!PATIENT_ID_PATTERN.test(id)) {
            onError('Patient IDs look like AP1995519001P.');
            return;
        }
        run(() => sendInvitation(member.id, id), `Invitation sent. ${member.displayName}'s account will be linked only if they accept.`);
    };

    const remove = async () => {
        const leaving = member.isCurrentUser;
        const ok = await confirm(leaving
            ? {
                title: 'Leave this family network?',
                message: 'Your account will be unlinked from this network and you will no longer see its family tree. '
                    + 'You stay in the tree as a person; your CHMS account and records are not affected.',
                confirmLabel: 'Leave network',
                icon: 'logout',
            }
            : {
                title: `Remove ${member.displayName}?`,
                message: `${member.displayName} and all of their connections will be removed from this family network. `
                    + 'No CHMS account or patient record is deleted.'
                    + (member.isRegisteredUser ? ' They will be notified.' : ''),
                confirmLabel: 'Remove',
                icon: 'person_remove',
            });
        if (!ok) return;
        run(() => removeMember(member.id), leaving ? 'You have left the family network.' : `${member.displayName} was removed from the network.`);
    };

    const dropRelationship = async (rel) => {
        const ok = await confirm({
            title: 'Remove this connection?',
            message: 'Both people stay in the family network; only this connection is removed. '
                + 'Relations worked out from it (grandparents, cousins…) will change.',
            details: describe(rel, nameOf),
            confirmLabel: 'Remove connection',
            icon: 'link_off',
        });
        if (!ok) return;
        run(() => removeRelationship(rel.id), 'Connection removed.');
    };

    const relatives = relations ? [...relations.direct, ...relations.derived] : [];

    return (
        <section className="space-y-5" aria-labelledby="member-panel-heading">
            <div className="flex items-start justify-between gap-3">
                <div>
                    <h3 id="member-panel-heading" className="text-2xl text-ink">{member.displayName}</h3>
                    <p className="text-slate-600">
                        {node?.isRoot ? (member.isCurrentUser ? 'You' : 'The tree is centred on this person')
                            : (node?.relationToRoot ?? 'No known relation to the person the tree is centred on')}
                    </p>
                    <div className="flex flex-wrap gap-2 mt-2">
                        <span className="chip !py-0 !px-2.5 !text-sm">
                            {member.isRegisteredUser ? 'Linked CHMS account' : 'Not linked to an account'}
                        </span>
                        {member.accessRole && member.accessRole !== 'NONE' && (
                            <span className="chip !py-0 !px-2.5 !text-sm">{member.accessRole.charAt(0) + member.accessRole.slice(1).toLowerCase()}</span>
                        )}
                        {member.birthYear && <span className="chip !py-0 !px-2.5 !text-sm tabular-nums">Born {member.dateOfBirth ?? member.birthYear}</span>}
                    </div>
                </div>
                {!node?.isRoot && (
                    <button type="button" className="btn btn-quiet shrink-0" onClick={() => onViewFrom(member.id)} title="Centre the tree on this person">
                        <span className="material-symbols-outlined text-xl" aria-hidden="true">center_focus_strong</span>
                        <span className="hidden sm:inline">View from here</span>
                    </button>
                )}
            </div>

            {canEdit && !member.isRegisteredUser && !member.pendingInvitation && (
                <form onSubmit={invite} className="space-y-2">
                    <label htmlFor="mp-invite" className="field-label">Invite them to link their CHMS account</label>
                    <div className="flex gap-2">
                        <input id="mp-invite" className="field uppercase tabular-nums tracking-wide" placeholder="Patient ID, e.g. AP1995519001P"
                            maxLength={13} value={patientId} onChange={(e) => setPatientId(e.target.value)} autoComplete="off" />
                        <button type="submit" className="btn btn-secondary shrink-0" disabled={busy || !patientId.trim()}>
                            <span className="material-symbols-outlined text-xl" aria-hidden="true">send</span>
                            <span className="hidden sm:inline">Invite</span>
                        </button>
                    </div>
                    <p className="field-hint">Their account is linked only after they accept. Matching names are never linked automatically.</p>
                </form>
            )}
            {canEdit && member.pendingInvitation && (
                <div className="notice notice-info flex-wrap justify-between">
                    <span className="flex items-center gap-2">
                        <span className="material-symbols-outlined text-lg" aria-hidden="true">schedule_send</span>
                        Invitation pending until {new Date(member.pendingInvitation.expiresAt).toLocaleDateString()}
                    </span>
                    <button type="button" className="btn btn-quiet !py-1" disabled={busy}
                        onClick={() => run(() => cancelInvitation(member.pendingInvitation.id), 'Invitation withdrawn.')}>
                        Withdraw
                    </button>
                </div>
            )}

            {isOwner && member.isRegisteredUser && member.accessRole !== 'OWNER' && (
                <AccessRolePicker
                    name={member.displayName}
                    value={member.accessRole}
                    saving={savingRole}
                    disabled={busy}
                    onChange={async (role) => {
                        setSavingRole(role);
                        await run(() => updateMember(member.id, { accessRole: role }),
                            role === 'MANAGER' ? `${member.displayName} can now manage this network.` : `${member.displayName} can now view this network.`);
                        setSavingRole(null);
                    }}
                />
            )}

            <div>
                <h4 className="font-bold text-ink mb-2">Recorded connections</h4>
                {relations?.storedRelationships?.length ? (
                    <ul className="ruled border-y border-slate-200">
                        {relations.storedRelationships.map((rel) => (
                            <li key={rel.id} className="py-2 flex items-center justify-between gap-3">
                                <span className="text-slate-700">
                                    {describe(rel, nameOf)}
                                    {rel.effectiveFrom || rel.effectiveTo ? (
                                        <span className="field-hint"> ({rel.effectiveFrom ?? '…'} – {rel.effectiveTo ?? 'present'})</span>
                                    ) : null}
                                </span>
                                {canEdit && (
                                    <button type="button" onClick={() => dropRelationship(rel)} disabled={busy}
                                        className="w-9 h-9 shrink-0 rounded-lg flex items-center justify-center text-slate-500 hover:text-danger hover:bg-danger-soft transition-colors"
                                        aria-label={`Remove connection: ${describe(rel, nameOf)}`} title="Remove connection">
                                        <span className="material-symbols-outlined text-lg" aria-hidden="true">link_off</span>
                                    </button>
                                )}
                            </li>
                        ))}
                    </ul>
                ) : (
                    <p className="field-hint">{relations ? 'No connections recorded yet.' : 'Loading…'}</p>
                )}
            </div>

            {relatives.length > 0 && (
                <div>
                    <h4 className="font-bold text-ink mb-2">Relatives of {member.displayName}</h4>
                    <ul className="grid grid-cols-1 sm:grid-cols-2 gap-x-4 gap-y-1">
                        {relatives.map((r) => (
                            <li key={r.memberId} className="text-slate-700">
                                <span className="font-semibold text-ink">{r.displayName}</span>: {r.label}
                                {r.isDerived && <span className="field-hint"> (derived)</span>}
                            </li>
                        ))}
                    </ul>
                </div>
            )}

            {((canEdit && member.accessRole !== 'OWNER' && !member.isCurrentUser) || (member.isCurrentUser && member.accessRole !== 'OWNER')) && (
                <button type="button" className="btn btn-danger" onClick={remove} disabled={busy}>
                    <span className="material-symbols-outlined text-xl" aria-hidden="true">{member.isCurrentUser ? 'logout' : 'person_remove'}</span>
                    <span>{member.isCurrentUser ? 'Leave this network' : 'Remove from network'}</span>
                </button>
            )}
            {confirmDialog}
        </section>
    );
}
