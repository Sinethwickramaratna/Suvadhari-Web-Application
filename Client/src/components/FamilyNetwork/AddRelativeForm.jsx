import React, { useEffect, useMemo, useState } from 'react';
import { addMember, GENDERED, GENDERS, PARENTAGE_TYPES, PATIENT_ID_PATTERN, RELATIONS, relationKind } from '../../api/family';
import Dropdown from '../Dropdown';
import DateField from './DateField';

const EMPTY = {
    relation: '',
    firstName: '',
    lastName: '',
    gender: '',
    dateOfBirth: '',
    parentageType: 'BIOLOGICAL',
    shareParents: false,
    coParentMemberId: '',
    invitePatientId: '',
};

/**
 * Adds a person to the network and, in the same request, connects them to someone already in
 * it ("Nimal is the father of Kasun"). Wider relations (grandparents, cousins…) are worked out by
 * the server from these connections, so only direct ones are offered here.
 */
export default function AddRelativeForm({ groupId, members, storedEdges, defaultAnchorId, onAdded, onError }) {
    const [form, setForm] = useState(EMPTY);
    const [anchorId, setAnchorId] = useState(defaultAnchorId ?? '');
    const [saving, setSaving] = useState(false);

    useEffect(() => {
        if (defaultAnchorId) setAnchorId(defaultAnchorId);
    }, [defaultAnchorId]);

    const set = (field) => (e) => setForm((f) => ({ ...f, [field]: e.target.type === 'checkbox' ? e.target.checked : e.target.value }));
    const choose = (field) => (value) => setForm((f) => ({ ...f, [field]: value }));
    const kind = relationKind(form.relation);
    const anchor = members.find((m) => m.id === anchorId);
    const anchorName = anchor?.displayName ?? 'this person';

    const anchorParents = useMemo(
        () => storedEdges.filter((e) => e.type === 'PARENT_OF' && e.target === anchorId).length,
        [storedEdges, anchorId],
    );
    const anchorSpouses = useMemo(
        () => storedEdges
            .filter((e) => e.type === 'SPOUSE_OF' && (e.source === anchorId || e.target === anchorId))
            .map((e) => (e.source === anchorId ? e.target : e.source)),
        [storedEdges, anchorId],
    );
    const coParentOptions = useMemo(() => {
        const others = members.filter((m) => m.id !== anchorId);
        return [...others.filter((m) => anchorSpouses.includes(m.id)), ...others.filter((m) => !anchorSpouses.includes(m.id))];
    }, [members, anchorId, anchorSpouses]);

    const submit = async (e) => {
        e.preventDefault();
        const patientId = form.invitePatientId.trim();
        if (patientId && !PATIENT_ID_PATTERN.test(patientId)) {
            onError('Patient IDs look like AP1995519001P.');
            return;
        }
        const body = {
            firstName: form.firstName.trim(),
            lastName: form.lastName.trim() || undefined,
            dateOfBirth: form.dateOfBirth || undefined,
            gender: !GENDERED.has(form.relation) && form.gender ? form.gender : undefined,
            invitePatientId: patientId || undefined,
        };
        if (form.relation) {
            body.relation = form.relation;
            body.relativeOfMemberId = anchorId;
            if (kind === 'parent' || kind === 'child') body.parentageType = form.parentageType;
            if (kind === 'child' && form.coParentMemberId) body.coParentMemberId = form.coParentMemberId;
            if (kind === 'sibling' && form.shareParents) body.shareParents = true;
        }
        setSaving(true);
        try {
            const result = await addMember(groupId, body);
            setForm(EMPTY);
            onAdded(result);
        } catch (err) {
            onError(err.message);
        } finally {
            setSaving(false);
        }
    };

    return (
        <form onSubmit={submit} className="space-y-4" aria-labelledby="add-relative-heading">
            <h3 id="add-relative-heading" className="text-xl text-ink flex items-center gap-2">
                <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">person_add</span>
                Add a family member
            </h3>

            <div className="grid grid-cols-1 sm:grid-cols-[1fr_auto_1fr] gap-3 items-end">
                <Dropdown
                    label="The new person is the…"
                    value={form.relation}
                    onChange={choose('relation')}
                    options={[{ value: '', label: 'Not connected yet' }, ...RELATIONS.map((r) => ({ value: r.value, label: r.label }))]}
                />
                <span className="pb-3 text-slate-600 font-semibold hidden sm:block">of</span>
                <Dropdown
                    label="Family member"
                    value={anchorId}
                    onChange={setAnchorId}
                    disabled={!form.relation}
                    searchable={members.length > 8}
                    options={members.map((m) => ({ value: m.id, label: `${m.displayName}${m.isCurrentUser ? ' (you)' : ''}` }))}
                />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                    <label htmlFor="ar-first" className="field-label">First name</label>
                    <input id="ar-first" className="field" required maxLength={100} value={form.firstName} onChange={set('firstName')} autoComplete="off" />
                </div>
                <div>
                    <label htmlFor="ar-last" className="field-label">Last name <span className="field-hint">(optional)</span></label>
                    <input id="ar-last" className="field" maxLength={100} value={form.lastName} onChange={set('lastName')} autoComplete="off" />
                </div>
                {!GENDERED.has(form.relation) && (
                    <Dropdown
                        label="Gender (optional)"
                        value={form.gender}
                        onChange={choose('gender')}
                        options={GENDERS}
                    />
                )}
                <DateField label="Date of birth (optional)" value={form.dateOfBirth} onChange={choose('dateOfBirth')} />
            </div>

            {(kind === 'parent' || kind === 'child') && (
                <div>
                    <Dropdown label="Type of parentage" value={form.parentageType} onChange={choose('parentageType')} options={PARENTAGE_TYPES} />
                    <p className="field-hint mt-1">Only biological links are treated as hereditary.</p>
                </div>
            )}

            {kind === 'child' && coParentOptions.length > 0 && (
                <Dropdown
                    label="Other parent (optional)"
                    value={form.coParentMemberId}
                    onChange={choose('coParentMemberId')}
                    searchable={coParentOptions.length > 8}
                    options={[
                        { value: '', label: 'Not recorded' },
                        ...coParentOptions.map((m) => ({ value: m.id, label: `${m.displayName}${anchorSpouses.includes(m.id) ? ' (spouse)' : ''}` })),
                    ]}
                />
            )}

            {kind === 'sibling' && (
                anchorParents > 0 ? (
                    <label className="flex items-start gap-2 text-ink cursor-pointer">
                        <input type="checkbox" className="mt-1" checked={form.shareParents} onChange={set('shareParents')} />
                        <span>
                            Has the same parents as {anchorName}
                            <span className="block field-hint">Links them to {anchorName}&apos;s recorded parents (as biological children). Leave unticked for a half- or step-sibling.</span>
                        </span>
                    </label>
                ) : (
                    <p className="field-hint">{anchorName}&apos;s parents are not recorded, so they will be linked directly as siblings.</p>
                )
            )}

            <div>
                <label htmlFor="ar-invite" className="field-label">Patient ID <span className="field-hint">(optional: if they are registered)</span></label>
                <input id="ar-invite" className="field uppercase tabular-nums tracking-wide" placeholder="e.g. AP1995519001P" maxLength={13}
                    value={form.invitePatientId} onChange={set('invitePatientId')} autoComplete="off" />
                <p className="field-hint mt-1">We will send them an invitation. Their account is only linked if they accept.</p>
            </div>

            <button type="submit" className="btn btn-primary w-full" disabled={saving || !form.firstName.trim()}>
                {saving ? <span className="spinner" aria-hidden="true"></span> : <span className="material-symbols-outlined text-xl" aria-hidden="true">person_add</span>}
                <span>{saving ? 'Adding…' : 'Add to family network'}</span>
            </button>
        </form>
    );
}
