package com.suvadhari.familyapi.derivation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.suvadhari.familyapi.derivation.KinshipGraph.ChildLink;
import com.suvadhari.familyapi.derivation.KinshipGraph.ParentLink;
import com.suvadhari.familyapi.derivation.KinshipGraph.SiblingLink;
import com.suvadhari.familyapi.derivation.KinshipGraph.SpouseLink;
import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.model.ParentageType;

/**
 * Works out every relative of one member from the stored parent / spouse / sibling connections.
 * Pure computation over a {@link KinshipGraph}: no database access, no Spring.
 *
 * <h2>Descent lines</h2>
 * <ol>
 *   <li><b>Up:</b> walk parent links level by level; ancestors at level {@code u}.</li>
 *   <li><b>Down:</b> from each level's ancestors, walk child links down {@code d} levels.</li>
 *   <li>A relative's kinship comes from its closest common ancestor (smallest {@code u}, then
 *       smallest {@code d}): (1,0) parent, (2,0) grandparent, (1,1) sibling, (2,1) aunt/uncle,
 *       (1,2) nephew/niece, (2,2) first cousin, (0,2) grandchild, ...</li>
 *   <li>An explicit SIBLING_OF link stands for a shared parent nobody recorded: a sibling of a
 *       level-{@code u} ancestor enters level {@code u+1} at {@code d=1}.</li>
 * </ol>
 *
 * <h2>Rules that keep incomplete data from being over-interpreted</h2>
 * <ul>
 *   <li>Legal-guardian links are reported as direct relationships only and never followed.</li>
 *   <li>Explicit sibling links are not transitive (a half-sibling of my sibling need not be mine)
 *       and are only followed from the root's own ancestors, never from collateral relatives.</li>
 *   <li>A parent's spouse who is not recorded as the root's parent is "Father's wife", not a
 *       presumed stepmother; a spouse's child is "Wife's son", not a presumed stepson.</li>
 *   <li>No paternal/maternal side, and no gendered word, without a recorded gender.</li>
 *   <li>Lineage is folded along the whole path: one adoptive / step link makes the connection
 *       adoptive / step, and only all-biological descent lines are flagged hereditary.</li>
 * </ul>
 */
public final class KinshipCalculator {

    private final KinshipGraph graph;
    private final int maxGenerations;

    public KinshipCalculator(KinshipGraph graph, int maxGenerations) {
        this.graph = graph;
        this.maxGenerations = maxGenerations;
    }

    /** Every derivable relative of {@code rootId}, closest first. Empty if the root has no connections. */
    public List<DerivedRelative> relativesOf(UUID rootId) {
        if (!graph.contains(rootId)) {
            return List.of();
        }
        Map<UUID, Candidate> descent = descentLines(rootId);

        Map<UUID, DerivedRelative> result = new LinkedHashMap<>();
        descent.values().stream()
                .sorted(Comparator.comparingInt((Candidate c) -> c.up + c.down).thenComparingInt(c -> c.up))
                .forEach(c -> result.put(c.memberId, toRelative(rootId, c)));

        addGuardianship(rootId, result);
        addSpouses(rootId, result);
        addInLawsThroughSpouses(rootId, result);
        addSpousesOfRelatives(rootId, result);
        return List.copyOf(result.values());
    }

    // =============================================================================================
    // Descent lines
    // =============================================================================================

