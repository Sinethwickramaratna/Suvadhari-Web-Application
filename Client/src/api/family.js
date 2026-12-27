// Family network API (the family_api microservice). Same session as the rest of the app:
// apiFetch adds the access token and refreshes it through admin_api when needed.
import { apiFetch, FAMILY_API_BASE_URL } from './http';

const call = (path, options = {}) => apiFetch(path, { ...options, baseUrl: FAMILY_API_BASE_URL });
const post = (path, body) => call(path, { method: 'POST', body });

// --- networks ----------------------------------------------------------------------------
export const listGroups = () => call('/family-groups');
export const createGroup = (familyName, description) => post('/family-groups', { familyName, description });
export const updateGroup = (groupId, changes) => call(`/family-groups/${groupId}`, { method: 'PUT', body: changes });
export const archiveGroup = (groupId) => post(`/family-groups/${groupId}/archive`);
/** Owner only: the network disappears for everyone (kept only in the audit history). */
export const deleteGroup = (groupId) => call(`/family-groups/${groupId}`, { method: 'DELETE' });

// --- tree --------------------------------------------------------------------------------
export const getTree = (groupId, rootMemberId) =>
    call(`/family-groups/${groupId}/tree${rootMemberId ? `?rootMemberId=${rootMemberId}` : ''}`);

// --- members -----------------------------------------------------------------------------
export const listMembers = (groupId) => call(`/family-groups/${groupId}/members`);
/** body: {firstName, lastName?, gender?, dateOfBirth?, relation?, relativeOfMemberId?, parentageType?,
 *  shareParents?, coParentMemberId?, invitePatientId?} */
export const addMember = (groupId, body) => post(`/family-groups/${groupId}/members`, body);
export const updateMember = (memberId, changes) => call(`/family-members/${memberId}`, { method: 'PUT', body: changes });
export const removeMember = (memberId) => call(`/family-members/${memberId}`, { method: 'DELETE' });
export const memberRelationships = (memberId) => call(`/family-members/${memberId}/relationships`);

// --- relationships -----------------------------------------------------------------------
/** body: {memberAId, memberBId, relation | relationshipType, parentageType?, unionStatus?, effectiveFrom?, effectiveTo?}
 *  With `relation`, it reads "A is the {relation} of B". */
export const createRelationship = (groupId, body) => post(`/family-groups/${groupId}/relationships`, body);
export const removeRelationship = (relationshipId) => call(`/family-relationships/${relationshipId}`, { method: 'DELETE' });

// --- invitations (consent before an existing account is linked) ---------------------------
export const sendInvitation = (familyMemberId, patientId) => post('/family-invitations', { familyMemberId, patientId });
export const myInvitations = () => call('/family-invitations/my-invitations');
export const acceptInvitation = (invitationId) => post(`/family-invitations/${invitationId}/accept`);
export const rejectInvitation = (invitationId) => post(`/family-invitations/${invitationId}/reject`);
export const cancelInvitation = (invitationId) => post(`/family-invitations/${invitationId}/cancel`);

// --- choices shown in forms -------------------------------------------------------------
export const RELATIONS = [
    { value: 'FATHER', label: 'Father', kind: 'parent' },
    { value: 'MOTHER', label: 'Mother', kind: 'parent' },
    { value: 'PARENT', label: 'Parent', kind: 'parent' },
    { value: 'SON', label: 'Son', kind: 'child' },
    { value: 'DAUGHTER', label: 'Daughter', kind: 'child' },
    { value: 'CHILD', label: 'Child', kind: 'child' },
    { value: 'BROTHER', label: 'Brother', kind: 'sibling' },
    { value: 'SISTER', label: 'Sister', kind: 'sibling' },
    { value: 'SIBLING', label: 'Sibling', kind: 'sibling' },
    { value: 'HUSBAND', label: 'Husband', kind: 'spouse' },
    { value: 'WIFE', label: 'Wife', kind: 'spouse' },
    { value: 'SPOUSE', label: 'Spouse', kind: 'spouse' },
];
/** Relations that already say the person's gender. */
export const GENDERED = new Set(['FATHER', 'MOTHER', 'SON', 'DAUGHTER', 'BROTHER', 'SISTER', 'HUSBAND', 'WIFE']);
export const relationKind = (relation) => RELATIONS.find((r) => r.value === relation)?.kind;

export const PARENTAGE_TYPES = [
    { value: 'BIOLOGICAL', label: 'Biological' },
    { value: 'ADOPTIVE', label: 'Adoptive' },
    { value: 'STEP', label: 'Step' },
    { value: 'LEGAL_GUARDIAN', label: 'Legal guardian' },
];
export const UNION_STATUSES = [
    { value: 'CURRENT', label: 'Married' },
    { value: 'SEPARATED', label: 'Separated' },
    { value: 'DIVORCED', label: 'Divorced' },
    { value: 'WIDOWED', label: 'Widowed' },
];
export const GENDERS = [
    { value: '', label: 'Not specified' },
    { value: 'MALE', label: 'Male' },
    { value: 'FEMALE', label: 'Female' },
    { value: 'OTHER', label: 'Other' },
];
export const PATIENT_ID_PATTERN = /^[A-Za-z]{2}[0-9]{10}[Pp]$/;
