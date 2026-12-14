import { useEffect, useRef, useState } from 'react';

const REVEAL_SELECTOR = '[data-reveal], [data-stagger], .section-tab';

/**
 * Site-wide scroll reveal. Mount once (in App).
 *
 * - `data-reveal="up|left|right|zoom|blur"` fades an element in when it enters the viewport.
 *   Optional `style={{ '--reveal-delay': '150ms' }}` delays it.
 * - `data-stagger="up"` (any reveal type) on a parent reveals each direct child in turn.
 *   `data-stagger-step="90"` sets the gap between children in ms.
 * - `.section-tab` rules draw themselves in.
 *
 * A MutationObserver picks up elements added by route changes or state updates.
 */
export default function MotionEffects() {
    useEffect(() => {
        const prepared = new WeakSet();

        const reveal = (el) => el.setAttribute('data-revealed', '');

        const io = 'IntersectionObserver' in window
            ? new IntersectionObserver((entries) => {
                entries.forEach((entry) => {
                    if (entry.isIntersecting) {
                        reveal(entry.target);
                        io.unobserve(entry.target);
                    }
                });
            }, { rootMargin: '0px 0px -8% 0px', threshold: 0.12 })
            : null;

        const prepare = (el) => {
            if (prepared.has(el)) return;
            prepared.add(el);

            if (el.hasAttribute('data-stagger')) {
                const type = el.getAttribute('data-stagger') || 'up';
                const step = Number(el.getAttribute('data-stagger-step')) || 90;
                Array.from(el.children).forEach((child, i) => {
                    if (!child.hasAttribute('data-reveal')) child.setAttribute('data-reveal', type);
                    child.style.setProperty('--reveal-delay', `${i * step}ms`);
                    prepare(child);
                });
                // A stagger group can itself be a child of another group
                if (!el.hasAttribute('data-reveal')) return;
            }

            if (io) io.observe(el);
            else reveal(el);
        };

        const scan = (root) => {
            if (root.nodeType !== 1) return;
            if (root.matches(REVEAL_SELECTOR)) prepare(root);
            root.querySelectorAll(REVEAL_SELECTOR).forEach(prepare);
        };

        scan(document.body);

        const mo = new MutationObserver((mutations) => {
            mutations.forEach((m) => m.addedNodes.forEach(scan));
        });
        mo.observe(document.body, { childList: true, subtree: true });

        return () => {
            mo.disconnect();
            if (io) io.disconnect();
        };
    }, []);

    return null;
}

/**
 * Counts up to `value` once it scrolls into view. Screen readers get the final
 * value straight away; the animated digits are hidden from them.
 */
export function CountUp({ value, decimals = 0, duration = 1600, className = '' }) {
    const ref = useRef(null);
    const reduceMotion = typeof window !== 'undefined'
        && window.matchMedia?.('(prefers-reduced-motion: reduce)').matches;
    const [display, setDisplay] = useState(reduceMotion ? value : 0);

    useEffect(() => {
        if (reduceMotion || !ref.current || !('IntersectionObserver' in window)) {
            setDisplay(value);
            return undefined;
        }
        let frame;
        const io = new IntersectionObserver(([entry]) => {
            if (!entry.isIntersecting) return;
            io.disconnect();
            const start = performance.now();
            const tick = (now) => {
                const t = Math.min(1, (now - start) / duration);
                const eased = 1 - Math.pow(1 - t, 4);
                setDisplay(value * eased);
                if (t < 1) frame = requestAnimationFrame(tick);
            };
            frame = requestAnimationFrame(tick);
        }, { threshold: 0.4 });
        io.observe(ref.current);
        return () => {
            io.disconnect();
            cancelAnimationFrame(frame);
        };
    }, [value, duration, reduceMotion]);

    return (
        <span ref={ref} className={className}>
            <span className="sr-only">{value.toFixed(decimals)}</span>
            <span aria-hidden="true" className="tabular-nums">{display.toFixed(decimals)}</span>
        </span>
    );
}