    private Map<UUID, Candidate> descentLines(UUID rootId) {
        List<Map<UUID, Trace>> levels = ancestorLevels(rootId);
        Map<UUID, Candidate> best = new HashMap<>();

        for (int up = 0; up <= maxGenerations; up++) {
            Deque<Step> queue = new ArrayDeque<>();
            Map<UUID, Step> seenAtLevel = new HashMap<>();

            // The level's own ancestors (d = 0)...
            if (up < levels.size()) {
                for (Map.Entry<UUID, Trace> e : levels.get(up).entrySet()) {
                    enqueue(queue, seenAtLevel, new Step(e.getKey(), 0, e.getValue()));
                }
            }
            // ...and the explicitly recorded siblings of the level below (a virtual shared parent, d = 1).
            if (up >= 1 && up - 1 < levels.size()) {
                for (Map.Entry<UUID, Trace> e : levels.get(up - 1).entrySet()) {
                    for (SiblingLink s : graph.explicitSiblingsOf(e.getKey())) {
                        if (!e.getValue().contains(s.siblingId())) {
                            Trace t = e.getValue().then(s.siblingId(), Lineage.of(s.kind()), true);
                            enqueue(queue, seenAtLevel, new Step(s.siblingId(), 1, t));
                        }
                    }
                }
            }
            if (queue.isEmpty()) {
                continue;
            }

            while (!queue.isEmpty()) {
                Step step = queue.poll();
                if (seenAtLevel.get(step.memberId) != step) {
                    continue; // superseded by a better route at this level
                }
                if (!step.memberId.equals(rootId)) {
                    offer(best, new Candidate(step.memberId, up, step.down, step.trace));
                }
                if (step.down >= maxGenerations) {
                    continue;
                }
                for (ChildLink c : graph.childrenOf(step.memberId)) {
                    if (c.parentage() == ParentageType.LEGAL_GUARDIAN || step.trace.contains(c.childId())) {
                        continue;
                    }
                    Trace t = step.trace.then(c.childId(), Lineage.of(c.parentage()), false);
                    enqueue(queue, seenAtLevel, new Step(c.childId(), step.down + 1, t));
                }
            }
        }
        return best;
    }

    /** levels.get(u) = ancestors u generations up, each with the best route found to it. */
    private List<Map<UUID, Trace>> ancestorLevels(UUID rootId) {
        List<Map<UUID, Trace>> levels = new ArrayList<>();
        levels.add(Map.of(rootId, Trace.start(rootId)));
        for (int up = 1; up <= maxGenerations; up++) {
            Map<UUID, Trace> next = new LinkedHashMap<>();
            for (Map.Entry<UUID, Trace> e : levels.get(up - 1).entrySet()) {
                for (ParentLink p : graph.parentsOf(e.getKey())) {
                    if (p.parentage() == ParentageType.LEGAL_GUARDIAN || e.getValue().contains(p.parentId())) {
                        continue;
                    }
                    Trace t = e.getValue().then(p.parentId(), Lineage.of(p.parentage()), false);
                    if (up == 1) {
                        t = t.onSide(Side.through(graph.gender(p.parentId())));
                    }
                    next.merge(p.parentId(), t, Trace::closer);
                }
            }
            if (next.isEmpty()) {
                break;
            }
            levels.add(next);
        }
        return levels;
    }

    private static void enqueue(Deque<Step> queue, Map<UUID, Step> seen, Step step) {
        Step previous = seen.get(step.memberId);
        if (previous == null || step.down < previous.down
                || (step.down == previous.down && step.trace.lineage.isCloserThan(previous.trace.lineage))) {
            seen.put(step.memberId, step);
            queue.add(step);
        }
    }

    private static void offer(Map<UUID, Candidate> best, Candidate candidate) {
        Candidate current = best.get(candidate.memberId);
        if (current == null || candidate.isCloserThan(current)) {
            best.put(candidate.memberId, candidate);
        }
    }

    private DerivedRelative toRelative(UUID rootId, Candidate c) {
        Kinship kinship = Kinship.classify(c.up, c.down);
        Side side = c.up >= 2 ? c.trace.side : null;
        boolean half = kinship == Kinship.SIBLING && !c.trace.usesSiblingLink && isHalfSibling(rootId, c.memberId);
        String label = KinshipLabels.descent(kinship, c.up, c.down, graph.gender(c.memberId), c.trace.lineage, side, half);
        boolean stored = c.trace.path.size() == 2; // a direct link between the root and the relative
        return new DerivedRelative(c.memberId, kinship, label, c.trace.lineage, side, c.up, c.down,
                !stored, c.trace.lineage == Lineage.BIOLOGICAL, c.up + c.down, c.trace.via());
    }

    /**
     * Half-siblings only when it is actually known: both have two recorded biological parents and
     * share exactly one. With a parent missing on either side, "Brother" / "Sister" is all we know.
     */
    private boolean isHalfSibling(UUID a, UUID b) {
        Set<UUID> pa = graph.biologicalParentsOf(a);
        Set<UUID> pb = graph.biologicalParentsOf(b);
        if (pa.size() != 2 || pb.size() != 2) {
            return false;
        }
        return pa.stream().filter(pb::contains).count() == 1;
    }

