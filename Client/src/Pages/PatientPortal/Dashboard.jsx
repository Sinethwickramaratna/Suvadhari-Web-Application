import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import logger from '../../utils/logger';
import { apiFetch } from '../../api/http';
import { useAuth } from '../../auth/AuthContext';
import PortalLayout from '../../components/PatientPortal/PortalLayout';

// Full class names so Tailwind can detect them at build time
const CARD_COLORS = {
    blue: 'bg-blue-50 text-blue-600',
    amber: 'bg-amber-50 text-amber-600',
    green: 'bg-emerald-50 text-emerald-600',
    purple: 'bg-purple-50 text-purple-600',
};

const PatientDashboard = () => {
    // RequireRole guarantees a signed-in PATIENT here.
    const { user } = useAuth();
    const [healthData, setHealthData] = useState(null);
    const [isLoading, setIsLoading] = useState(true);

    useEffect(() => {
        let cancelled = false;
        const fetchHealthData = async () => {
            logger.info('Dashboard', 'Fetching health data', { profileId: user.profileId });
            try {
                const data = await apiFetch('/patient/dashboard');
                if (!cancelled) setHealthData(data.patient);
            } catch (err) {
                logger.error('Dashboard', 'Error fetching health data', err);
            } finally {
                if (!cancelled) setIsLoading(false);
            }
        };

        fetchHealthData();
        return () => {
            cancelled = true;
        };
    }, [user.profileId]);

    return (
        <PortalLayout user={user} healthData={healthData}>
                    {/* Welcome Section */}
                    <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
                        <div>
                            <h1 className="text-3xl sm:text-4xl lg:text-[2.75rem] text-ink">
                                Welcome, {healthData?.name || user.username}!
                            </h1>
                            <ul className="flex flex-wrap gap-2 mt-3" aria-label="Your profile summary">
                                {[
                                    { label: 'Age', value: healthData?.age },
                                    { label: 'Blood', value: healthData?.bloodType },
                                    { label: 'Weight', value: healthData?.weight && `${healthData.weight} kg` },
                                    { label: 'Height', value: healthData?.height && `${healthData.height} cm` },
                                ].map((item) => (
                                    <li key={item.label} className="px-3 py-1 rounded-full bg-white border border-slate-200 text-[0.9375rem] text-slate-600">
                                        {item.label}: <span className="font-bold text-ink">{isLoading ? '…' : (item.value || '--')}</span>
                                    </li>
                                ))}
                            </ul>
                        </div>
                        <div className="flex gap-2">
                            <button type="button" className="btn btn-primary w-full md:w-auto">
                                <span className="material-symbols-outlined text-lg" aria-hidden="true">add</span> New Appointment
                            </button>
                        </div>
                    </div>

                    {/* Quick Action Cards */}
                    <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4" data-stagger="up" data-stagger-step="90">
                        {[
                            { icon: 'description', label: 'Medical Records', value: '8', sub: 'Total documents stored', color: 'blue', link: '#' },
                            { icon: 'pending_actions', label: 'Pending Requests', value: '3', sub: 'Requiring attention', color: 'amber', link: '#' },
                            { icon: 'family_history', label: 'Family History', value: 'Updated', sub: '2 days ago', color: 'green', link: '/family-members' },
                            { icon: 'person_search', label: 'Doctor Access', value: '4', sub: 'Verified practitioners', color: 'purple', link: '#' }
                        ].map((card) => {
                            const content = (
                                <>
                                    <div className={`w-11 h-11 rounded-lg ${CARD_COLORS[card.color]} flex items-center justify-center mb-4 transition-transform duration-500 ease-[cubic-bezier(0.34,1.56,0.64,1)] group-hover:scale-110 group-hover:-rotate-6`}>
                                        <span className="material-symbols-outlined" aria-hidden="true">{card.icon}</span>
                                    </div>
                                    <h2 className="font-sans text-base font-bold text-slate-600 tracking-normal">{card.label}</h2>
                                    <p className={`font-display font-medium text-ink leading-none mt-1.5 ${card.value === 'Updated' ? 'text-2xl' : 'text-[2.5rem]'}`}>{card.value}</p>
                                    <p className="text-sm text-slate-500 mt-1.5">{card.sub}</p>
                                </>
                            );
                            const cardClass = 'group block panel hover-lift p-5 sm:p-6';
                            return card.link !== '#' ? (
                                <Link key={card.label} to={card.link} className={`${cardClass} hover:border-primary`}>
                                    {content}
                                </Link>
                            ) : (
                                <div key={card.label} className={cardClass}>{content}</div>
                            );
                        })}
                    </div>

                    <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 lg:gap-8">
                        {/* Left & Center Column */}
                        <div className="lg:col-span-2 space-y-8">
                            {/* Health Summary */}
                            <div className="panel p-5 sm:p-7">
                                <div className="flex items-center justify-between mb-6">
                                    <h2 className="text-2xl text-ink flex items-center gap-2">
                                        <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">analytics</span>
                                        My Health Summary
                                    </h2>
                                    <button type="button" className="btn btn-quiet !min-h-0 !py-1.5 !px-3 text-[0.9375rem]">View All Trends</button>
                                </div>
                                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                                    <div className="space-y-4">
                                        <h3 className="font-sans text-[0.9375rem] font-bold text-slate-600 tracking-normal">Allergies &amp; Conditions</h3>
                                        {healthData?.medicalEntries?.length > 0 ? (
                                            <ul className="flex flex-wrap gap-2">
                                                {healthData.medicalEntries.map((entry) => (
                                                    <li
                                                        key={entry.entryId}
                                                        className={`chip ${entry.kind === 'ALLERGY' ? '!bg-danger-soft !text-danger' : '!bg-amber-100 !text-amber-800'}`}
                                                        title={entry.typeName}
                                                    >
                                                        <span className="sr-only">{entry.kind === 'ALLERGY' ? 'Allergy: ' : 'Condition: '}</span>
                                                        {entry.name}
                                                    </li>
                                                ))}
                                            </ul>
                                        ) : (
                                            <p className="text-sm text-slate-500">{isLoading ? 'Loading…' : 'None recorded'}</p>
                                        )}
                                        <div className="p-4 bg-paper rounded-xl border-l-4 border-primary">
                                            <p className="text-sm text-slate-500">Last Visit</p>
                                            <p className="font-bold mt-0.5">Oct 14, 2023 with Dr. Perera</p>
                                        </div>
                                    </div>
                                    <div className="space-y-3">
                                        <h3 className="font-sans text-[0.9375rem] font-bold text-slate-600 tracking-normal">Latest Vital Stats</h3>
                                        <div className="space-y-2">
                                            {[
                                                { label: 'Blood Type', value: healthData?.bloodType || '--', color: 'text-danger', icon: 'bloodtype' },
                                                { label: 'Current Weight', value: healthData?.weight ? `${healthData.weight} kg` : '--', color: 'text-primary', icon: 'monitor_weight' },
                                                { label: 'Current Height', value: healthData?.height ? `${healthData.height} cm` : '--', color: 'text-ink', icon: 'height' }
                                            ].map((res, i) => (
                                                <div key={i} className="flex items-center justify-between py-3 border-b border-slate-200 last:border-b-0">
                                                    <div className="flex items-center gap-2">
                                                        <span className={`material-symbols-outlined text-xl ${res.color}`} aria-hidden="true">{res.icon}</span>
                                                        <span className="text-slate-600">{res.label}</span>
                                                    </div>
                                                    <span className={`font-display font-medium text-xl ${res.color}`}>{res.value}</span>
                                                </div>
                                            ))}
                                        </div>
                                    </div>
                                </div>
                            </div>

                            {/* Medical Records Table */}
                            <div className="panel p-5 sm:p-7">
                                <div className="flex items-center justify-between mb-6">
                                    <h2 className="text-2xl text-ink">Recent Medical Records</h2>
                                    <button type="button" className="w-10 h-10 flex items-center justify-center hover:bg-accent hover:text-electric-blue rounded-lg text-slate-600" aria-label="Filter records">
                                        <span className="material-symbols-outlined" aria-hidden="true">filter_list</span>
                                    </button>
                                </div>
                                <div className="overflow-x-auto">
                                    <table className="w-full text-left min-w-[520px]">
                                        <thead>
                                            <tr className="text-slate-600 text-sm font-bold border-b-2 border-ink">
                                                <th className="px-4 py-4">Record Name</th>
                                                <th className="px-4 py-4">Date</th>
                                                <th className="px-4 py-4">Doctor</th>
                                                <th className="px-4 py-4 text-right">Action</th>
                                            </tr>
                                        </thead>
                                        <tbody className="divide-y divide-slate-200">
                                            {[
                                                { name: 'Annual Lab Report 2023', date: 'Oct 28, 2023', doctor: 'Dr. Kamal Perera', icon: 'lab_profile', iconColor: 'text-primary' },
                                                { name: 'Diabetes Follow-Up', date: 'Oct 15, 2023', doctor: 'Dr. Nirmal Jayasundara', icon: 'medical_information', iconColor: 'text-[#B07F00]' },
                                                { name: 'Blood Test Result', date: 'Sep 30, 2023', doctor: 'General Lab Center', icon: 'bloodtype', iconColor: 'text-danger' }
                                            ].map((record, i) => (
                                                <tr key={i} className="hover:bg-paper transition-colors">
                                                    <td className="px-4 py-4">
                                                        <div className="flex items-center gap-3">
                                                            <span className={`material-symbols-outlined ${record.iconColor}`} aria-hidden="true">{record.icon}</span>
                                                            <span className="font-bold text-ink">{record.name}</span>
                                                        </div>
                                                    </td>
                                                    <td className="px-4 py-4 text-slate-600 whitespace-nowrap">{record.date}</td>
                                                    <td className="px-4 py-4 text-slate-700">{record.doctor}</td>
                                                    <td className="px-4 py-4 text-right">
                                                        <button type="button" className="btn btn-secondary !min-h-0 !py-1.5 !px-4 text-sm">View</button>
                                                    </td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </table>
                                </div>
                                <div className="mt-6">
                                    <button type="button" className="font-bold text-electric-blue underline decoration-primary/30 underline-offset-4 hover:decoration-primary">View All Medical Records</button>
                                </div>
                            </div>
                        </div>

                        {/* Right Column */}
                        <div className="space-y-8">
                            <div className="panel p-5 sm:p-7">
                                <h2 className="text-2xl text-ink mb-4 flex items-center gap-2">
                                    <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">notifications_active</span>
                                    Notifications
                                </h2>
                                <div className="ruled">
                                    <div className="flex gap-4 pb-5">
                                        <div className="w-10 h-10 shrink-0 rounded-full bg-amber-100 flex items-center justify-center">
                                            <span className="material-symbols-outlined text-amber-800" aria-hidden="true">person_add</span>
                                        </div>
                                        <div>
                                            <p className="font-bold text-ink">Dr. Kamal Perera requested access</p>
                                            <p className="text-[0.9375rem] text-slate-600 mt-0.5">Requested access to your latest HbA1c lab reports.</p>
                                            <div className="flex gap-2 mt-3">
                                                <button type="button" className="btn btn-primary !min-h-0 !py-2 !px-4 text-sm">Approve</button>
                                                <button type="button" className="btn btn-secondary !min-h-0 !py-2 !px-4 text-sm">Deny</button>
                                            </div>
                                        </div>
                                    </div>
                                    <div className="flex gap-4 py-5 last:pb-0">
                                        <div className="w-10 h-10 shrink-0 rounded-full bg-accent flex items-center justify-center">
                                            <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">verified</span>
                                        </div>
                                        <div>
                                            <p className="font-bold text-ink">Approval successful</p>
                                            <p className="text-[0.9375rem] text-slate-600 mt-0.5">Dr. Nirmal Jayasundara authorized to view your profile.</p>
                                            <span className="text-sm text-slate-500 mt-1 block">2 hours ago</span>
                                        </div>
                                    </div>
                                    <div className="flex gap-4 py-5 last:pb-0">
                                        <div className="w-10 h-10 shrink-0 rounded-full bg-accent flex items-center justify-center">
                                            <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">medication_liquid</span>
                                        </div>
                                        <div>
                                            <p className="font-bold text-ink">Prescription Ready</p>
                                            <p className="text-[0.9375rem] text-slate-600 mt-0.5">Metformin 500mg ready at City Pharmacy.</p>
                                            <span className="text-sm text-slate-500 mt-1 block">Yesterday</span>
                                        </div>
                                    </div>
                                </div>
                                <button type="button" className="btn btn-quiet w-full mt-6 !text-slate-600 hover:!text-ink">
                                    Clear History
                                </button>
                            </div>
                        </div>
                    </div>
        </PortalLayout>
    );
};

export default PatientDashboard;
