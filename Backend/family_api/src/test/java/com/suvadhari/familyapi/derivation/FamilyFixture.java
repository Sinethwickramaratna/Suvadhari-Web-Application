package com.suvadhari.familyapi.derivation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.suvadhari.familyapi.model.Gender;
import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.RelationshipType;
import com.suvadhari.familyapi.model.UnionStatus;

/** Builds a family by name, then answers "what is X to Y?" through the real calculator. */
final class FamilyFixture {

    private final Map<String, UUID> ids = new LinkedHashMap<>();
    private final Map<UUID, String> names = new LinkedHashMap<>();
    private final List<KinshipGraph.Person> people = new ArrayList<>();
    private final List<KinshipGraph.Edge> edges = new ArrayList<>();

    FamilyFixture male(String... names) {
        for (String name : names) {
            person(name, Gender.MALE);
        }
        return this;
    }

    FamilyFixture female(String... names) {
        for (String name : names) {
            person(name, Gender.FEMALE);
        }
        return this;
    }

    FamilyFixture unknownGender(String... names) {
        for (String name : names) {
            person(name, null);
        }
        return this;
    }

    private void person(String name, Gender gender) {
        UUID id = UUID.randomUUID();
        ids.put(name, id);
        this.names.put(id, name);
        people.add(new KinshipGraph.Person(id, gender));
    }

    /** Biological parent of each child. */
    FamilyFixture parent(String parent, String... children) {
        return parent(parent, ParentageType.BIOLOGICAL, children);
    }

    FamilyFixture parent(String parent, ParentageType type, String... children) {
        for (String child : children) {
            edges.add(new KinshipGraph.Edge(UUID.randomUUID(), RelationshipType.PARENT_OF, id(parent), id(child), type,
                    null, null));
        }
        return this;
    }

    FamilyFixture married(String a, String b) {
        return spouses(a, b, UnionStatus.CURRENT, null);
    }

    FamilyFixture spouses(String a, String b, UnionStatus status, LocalDate effectiveTo) {
        edges.add(new KinshipGraph.Edge(UUID.randomUUID(), RelationshipType.SPOUSE_OF, id(a), id(b), null, status,
                effectiveTo));
        return this;
    }

    FamilyFixture siblings(String a, String b, ParentageType kind) {
        edges.add(new KinshipGraph.Edge(UUID.randomUUID(), RelationshipType.SIBLING_OF, id(a), id(b), kind, null, null));
        return this;
    }

    UUID id(String name) {
        UUID id = ids.get(name);
        if (id == null) {
            throw new IllegalArgumentException("No such person in the fixture: " + name);
        }
        return id;
    }

    String name(UUID id) {
        return names.get(id);
    }

    KinshipGraph graph() {
        return KinshipGraph.of(people, edges);
    }

    /** Relatives of {@code root}, keyed by name. */
    Map<String, DerivedRelative> relativesOf(String root) {
        return new KinshipCalculator(graph(), 4).relativesOf(id(root)).stream()
                .collect(Collectors.toMap(r -> name(r.memberId()), r -> r, (a, b) -> a, LinkedHashMap::new));
    }

    /** Label of {@code relative} as seen from {@code root}, or null if not related. */
    String label(String root, String relative) {
        DerivedRelative r = relativesOf(root).get(relative);
        return r == null ? null : r.label();
    }
}
