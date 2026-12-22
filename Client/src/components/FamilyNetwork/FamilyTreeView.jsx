import React, { useMemo, useState } from 'react';
import { ReactFlow, Background, Controls, Handle, Position } from '@xyflow/react';
import '@xyflow/react/dist/style.css';
import { layoutTree, NODE_WIDTH, NODE_HEIGHT } from './treeLayout';

const hidden = { opacity: 0, width: 6, height: 6, border: 0, pointerEvents: 'none' };

function PersonNode({ data }) {
    const m = data.member;
    const initials = `${m.firstName?.[0] ?? ''}${m.lastName?.[0] ?? ''}`.toUpperCase() || '?';
    const ring = data.selected
        ? 'border-electric-blue shadow-[0_0_0_3px_rgba(37,99,235,0.25)]'
        : m.isRoot ? 'border-ink' : 'border-slate-300';
    return (
        <div
            className={`bg-white rounded-xl border-2 ${ring} px-3 py-2 flex items-center gap-2.5 cursor-pointer`}
            style={{ width: NODE_WIDTH, height: NODE_HEIGHT }}
            title={m.relationToRoot ? `${m.name}: ${m.relationToRoot}` : m.name}
        >
            <Handle type="target" position={Position.Top} id="top" style={hidden} isConnectable={false} />
            <Handle type="source" position={Position.Bottom} id="bottom" style={hidden} isConnectable={false} />
            <Handle type="target" position={Position.Left} id="left" style={hidden} isConnectable={false} />
            <Handle type="source" position={Position.Right} id="right" style={hidden} isConnectable={false} />

            <div className={`w-10 h-10 shrink-0 rounded-full flex items-center justify-center font-display font-medium text-white ${m.isRegisteredUser ? 'bg-primary' : 'bg-slate-400'}`} aria-hidden="true">
                {initials}
            </div>
            <div className="min-w-0 flex-1 leading-tight">
                <p className="font-bold text-ink text-sm truncate">{m.name}</p>
                <p className="text-xs text-slate-600 truncate">
                    {m.isRoot ? (m.isCurrentUser ? 'You' : 'Viewing from here') : (m.relationToRoot || 'No known relation')}
                </p>
                <p className="text-[11px] text-slate-500 flex items-center gap-1 mt-0.5">
                    {m.birthYear && <span className="tabular-nums">b. {m.birthYear}</span>}
                    {m.isRegisteredUser && (
                        <span className="inline-flex items-center gap-0.5 text-electric-blue" title="Linked to a CHMS account">
                            <span className="material-symbols-outlined text-[14px]" aria-hidden="true">verified</span>Linked
                        </span>
                    )}
                    {m.hasPendingInvitation && (
                        <span className="inline-flex items-center gap-0.5" title="Invitation pending">
                            <span className="material-symbols-outlined text-[14px]" aria-hidden="true">schedule_send</span>Invited
                        </span>
                    )}
                </p>
            </div>
        </div>
    );
}

// Must be stable across renders (React Flow warns otherwise).
const nodeTypes = { person: PersonNode };

/**
 * The family tree drawn with React Flow. Only stored connections are drawn as lines; every
 * other relation (grandparents, cousins…) is derived by the server and shown on the cards,
 * or as faint lines with "Show derived relations".
 */
export default function FamilyTreeView({ tree, selectedId, onSelect }) {
    const [showDerived, setShowDerived] = useState(false);
    const { nodes, edges, hasUnconnectedRow } = useMemo(
        () => layoutTree(tree, { showDerived, selectedId }),
        [tree, showDerived, selectedId],
    );
    // Re-fit the view when the network, the root person or the people change.
    const viewKey = `${tree?.familyGroupId}:${tree?.rootMemberId}:${nodes.length}`;

    return (
        <div>
            <div className="flex flex-wrap items-center justify-between gap-3 mb-3">
                <ul className="flex flex-wrap gap-x-4 gap-y-1 text-sm text-slate-600" aria-label="Legend">
                    <li className="flex items-center gap-1.5"><span className="inline-block w-6 border-t-2 border-electric-blue" aria-hidden="true"></span>Parent → child</li>
                    <li className="flex items-center gap-1.5"><span className="inline-block w-6 border-t-2 border-dashed border-slate-500" aria-hidden="true"></span>Adoptive / step / guardian</li>
                    <li className="flex items-center gap-1.5"><span className="inline-block w-6 border-t-[3px] border-navy" aria-hidden="true"></span>Spouses</li>
                    <li className="flex items-center gap-1.5"><span className="inline-block w-6 border-t-2 border-dotted border-sky" aria-hidden="true"></span>Siblings (parents unknown)</li>
                </ul>
                <label className="flex items-center gap-2 text-sm font-semibold text-ink cursor-pointer">
                    <input type="checkbox" checked={showDerived} onChange={(e) => setShowDerived(e.target.checked)} />
                    Show derived relations
                </label>
            </div>
            <div className="h-[560px] rounded-2xl border border-slate-200 bg-paper overflow-hidden" role="region" aria-label="Family tree diagram">
                <ReactFlow
                    key={viewKey}
                    nodes={nodes}
                    edges={edges}
                    nodeTypes={nodeTypes}
                    onNodeClick={(_, node) => onSelect?.(node.id)}
                    nodesDraggable={false}
                    nodesConnectable={false}
                    edgesFocusable={false}
                    fitView
                    fitViewOptions={{ padding: 0.2, maxZoom: 1.1 }}
                    minZoom={0.2}
                    proOptions={{ hideAttribution: false }}
                >
                    <Background gap={20} color="#CBD5E1" />
                    <Controls showInteractive={false} />
                </ReactFlow>
            </div>
            {hasUnconnectedRow && (
                <p className="field-hint mt-2">The bottom row shows people who are not yet connected to the person the tree is centred on.</p>
            )}
        </div>
    );
}
