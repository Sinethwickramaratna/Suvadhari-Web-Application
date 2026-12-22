import React, { useState } from 'react';
import { createRelationship, PARENTAGE_TYPES, RELATIONS, relationKind, UNION_STATUSES } from '../../api/family';

/** Connects two people who are already in the network: "A is the {relation} of B". */
export default function ConnectPeopleForm({ groupId, members, onConnected, onError }) {
    const [a, setA] = useState('');
    const [relation, setRelation] = useState('MOTHER');
    const [b, setB] = useState('');
    const [parentageType, setParentageType] = useState('BIOLOGICAL');
    const [unionStatus, setUnionStatus] = useState('CURRENT');
    const [effectiveFrom, setEffectiveFrom] = useState('');
    const [effectiveTo, setEffectiveTo] = useState('');
    const [saving, setSaving] = useState(false);
    const kind = relationKind(relation);

    const submit = async (e) => {
        e.preventDefault();
        if (!a || !b) {
            onError('Please choose both people.');
            return;
        }
        if (a === b) {
            onError('A person cannot be related to themselves.');
            return;
        }
        const body = { memberAId: a, memberBId: b, relation };
        if (kind === 'parent' || kind === 'child') body.parentageType = parentageType;
        if (kind === 'spouse') {
            body.unionStatus = unionStatus;
            if (effectiveFrom) body.effectiveFrom = effectiveFrom;
            if (effectiveTo) body.effectiveTo = effectiveTo;
        }
        setSaving(true);
        try {
            const created = await createRelationship(groupId, body);
            setA('');
            setB('');
            onConnected(created);
        } catch (err) {
            onError(err.message);
        } finally {
            setSaving(false);
        }
    };

    const personSelect = (id, value, onChange, label) => (
        <div>
            <label htmlFor={id} className="field-label">{label}</label>
            <select id={id} className="field" value={value} onChange={(e) => onChange(e.target.value)} required>
                <option value="">Choose a person</option>
                {members.map((m) => <option key={m.id} value={m.id}>{m.displayName}{m.isCurrentUser ? ' (you)' : ''}</option>)}
            </select>
        </div>
    );

    return (
        <form onSubmit={submit} className="space-y-4">
            <p className="text-slate-600">Record a connection between two people already in the network, for example a second parent or a former marriage.</p>
            {personSelect('cp-a', a, setA, 'Person')}
            <div>
                <label htmlFor="cp-relation" className="field-label">is the…</label>
                <select id="cp-relation" className="field" value={relation} onChange={(e) => setRelation(e.target.value)}>
                    {RELATIONS.map((r) => <option key={r.value} value={r.value}>{r.label}</option>)}
                </select>
            </div>
            {personSelect('cp-b', b, setB, 'of')}

            {(kind === 'parent' || kind === 'child') && (
                <div>
                    <label htmlFor="cp-parentage" className="field-label">Type of parentage</label>
                    <select id="cp-parentage" className="field" value={parentageType} onChange={(e) => setParentageType(e.target.value)}>
                        {PARENTAGE_TYPES.map((p) => <option key={p.value} value={p.value}>{p.label}</option>)}
                    </select>
                </div>
            )}
            {kind === 'spouse' && (
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                    <div>
                        <label htmlFor="cp-union" className="field-label">Status</label>
                        <select id="cp-union" className="field" value={unionStatus} onChange={(e) => setUnionStatus(e.target.value)}>
                            {UNION_STATUSES.map((u) => <option key={u.value} value={u.value}>{u.label}</option>)}
                        </select>
                    </div>
                    <div>
                        <label htmlFor="cp-from" className="field-label">From <span className="field-hint">(optional)</span></label>
                        <input id="cp-from" type="date" className="field" value={effectiveFrom} onChange={(e) => setEffectiveFrom(e.target.value)} />
                    </div>
                    <div>
                        <label htmlFor="cp-to" className="field-label">Until <span className="field-hint">(optional)</span></label>
                        <input id="cp-to" type="date" className="field" value={effectiveTo} onChange={(e) => setEffectiveTo(e.target.value)} />
                    </div>
                </div>
            )}
            <button type="submit" className="btn btn-secondary w-full" disabled={saving}>
                <span className="material-symbols-outlined text-xl" aria-hidden="true">link</span>
                <span>{saving ? 'Connecting…' : 'Connect'}</span>
            </button>
        </form>
    );
}
