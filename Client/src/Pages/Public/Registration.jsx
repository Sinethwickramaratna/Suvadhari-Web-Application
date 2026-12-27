import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AuthShell, { AuthHeading, RoleTabs } from '../../components/AuthShell';
import DatePicker from '../../components/DatePicker';
import Dropdown from '../../components/Dropdown';
import logger from '../../utils/logger';
import { apiFetch } from '../../api/http';

// Same rules as the backend (AccountRules / RegisterRequest).
const USERNAME_PATTERN = /^[A-Za-z0-9][A-Za-z0-9._]{1,28}[A-Za-z0-9]$/;
const NIC_PATTERN = /^([0-9]{9}[VvXx]|[0-9]{12})$/;
const MAX_MEDICAL_ENTRIES = 50;
const BLOOD_TYPES = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
const ENTRY_KINDS = [
    { value: 'ALLERGY', label: 'Allergy' },
    { value: 'MEDICAL_CONDITION', label: 'Medical condition' },
];

const toNumberOrNull = (value) => {
    if (value === '' || value === null || value === undefined) return null;
    const number = Number(value);
    return Number.isFinite(number) ? number : null;
};
const textOrNull = (value) => (value && String(value).trim() ? String(value).trim() : null);
const toOptions = (rows = []) => rows.map((row) => ({ value: row.id, label: row.name }));

let nextEntryKey = 1;
const newEntry = () => ({ key: nextEntryKey++, kind: 'ALLERGY', typeId: '', name: '' });

/**
 * Allergies and medical conditions, one point per row: the patient chooses whether it is an
 * allergy or a condition, picks its type, and types its name.
 */
function MedicalEntriesEditor({ entries, onChange, allergyTypes, conditionTypes }) {
    const update = (key, patch) => onChange(entries.map((e) => (e.key === key ? { ...e, ...patch } : e)));
    const remove = (key) => onChange(entries.filter((e) => e.key !== key));

    return (
        <fieldset className="space-y-3">
            <legend className="field-label">
                Allergies and Medical Conditions <span className="font-normal text-slate-500">(optional)</span>
            </legend>
            {entries.length === 0 && (
                <p className="text-sm text-slate-500">None added. Add each allergy or condition as its own point.</p>
            )}
            <ol className="space-y-3">
                {entries.map((entry, index) => {
                    const number = index + 1;
                    const isAllergy = entry.kind === 'ALLERGY';
                    return (
                        <li key={entry.key} className="rounded-xl border border-slate-200 bg-paper p-3 sm:p-4 space-y-3">
                            <div className="flex items-center justify-between gap-3">
                                <div
                                    role="radiogroup"
                                    aria-label={`Point ${number}: allergy or medical condition`}
                                    className="inline-flex flex-wrap rounded-full bg-white border border-slate-200 p-1"
                                >
                                    {ENTRY_KINDS.map((kind) => (
                                        <button
                                            key={kind.value}
                                            type="button"
                                            role="radio"
                                            aria-checked={entry.kind === kind.value}
                                            onClick={() => update(entry.key, { kind: kind.value, typeId: '' })}
                                            className={`px-3 py-1.5 rounded-full text-sm font-bold transition-colors ${entry.kind === kind.value ? 'bg-navy text-white' : 'text-slate-600 hover:text-ink'}`}
                                        >
                                            {kind.label}
                                        </button>
                                    ))}
                                </div>
                                <button
                                    type="button"
                                    onClick={() => remove(entry.key)}
                                    className="w-10 h-10 shrink-0 flex items-center justify-center rounded-lg text-slate-500 hover:text-danger hover:bg-danger-soft"
                                    aria-label={`Remove point ${number}`}
                                >
                                    <span className="material-symbols-outlined" aria-hidden="true">delete</span>
                                </button>
                            </div>
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                                <Dropdown
                                    value={entry.typeId}
                                    onChange={(typeId) => update(entry.key, { typeId })}
                                    label={isAllergy ? 'Type of allergy' : 'Type of condition'}
                                    placeholder="Select type"
                                    options={isAllergy ? allergyTypes : conditionTypes}
                                />
                                <div className="space-y-1">
                                    <label className="field-label" htmlFor={`entry-name-${entry.key}`}>
                                        {isAllergy ? 'Allergic to' : 'Condition name'}
                                    </label>
                                    <input
                                        id={`entry-name-${entry.key}`}
                                        className="field"
                                        type="text"
                                        maxLength={150}
                                        placeholder={isAllergy ? 'e.g. Penicillin' : 'e.g. Asthma'}
                                        value={entry.name}
                                        onChange={(e) => update(entry.key, { name: e.target.value })}
                                    />
                                </div>
                            </div>
                        </li>
                    );
                })}
            </ol>
            {entries.length < MAX_MEDICAL_ENTRIES && (
                <button type="button" className="btn btn-secondary" onClick={() => onChange([...entries, newEntry()])}>
                    <span className="material-symbols-outlined text-lg" aria-hidden="true">add</span>
                    Add allergy or condition
                </button>
            )}
        </fieldset>
    );
}

