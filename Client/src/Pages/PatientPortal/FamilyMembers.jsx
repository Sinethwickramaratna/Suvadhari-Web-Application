import React, { useState, useEffect, useCallback } from 'react';
import PortalLayout from '../../components/PatientPortal/PortalLayout';
import Dropdown from '../../components/Dropdown';
import logger from '../../utils/logger';
import { apiFetch } from '../../api/http';
import { useAuth } from '../../auth/AuthContext';

export default function FamilyMembers() {
    // RequireRole guarantees a signed-in PATIENT here.
    const { user } = useAuth();
    const [healthData, setHealthData] = useState(null);
    const [searchQuery, setSearchQuery] = useState('');
    const [searchResults, setSearchResults] = useState([]);
    const [familyMembers, setFamilyMembers] = useState([]);
    const [selectedMember, setSelectedMember] = useState(null);
    const [relationship, setRelationship] = useState('');
    const [loading, setLoading] = useState(false);
    const [searchLoading, setSearchLoading] = useState(false);
    const [error, setError] = useState('');
    const [success, setSuccess] = useState('');

    const relationships = [
        { value: 'Father', label: 'Father' },
        { value: 'Mother', label: 'Mother' },
        { value: 'Sibling', label: 'Sibling' },
        { value: 'Spouse', label: 'Spouse' },
        { value: 'Child', label: 'Child' },
        { value: 'Grandparent', label: 'Grandparent' },
        { value: 'Other', label: 'Other' }
    ];

    const fetchFamilyMembers = useCallback(async () => {
        try {
            setFamilyMembers(await apiFetch('/patient/family/list'));
        } catch (err) {
            logger.error('FamilyMembers', 'Error fetching family members', err);
        }
    }, []);

    useEffect(() => {
        const fetchHealthData = async () => {
            try {
                const data = await apiFetch('/patient/dashboard');
                setHealthData(data.patient);
            } catch (err) {
                logger.error('FamilyMembers', 'Error fetching health data', err);
            }
        };

        fetchHealthData();
        fetchFamilyMembers();
    }, [user.profileId, fetchFamilyMembers]);

    const handleSearch = async (e) => {
        e.preventDefault();
        if (!searchQuery.trim()) return;

        setSearchLoading(true);
        setError('');
        try {
            const data = await apiFetch(`/patient/family/search?query=${encodeURIComponent(searchQuery.trim())}`);
            setSearchResults(data);
            if (data.length === 0) setError('No patients found with that name or patient ID.');
        } catch (err) {
            setError(err.message);
        } finally {
            setSearchLoading(false);
        }
    };

    const handleAddMember = async () => {
        if (!selectedMember || !relationship) {
            setError('Please select a member and their relationship');
            return;
        }

        setLoading(true);
        setError('');
        setSuccess('');
        try {
            await apiFetch('/patient/family/add', {
                method: 'POST',
                body: { patientId: selectedMember.patientId, relationship },
            });
            setSuccess('Family member added successfully!');
            setSelectedMember(null);
            setRelationship('');
            setSearchResults([]);
            setSearchQuery('');
            fetchFamilyMembers();
        } catch (err) {
            setError(err.message);
        } finally {
            setLoading(false);
        }
    };

    const handleRemoveMember = async (patientId) => {
        if (!window.confirm('Are you sure you want to remove this family member?')) return;

        try {
            await apiFetch('/patient/family/remove', { method: 'POST', body: { patientId } });
            fetchFamilyMembers();
        } catch (err) {
            logger.error('FamilyMembers', 'Error removing member', err);
            setError(err.message);
        }
    };

    return (
        <PortalLayout user={user} healthData={healthData}>
                    <div className="panel p-5 sm:p-8 md:p-10">
                        {/* Header */}
                        <div className="mb-8 pb-6 border-b-2 border-ink">
                            <h1 className="text-3xl sm:text-4xl lg:text-[2.75rem] text-ink mb-2">Family Network</h1>
                            <p className="text-slate-600 text-lg">Connect with your family members to share healthcare data safely.</p>
                            {error && (
                                <div className="mt-5 notice notice-error" role="alert">
                                    <span className="material-symbols-outlined text-lg" aria-hidden="true">error</span>
                                    {error}
                                </div>
                            )}
                            {success && (
                                <div className="mt-5 notice notice-success" role="status">
                                    <span className="material-symbols-outlined text-lg" aria-hidden="true">check_circle</span>
                                    {success}
                                </div>
                            )}
                        </div>

                        <div className="grid grid-cols-1 lg:grid-cols-2 gap-10 lg:gap-12">
                            {/* Left Column: Search & Add */}
                            <div className="space-y-8">
                                <div className="space-y-4">
                                    <h2 className="text-2xl text-ink flex items-center gap-2">
                                        <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">person_search</span>
                                        Find Family Member
                                    </h2>
                                    <form onSubmit={handleSearch} className="flex gap-2" role="search">
                                        <label htmlFor="family-search" className="sr-only">Family member name or patient ID</label>
                                        <input
                                            id="family-search"
                                            className="field flex-grow min-w-0"
                                            placeholder="Enter name or patient ID..."
                                            type="text"
                                            value={searchQuery}
                                            onChange={(e) => setSearchQuery(e.target.value)}
                                        />
                                        <button
                                            type="submit"
                                            disabled={searchLoading}
                                            className="btn btn-primary shrink-0"
                                        >
                                            {searchLoading ? (
                                                <span className="spinner" aria-hidden="true"></span>
                                            ) : (
                                                <span className="material-symbols-outlined" aria-hidden="true">search</span>
                                            )}
                                            <span className="hidden sm:inline">{searchLoading ? 'Searching…' : 'Search'}</span>
                                        </button>
                                    </form>

                                    {/* Search Results */}
                                    {searchResults.length > 0 && (
                                        <div className="mt-3 border border-slate-200 rounded-xl overflow-hidden divide-y divide-slate-200 max-h-56 overflow-y-auto bg-white">
                                            {searchResults.map((user) => (
                                                <button
                                                    type="button"
                                                    aria-pressed={selectedMember?.patientId === user.patientId}
                                                    key={user.patientId}
                                                    onClick={() => setSelectedMember(user)}
                                                    className={`w-full p-4 text-left transition-colors flex items-center justify-between ${selectedMember?.patientId === user.patientId ? 'bg-accent shadow-[inset_4px_0_0_var(--color-primary)]' : 'hover:bg-paper'}`}
                                                >
                                                    <div>
                                                        <p className="font-bold text-ink">{user.fullName}</p>
                                                        <p className="text-sm text-slate-500 tabular-nums tracking-wide">{user.patientId}</p>
                                                    </div>
                                                    {selectedMember?.patientId === user.patientId && (
                                                        <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">check_circle</span>
                                                    )}
                                                </button>
                                            ))}
                                        </div>
                                    )}
                                </div>

                                {/* Relationship Selection */}
                                {!selectedMember && searchResults.length > 0 && (
                                    <p className="text-slate-600 flex items-center gap-2">
                                        <span className="material-symbols-outlined text-xl text-electric-blue" aria-hidden="true">touch_app</span>
                                        Select a person above to continue.
                                    </p>
                                )}
                                <div className={`space-y-4 ${selectedMember ? 'animate-fade-in-down' : 'hidden'}`}>
                                    <h2 className="text-2xl text-ink flex items-center gap-2">
                                        <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">family_history</span>
                                        Define Relationship
                                    </h2>
                                    <div className="space-y-6">
                                        <Dropdown
                                            value={relationship}
                                            onChange={setRelationship}
                                            label="Relationship"
                                            placeholder="Select Relationship"
                                            options={relationships}
                                        />
                                        <button
                                            onClick={handleAddMember}
                                            disabled={loading || !relationship}
                                            className="btn btn-primary btn-lg w-full"
                                        >
                                            <span>{loading ? 'Adding...' : 'Connect Family Member'}</span>
                                            {!loading && <span className="material-symbols-outlined text-xl" aria-hidden="true">person_add</span>}
                                        </button>
                                    </div>
                                </div>
                            </div>

                            {/* Right Column: List of Members */}
                            <div className="space-y-4">
                                <h2 className="text-2xl text-ink flex items-center gap-2">
                                    <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">groups</span>
                                    Your Connections ({familyMembers.length})
                                </h2>

                                {familyMembers.length > 0 ? (
                                    <div className="ruled border-y border-slate-200">
                                        {familyMembers.map((member) => (
                                            <div key={member.patientId} className="py-3.5 flex items-center justify-between gap-3">
                                                <div className="flex items-center gap-4">
                                                    <div className="w-11 h-11 shrink-0 bg-primary rounded-full flex items-center justify-center text-white font-display font-medium text-xl" aria-hidden="true">
                                                        {member.details?.firstName?.[0] || '?'}
                                                    </div>
                                                    <div>
                                                        <p className="font-bold text-ink">{member.details?.fullName || 'Patient no longer registered'}</p>
                                                        <p className="text-sm text-slate-500 tabular-nums tracking-wide">{member.patientId}</p>
                                                        <p className="chip !py-0 !px-2.5 mt-1 !text-sm">{member.relationship}</p>
                                                    </div>
                                                </div>
                                                <button
                                                    type="button"
                                                    onClick={() => handleRemoveMember(member.patientId)}
                                                    className="w-10 h-10 shrink-0 rounded-lg flex items-center justify-center text-slate-500 hover:text-danger hover:bg-danger-soft transition-colors"
                                                    aria-label={`Remove ${member.details?.fullName || 'family member'}`}
                                                    title="Remove"
                                                >
                                                    <span className="material-symbols-outlined text-lg" aria-hidden="true">delete</span>
                                                </button>
                                            </div>
                                        ))}
                                    </div>
                                ) : (
                                    <div className="text-center py-12 bg-paper rounded-2xl border-2 border-dashed border-slate-300">
                                        <span className="material-symbols-outlined text-5xl text-electric-blue/50 mb-2" aria-hidden="true">diversity_3</span>
                                        <p className="font-display text-2xl font-semibold text-ink">No family members connected yet</p>
                                        <p className="text-slate-600 mt-1 px-6">Search by name or patient ID to link a relative and build your family health history.</p>
                                    </div>
                                )}
                            </div>
                        </div>
                    </div>
        </PortalLayout>
    );
}
