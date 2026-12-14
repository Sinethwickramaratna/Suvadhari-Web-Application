import React, { useState, useRef, useEffect } from 'react';

export default function Dropdown({ value, onChange, label, options, placeholder = "Select an option", disabled = false, searchable = false, multiple = false }) {
    const [isOpen, setIsOpen] = useState(false);
    const [searchTerm, setSearchTerm] = useState('');
    const containerRef = useRef(null);

    const handleClickOutside = (e) => {
        if (containerRef.current && !containerRef.current.contains(e.target)) {
            setIsOpen(false);
            setSearchTerm('');
        }
    };

    useEffect(() => {
        document.addEventListener('mousedown', handleClickOutside);
        return () => document.removeEventListener('mousedown', handleClickOutside);
    }, []);

    const filteredOptions = searchable
        ? options.filter(opt => opt.label.toLowerCase().includes(searchTerm.toLowerCase()))
        : options;

    const handleSelect = (optionValue) => {
        if (multiple) {
            const newValue = value.includes(optionValue)
                ? value.filter(v => v !== optionValue)
                : [...value, optionValue];
            onChange(newValue);
        } else {
            onChange(optionValue);
            setIsOpen(false);
            setSearchTerm('');
        }
    };

    const getSelectedLabel = () => {
        if (multiple) {
            if (!value || value.length === 0) return placeholder;
            if (value.length === 1) return options.find(opt => opt.value === value[0])?.label || placeholder;
            return `${value.length} selected`;
        }
        return options.find(opt => opt.value === value)?.label || placeholder;
    };

    const isSelected = (optionValue) => {
        if (multiple) return value?.includes(optionValue);
        return value === optionValue;
    };

    return (
        <div ref={containerRef} className={`space-y-1 relative ${disabled ? 'opacity-60 pointer-events-none cursor-not-allowed' : ''}`}>
            {label && <span className="field-label">{label}</span>}

            <button
                type="button"
                onClick={() => setIsOpen(!isOpen)}
                aria-haspopup="listbox"
                aria-expanded={isOpen}
                aria-label={label ? `${label}: ${getSelectedLabel()}` : undefined}
                className="field flex items-center justify-between text-left"
            >
                <span className={(multiple ? value?.length > 0 : value) ? 'text-ink' : 'text-slate-400'}>
                    {getSelectedLabel()}
                </span>
                <span className={`material-symbols-outlined text-slate-500 transition-transform ${isOpen ? 'rotate-180' : ''}`} aria-hidden="true">expand_more</span>
            </button>

            {isOpen && (
                <div className="absolute top-full left-0 mt-2 bg-white rounded-xl shadow-[var(--shadow-lift)] border border-slate-200 z-50 w-full max-h-64 overflow-hidden flex flex-col animate-fade-in-down">
                    {searchable && (
                        <div className="p-2 border-b border-slate-100">
                            <input
                                type="text"
                                className="field !min-h-0 !py-2 text-sm"
                                placeholder="Search..."
                                value={searchTerm}
                                onChange={(e) => setSearchTerm(e.target.value)}
                                onClick={(e) => e.stopPropagation()}
                            />
                        </div>
                    )}
                    <div className="overflow-y-auto max-h-48">
                        {filteredOptions.length > 0 ? (
                            filteredOptions.map((option) => (
                                <button
                                    key={option.value}
                                    type="button"
                                    onClick={() => handleSelect(option.value)}
                                    className={`w-full px-4 py-3 text-left transition-all flex items-center gap-3 border-b border-slate-50 last:border-b-0 hover:bg-accent/60
                                        ${isSelected(option.value) ? 'bg-accent text-navy font-bold' : 'text-slate-700 hover:text-ink'}
                                    `}
                                >
                                    {isSelected(option.value) ? (
                                        <span className="material-symbols-outlined text-electric-blue" aria-hidden="true">check</span>
                                    ) : (
                                        multiple && <div className="w-6 h-6 border-2 border-slate-300 rounded" aria-hidden="true"></div>
                                    )}
                                    <span className={(!isSelected(option.value) && !multiple) ? 'ml-8' : ''}>{option.label}</span>
                                </button>
                            ))
                        ) : (
                            <div className="px-4 py-3 text-slate-500 text-sm">No results found</div>
                        )}
                    </div>
                </div>
            )}
        </div>
    );
}
