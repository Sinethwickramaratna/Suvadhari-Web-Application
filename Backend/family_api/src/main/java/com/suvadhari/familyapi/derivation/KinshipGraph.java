package com.suvadhari.familyapi.derivation;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.RelationshipType;
import com.suvadhari.familyapi.model.UnionStatus;

/**
 * An immutable, in-memory index of one family network's stored connections, built from a single
 * indexed read. Lookups are O(1); derivation walks it without touching the database again.
 */
public final class KinshipGraph {

    /** A member, with the gender used for labels (null = not known). */
    public record Person(UUID id, Gender gender) {
    }

    /** A stored connection: for PARENT_OF, a = parent and b = child. */
    public record Edge(UUID id, RelationshipType type, UUID a, UUID b, ParentageType parentage,
                       UnionStatus unionStatus, LocalDate effectiveTo) {
    }

    public record ParentLink(UUID edgeId, UUID parentId, ParentageType parentage) {
    }

    public record ChildLink(UUID edgeId, UUID childId, ParentageType parentage) {
    }

    public record SiblingLink(UUID edgeId, UUID siblingId, ParentageType kind) {
    }

    public record SpouseLink(UUID edgeId, UUID spouseId, UnionStatus status, LocalDate effectiveTo) {

        /** A marriage that has not ended. In-laws are only derived through these. */
        public boolean isCurrent() {
            return (status == null || status.isCurrent()) && effectiveTo == null;
        }
    }

    private final Map<UUID, Person> persons;
    private final Map<UUID, List<ParentLink>> parents = new HashMap<>();
    private final Map<UUID, List<ChildLink>> children = new HashMap<>();
    private final Map<UUID, List<SiblingLink>> siblings = new HashMap<>();
    private final Map<UUID, List<SpouseLink>> spouses = new HashMap<>();

    private KinshipGraph(Collection<Person> people, Collection<Edge> edges) {
        Map<UUID, Person> byId = new LinkedHashMap<>();
        people.forEach(p -> byId.put(p.id(), p));
        this.persons = Map.copyOf(byId);
        for (Edge e : edges) {
            // Defensive: ignore a connection to someone not in the network (e.g. removed member).
            if (!persons.containsKey(e.a()) || !persons.containsKey(e.b()) || e.a().equals(e.b())) {
                continue;
            }
            switch (e.type()) {
                case PARENT_OF -> {
                    add(parents, e.b(), new ParentLink(e.id(), e.a(), e.parentage()));
                    add(children, e.a(), new ChildLink(e.id(), e.b(), e.parentage()));
                }
                case SIBLING_OF -> {
                    add(siblings, e.a(), new SiblingLink(e.id(), e.b(), e.parentage()));
                    add(siblings, e.b(), new SiblingLink(e.id(), e.a(), e.parentage()));
                }
                case SPOUSE_OF -> {
                    add(spouses, e.a(), new SpouseLink(e.id(), e.b(), e.unionStatus(), e.effectiveTo()));
                    add(spouses, e.b(), new SpouseLink(e.id(), e.a(), e.unionStatus(), e.effectiveTo()));
                }
            }
        }
    }

    public static KinshipGraph of(Collection<Person> people, Collection<Edge> edges) {
        return new KinshipGraph(people, edges);
    }

    private static <T> void add(Map<UUID, List<T>> index, UUID key, T value) {
        index.computeIfAbsent(key, k -> new ArrayList<>()).add(value);
    }

    public boolean contains(UUID memberId) {
        return persons.containsKey(memberId);
    }

    public Gender gender(UUID memberId) {
        Person person = persons.get(memberId);
        return person == null ? null : person.gender();
    }

    public List<ParentLink> parentsOf(UUID memberId) {
        return parents.getOrDefault(memberId, List.of());
    }

    public List<ChildLink> childrenOf(UUID memberId) {
        return children.getOrDefault(memberId, List.of());
    }

    public List<SiblingLink> explicitSiblingsOf(UUID memberId) {
        return siblings.getOrDefault(memberId, List.of());
    }

    public List<SpouseLink> spousesOf(UUID memberId) {
        return spouses.getOrDefault(memberId, List.of());
    }

    public Set<UUID> biologicalParentsOf(UUID memberId) {
        Set<UUID> result = new LinkedHashSet<>();
        for (ParentLink p : parentsOf(memberId)) {
            if (p.parentage() == ParentageType.BIOLOGICAL) {
                result.add(p.parentId());
            }
        }
        return result;
    }

    /**
     * Generation of every member reachable from {@code rootId} over any stored connection, for
     * laying out a tree: parents -1, children +1, spouses and siblings 0. Unreachable members are
     * absent. The first route found wins if the data is inconsistent.
     */
    public Map<UUID, Integer> generationsFrom(UUID rootId) {
        Map<UUID, Integer> generation = new LinkedHashMap<>();
        if (!contains(rootId)) {
            return generation;
        }
        Deque<UUID> queue = new ArrayDeque<>();
        generation.put(rootId, 0);
        queue.add(rootId);
        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            int g = generation.get(current);
            for (ParentLink p : parentsOf(current)) {
                visit(generation, queue, p.parentId(), g - 1);
            }
            for (ChildLink c : childrenOf(current)) {
                visit(generation, queue, c.childId(), g + 1);
            }
            for (SpouseLink s : spousesOf(current)) {
                visit(generation, queue, s.spouseId(), g);
            }
            for (SiblingLink s : explicitSiblingsOf(current)) {
                visit(generation, queue, s.siblingId(), g);
            }
        }
        return generation;
    }

    private static void visit(Map<UUID, Integer> generation, Deque<UUID> queue, UUID id, int g) {
        if (generation.putIfAbsent(id, g) == null) {
            queue.add(id);
        }
    }
}