    // =============================================================================================
    // Direct legal and marital ties
    // =============================================================================================

    private void addGuardianship(UUID rootId, Map<UUID, DerivedRelative> result) {
        for (ParentLink p : graph.parentsOf(rootId)) {
            if (p.parentage() == ParentageType.LEGAL_GUARDIAN) {
                result.putIfAbsent(p.parentId(), direct(p.parentId(), Kinship.LEGAL_GUARDIAN, KinshipLabels.guardian(),
                        Lineage.LEGAL_GUARDIAN, 1, 0));
            }
        }
        for (ChildLink c : graph.childrenOf(rootId)) {
            if (c.parentage() == ParentageType.LEGAL_GUARDIAN) {
                result.putIfAbsent(c.childId(), direct(c.childId(), Kinship.WARD, KinshipLabels.ward(),
                        Lineage.LEGAL_GUARDIAN, 0, 1));
            }
        }
    }

    private void addSpouses(UUID rootId, Map<UUID, DerivedRelative> result) {
        for (SpouseLink s : graph.spousesOf(rootId)) {
            DerivedRelative existing = result.get(s.spouseId());
            // A stored marriage is more telling than a derived connection to the same person.
            if (existing == null || existing.derived()) {
                String label = KinshipLabels.spouse(graph.gender(s.spouseId()), s.status(), s.effectiveTo() != null);
                result.put(s.spouseId(), direct(s.spouseId(), Kinship.SPOUSE, label, Lineage.MARRIAGE, 0, 0));
            }
        }
    }

    /** Parents, siblings and children of the root's current spouses. */
    private void addInLawsThroughSpouses(UUID rootId, Map<UUID, DerivedRelative> result) {
        for (SpouseLink s : graph.spousesOf(rootId)) {
            if (!s.isCurrent()) {
                continue; // a former spouse's family is not presented as in-laws
            }
            UUID spouse = s.spouseId();
            String spouseLabel = result.get(spouse).label();
            for (ParentLink p : graph.parentsOf(spouse)) {
                if (p.parentage() != ParentageType.LEGAL_GUARDIAN) {
                    putIfAbsent(result, rootId, byMarriage(p.parentId(), Kinship.PARENT_IN_LAW,
                            KinshipLabels.parentInLaw(graph.gender(p.parentId())), 1, 0, List.of(spouse)));
                }
            }
            for (UUID sibling : siblingsOf(spouse)) {
                putIfAbsent(result, rootId, byMarriage(sibling, Kinship.SIBLING_IN_LAW,
                        KinshipLabels.siblingInLaw(graph.gender(sibling)), 1, 1, List.of(spouse)));
            }
            for (ChildLink c : graph.childrenOf(spouse)) {
                if (c.parentage() != ParentageType.LEGAL_GUARDIAN) {
                    putIfAbsent(result, rootId, byMarriage(c.childId(), Kinship.RELATIVE_BY_MARRIAGE,
                            KinshipLabels.childOf(spouseLabel, graph.gender(c.childId())), 0, 1, List.of(spouse)));
                }
            }
        }
    }

    /** Current spouses of the root's descent-line relatives: children-in-law, siblings-in-law, ... */
    private void addSpousesOfRelatives(UUID rootId, Map<UUID, DerivedRelative> result) {
        List<DerivedRelative> descentRelatives = result.values().stream()
                .filter(r -> r.kinship().isDescentLine() && r.lineage() != Lineage.MARRIAGE)
                .toList();
        for (DerivedRelative relative : descentRelatives) {
            for (SpouseLink s : graph.spousesOf(relative.memberId())) {
                if (!s.isCurrent()) {
                    continue;
                }
                UUID spouse = s.spouseId();
                Gender g = graph.gender(spouse);
                List<UUID> via = new ArrayList<>(relative.via());
                via.add(relative.memberId());
                DerivedRelative candidate = switch (relative.kinship()) {
                    case CHILD -> byMarriage(spouse, Kinship.CHILD_IN_LAW, KinshipLabels.childInLaw(g), 0, 1, via);
                    case SIBLING -> byMarriage(spouse, Kinship.SIBLING_IN_LAW, KinshipLabels.siblingInLaw(g), 1, 1, via);
                    case AUNT_UNCLE -> byMarriage(spouse, Kinship.AUNT_UNCLE,
                            KinshipLabels.auntUncleByMarriage(relative.generationsUp(), g, relative.side()),
                            relative.generationsUp(), 1, via);
                    default -> byMarriage(spouse, Kinship.RELATIVE_BY_MARRIAGE,
                            KinshipLabels.spouseOf(relative.label(), g),
                            relative.generationsUp(), relative.generationsDown(), via);
                };
                putIfAbsent(result, rootId, candidate);
            }
        }
    }