export default function Registration() {
    const [selectedRole, setSelectedRole] = useState('Patient');
    const [firstName, setFirstName] = useState('');
    const [lastName, setLastName] = useState('');
    const [fullName, setFullName] = useState('');
    const [email, setEmail] = useState('');
    const [phone, setPhone] = useState('');
    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [confirmPassword, setConfirmPassword] = useState('');
    const [dateOfBirth, setDateOfBirth] = useState('');
    const [gender, setGender] = useState('');
    const [idNumber, setIdNumber] = useState('');
    const [address, setAddress] = useState('');
    const [provinceId, setProvinceId] = useState('');
    const [districtId, setDistrictId] = useState('');
    // Patient
    const [weight, setWeight] = useState('');
    const [height, setHeight] = useState('');
    const [bloodType, setBloodType] = useState('');
    const [medicalEntries, setMedicalEntries] = useState([]);
    // Doctor
    const [doctorLicense, setDoctorLicense] = useState('');
    const [specialityId, setSpecialityId] = useState('');
    const [doctorHospitalIds, setDoctorHospitalIds] = useState([]);
    const [doctorPosition, setDoctorPosition] = useState('');
    // Hospital staff (Admin)
    const [adminHospitalId, setAdminHospitalId] = useState('');
    const [adminStaffID, setAdminStaffID] = useState('');
    const [hospitalRoleId, setHospitalRoleId] = useState('');
    // Pharmacy
    const [pharmacyName, setPharmacyName] = useState('');
    const [pharmacyLicense, setPharmacyLicense] = useState('');

    const [reference, setReference] = useState(null); // provinces, specialities, hospital roles, …
    const [hospitals, setHospitals] = useState([]);
    const [loadError, setLoadError] = useState('');
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const navigate = useNavigate();
    const errorRef = React.useRef(null);

    // The form is long: bring errors into view so they are never missed
    React.useEffect(() => {
        if (error && errorRef.current) {
            errorRef.current.scrollIntoView({ behavior: 'smooth', block: 'center' });
        }
    }, [error]);

    React.useEffect(() => {
        let cancelled = false;
        const load = async () => {
            try {
                const [referenceData, hospitalList] = await Promise.all([
                    apiFetch('/reference-data', { auth: false }),
                    apiFetch('/hospital/list', { auth: false }),
                ]);
                if (cancelled) return;
                setReference(referenceData);
                setHospitals((hospitalList ?? []).map((h) => ({
                    value: h.id,
                    label: h.district ? `${h.name} (${h.district})` : h.name,
                })));
            } catch (err) {
                logger.error('Registration', 'Error loading form options', err);
                if (!cancelled) setLoadError('We could not load the form options. Please check your connection and reload the page.');
            }
        };
        load();
        return () => {
            cancelled = true;
        };
    }, []);

    const provinces = reference?.provinces ?? [];
    const districtOptions = toOptions(provinces.find((p) => p.id === provinceId)?.districts);
    const allergyTypes = toOptions(reference?.allergyTypes);
    const conditionTypes = toOptions(reference?.medicalConditionTypes);
    const hospitalName = (id) => hospitals.find((h) => h.value === id)?.label ?? 'Hospital';

    const passwordValidations = {
        length: password.length >= 8,
        special: /[!@#$%^&*()_+\-=\[\]{};':"\\|,.<>\/?]+/.test(password),
        uppercase: /[A-Z]/.test(password),
        number: /[0-9]/.test(password)
    };

    /** Checks the browser's `required` cannot do: custom dropdowns, the entry list, matching passwords. */
    const findProblem = (role) => {
        if (!gender) return 'Please select your gender';
        if (!dateOfBirth) return 'Please select your date of birth';
        if (!NIC_PATTERN.test(idNumber.trim())) return 'Enter a valid NIC number: 9 digits followed by V or X, or 12 digits';
        if (!provinceId || !districtId) return 'Please select your province and district';
        if (role === 'PATIENT') {
            const incomplete = medicalEntries.findIndex((e) => !e.typeId || !e.name.trim());
            if (incomplete >= 0) {
                return `Allergy or condition point ${incomplete + 1}: choose a type and enter a name, or remove it`;
            }
        }
        if (role === 'DOCTOR') {
            if (!specialityId) return 'Please select your speciality';
            if (doctorHospitalIds.length === 0) return 'Please select the hospital(s) you work at';
        }
        if (role === 'ADMIN') {
            if (!adminHospitalId) return 'Please select your hospital';
            if (!hospitalRoleId) return 'Please select your role in the hospital';
        }
        if (!USERNAME_PATTERN.test(username.trim())) {
            return 'Please choose a valid username: 3-30 letters, numbers, "." or "_", starting and ending with a letter or number.';
        }
        if (password !== confirmPassword) return 'Passwords do not match';
        return null;
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        const role = selectedRole.toUpperCase(); // PATIENT | DOCTOR | ADMIN | PHARMACY

        const problem = findProblem(role);
        if (problem) {
            setError(problem);
            return;
        }

        setLoading(true);
        setError('');

        const registrationData = {
            role,
            username: username.trim(),
            email: email.trim(),
            password,
            firstName: firstName.trim(),
            lastName: lastName.trim(),
            legalFullName: fullName.trim(),
            phoneNumber: phone.trim(),
            gender: gender.toUpperCase(),
            dateOfBirth,
            nationalId: idNumber.trim(),
            residentialAddress: address.trim(),
            provinceId,
            districtId,
        };

        // Role-specific fields
        if (role === 'PATIENT') {
            Object.assign(registrationData, {
                weight: toNumberOrNull(weight),
                height: toNumberOrNull(height),
                bloodType: textOrNull(bloodType),
                medicalEntries: medicalEntries.map(({ kind, typeId, name }) => ({ kind, typeId, name: name.trim() })),
            });
        } else if (role === 'DOCTOR') {
            Object.assign(registrationData, {
                medicalLicenseId: doctorLicense.trim(),
                specialityId,
                hospitalIds: doctorHospitalIds,
                currentPosition: doctorPosition.trim(),
            });
        } else if (role === 'ADMIN') {
            Object.assign(registrationData, {
                hospitalId: adminHospitalId,
                staffId: adminStaffID.trim(),
                hospitalRoleId,
            });
        } else if (role === 'PHARMACY') {
            Object.assign(registrationData, {
                pharmacyName: pharmacyName.trim(),
                pharmacyLicenseNumber: pharmacyLicense.trim(),
            });
        }

        logger.user('Registration Attempt', { role });

        try {
            // Stores the sign-up as pending and e-mails a 6-digit code.
            const data = await apiFetch('/auth/register', { method: 'POST', body: registrationData, auth: false });
            logger.info('Registration', 'Verification code sent successfully');
            navigate('/verify-email', { state: { email: data.email, registrationId: data.registrationId, source: 'registration' } });
        } catch (err) {
            logger.error('Registration', 'Registration error', err);
            setError(err.message);
        } finally {
            setLoading(false);
        }
    };

    return (
        <AuthShell
            width="max-w-[46rem]"
            tabs={
                <>
                    <p className="eyebrow text-slate-500 mb-3">Select Role</p>
                    <RoleTabs roles={['Patient', 'Doctor', 'Admin', 'Pharmacy']} value={selectedRole} onChange={setSelectedRole} />
                </>
            }
        >
                        <AuthHeading title="Create your account">
                            Complete your healthcare profile to get started.
                        </AuthHeading>
                        {loadError && (
                            <div className="notice notice-error mb-6" role="alert">
                                <span className="material-symbols-outlined" aria-hidden="true">cloud_off</span>
                                {loadError}
                            </div>
                        )}
                        {error && (
                            <div ref={errorRef} className="notice notice-error mb-6" role="alert">
                                <span className="material-symbols-outlined" aria-hidden="true">error</span>
                                {error}
                            </div>
                        )}

                        {/* Registration Form */}
                        <form onSubmit={handleSubmit} className="space-y-6">
                            {/* Name Fields */}
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                <div>
                                    <label className="field-label" htmlFor="reg-first-name">First Name</label>
                                    <input
                                        className="field"
                                        id="reg-first-name"
                                        placeholder="John"
                                        type="text"
                                        maxLength={100}
                                        value={firstName}
                                        onChange={(e) => setFirstName(e.target.value)}
                                        required
                                    />
                                </div>
                                <div>
                                    <label className="field-label" htmlFor="reg-last-name">Last Name</label>
                                    <input
                                        className="field"
                                        id="reg-last-name"
                                        placeholder="Doe"
                                        type="text"
                                        maxLength={100}
                                        value={lastName}
                                        onChange={(e) => setLastName(e.target.value)}
                                        required
                                    />
                                </div>
                            </div>

                            {/* Full Legal Name */}
                            <div className="space-y-1">
                                <label className="field-label" htmlFor="reg-full-name">Full Legal Name</label>
                                <input
                                    className="field"
                                    id="reg-full-name"
                                    placeholder="Johnathan Quinton Doe"
                                    type="text"
                                    maxLength={200}
                                    value={fullName}
                                    onChange={(e) => setFullName(e.target.value)}
                                    required
                                />
                            </div>

                            {/* Email and Phone */}
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                <div>
                                    <label className="field-label" htmlFor="reg-email">Email Address</label>
                                    <input
                                        className="field"
                                        id="reg-email"
                                        placeholder="john@example.com"
                                        type="email"
                                        autoComplete="email"
                                        value={email}
                                        onChange={(e) => setEmail(e.target.value)}
                                        required
                                    />
                                </div>
                                <div>
                                    <label className="field-label" htmlFor="reg-phone">Phone Number</label>
                                    <input
                                        className="field"
                                        id="reg-phone"
                                        placeholder="+94 7X XXX XXXX"
                                        type="tel"
                                        autoComplete="tel"
                                        value={phone}
                                        onChange={(e) => setPhone(e.target.value)}
                                        required
                                    />
                                </div>
                            </div>

                            {/* Gender and DOB */}
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                <div>
                                    <Dropdown
                                        value={gender}
                                        onChange={setGender}
                                        label="Gender"
                                        placeholder="Select Gender"
                                        options={[
                                            { value: 'male', label: 'Male' },
                                            { value: 'female', label: 'Female' },
                                            { value: 'other', label: 'Other' }
                                        ]}
                                    />
                                </div>
                                <div>
                                    <DatePicker
                                        value={dateOfBirth}
                                        onChange={setDateOfBirth}
                                        label="Date of Birth"
                                    />
                                </div>
                            </div>

                            {/* National ID (stored encrypted) */}
                            <div className="space-y-1">
                                <label className="field-label" htmlFor="reg-nic">NIC Number</label>
                                <input
                                    className="field"
                                    id="reg-nic"
                                    placeholder="e.g. 199012345678 or 901234567V"
                                    type="text"
                                    autoComplete="off"
                                    maxLength={12}
                                    value={idNumber}
                                    onChange={(e) => setIdNumber(e.target.value.replace(/\s/g, ''))}
                                    aria-describedby="reg-nic-hint"
                                    aria-invalid={idNumber.length > 0 && !NIC_PATTERN.test(idNumber)}
                                    required
                                />
                                <p id="reg-nic-hint" className="mt-1.5 text-sm text-slate-500">
                                    12 digits, or 9 digits followed by V or X. It is stored encrypted.
                                </p>
                            </div>

                            {/* Address Field */}
                            <div className="space-y-1">
                                <label className="field-label" htmlFor="reg-address">
                                    {selectedRole === 'Pharmacy' ? 'Pharmacy Address' : 'Residential Address'}
                                </label>
                                <textarea
                                    className="field resize-none"
                                    id="reg-address"
                                    placeholder={selectedRole === 'Pharmacy' ? 'No. 123, Galle Road, Colombo 03' : 'No. 123, Main Street, Colombo'}
                                    rows="2"
                                    maxLength={300}
                                    value={address}
                                    onChange={(e) => setAddress(e.target.value)}
                                    required
                                ></textarea>
                            </div>

                            {/* Province and District */}
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 mt-4">
                                <div>
                                    <Dropdown
                                        value={provinceId}
                                        onChange={(id) => {
                                            setProvinceId(id);
                                            setDistrictId(''); // Reset district when province changes
                                        }}
                                        label="Province"
                                        placeholder={reference ? 'Select Province' : 'Loading…'}
                                        disabled={!reference}
                                        options={toOptions(provinces)}
                                    />
                                </div>
                                <div>
                                    <Dropdown
                                        value={districtId}
                                        onChange={setDistrictId}
                                        label="District"
                                        placeholder="Select District"
                                        disabled={!provinceId}
                                        options={districtOptions}
                                    />
                                </div>
                            </div>

                            {/* Patient Specific Fields */}
                            {selectedRole === 'Patient' && (
                                <div className="space-y-4">
                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                        <div className="space-y-1">
                                            <label className="field-label" htmlFor="reg-weight">Weight (kg)</label>
                                            <input
                                                className="field"
                                                id="reg-weight"
                                                placeholder="e.g. 70"
                                                type="number"
                                                min="0.1"
                                                max="500"
                                                step="0.1"
                                                value={weight}
                                                onChange={(e) => setWeight(e.target.value)}
                                            />
                                        </div>
                                        <div className="space-y-1">
                                            <label className="field-label" htmlFor="reg-height">Height (cm)</label>
                                            <input
                                                className="field"
                                                id="reg-height"
                                                placeholder="e.g. 175"
                                                type="number"
                                                min="1"
                                                max="300"
                                                step="0.1"
                                                value={height}
                                                onChange={(e) => setHeight(e.target.value)}
                                            />
                                        </div>
                                    </div>
                                    <div className="space-y-1">
                                        <Dropdown
                                            value={bloodType}
                                            onChange={setBloodType}
                                            label="Blood Type"
                                            placeholder="Select Blood Type"
                                            options={(reference?.bloodTypes ?? BLOOD_TYPES).map((t) => ({ value: t, label: t }))}
                                        />
                                    </div>
                                    <MedicalEntriesEditor
                                        entries={medicalEntries}
                                        onChange={setMedicalEntries}
                                        allergyTypes={allergyTypes}
                                        conditionTypes={conditionTypes}
                                    />
                                </div>
                            )}

                            {/* Doctor Specific Fields */}
                            {selectedRole === 'Doctor' && (
                                <div className="space-y-4">
                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                        <div>
                                            <label className="field-label" htmlFor="reg-license">Medical License ID</label>
                                            <input
                                                className="field"
                                                id="reg-license"
                                                placeholder="e.g. SLMC-12345"
                                                type="text"
                                                maxLength={50}
                                                value={doctorLicense}
                                                onChange={(e) => setDoctorLicense(e.target.value)}
                                                required
                                            />
                                        </div>
                                        <div>
                                            <Dropdown
                                                value={specialityId}
                                                onChange={setSpecialityId}
                                                label="Speciality"
                                                placeholder="Select Speciality"
                                                searchable={true}
                                                options={toOptions(reference?.specialities)}
                                            />
                                        </div>
                                    </div>
                                    <div>
                                        <label className="field-label" htmlFor="reg-position">Current Position</label>
                                        <input
                                            className="field"
                                            id="reg-position"
                                            placeholder="e.g. Senior Consultant"
                                            type="text"
                                            maxLength={100}
                                            value={doctorPosition}
                                            onChange={(e) => setDoctorPosition(e.target.value)}
                                            required
                                        />
                                    </div>
                                    <div className="space-y-2">
                                        <Dropdown
                                            value={doctorHospitalIds}
                                            onChange={setDoctorHospitalIds}
                                            label="Hospitals You Work At (select all that apply)"
                                            placeholder="Select Hospitals"
                                            multiple={true}
                                            searchable={true}
                                            options={hospitals}
                                        />
                                        {doctorHospitalIds.length > 0 && (
                                            <ul className="flex flex-wrap gap-2" aria-label="Selected hospitals">
                                                {doctorHospitalIds.map((id) => (
                                                    <li key={id} className="inline-flex items-center gap-1 pl-3 pr-1 py-1 rounded-full bg-accent text-navy text-sm font-bold">
                                                        {hospitalName(id)}
                                                        <button
                                                            type="button"
                                                            className="w-7 h-7 flex items-center justify-center rounded-full hover:bg-white"
                                                            onClick={() => setDoctorHospitalIds(doctorHospitalIds.filter((h) => h !== id))}
                                                            aria-label={`Remove ${hospitalName(id)}`}
                                                        >
                                                            <span className="material-symbols-outlined text-[18px]" aria-hidden="true">close</span>
                                                        </button>
                                                    </li>
                                                ))}
                                            </ul>
                                        )}
                                    </div>
                                </div>
                            )}

                            {/* Admin (hospital staff) Specific Fields */}
                            {selectedRole === 'Admin' && (
                                <div className="space-y-4">
                                    <div className="space-y-1">
                                        <Dropdown
                                            value={adminHospitalId}
                                            onChange={setAdminHospitalId}
                                            label="Hospital"
                                            placeholder="Select Hospital"
                                            searchable={true}
                                            options={hospitals}
                                        />
                                    </div>
                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                        <div>
                                            <label className="field-label" htmlFor="reg-staff-id">Staff ID</label>
                                            <input
                                                className="field"
                                                id="reg-staff-id"
                                                placeholder="e.g. STF-98765"
                                                type="text"
                                                maxLength={50}
                                                value={adminStaffID}
                                                onChange={(e) => setAdminStaffID(e.target.value)}
                                                required
                                            />
                                        </div>
                                        <div>
                                            <Dropdown
                                                value={hospitalRoleId}
                                                onChange={setHospitalRoleId}
                                                label="Role in Hospital"
                                                placeholder="Select Role"
                                                options={toOptions(reference?.hospitalRoles)}
                                            />
                                        </div>
                                    </div>
                                </div>
                            )}

                            {/* Pharmacy Specific Fields */}
                            {selectedRole === 'Pharmacy' && (
                                <div className="space-y-4">
                                    <div className="space-y-1">
                                        <label className="field-label" htmlFor="reg-pharmacy-name">Pharmacy Name</label>
                                        <input
                                            className="field"
                                            id="reg-pharmacy-name"
                                            placeholder="City Pharma (Pvt) Ltd"
                                            type="text"
                                            maxLength={150}
                                            value={pharmacyName}
                                            onChange={(e) => setPharmacyName(e.target.value)}
                                            required
                                        />
                                    </div>
                                    <div className="space-y-1">
                                        <label className="field-label" htmlFor="reg-pharmacy-license">Pharmacy License ID</label>
                                        <input
                                            className="field"
                                            id="reg-pharmacy-license"
                                            placeholder="e.g. PHAR-54321"
                                            type="text"
                                            maxLength={50}
                                            value={pharmacyLicense}
                                            onChange={(e) => setPharmacyLicense(e.target.value)}
                                            required
                                        />
                                    </div>
                                </div>
                            )}

                            {/* Account credentials: username, then password */}
                            <div className="pt-2">
                                <p className="eyebrow text-slate-500 mb-3">Account Login</p>
                                <label className="field-label" htmlFor="reg-username">Username</label>
                                <div className="relative">
                                    <span className="absolute left-4 top-1/2 -translate-y-1/2 text-slate-400 font-semibold" aria-hidden="true">@</span>
                                    <input
                                        className="field pl-9"
                                        id="reg-username"
                                        placeholder="e.g. nimal.perera"
                                        type="text"
                                        autoComplete="username"
                                        autoCapitalize="none"
                                        spellCheck="false"
                                        maxLength={30}
                                        value={username}
                                        onChange={(e) => setUsername(e.target.value.replace(/\s/g, ''))}
                                        aria-describedby="reg-username-hint"
                                        aria-invalid={username.length > 0 && !USERNAME_PATTERN.test(username)}
                                        required
                                    />
                                </div>
                                {username.length > 0 && !USERNAME_PATTERN.test(username) ? (
                                    <p id="reg-username-hint" className="mt-1.5 text-sm font-bold text-danger flex items-center gap-1" role="status">
                                        <span className="material-symbols-outlined text-[16px]" aria-hidden="true">error</span>
                                        3-30 characters: letters, numbers, &quot;.&quot; or &quot;_&quot;, starting and ending with a letter or number.
                                    </p>
                                ) : (
                                    <p id="reg-username-hint" className="mt-1.5 text-sm text-slate-500">
                                        You can log in with this username or your email address. It must be unique.
                                    </p>
                                )}
                            </div>

                            {/* Password Fields */}
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                <div>
                                    <label className="field-label" htmlFor="reg-password">Password</label>
                                    <input
                                        className="field"
                                        id="reg-password"
                                        type="password"
                                        autoComplete="new-password"
                                        placeholder="••••••••"
                                        value={password}
                                        onChange={(e) => setPassword(e.target.value)}
                                        required
                                    />
                                </div>
                                <div>
                                    <label className="field-label" htmlFor="reg-confirm-password">Confirm Password</label>
                                    <input
                                        className="field"
                                        id="reg-confirm-password"
                                        type="password"
                                        autoComplete="new-password"
                                        placeholder="••••••••"
                                        value={confirmPassword}
                                        onChange={(e) => setConfirmPassword(e.target.value)}
                                        aria-invalid={confirmPassword.length > 0 && confirmPassword !== password}
                                        required
                                    />
                                    {confirmPassword.length > 0 && (
                                        confirmPassword === password ? (
                                            <p className="mt-1.5 text-sm font-bold text-electric-blue flex items-center gap-1">
                                                <span className="material-symbols-outlined text-[16px]" aria-hidden="true">check_circle</span>
                                                Passwords match
                                            </p>
                                        ) : (
                                            <p className="mt-1.5 text-sm font-bold text-danger flex items-center gap-1" role="status">
                                                <span className="material-symbols-outlined text-[16px]" aria-hidden="true">error</span>
                                                Passwords don&apos;t match yet
                                            </p>
                                        )
                                    )}
                                </div>
                            </div>

                            {/* Requirements Checklist */}
                            <div className="bg-paper p-4 rounded-xl border border-slate-200 space-y-2">
                                <p className="text-[0.9375rem] font-bold text-ink">Password Requirements:</p>
                                <div className="grid grid-cols-2 gap-2">
                                    <div className={`flex items-center gap-2 text-sm ${passwordValidations.length ? 'text-navy font-bold' : 'text-slate-600'}`}>
                                        {passwordValidations.length ? (
                                            <span className="material-symbols-outlined text-[18px] text-electric-blue">check_circle</span>
                                        ) : (
                                            <span className="material-symbols-outlined text-[18px] text-slate-400">radio_button_unchecked</span>
                                        )}
                                        At least 8 characters
                                    </div>
                                    <div className={`flex items-center gap-2 text-sm ${passwordValidations.special ? 'text-navy font-bold' : 'text-slate-600'}`}>
                                        {passwordValidations.special ? (
                                            <span className="material-symbols-outlined text-[18px] text-electric-blue">check_circle</span>
                                        ) : (
                                            <span className="material-symbols-outlined text-[18px] text-slate-400">radio_button_unchecked</span>
                                        )}
                                        One special character
                                    </div>
                                    <div className={`flex items-center gap-2 text-sm ${passwordValidations.uppercase ? 'text-navy font-bold' : 'text-slate-600'}`}>
                                        {passwordValidations.uppercase ? (
                                            <span className="material-symbols-outlined text-[18px] text-electric-blue">check_circle</span>
                                        ) : (
                                            <span className="material-symbols-outlined text-[18px] text-slate-400">radio_button_unchecked</span>
                                        )}
                                        One uppercase letter
                                    </div>
                                    <div className={`flex items-center gap-2 text-sm ${passwordValidations.number ? 'text-navy font-bold' : 'text-slate-600'}`}>
                                        {passwordValidations.number ? (
                                            <span className="material-symbols-outlined text-[18px] text-electric-blue">check_circle</span>
                                        ) : (
                                            <span className="material-symbols-outlined text-[18px] text-slate-400">radio_button_unchecked</span>
                                        )}
                                        One number
                                    </div>
                                </div>
                            </div>

                            {/* Submit Button */}
                            <button
                                className="btn btn-primary btn-lg w-full"
                                type="submit"
                                disabled={loading}
                            >
                                <span>{loading ? 'Creating Account...' : 'Register Account'}</span>
                                {loading && (
                                    <span className="spinner" aria-hidden="true"></span>
                                )}
                            </button>

                            {/* Login Link */}
                            <p className="pt-6 border-t border-slate-200 text-slate-600">
                                Already have an account?{' '}
                                <Link to="/login" className="font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary">Log in</Link>
                            </p>
                        </form>
        </AuthShell>
    );
}
