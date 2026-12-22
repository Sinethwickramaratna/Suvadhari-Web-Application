// Lays out a family tree response (GET /family-groups/{id}/tree) for React Flow.
//
// Rows are generations relative to the root person (the API's `generation`: -1 parents,
// +1 children…). Within a row, people are ordered next to the people they are connected to
// (a few barycentre sweeps), and spouses are kept side by side. People not connected to the
// root (generation null) go in a separate row at the bottom.
import { MarkerType } from '@xyflow/react';

export const NODE_WIDTH = 220;
export const NODE_HEIGHT = 92;
const COLUMN = NODE_WIDTH + 46;
const ROW = NODE_HEIGHT + 96;
const SWEEPS = 6;

const COLORS = {
    parent: '#2563EB',
    nonBiological: '#64748B',
    spouse: '#0A1A3A',
    former: '#94A3B8',
    sibling: '#60A5FA',
    derived: '#94A3B8',
};

export function layoutTree(tree, { showDerived = false, selectedId = null } = {}) {
    if (!tree) return { nodes: [], edges: [] };
    const members = tree.members ?? [];
    const stored = (tree.relationships ?? []).filter((e) => !e.isDerived);
    const derived = (tree.relationships ?? []).filter((e) => e.isDerived);

    // --- rows ---------------------------------------------------------------------------
    const connected = members.filter((m) => m.generation !== null && m.generation !== undefined);
    const minGen = connected.length ? Math.min(...connected.map((m) => m.generation)) : 0;
    const maxGen = connected.length ? Math.max(...connected.map((m) => m.generation)) : 0;
    const rowOf = new Map();
    members.forEach((m) => {
        rowOf.set(m.id, m.generation === null || m.generation === undefined ? maxGen - minGen + 1 : m.generation - minGen);
    });
    const rows = [];
    members.forEach((m) => {
        const r = rowOf.get(m.id);
        (rows[r] ??= []).push(m.id);
    });

    // --- neighbours ---------------------------------------------------------------------
    const parentsOf = new Map();
    const childrenOf = new Map();
    const partnersOf = new Map(); // spouses and explicit siblings: same row, kept close
    const push = (map, key, value) => map.set(key, [...(map.get(key) ?? []), value]);
    stored.forEach((e) => {
        if (e.type === 'PARENT_OF') {
            push(parentsOf, e.target, e.source);
            push(childrenOf, e.source, e.target);
        } else {
            push(partnersOf, e.source, e.target);
            push(partnersOf, e.target, e.source);
        }
    });

    // --- ordering ------------------------------------------------------------------------
    const x = new Map();
    const place = (row) => row.forEach((id, i) => x.set(id, (i - (row.length - 1) / 2) * COLUMN));
    rows.forEach((row) => row && place(row));

    const mean = (ids) => {
        const xs = ids.filter((id) => x.has(id)).map((id) => x.get(id));
        return xs.length ? xs.reduce((a, b) => a + b, 0) / xs.length : null;
    };
    const reorder = (row, neighbours) => {
        const key = new Map(row.map((id) => [id, mean(neighbours(id)) ?? x.get(id)]));
        // spouses / siblings drift towards each other, so couples end up side by side
        row.forEach((id) => {
            const partners = (partnersOf.get(id) ?? []).filter((p) => key.has(p));
            if (partners.length) key.set(id, (key.get(id) * 2 + mean(partners)) / 3);
        });
        row.sort((a, b) => key.get(a) - key.get(b));
        keepPartnersAdjacent(row);
        place(row);
    };
    const keepPartnersAdjacent = (row) => {
        for (let i = 0; i < row.length; i++) {
            const partners = partnersOf.get(row[i]) ?? [];
            const j = row.findIndex((id, k) => k > i + 1 && partners.includes(id));
            if (j > 0) {
                const [moved] = row.splice(j, 1);
                row.splice(i + 1, 0, moved);
            }
        }
    };
    for (let sweep = 0; sweep < SWEEPS; sweep++) {
        const down = sweep % 2 === 0;
        const order = rows.map((_, i) => i);
        if (!down) order.reverse();
        order.forEach((r) => {
            if (!rows[r]) return;
            reorder(rows[r], (id) => (down ? parentsOf.get(id) : childrenOf.get(id)) ?? []);
        });
    }

    // --- React Flow nodes ---------------------------------------------------------------
    const nodes = members.map((m) => ({
        id: m.id,
        type: 'person',
        position: { x: x.get(m.id) ?? 0, y: rowOf.get(m.id) * ROW },
        // Fixed size, so fitView is right on the first render (before the cards are measured).
        width: NODE_WIDTH,
        height: NODE_HEIGHT,
        data: { member: m, selected: m.id === selectedId },
        draggable: false,
        connectable: false,
    }));

    // --- React Flow edges ---------------------------------------------------------------
    const edges = stored.map((e) => {
        if (e.type === 'PARENT_OF') {
            const biological = e.parentageType === 'BIOLOGICAL' || !e.parentageType;
            const color = biological ? COLORS.parent : COLORS.nonBiological;
            return {
                id: e.id,
                source: e.source,
                target: e.target,
                sourceHandle: 'bottom',
                targetHandle: 'top',
                type: 'smoothstep',
                // No label: siblings' parent lines share segments and labels would overlap. The dashed
                // style marks adoptive / step / guardian links, and the cards say e.g. "Adopted daughter".
                ariaLabel: e.label,
                style: { stroke: color, strokeWidth: 2, strokeDasharray: biological ? undefined : '6 4' },
                markerEnd: { type: MarkerType.ArrowClosed, color, width: 16, height: 16 },
                labelStyle: { fontSize: 11, fill: '#475569' },
                labelBgStyle: { fill: '#F8FAFC' },
            };
        }
        const leftToRight = (x.get(e.source) ?? 0) <= (x.get(e.target) ?? 0);
        const spouse = e.type === 'SPOUSE_OF';
        const former = spouse && e.unionStatus && e.unionStatus !== 'CURRENT';
        const color = spouse ? (former ? COLORS.former : COLORS.spouse) : COLORS.sibling;
        return {
            id: e.id,
            source: leftToRight ? e.source : e.target,
            target: leftToRight ? e.target : e.source,
            sourceHandle: 'right',
            targetHandle: 'left',
            type: 'straight',
            label: spouse ? (former || e.label !== 'Spouses' ? e.label : undefined) : e.label,
            style: {
                stroke: color,
                strokeWidth: spouse ? 3 : 2,
                strokeDasharray: spouse ? (former ? '8 5' : undefined) : '2 4',
            },
            labelStyle: { fontSize: 11, fill: '#475569' },
            labelBgStyle: { fill: '#F8FAFC' },
        };
    });

    if (showDerived) {
        derived.forEach((e, i) => {
            edges.push({
                id: `derived-${i}-${e.target}`,
                source: e.source,
                target: e.target,
                sourceHandle: 'bottom',
                targetHandle: 'top',
                type: 'default',
                animated: true,
                label: e.label,
                style: { stroke: COLORS.derived, strokeWidth: 1, opacity: 0.8 },
                labelStyle: { fontSize: 10, fill: '#64748B' },
                labelBgStyle: { fill: '#FFFFFF' },
            });
        });
    }

    return { nodes, edges, hasUnconnectedRow: members.some((m) => m.generation === null || m.generation === undefined) };
}
