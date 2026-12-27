import React, { useState, useRef, useEffect } from 'react';

/** minYear: earliest year offered (default 1920, as on the registration page). */
export default function DatePicker({ value, onChange, label, minYear = 1920 }) {
    const [isOpen, setIsOpen] = useState(false);
    const [view, setView] = useState('days'); // 'days', 'months', 'years'
    const [currentMonth, setCurrentMonth] = useState(value ? new Date(value) : new Date());
    const [yearInput, setYearInput] = useState(currentMonth.getFullYear().toString());
    const containerRef = useRef(null);

    const years = Array.from({ length: new Date().getFullYear() - minYear + 1 }, (_, i) => minYear + i).reverse();
    const months = [
        'January', 'February', 'March', 'April', 'May', 'June',
        'July', 'August', 'September', 'October', 'November', 'December'
    ];

    const daysInMonth = (date) => new Date(date.getFullYear(), date.getMonth() + 1, 0).getDate();
    const firstDayOfMonth = (date) => new Date(date.getFullYear(), date.getMonth(), 1).getDay();

    const handlePrevMonth = () => {
        const prev = new Date(currentMonth.getFullYear(), currentMonth.getMonth() - 1);
        setCurrentMonth(prev);
        setYearInput(prev.getFullYear().toString());
    };

    const handleNextMonth = () => {
        const next = new Date(currentMonth.getFullYear(), currentMonth.getMonth() + 1);
        setCurrentMonth(next);
        setYearInput(next.getFullYear().toString());
    };

    const handleDayClick = (day) => {
        const year = currentMonth.getFullYear();
        const month = String(currentMonth.getMonth() + 1).padStart(2, '0');
        const formattedDay = String(day).padStart(2, '0');
        const formattedDate = `${year}-${month}-${formattedDay}`;
        onChange(formattedDate);
        setIsOpen(false);
    };

    const handleMonthSelect = (monthIndex) => {
        setCurrentMonth(new Date(currentMonth.getFullYear(), monthIndex));
        setView('days');
    };

    const handleYearSelect = (year) => {
        setCurrentMonth(new Date(year, currentMonth.getMonth()));
        setYearInput(year.toString());
        setView('days');
    };

    const handleClickOutside = (e) => {
        if (containerRef.current && !containerRef.current.contains(e.target)) {
            setIsOpen(false);
            setView('days');
        }
    };

    useEffect(() => {
        document.addEventListener('mousedown', handleClickOutside);
        return () => document.removeEventListener('mousedown', handleClickOutside);
    }, []);

    const days = [];
    for (let i = 0; i < firstDayOfMonth(currentMonth); i++) days.push(null);
    for (let i = 1; i <= daysInMonth(currentMonth); i++) days.push(i);

    const displayDate = value ? new Date(value).toLocaleDateString('en-US', { year: 'numeric', month: 'long', day: 'numeric' }) : 'Select Date';

    return (
        <div ref={containerRef} className="space-y-1 relative">
            {label && <span className="field-label">{label}</span>}

            <button
                type="button"
                onClick={() => setIsOpen(!isOpen)}
                aria-haspopup="dialog"
                aria-expanded={isOpen}
                aria-label={label ? `${label}: ${displayDate}` : undefined}
                className="field flex items-center justify-between text-left"
            >
                <span className={value ? 'text-ink' : 'text-slate-400'}>{displayDate}</span>
                <span className="material-symbols-outlined text-slate-500" aria-hidden="true">calendar_month</span>
            </button>

            {isOpen && (
                <div className="absolute top-full left-0 mt-2 bg-white rounded-xl shadow-[var(--shadow-lift)] p-4 z-50 w-80 max-w-[calc(100vw-2.5rem)] border border-slate-200 animate-fade-in-down">
                    {/* Header */}
                    <div className="flex items-center justify-between mb-4">
                        <button
                            type="button"
                            onClick={handlePrevMonth}
                            aria-label="Previous month"
                            className={`p-2 hover:bg-slate-100 rounded-lg transition-colors ${view !== 'days' ? 'invisible' : ''}`}
                        >
                            <span className="material-symbols-outlined" aria-hidden="true">chevron_left</span>
                        </button>

                        <div className="flex gap-1">
                            <button
                                type="button"
                                onClick={() => setView(view === 'months' ? 'days' : 'months')}
                                className="font-bold text-slate-800 hover:text-electric-blue transition-colors px-1 rounded hover:bg-slate-50"
                            >
                                {currentMonth.toLocaleDateString('en-US', { month: 'long' })}
                            </button>
                            {view === 'years' ? (
                                <input
                                    type="text"
                                    value={yearInput}
                                    onChange={(e) => {
                                        const val = e.target.value.replace(/\D/g, '').slice(0, 4);
                                        setYearInput(val);
                                        if (val.length === 4) {
                                            const year = parseInt(val);
                                            if (year >= 1900 && year <= 2100) {
                                                setCurrentMonth(new Date(year, currentMonth.getMonth()));
                                            }
                                        }
                                    }}
                                    onBlur={() => {
                                        if (yearInput.length < 4) {
                                            setYearInput(currentMonth.getFullYear().toString());
                                        }
                                    }}
                                    className="w-16 font-bold text-slate-800 border-b-2 border-primary outline-none text-center bg-transparent"
                                    autoFocus
                                />
                            ) : (
                                <button
                                    type="button"
                                    onClick={() => setView(view === 'years' ? 'days' : 'years')}
                                    className="font-bold text-slate-800 hover:text-electric-blue transition-colors px-1 rounded hover:bg-slate-50"
                                >
                                    {currentMonth.getFullYear()}
                                </button>
                            )}
                        </div>

                        <button
                            type="button"
                            onClick={handleNextMonth}
                            aria-label="Next month"
                            className={`p-2 hover:bg-slate-100 rounded-lg transition-colors ${view !== 'days' ? 'invisible' : ''}`}
                        >
                            <span className="material-symbols-outlined" aria-hidden="true">chevron_right</span>
                        </button>
                    </div>

                    {/* Views */}
                    {view === 'days' && (
                        <>
                            <div className="grid grid-cols-7 gap-1 mb-2">
                                {['S', 'M', 'T', 'W', 'T', 'F', 'S'].map((day, i) => (
                                    <div key={i} className="text-center text-xs font-bold text-slate-500 py-1">
                                        {day}
                                    </div>
                                ))}
                            </div>
                            <div className="grid grid-cols-7 gap-1">
                                {days.map((day, index) => (
                                    <button
                                        key={index}
                                        type="button"
                                        onClick={() => day && handleDayClick(day)}
                                        disabled={!day}
                                        className={`aspect-square rounded-lg font-semibold transition-all text-xs
                                            ${!day ? 'invisible' : ''}
                                            ${value && new Date(value).getDate() === day && new Date(value).getMonth() === currentMonth.getMonth() && new Date(value).getFullYear() === currentMonth.getFullYear() ? 'bg-electric-blue text-white' : 'hover:bg-accent text-slate-700'}`}
                                    >
                                        {day}
                                    </button>
                                ))}
                            </div>
                        </>
                    )}

                    {view === 'months' && (
                        <div className="grid grid-cols-3 gap-2">
                            {months.map((month, index) => (
                                <button
                                    key={month}
                                    type="button"
                                    onClick={() => handleMonthSelect(index)}
                                    className={`py-3 text-xs font-bold rounded-lg transition-all
                                        ${currentMonth.getMonth() === index ? 'bg-electric-blue text-white' : 'hover:bg-slate-100 text-slate-600'}`}
                                >
                                    {month.slice(0, 3)}
                                </button>
                            ))}
                        </div>
                    )}

                    {view === 'years' && (
                        <div className="grid grid-cols-4 gap-2 h-48 overflow-y-auto pr-1 customize-scrollbar">
                            {years.map(year => (
                                <button
                                    key={year}
                                    type="button"
                                    onClick={() => handleYearSelect(year)}
                                    className={`py-2 text-xs font-bold rounded-lg transition-all
                                        ${currentMonth.getFullYear() === year ? 'bg-electric-blue text-white' : 'hover:bg-slate-100 text-slate-600'}`}
                                >
                                    {year}
                                </button>
                            ))}
                        </div>
                    )}

                    <div className="mt-4 pt-4 border-t border-slate-100 flex gap-2">
                        <button
                            type="button"
                            onClick={() => {
                                const today = new Date();
                                setCurrentMonth(today);
                                setView('days');
                            }}
                            className="flex-1 text-sm font-bold text-electric-blue hover:underline underline-offset-4"
                        >
                            Reset to Today
                        </button>
                    </div>
                </div>
            )}
        </div>
    );
}
