package com.suvadhari.familyapi.derivation;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import com.suvadhari.familyapi.model.ParentageType;
import com.suvadhari.familyapi.model.UnionStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Relationship derivation over a realistic four-generation family, checked from several members'
 * perspectives, plus the incomplete-information, adoptive / step / guardian and marriage rules.
 *
 * <pre>
 *  Sunil ═ Kamala                  Piyadasa ═ Seetha
 *     ┌──────┴──────┐                    │
 *   Nimal ═ Anoma   Ruwan ═ Sanduni   Anoma ~ Chandani (recorded as sisters; their parents' link to Chandani is not)
 *   │  (+Malini)      │                  │
 *   Kasun, Dilini   Tharindu          Ishara (Chandani's daughter)
 *   Kavindu (Nimal + Malini)
 *
 *  Kasun ═ Nadeesha (daughter of Gamini), divorced from Priya
 *     Sahan (biological), Amaya (adopted by Kasun and Nadeesha)
 *     Sahan's son Lakindu
 *  Dilini's son Yasiru, whose legal guardian is Bandara
 * </pre>
 */
class KinshipCalculatorTest {

    private FamilyFixture family;

    @BeforeEach
    void buildFamily() {
        family = new FamilyFixture()
                .male("Sunil", "Piyadasa", "Nimal", "Ruwan", "Kasun", "Kavindu", "Tharindu", "Sahan", "Lakindu",
                        "Yasiru", "Gamini", "Bandara")
                .female("Kamala", "Seetha", "Anoma", "Malini", "Sanduni", "Chandani", "Dilini", "Ishara", "Nadeesha",
                        "Priya", "Amaya")
                .married("Sunil", "Kamala")
                .married("Piyadasa", "Seetha")
                .parent("Sunil", "Nimal", "Ruwan")
                .parent("Kamala", "Nimal", "Ruwan")
                .parent("Piyadasa", "Anoma")
                .parent("Seetha", "Anoma")
                .married("Nimal", "Anoma")
                .parent("Nimal", "Kasun", "Dilini", "Kavindu")
                .parent("Anoma", "Kasun", "Dilini")
                .parent("Malini", "Kavindu")
                .married("Ruwan", "Sanduni")
                .parent("Ruwan", "Tharindu")
                .siblings("Anoma", "Chandani", ParentageType.BIOLOGICAL)
                .parent("Chandani", "Ishara")
                .married("Kasun", "Nadeesha")
                .spouses("Kasun", "Priya", UnionStatus.DIVORCED, LocalDate.of(2015, 6, 1))
                .parent("Gamini", "Nadeesha")
                .parent("Kasun", "Sahan")
                .parent("Nadeesha", "Sahan")
                .parent("Kasun", ParentageType.ADOPTIVE, "Amaya")
                .parent("Nadeesha", ParentageType.ADOPTIVE, "Amaya")
                .parent("Sahan", "Lakindu")
                .parent("Dilini", "Yasiru")
                .parent("Bandara", ParentageType.LEGAL_GUARDIAN, "Yasiru");
    }

    @Nested
    @DisplayName("from Kasun's perspective")
    class FromKasun {

        Map<String, DerivedRelative> kasun;

        @BeforeEach
        void derive() {
            kasun = family.relativesOf("Kasun");
        }

        @Test
        void parentsAreStoredBiologicalFirstDegreeRelatives() {
            DerivedRelative father = kasun.get("Nimal");
            assertThat(father.label()).isEqualTo("Father");
            assertThat(father.kinship()).isEqualTo(Kinship.PARENT);
            assertThat(father.derived()).isFalse();
            assertThat(father.lineage()).isEqualTo(Lineage.BIOLOGICAL);
            assertThat(father.hereditary()).isTrue();
            assertThat(father.degree()).isEqualTo(1);
            assertThat(kasun.get("Anoma").label()).isEqualTo("Mother");
        }

        @Test
        void grandparentsAreDerivedThroughEachParentWithTheirSide() {
            assertThat(kasun.get("Sunil").label()).isEqualTo("Paternal grandfather");
            assertThat(kasun.get("Kamala").label()).isEqualTo("Paternal grandmother");
            assertThat(kasun.get("Piyadasa").label()).isEqualTo("Maternal grandfather");
            assertThat(kasun.get("Seetha").label()).isEqualTo("Maternal grandmother");

            DerivedRelative grandfather = kasun.get("Sunil");
            assertThat(grandfather.kinship()).isEqualTo(Kinship.GRANDPARENT);
            assertThat(grandfather.side()).isEqualTo(Side.PATERNAL);
            assertThat(grandfather.derived()).isTrue();
            assertThat(grandfather.degree()).isEqualTo(2);
            assertThat(grandfather.via()).containsExactly(family.id("Nimal"));
        }

        @Test
        void siblingsAreDerivedFromSharedParents_andHalfSiblingsWhenOneOfTwoKnownParentsDiffers() {
            DerivedRelative sister = kasun.get("Dilini");
            assertThat(sister.label()).isEqualTo("Sister");
            assertThat(sister.kinship()).isEqualTo(Kinship.SIBLING);
            assertThat(sister.derived()).isTrue();
            assertThat(sister.hereditary()).isTrue();

            assertThat(kasun.get("Kavindu").label()).isEqualTo("Half-brother");
            assertThat(kasun.get("Kavindu").hereditary()).isTrue();
        }

        @Test
        void auntsAndUnclesComeFromParentsSiblings_recordedOrDerived() {
            DerivedRelative uncle = kasun.get("Ruwan"); // derived: Nimal and Ruwan share parents
            assertThat(uncle.label()).isEqualTo("Paternal uncle");
            assertThat(uncle.kinship()).isEqualTo(Kinship.AUNT_UNCLE);
            assertThat(uncle.degree()).isEqualTo(3);

            DerivedRelative aunt = kasun.get("Chandani"); // explicit sibling link to Anoma
            assertThat(aunt.label()).isEqualTo("Maternal aunt");
            assertThat(aunt.lineage()).isEqualTo(Lineage.BIOLOGICAL);
            assertThat(aunt.via()).containsExactly(family.id("Anoma"));
        }

        @Test
        void cousinsAreChildrenOfAuntsAndUncles() {
            DerivedRelative cousin = kasun.get("Tharindu");
            assertThat(cousin.label()).isEqualTo("Paternal first cousin");
            assertThat(cousin.kinship()).isEqualTo(Kinship.COUSIN);
            assertThat(cousin.degree()).isEqualTo(4);
            assertThat(cousin.via()).containsExactly(family.id("Nimal"), family.id("Sunil"), family.id("Ruwan"));

            assertThat(kasun.get("Ishara").label()).isEqualTo("Maternal first cousin");
        }

        @Test
        void childrenGrandchildrenAndSiblingsChildren() {
            assertThat(kasun.get("Sahan").label()).isEqualTo("Son");
            assertThat(kasun.get("Lakindu").label()).isEqualTo("Grandson");
            assertThat(kasun.get("Lakindu").kinship()).isEqualTo(Kinship.GRANDCHILD);
            assertThat(kasun.get("Yasiru").label()).isEqualTo("Nephew");
            assertThat(kasun.get("Yasiru").kinship()).isEqualTo(Kinship.NIECE_NEPHEW);
        }

        @Test
        void adoptedChildIsFamilyButNotHereditary() {
            DerivedRelative daughter = kasun.get("Amaya");
            assertThat(daughter.label()).isEqualTo("Adopted daughter");
            assertThat(daughter.kinship()).isEqualTo(Kinship.CHILD);
            assertThat(daughter.lineage()).isEqualTo(Lineage.ADOPTIVE);
            assertThat(daughter.hereditary()).isFalse();
        }

        @Test
        void spousesCurrentAndPast_andInLawsOnlyThroughTheCurrentMarriage() {
            assertThat(kasun.get("Nadeesha").label()).isEqualTo("Wife");
            assertThat(kasun.get("Nadeesha").derived()).isFalse();
            assertThat(kasun.get("Nadeesha").lineage()).isEqualTo(Lineage.MARRIAGE);
            assertThat(kasun.get("Priya").label()).isEqualTo("Former wife");
            assertThat(kasun.get("Gamini").label()).isEqualTo("Father-in-law");
            assertThat(kasun.get("Gamini").hereditary()).isFalse();
        }

        @Test
        void relativesByMarriageAreLabelledButNeverHereditary() {
            DerivedRelative auntByMarriage = kasun.get("Sanduni");
            assertThat(auntByMarriage.label()).isEqualTo("Paternal aunt (by marriage)");
            assertThat(auntByMarriage.lineage()).isEqualTo(Lineage.MARRIAGE);
            assertThat(auntByMarriage.hereditary()).isFalse();
        }

        @Test
        void unrelatedPeopleInTheNetworkAreNotRelatives() {
            // Malini is only Kavindu's mother: no connection to Kasun is recorded.
            assertThat(kasun).doesNotContainKey("Malini");
            // Bandara is Yasiru's guardian: guardianship is never followed to other relatives.
            assertThat(kasun).doesNotContainKey("Bandara");
            assertThat(kasun).doesNotContainKey("Kasun");
        }
    }

    @Test
    @DisplayName("the same family from Tharindu's perspective")
    void fromTharindu() {
        Map<String, DerivedRelative> tharindu = family.relativesOf("Tharindu");
        assertThat(tharindu.get("Ruwan").label()).isEqualTo("Father");
        assertThat(tharindu.get("Sanduni").label()).isEqualTo("Father's wife"); // not recorded as his mother
        assertThat(tharindu.get("Sanduni").kinship()).isEqualTo(Kinship.RELATIVE_BY_MARRIAGE);
        assertThat(tharindu.get("Sunil").label()).isEqualTo("Paternal grandfather");
        assertThat(tharindu.get("Nimal").label()).isEqualTo("Paternal uncle");
        assertThat(tharindu.get("Anoma").label()).isEqualTo("Paternal aunt (by marriage)");
        assertThat(tharindu.get("Kasun").label()).isEqualTo("Paternal first cousin");
        assertThat(tharindu.get("Sahan").label()).isEqualTo("Paternal first cousin once removed");
        assertThat(tharindu).doesNotContainKeys("Piyadasa", "Chandani", "Ishara"); // the other side of Kasun's family
    }

    @Test
    @DisplayName("the same family from Lakindu's perspective")
    void fromLakindu() {
        Map<String, DerivedRelative> lakindu = family.relativesOf("Lakindu");
        assertThat(lakindu.get("Sahan").label()).isEqualTo("Father");
        assertThat(lakindu.get("Kasun").label()).isEqualTo("Paternal grandfather");
        assertThat(lakindu.get("Nadeesha").label()).isEqualTo("Paternal grandmother");
        assertThat(lakindu.get("Nimal").label()).isEqualTo("Paternal great-grandfather");
        assertThat(lakindu.get("Nimal").degree()).isEqualTo(3);
        assertThat(lakindu.get("Dilini").label()).isEqualTo("Paternal great-aunt");

        DerivedRelative amaya = lakindu.get("Amaya");
        assertThat(amaya.label()).isEqualTo("Paternal aunt (adoptive)");
        assertThat(amaya.lineage()).isEqualTo(Lineage.ADOPTIVE);
        assertThat(amaya.hereditary()).isFalse();
    }

    @Test
    @DisplayName("an adopted child's relatives through the adoption are adoptive, not biological")
    void fromAmaya() {
        Map<String, DerivedRelative> amaya = family.relativesOf("Amaya");
        assertThat(amaya.get("Kasun").label()).isEqualTo("Adoptive father");
        assertThat(amaya.get("Nadeesha").label()).isEqualTo("Adoptive mother");
        assertThat(amaya.get("Sahan").label()).isEqualTo("Adoptive brother");
        assertThat(amaya.get("Nimal").label()).isEqualTo("Paternal adoptive grandfather");
        assertThat(amaya.values()).noneMatch(DerivedRelative::hereditary);
    }

    @Test
    @DisplayName("derivation is consistent in both directions")
    void reciprocalPerspectives() {
        assertThat(family.label("Sunil", "Kasun")).isEqualTo("Grandson");
        assertThat(family.label("Ruwan", "Kasun")).isEqualTo("Nephew");
        assertThat(family.label("Chandani", "Kasun")).isEqualTo("Nephew");
        assertThat(family.label("Dilini", "Kasun")).isEqualTo("Brother");
        assertThat(family.label("Gamini", "Kasun")).isEqualTo("Son-in-law");
        assertThat(family.label("Nadeesha", "Dilini")).isEqualTo("Sister-in-law");
        assertThat(family.label("Kasun", "Lakindu")).isEqualTo("Grandson");
        assertThat(family.label("Lakindu", "Kasun")).isEqualTo("Paternal grandfather");
    }

    @Test
    @DisplayName("legal guardianship is a direct relationship only")
    void guardianship() {
        DerivedRelative guardian = family.relativesOf("Yasiru").get("Bandara");
        assertThat(guardian.label()).isEqualTo("Legal guardian");
        assertThat(guardian.kinship()).isEqualTo(Kinship.LEGAL_GUARDIAN);
        assertThat(guardian.derived()).isFalse();
        assertThat(guardian.hereditary()).isFalse();

        assertThat(family.label("Bandara", "Yasiru")).isEqualTo("Ward");
        assertThat(family.relativesOf("Bandara")).containsOnlyKeys("Yasiru");
    }

    // ---------------------------------------------------------------------------------------------

    @Nested
    @DisplayName("incomplete information")
    class IncompleteInformation {

        @Test
        void aMemberWithNoConnectionsHasNoRelatives() {
            FamilyFixture lone = new FamilyFixture().male("Asanka").female("Rani");
            assertThat(lone.relativesOf("Asanka")).isEmpty();
        }

        @Test
        void unknownRootIsAnEmptyResult() {
            assertThat(new KinshipCalculator(family.graph(), 4).relativesOf(UUID.randomUUID())).isEmpty();
        }

        @Test
        void recordedSiblingLinksAreNotTransitive() {
            // A~B and B~C may be half-siblings through different parents: A and C are not assumed related.
            FamilyFixture f = new FamilyFixture().male("A", "B", "C")
                    .siblings("A", "B", ParentageType.BIOLOGICAL)
                    .siblings("B", "C", ParentageType.BIOLOGICAL);
            assertThat(f.relativesOf("A")).containsOnlyKeys("B");
            assertThat(f.label("A", "B")).isEqualTo("Brother");
            assertThat(f.relativesOf("A").get("B").derived()).isFalse();
        }

        @Test
        void siblingOfUnknownKindIsNotTreatedAsBiological() {
            FamilyFixture f = new FamilyFixture().female("A", "B").siblings("A", "B", null);
            DerivedRelative sister = f.relativesOf("A").get("B");
            assertThat(sister.label()).isEqualTo("Sister");
            assertThat(sister.lineage()).isEqualTo(Lineage.UNKNOWN);
            assertThat(sister.hereditary()).isFalse();
        }

        @Test
        void noSideAndNoGenderedWordWithoutARecordedGender() {
            FamilyFixture f = new FamilyFixture()
                    .male("Root", "Grandpa")
                    .unknownGender("Parent", "ParentsSibling")
                    .parent("Grandpa", "Parent", "ParentsSibling")
                    .parent("Parent", "Root");
            Map<String, DerivedRelative> root = f.relativesOf("Root");
            assertThat(root.get("Parent").label()).isEqualTo("Parent");
            assertThat(root.get("Grandpa").label()).isEqualTo("Grandfather");
            assertThat(root.get("Grandpa").side()).isNull();
            assertThat(root.get("ParentsSibling").label()).isEqualTo("Parent's sibling");
        }

        @Test
        void halfSiblingIsOnlyClaimedWhenBothSidesAreKnown() {
            // Kasun has two recorded parents; this brother only has the father recorded.
            FamilyFixture f = new FamilyFixture().male("Dad", "Me", "Bro").female("Mum")
                    .parent("Dad", "Me", "Bro")
                    .parent("Mum", "Me");
            assertThat(f.label("Me", "Bro")).isEqualTo("Brother");
        }

        @Test
        void aParentsSpouseIsNotAssumedToBeAStepParent() {
            FamilyFixture f = new FamilyFixture().male("Dad", "Me").female("NewWife")
                    .parent("Dad", "Me")
                    .married("Dad", "NewWife");
            DerivedRelative wife = f.relativesOf("Me").get("NewWife");
            assertThat(wife.label()).isEqualTo("Father's wife");
            assertThat(wife.kinship()).isEqualTo(Kinship.RELATIVE_BY_MARRIAGE);
            assertThat(wife.lineage()).isEqualTo(Lineage.MARRIAGE);
        }

        @Test
        void aSpousesChildIsNotAssumedToBeAStepChild() {
            FamilyFixture f = new FamilyFixture().male("Me", "HerSon").female("Wife")
                    .married("Me", "Wife")
                    .parent("Wife", "HerSon");
            assertThat(f.label("Me", "HerSon")).isEqualTo("Wife's son");
        }
    }

    @Nested
    @DisplayName("step relationships")
    class StepRelationships {

        @Test
        void recordedStepParentGivesStepRelativesWithStepLineage() {
            FamilyFixture f = new FamilyFixture()
                    .male("StepDad", "StepDadsSon", "StepDadsFather", "Me")
                    .female("Mum")
                    .parent("Mum", "Me")
                    .married("Mum", "StepDad")
                    .parent("StepDad", ParentageType.STEP, "Me")
                    .parent("StepDad", "StepDadsSon")
                    .parent("StepDadsFather", "StepDad");
            Map<String, DerivedRelative> me = f.relativesOf("Me");
            assertThat(me.get("StepDad").label()).isEqualTo("Stepfather");
            assertThat(me.get("StepDad").lineage()).isEqualTo(Lineage.STEP);
            assertThat(me.get("StepDadsSon").label()).isEqualTo("Stepbrother");
            assertThat(me.get("StepDadsFather").label()).isEqualTo("Paternal step-grandfather");
            assertThat(me.values()).filteredOn(r -> r.lineage() == Lineage.STEP).noneMatch(DerivedRelative::hereditary);
            assertThat(me.get("Mum").hereditary()).isTrue();
        }
    }

    @Test
    @DisplayName("several spouses over a lifetime are all kept, with their status")
    void multipleSpouses() {
        FamilyFixture f = new FamilyFixture().male("Me", "FirstFil").female("First", "Second", "Third")
                .spouses("Me", "First", UnionStatus.WIDOWED, LocalDate.of(2001, 1, 1))
                .spouses("Me", "Second", UnionStatus.SEPARATED, null)
                .married("Me", "Third")
                .parent("FirstFil", "First");
        Map<String, DerivedRelative> me = f.relativesOf("Me");
        assertThat(me.get("First").label()).isEqualTo("Wife (widowed)");
        assertThat(me.get("Second").label()).isEqualTo("Wife (separated)");
        assertThat(me.get("Third").label()).isEqualTo("Wife");
        assertThat(me).doesNotContainKey("FirstFil"); // the late wife's father is not presented as an in-law
    }

    @Test
    @DisplayName("tree generations for layout")
    void generationsForLayout() {
        Map<UUID, Integer> generations = family.graph().generationsFrom(family.id("Kasun"));
        assertThat(generations.get(family.id("Kasun"))).isZero();
        assertThat(generations.get(family.id("Nimal"))).isEqualTo(-1);
        assertThat(generations.get(family.id("Sunil"))).isEqualTo(-2);
        assertThat(generations.get(family.id("Nadeesha"))).isZero();
        assertThat(generations.get(family.id("Lakindu"))).isEqualTo(2);
        assertThat(generations.get(family.id("Chandani"))).isEqualTo(-1);
    }
}