    /** Children of the member's parents (any parentage but guardianship) plus explicit siblings. */
    private List<UUID> siblingsOf(UUID memberId) {
        List<UUID> result = new ArrayList<>();
        for (ParentLink p : graph.parentsOf(memberId)) {
            if (p.parentage() == ParentageType.LEGAL_GUARDIAN) {
                continue;
            }
            for (ChildLink c : graph.childrenOf(p.parentId())) {
                if (c.parentage() != ParentageType.LEGAL_GUARDIAN && !c.childId().equals(memberId)
                        && !result.contains(c.childId())) {
                    result.add(c.childId());
                }
            }
        }
        for (SiblingLink s : graph.explicitSiblingsOf(memberId)) {
            if (!result.contains(s.siblingId())) {
                result.add(s.siblingId());
            }
        }
        return result;
    }

    private static void putIfAbsent(Map<UUID, DerivedRelative> result, UUID rootId, DerivedRelative relative) {
        if (!relative.memberId().equals(rootId)) {
            result.putIfAbsent(relative.memberId(), relative);
        }
    }

    private static DerivedRelative direct(UUID memberId, Kinship kinship, String label, Lineage lineage, int up, int down) {
        return new DerivedRelative(memberId, kinship, label, lineage, null, up, down, false, false, null, List.of());
    }

    private static DerivedRelative byMarriage(UUID memberId, Kinship kinship, String label, int up, int down,
                                              List<UUID> via) {
        return new DerivedRelative(memberId, kinship, label, Lineage.MARRIAGE, null, up, down, true, false, null,
                List.copyOf(via));
    }

    // =============================================================================================
    // Route bookkeeping
    // =============================================================================================

    /** A route from the root: the members on it, its folded lineage and its side. */
    private static final class Trace {
        final List<UUID> path;
        final Lineage lineage;
        final Side side;
        final boolean usesSiblingLink;

        private Trace(List<UUID> path, Lineage lineage, Side side, boolean usesSiblingLink) {
            this.path = path;
            this.lineage = lineage;
            this.side = side;
            this.usesSiblingLink = usesSiblingLink;
        }

        static Trace start(UUID rootId) {
            return new Trace(List.of(rootId), Lineage.BIOLOGICAL, null, false);
        }

        Trace then(UUID next, Lineage link, boolean siblingLink) {
            List<UUID> extended = new ArrayList<>(path.size() + 1);
            extended.addAll(path);
            extended.add(next);
            return new Trace(extended, lineage.then(link), side, usesSiblingLink || siblingLink);
        }

        Trace onSide(Side newSide) {
            return new Trace(path, lineage, newSide, usesSiblingLink);
        }

        boolean contains(UUID memberId) {
            return path.contains(memberId);
        }

        List<UUID> via() {
            return path.size() <= 2 ? List.of() : List.copyOf(path.subList(1, path.size() - 1));
        }

        static Trace closer(Trace a, Trace b) {
            return b.lineage.isCloserThan(a.lineage) ? b : a;
        }
    }

    private record Step(UUID memberId, int down, Trace trace) {
    }

    private record Candidate(UUID memberId, int up, int down, Trace trace) {

        boolean isCloserThan(Candidate other) {
            if (up != other.up) {
                return up < other.up;
            }
            if (down != other.down) {
                return down < other.down;
            }
            return trace.lineage.isCloserThan(other.trace.lineage);
        }
    }
}
