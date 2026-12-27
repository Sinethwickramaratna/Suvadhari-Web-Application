import React, { useState } from 'react';
import { createRelationship, PARENTAGE_TYPES, RELATIONS, relationKind, UNION_STATUSES } from '../../api/family';
import Dropdown from '../Dropdown';
import DateField from './DateField';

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

    const people = members.map((m) => ({ value: m.id, label: `${m.displayName}${m.isCurrentUser ? ' (you)' : ''}` }));
    const personSelect = (value, onChange, label) => (
        <Dropdown label={label} value={value} onChange={onChange} placeholder="Choose a person" searchable={people.length > 8} options={people} />
    );

    return (
        <form onSubmit={submit} className="space-y-4">
            <p className="text-slate-600">Record a connection between two people already in the network, for example a second parent or a former marriage.</p>
            {personSelect(a, setA, 'Person')}
            <Dropdown label="is the…" value={relation} onChange={setRelation} options={RELATIONS.map((r) => ({ value: r.value, label: r.label }))} />
            {personSelect(b, setB, 'of')}

            {(kind === 'parent' || kind === 'child') && (
                <Dropdown label="Type of parentage" value={parentageType} onChange={setParentageType} options={PARENTAGE_TYPES} />
            )}
            {kind === 'spouse' && (
                <>
                    <Dropdown label="Status" value={unionStatus} onChange={setUnionStatus} options={UNION_STATUSES} />
                    <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                        <DateField label="From (optional)" value={effectiveFrom} onChange={setEffectiveFrom} />
                        <DateField label="Until (optional)" value={effectiveTo} onChange={setEffectiveTo} />
                    </div>
                </>
            )}
            <button type="submit" className="btn btn-secondary w-full" disabled={saving}>
                <span className="material-symbols-outlined text-xl" aria-hidden="true">link</span>
                <span>{saving ? 'Connecting…' : 'Connect'}</span>
            </button>
        </form>
    );
}
