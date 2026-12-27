import React, { lazy, Suspense, useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import PortalLayout from '../../components/PatientPortal/PortalLayout';
import AddRelativeForm from '../../components/FamilyNetwork/AddRelativeForm';
import ConnectPeopleForm from '../../components/FamilyNetwork/ConnectPeopleForm';
import MemberPanel from '../../components/FamilyNetwork/MemberPanel';
import InvitationsPanel from '../../components/FamilyNetwork/InvitationsPanel';
import Dropdown from '../../components/Dropdown';
import useConfirm from '../../components/useConfirm';
import logger from '../../utils/logger';
import { apiFetch } from '../../api/http';
import { archiveGroup, createGroup, deleteGroup, getTree, listGroups, listMembers, removeMember, updateGroup } from '../../api/family';
import { refreshInvitations, takeJoined, useFamilyInvitations } from '../../notifications/familyInvitations';
import { refreshNotifications, useNotifications } from '../../notifications/store';
import { useAuth } from '../../auth/AuthContext';

// React Flow is only needed on this page: keep it out of the main bundle.
const FamilyTreeView = lazy(() => import('../../components/FamilyNetwork/FamilyTreeView'));

const SERVICE_DOWN = 'The family network service is not reachable right now. Please try again shortly.';

function CreateNetworkForm({ onCreated, onError, onCancel }) {
    const [familyName, setFamilyName] = useState('');
    const [description, setDescription] = useState('');
    const [saving, setSaving] = useState(false);
    const submit = async (e) => {
        e.preventDefault();
        setSaving(true);
        try {
            onCreated(await createGroup(familyName.trim(), description.trim() || undefined));
        } catch (err) {
            onError(err.status === 0 ? SERVICE_DOWN : err.message);
        } finally {
            setSaving(false);
        }
    };
    return (
        <form onSubmit={submit} className="max-w-xl space-y-4">
            <div>
                <label htmlFor="cn-name" className="field-label">Family network name</label>
                <input id="cn-name" className="field" required maxLength={150} placeholder="e.g. Perera family"
                    value={familyName} onChange={(e) => setFamilyName(e.target.value)} />
            </div>
            <div>
                <label htmlFor="cn-desc" className="field-label">Description <span className="field-hint">(optional)</span></label>
                <input id="cn-desc" className="field" maxLength={500} value={description} onChange={(e) => setDescription(e.target.value)} />
            </div>
            <div className="flex gap-2">
                <button type="submit" className="btn btn-primary" disabled={saving || !familyName.trim()}>
                    <span className="material-symbols-outlined text-xl" aria-hidden="true">add</span>
                    {saving ? 'Creating…' : 'Create family network'}
                </button>
                {onCancel && <button type="button" className="btn btn-quiet" onClick={onCancel}>Cancel</button>}
            </div>
        </form>
    );
}

export default function FamilyMembers() {
    // RequireRole guarantees a signed-in PATIENT here.
    const { user } = useAuth();
    const [healthData, setHealthData] = useState(null);

    const [groups, setGroups] = useState(null);
    const [groupId, setGroupId] = useState(null);
    const [rootId, setRootId] = useState(null);
    const [tree, setTree] = useState(null);
    const [members, setMembers] = useState([]);
    const [selectedId, setSelectedId] = useState(null);
    const [creating, setCreating] = useState(false);
    const [tab, setTab] = useState('add');
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');
    const [confirm, confirmDialog] = useConfirm();
    // Shared with the top-bar notifications menu: answering in either place updates both.
    const { invitations, lastJoined } = useFamilyInvitations(user.id);
    // A notification link like /family-members?group=<id> opens that network.
    const [searchParams] = useSearchParams();
    const wantedGroup = searchParams.get('group');
    // New family notifications (e.g. "Nimal accepted your invitation") mean the network changed.
    const { items: notifications, loaded: notificationsLoaded } = useNotifications(user.id);
    const latestFamilyNotification = notifications.find((n) => n.category === 'FAMILY')?.id ?? null;
    const seenFamilyNotification = useRef(undefined);

    const group = groups?.find((g) => g.id === groupId) ?? null;
    const canEdit = group?.status === 'ACTIVE' && (group.myAccessRole === 'OWNER' || group.myAccessRole === 'MANAGER');

    const showError = useCallback((message) => {
        setSuccess('');
        setError(message);
    }, []);
    const showSuccess = useCallback((message) => {
        setError('');
        setSuccess(message);
    }, []);

    const applyGroups = useCallback((list, preferId) => {
        setGroups(list);
        setGroupId((current) => {
            const wanted = preferId ?? current;
            return list.some((g) => g.id === wanted) ? wanted : (list[0]?.id ?? null);
        });
    }, []);
    const applyNetwork = useCallback(([t, m]) => {
        setTree(t);
        setMembers(m);
        setSelectedId((current) => (m.some((x) => x.id === current) ? current : t.rootMemberId));
    }, []);
    const failed = useCallback((what) => (err) => {
        logger.error('FamilyNetwork', `Could not load ${what}`, err);
        showError(err.status === 0 ? SERVICE_DOWN : err.message);
    }, [showError]);

    const loadGroups = useCallback((preferId) => listGroups()
        .then((list) => applyGroups(list, preferId))
        .catch((err) => {
            setGroups((current) => current ?? []);
            failed('family networks')(err);
        }), [applyGroups, failed]);
    const loadNetwork = useCallback(() => (groupId
        ? Promise.all([getTree(groupId, rootId), listMembers(groupId)]).then(applyNetwork).catch(failed('the family tree'))
        : Promise.resolve()), [groupId, rootId, applyNetwork, failed]);

    useEffect(() => {
        apiFetch('/patient/dashboard')
            .then((data) => setHealthData(data.patient))
            .catch((err) => logger.error('FamilyNetwork', 'Error fetching health data', err));
        return undefined;
    }, [user.profileId]);

    useEffect(() => {
        let active = true;
        listGroups()
            .then((list) => {
                if (!active) return;
                if (wantedGroup) {
                    setRootId(null);
                    setSelectedId(null);
                    setCreating(false);
                }
                applyGroups(list, wantedGroup ?? undefined);
            })
            .catch((err) => {
                if (!active) return;
                setGroups((current) => current ?? []);
                failed('family networks')(err);
            });
        return () => {
            active = false;
        };
    }, [user.profileId, wantedGroup, applyGroups, failed]);

    // Someone answered an invitation, or invited this user: reload what is on screen.
    useEffect(() => {
        if (!notificationsLoaded) return;
        if (seenFamilyNotification.current === undefined || latestFamilyNotification === seenFamilyNotification.current) {
            seenFamilyNotification.current = latestFamilyNotification;
            return;
        }
        seenFamilyNotification.current = latestFamilyNotification;
        refreshInvitations();
        listGroups().then((list) => applyGroups(list)).catch(failed('family networks'));
        if (groupId) {
            Promise.all([getTree(groupId, rootId), listMembers(groupId)]).then(applyNetwork).catch(failed('the family tree'));
        }
    }, [latestFamilyNotification, notificationsLoaded, groupId, rootId, applyGroups, applyNetwork, failed]);

    // An invitation was accepted (here or from the notifications menu): open that network.
    useEffect(() => {
        if (!lastJoined) return;
        const joined = takeJoined();
        if (!joined) return; // already handled (StrictMode runs effects twice in development)
        listGroups()
            .then((list) => {
                setRootId(null);
                setSelectedId(null);
                setCreating(false);
                applyGroups(list, joined.groupId);
            })
            .catch(failed('family networks'));
    }, [lastJoined, applyGroups, failed]);

    // Load the selected network; a slower earlier response never overwrites a newer selection.
    useEffect(() => {
        if (!groupId) return undefined;
        let active = true;
        Promise.all([getTree(groupId, rootId), listMembers(groupId)])
            .then((result) => active && applyNetwork(result))
            .catch((err) => active && failed('the family tree')(err));
        return () => {
            active = false;
        };
    }, [groupId, rootId, applyNetwork, failed]);

    const refresh = useCallback(async (message) => {
        if (message) showSuccess(message);
        await Promise.all([loadNetwork(), loadGroups(), refreshInvitations()]);
    }, [loadNetwork, loadGroups, showSuccess]);

    // The Refresh button: reload everything on the page, including the open person's connections.
    const [refreshing, setRefreshing] = useState(false);
    const [refreshedAt, setRefreshedAt] = useState(null);
    const [panelVersion, setPanelVersion] = useState(0);
    const refreshAll = async () => {
        if (refreshing) return;
        setRefreshing(true);
        setError('');
        setSuccess('');
        try {
            await Promise.all([loadNetwork(), loadGroups(), refreshInvitations(), refreshNotifications()]);
            setPanelVersion((v) => v + 1);
            setRefreshedAt(new Date());
        } finally {
            setRefreshing(false);
        }
    };

    const selectGroup = (id) => {
        setGroupId(id);
        setRootId(null);
        setSelectedId(null);
        setError('');
        setSuccess('');
    };

    const storedEdges = useMemo(() => (tree?.relationships ?? []).filter((e) => !e.isDerived), [tree]);
    const nodeById = useMemo(() => new Map((tree?.members ?? []).map((n) => [n.id, n])), [tree]);
    const nameOf = useCallback((id) => members.find((m) => m.id === id)?.displayName ?? 'Someone', [members]);
    const people = useMemo(() => [...members].sort((a, b) => {
        const ga = nodeById.get(a.id)?.generation ?? 99;
        const gb = nodeById.get(b.id)?.generation ?? 99;
        return ga - gb || a.displayName.localeCompare(b.displayName);
    }), [members, nodeById]);
    const selected = members.find((m) => m.id === selectedId) ?? null;

    const rename = async () => {
        const name = await confirm({
            title: 'Rename family network',
            tone: 'primary',
            icon: 'edit',
            confirmLabel: 'Save name',
            input: { label: 'Family network name', defaultValue: group.familyName, maxLength: 150 },
        });
        if (!name || name === group.familyName) return;
        try {
            await updateGroup(group.id, { familyName: name.trim() });
            refresh('Family network renamed.');
        } catch (err) {
            showError(err.message);
        }
    };

    /** After the network went away for this user (deleted or left): show the next one. */
    const leaveView = async (message) => {
        setRootId(null);
        setSelectedId(null);
        showSuccess(message);
        await Promise.all([loadGroups(), refreshInvitations()]);
    };

    const remove = async () => {
        const ok = await confirm({
            title: `Delete “${group.familyName}”?`,
            message: 'The network and its family tree disappear for everyone in it, and pending invitations are withdrawn. '
                + 'Linked members are told. No CHMS account or medical record is deleted. This cannot be undone.',
            confirmLabel: 'Delete network',
            icon: 'delete_forever',
            input: { label: 'Type the network’s name to confirm', match: group.familyName, maxLength: 150 },
        });
        if (!ok) return;
        try {
            await deleteGroup(group.id);
            await leaveView(`“${group.familyName}” was deleted.`);
        } catch (err) {
            showError(err.message);
        }
    };

    const leave = async () => {
        const ok = await confirm({
            title: `Leave “${group.familyName}”?`,
            message: 'The network disappears from your list and your account is unlinked from it. You stay in the tree as a person, '
                + 'and the network carries on for everyone else. You can be invited again later.',
            confirmLabel: 'Leave network',
            icon: 'logout',
        });
        if (!ok) return;
        try {
            await removeMember(group.myMemberId);
            await leaveView(`You left “${group.familyName}”.`);
        } catch (err) {
            showError(err.message);
        }
    };

    const archive = async () => {
        const ok = await confirm({
            title: `Archive “${group.familyName}”?`,
            message: 'The network becomes read-only and its pending invitations are withdrawn. Nothing is deleted, and nobody loses their CHMS account.',
            confirmLabel: 'Archive network',
            icon: 'inventory_2',
        });
        if (!ok) return;
        try {
            await archiveGroup(group.id);
            refresh('Family network archived.');
        } catch (err) {
            showError(err.message);
        }
    };

    return (
        <PortalLayout user={user} healthData={healthData}>
            <div className="panel p-5 sm:p-8 md:p-10">
                <div className="mb-8 pb-6 border-b-2 border-ink">
                    <div className="flex items-start justify-between gap-4 mb-2">
                        <h1 className="text-3xl sm:text-4xl lg:text-[2.75rem] text-ink">Family Network</h1>
                        <button
                            type="button"
                            className="btn btn-secondary shrink-0 !min-h-0 !py-2 !px-4"
                            onClick={refreshAll}
                            disabled={refreshing}
                            aria-busy={refreshing}
                            title={refreshedAt ? `Last refreshed at ${refreshedAt.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}` : 'Reload the family network'}
                        >
                            <span className={`material-symbols-outlined text-xl ${refreshing ? 'motion-safe:animate-spin' : ''}`} aria-hidden="true">refresh</span>
                            <span>{refreshing ? 'Refreshing…' : 'Refresh'}</span>
                        </button>
                    </div>
                    <p className="sr-only" role="status" aria-live="polite">
                        {refreshedAt && !refreshing ? `Family network refreshed at ${refreshedAt.toLocaleTimeString()}` : ''}
                    </p>
                    <p className="text-slate-600 text-lg">Build your family tree. Add the people closest to you and we work out the wider family: grandparents, aunts and uncles, cousins and more.</p>
                    <div className="mt-5 notice notice-info" role="note">
                        <span className="material-symbols-outlined text-lg" aria-hidden="true">lock</span>
                        Your family network records relationships only. Being in someone&apos;s family network never gives them access to your medical records.
                    </div>
                    {error && (
                        <div className="mt-4 notice notice-error" role="alert">
                            <span className="material-symbols-outlined text-lg" aria-hidden="true">error</span>
                            {error}
                        </div>
                    )}
                    {success && (
                        <div className="mt-4 notice notice-success" role="status">
                            <span className="material-symbols-outlined text-lg" aria-hidden="true">check_circle</span>
                            {success}
                        </div>
                    )}
                </div>

                <InvitationsPanel
                    invitations={invitations}
                    onError={showError}
                    onAnswered={showSuccess}
                />

                {groups === null ? (
                    <p className="text-slate-600 flex items-center gap-2"><span className="spinner" aria-hidden="true"></span>Loading your family networks…</p>
                ) : groups.length === 0 || creating ? (
                    <section aria-labelledby="create-heading" className="space-y-4">
                        <h2 id="create-heading" className="text-2xl text-ink flex items-center gap-2">
                            <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">family_history</span>
                            {groups.length === 0 ? 'Start your family network' : 'New family network'}
                        </h2>
                        {groups.length === 0 && (
                            <p className="text-slate-600 max-w-2xl">Create a network for your family. You will be its owner and can add relatives, whether or not they use CHMS.</p>
                        )}
                        <CreateNetworkForm
                            onError={showError}
                            onCancel={groups.length ? () => setCreating(false) : null}
                            onCreated={(created) => {
                                setCreating(false);
                                showSuccess(`“${created.familyName}” created. Start by adding your parents, spouse or children.`);
                                setRootId(null);
                                setSelectedId(null);
                                loadGroups(created.id);
                            }}
                        />
                    </section>
                ) : (
                    <>
                        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4 mb-5">
                            <div className="flex-1 min-w-0">
                                {groups.length > 1 ? (
                                    <>
                                        <div className="max-w-md">
                                            <Dropdown
                                                label="Family network"
                                                value={groupId ?? ''}
                                                onChange={selectGroup}
                                                options={groups.map((g) => ({
                                                    value: g.id,
                                                    label: `${g.familyName}${g.status === 'ARCHIVED' ? ' (archived)' : ''}`,
                                                }))}
                                            />
                                        </div>
                                    </>
                                ) : (
                                    <h2 className="text-2xl text-ink">{group?.familyName}</h2>
                                )}
                                {group && (
                                    <p className="text-slate-600 mt-1">
                                        {group.memberCount} {group.memberCount === 1 ? 'person' : 'people'} · you are {group.myAccessRole === 'OWNER' ? 'the owner' : `a ${group.myAccessRole.toLowerCase()}`}
                                        {group.description ? ` · ${group.description}` : ''}
                                    </p>
                                )}
                            </div>
                            <div className="flex flex-wrap gap-2">
                                {canEdit && <button type="button" className="btn btn-quiet" onClick={rename}>Rename</button>}
                                {group?.myAccessRole === 'OWNER' && group.status === 'ACTIVE' && (
                                    <button type="button" className="btn btn-quiet" onClick={archive}>Archive</button>
                                )}
                                {group?.myAccessRole === 'OWNER' && (
                                    <button type="button" className="btn btn-quiet !text-danger hover:!bg-danger-soft" onClick={remove}>
                                        <span className="material-symbols-outlined text-xl" aria-hidden="true">delete</span>Delete
                                    </button>
                                )}
                                {group && group.myAccessRole !== 'OWNER' && (
                                    <button type="button" className="btn btn-quiet" onClick={leave}>
                                        <span className="material-symbols-outlined text-xl" aria-hidden="true">logout</span>Leave network
                                    </button>
                                )}
                                <button type="button" className="btn btn-secondary" onClick={() => setCreating(true)}>
                                    <span className="material-symbols-outlined text-xl" aria-hidden="true">add</span>New network
                                </button>
                            </div>
                        </div>

                        {group?.status === 'ARCHIVED' && (
                            <div className="notice notice-info mb-4" role="note">
                                <span className="material-symbols-outlined text-lg" aria-hidden="true">inventory_2</span>
                                This family network is archived and read-only.
                            </div>
                        )}

                        {tree && (
                            <>
                                {rootId && rootId !== group?.myMemberId && (
                                    <div className="flex items-center gap-3 mb-3 text-slate-700">
                                        <span>Showing relations from <span className="font-bold">{nameOf(tree.rootMemberId)}</span>&apos;s point of view.</span>
                                        <button type="button" className="btn btn-quiet !py-1" onClick={() => setRootId(null)}>Back to me</button>
                                    </div>
                                )}
                                <Suspense fallback={<div className="h-[560px] rounded-2xl border border-slate-200 bg-paper flex items-center justify-center text-slate-500">Loading family tree…</div>}>
                                    <FamilyTreeView tree={tree} selectedId={selectedId} onSelect={setSelectedId} />
                                </Suspense>
                            </>
                        )}

                        <div className="grid grid-cols-1 lg:grid-cols-2 gap-10 lg:gap-12 mt-10">
                            <div className="space-y-6">
                                {selected && (
                                    <MemberPanel
                                        key={`${selected.id}:${panelVersion}`}
                                        member={selected}
                                        node={nodeById.get(selected.id)}
                                        myAccessRole={group?.status === 'ACTIVE' ? group?.myAccessRole : 'VIEWER'}
                                        nameOf={nameOf}
                                        onViewFrom={(id) => setRootId(id)}
                                        onChanged={(message) => refresh(message)}
                                        onError={showError}
                                    />
                                )}
                                <section aria-labelledby="people-heading">
                                    <h3 id="people-heading" className="text-xl text-ink flex items-center gap-2 mb-2">
                                        <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">groups</span>
                                        People ({members.length})
                                    </h3>
                                    <ul className="ruled border-y border-slate-200">
                                        {people.map((m) => {
                                            const node = nodeById.get(m.id);
                                            return (
                                                <li key={m.id}>
                                                    <button type="button" onClick={() => setSelectedId(m.id)} aria-pressed={m.id === selectedId}
                                                        className={`w-full py-2.5 px-2 text-left flex items-center justify-between gap-3 transition-colors ${m.id === selectedId ? 'bg-accent' : 'hover:bg-paper'}`}>
                                                        <span>
                                                            <span className="font-bold text-ink">{m.displayName}</span>
                                                            {m.isCurrentUser && <span className="text-slate-500"> (you)</span>}
                                                            <span className="block text-sm text-slate-600">
                                                                {node?.isRoot ? 'Tree centred here' : (node?.relationToRoot ?? 'Not connected yet')}
                                                            </span>
                                                        </span>
                                                        {m.isRegisteredUser && (
                                                            <span className="material-symbols-outlined text-electric-blue text-lg" title="Linked CHMS account" aria-label="Linked CHMS account">verified</span>
                                                        )}
                                                    </button>
                                                </li>
                                            );
                                        })}
                                    </ul>
                                </section>
                            </div>

                            {canEdit && (
                                <div>
                                    <div className="tab-row mb-5" role="tablist" aria-label="Change the family network">
                                        <button type="button" role="tab" className="tab-option" aria-selected={tab === 'add'} onClick={() => setTab('add')}>Add a person</button>
                                        <button type="button" role="tab" className="tab-option" aria-selected={tab === 'connect'} onClick={() => setTab('connect')}>Connect two people</button>
                                    </div>
                                    {tab === 'add' ? (
                                        <AddRelativeForm
                                            groupId={groupId}
                                            members={members}
                                            storedEdges={storedEdges}
                                            defaultAnchorId={selectedId ?? group?.myMemberId}
                                            onError={showError}
                                            onAdded={(result) => {
                                                setSelectedId(result.member.id);
                                                refresh(result.invitation
                                                    ? `${result.member.displayName} was added and invited to link their account.`
                                                    : `${result.member.displayName} was added to the family network.`);
                                            }}
                                        />
                                    ) : (
                                        <ConnectPeopleForm
                                            groupId={groupId}
                                            members={members}
                                            onError={showError}
                                            onConnected={() => refresh('Connection recorded.')}
                                        />
                                    )}
                                </div>
                            )}
                        </div>
                    </>
                )}
            </div>
            {confirmDialog}
        </PortalLayout>
    );
}
