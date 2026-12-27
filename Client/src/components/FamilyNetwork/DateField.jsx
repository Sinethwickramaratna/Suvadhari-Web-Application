import React from 'react';
import DatePicker from '../DatePicker';

/** The registration page's date picker, plus "Clear" for optional dates. Value: 'YYYY-MM-DD' or ''. */
export default function DateField({ label, value, onChange, minYear = 1880 }) {
    return (
        <div>
            <DatePicker label={label} value={value || null} onChange={onChange} minYear={minYear} />
            {value && (
                <button type="button" className="text-sm font-semibold text-electric-blue hover:underline underline-offset-4 mt-1"
                    onClick={() => onChange('')}>
                    Clear date
                </button>
            )}
        </div>
    );
}
