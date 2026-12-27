import React, { useCallback, useRef, useState } from 'react';
import ConfirmDialog from './ConfirmDialog';

/**
 * const [confirm, confirmDialog] = useConfirm();
 * if (!(await confirm({ title, message, confirmLabel }))) return;   // render {confirmDialog} somewhere
 *
 * Resolves true (or the typed text, with `input`) when confirmed, false / null when cancelled.
 */
export default function useConfirm() {
    const [options, setOptions] = useState(null);
    const resolver = useRef(null);

    const confirm = useCallback((opts) => new Promise((resolve) => {
        resolver.current?.(opts.input ? null : false); // a newer request replaces an open one
        resolver.current = resolve;
        setOptions(opts);
    }), []);

    const finish = (result) => {
        resolver.current?.(result);
        resolver.current = null;
        setOptions(null);
    };

    const dialog = options ? (
        <ConfirmDialog {...options} onConfirm={finish} onCancel={() => finish(options.input ? null : false)} />
    ) : null;

    return [confirm, dialog];
}
