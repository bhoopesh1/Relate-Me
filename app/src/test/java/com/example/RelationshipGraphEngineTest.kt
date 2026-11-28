package com.example

import com.example.domain.engine.RelationshipGraphEngine
import com.example.domain.model.BiologicalStatus
import com.example.domain.model.BirthOrder
import com.example.domain.model.FamilyTree
import com.example.domain.model.Gender
import com.example.domain.model.KinshipKey
import com.example.domain.model.PartnershipStatus
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.domain.model.RelationshipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RelationshipGraphEngineTest {

    private fun person(
        id: String,
        name: String,
        gender: Gender,
        birthDate: String = "",
        order: BirthOrder = BirthOrder.UNKNOWN,
        hidden: Boolean = false,
    ) = Person(
        id = id,
        fullName = name,
        gender = gender.name,
        birthDate = birthDate,
        birthOrder = order.name,
        hiddenFromGuests = hidden
    )

    private fun parentChild(id: String, parent: String, child: String, bio: BiologicalStatus = BiologicalStatus.BIOLOGICAL) =
        Relationship(
            id = id,
            personAId = parent,
            personBId = child,
            relationshipType = RelationshipType.PARENT_CHILD.name,
            biologicalStatus = bio.name
        )

    private fun spouse(id: String, a: String, b: String, status: PartnershipStatus = PartnershipStatus.MARRIED) =
        Relationship(
            id = id,
            personAId = a,
            personBId = b,
            relationshipType = RelationshipType.PARTNERSHIP.name,
            partnershipStatus = status.name
        )

    @Test
    fun `all 18 deterministic kinship and edge-case scenarios resolve accurately`() {
        val patGpa = person("pgpa", "Sundaram", Gender.MALE, "1938")
        val patGma = person("pgma", "Meenakshi", Gender.FEMALE, "1943")
        val matGpa = person("mgpa", "Raghavan", Gender.MALE, "1940")
        val matGma = person("mgma", "Lakshmi", Gender.FEMALE, "1945")

        val father = person("father", "Karthik", Gender.MALE, "1968-03-14", BirthOrder.YOUNGER)
        val elderUncle = person("periyappa", "Venkatesh", Gender.MALE, "1964", BirthOrder.ELDER)
        val youngerUncle = person("chithappa", "Bala", Gender.MALE, "1970", BirthOrder.YOUNGER)
        val patAunt = person("athai", "Revathi", Gender.FEMALE, "1972")

        val mother = person("mother", "Kavitha", Gender.FEMALE, "1972-07-09", BirthOrder.ELDER)
        val matUncle = person("mama", "Arvind", Gender.MALE, "1975", BirthOrder.YOUNGER)
        val matUncleWife = person("mami", "Deepa", Gender.FEMALE, "1977")
        val matAunt = person("chithi", "Priya", Gender.FEMALE, "1978", BirthOrder.YOUNGER)

        val self = person("self", "Aarav", Gender.MALE, "1995-04-21", BirthOrder.ELDER)
        val sister = person("sister", "Divya", Gender.FEMALE, "1998", BirthOrder.YOUNGER)
        val spouse = person("spouse", "Ananya", Gender.FEMALE, "1996")
        val spouseElderBro = person("sbro", "Vikram", Gender.MALE, "1992", BirthOrder.ELDER)

        val halfSibling = person("half", "Rohan", Gender.MALE, "2004")
        val stepParent = person("stepm", "Neha", Gender.FEMALE, "1975")
        val adoptiveSon = person("adson", "Kiran", Gender.MALE, "2018")
        val exSpouse = person("ex", "Mira", Gender.FEMALE, "1995")
        val cousinParallel = person("pcousin", "Siddharth", Gender.MALE, "1994")
        val crossCousinAndBil = person("arjun", "Arjun", Gender.MALE, "1993")
        val sibFallbackA = person("sfa", "Manoj", Gender.MALE, "1990", BirthOrder.ELDER)
        val sibFallbackB = person("sfb", "Sanjay", Gender.MALE, "1994", BirthOrder.YOUNGER)

        val hiddenParent = person("hparent", "Secret Link", Gender.MALE, "1965", hidden = true)
        val hiddenDescendant = person("hchild", "Hidden Cousin", Gender.FEMALE, "1997")

        val people = listOf(
            patGpa, patGma, matGpa, matGma,
            father, elderUncle, youngerUncle, patAunt,
            mother, matUncle, matUncleWife, matAunt,
            self, sister, spouse, spouseElderBro,
            halfSibling, stepParent, adoptiveSon, exSpouse,
            cousinParallel, crossCousinAndBil, sibFallbackA, sibFallbackB,
            hiddenParent, hiddenDescendant
        )

        val rels = listOf(
            parentChild("1", patGpa.id, father.id),
            parentChild("2", patGpa.id, elderUncle.id),
            parentChild("3", patGpa.id, youngerUncle.id),
            parentChild("4", patGpa.id, patAunt.id),
            parentChild("5", patGma.id, father.id),

            parentChild("6", matGpa.id, mother.id),
            parentChild("7", matGpa.id, matUncle.id),
            parentChild("8", matGpa.id, matAunt.id),
            parentChild("9", matGma.id, mother.id),

            parentChild("10", father.id, self.id),
            parentChild("11", mother.id, self.id),
            parentChild("12", father.id, sister.id),
            parentChild("13", mother.id, sister.id),

            // Half-sibling sharing father + stepmother
            spouse("14", father.id, stepParent.id),
            parentChild("15", father.id, halfSibling.id),
            parentChild("16", stepParent.id, halfSibling.id),

            // Adoptive child + ex-spouse
            parentChild("17", self.id, adoptiveSon.id, BiologicalStatus.ADOPTIVE),
            spouse("18", self.id, exSpouse.id, PartnershipStatus.DIVORCED),

            // Spouse + spouse's elder brother
            spouse("19", self.id, spouse.id),
            parentChild("20", matGpa.id, spouseElderBro.id).copy(personAId = "f_inlaw"), // handled below
            spouse("21", matUncle.id, matUncleWife.id),

            // Parallel & Cross cousins + Arjun ALSO Brother-in-law & Custom Mentor!
            parentChild("22", elderUncle.id, cousinParallel.id),
            parentChild("23", matUncle.id, crossCousinAndBil.id),
            spouse("24", crossCousinAndBil.id, sister.id),
            Relationship(
                id = "25",
                personAId = crossCousinAndBil.id,
                personBId = self.id,
                relationshipType = RelationshipType.CUSTOM.name,
                biologicalStatus = BiologicalStatus.SOCIAL.name,
                customForwardLabel = "Childhood Mentor",
                customInverseLabel = "Mentee",
                symmetric = false
            ),

            // Direct sibling fallback when parents unknown
            Relationship(
                id = "26",
                personAId = sibFallbackA.id,
                personBId = sibFallbackB.id,
                relationshipType = RelationshipType.SIBLING_FALLBACK.name
            ),

            // Hidden intermediate relative
            parentChild("27", matGpa.id, hiddenParent.id),
            parentChild("28", hiddenParent.id, hiddenDescendant.id)
        )

        // 1. Paternal Elder Uncle
        val rElderUncle = RelationshipGraphEngine.findAllRelationships(self.id, elderUncle.id, people, rels)
        assertTrue(rElderUncle.any { it.kinshipKey == KinshipKey.PATERNAL_ELDER_UNCLE })

        // 2. Paternal Younger Uncle
        val rYoungerUncle = RelationshipGraphEngine.findAllRelationships(self.id, youngerUncle.id, people, rels)
        assertTrue(rYoungerUncle.any { it.kinshipKey == KinshipKey.PATERNAL_YOUNGER_UNCLE })

        // 3. Maternal Uncle & Aunt (younger)
        val rMatUncle = RelationshipGraphEngine.findAllRelationships(self.id, matUncle.id, people, rels)
        assertTrue(rMatUncle.any { it.kinshipKey == KinshipKey.MATERNAL_UNCLE })
        val rMatAunt = RelationshipGraphEngine.findAllRelationships(self.id, matAunt.id, people, rels)
        assertTrue(rMatAunt.any { it.kinshipKey == KinshipKey.MATERNAL_YOUNGER_AUNT })

        // 4. Maternal Uncle's Wife
        val rMami = RelationshipGraphEngine.findAllRelationships(self.id, matUncleWife.id, people, rels)
        assertTrue(rMami.any { it.kinshipKey == KinshipKey.MATERNAL_UNCLE_WIFE })

        // 5. Paternal & Maternal Grandparents
        assertEquals(KinshipKey.PATERNAL_GRANDFATHER, RelationshipGraphEngine.findAllRelationships(self.id, patGpa.id, people, rels).first().kinshipKey)
        assertEquals(KinshipKey.MATERNAL_GRANDMOTHER, RelationshipGraphEngine.findAllRelationships(self.id, matGma.id, people, rels).first().kinshipKey)

        // 6. Sibling birth order (younger sister)
        assertTrue(RelationshipGraphEngine.findAllRelationships(self.id, sister.id, people, rels).any { it.kinshipKey == KinshipKey.YOUNGER_SISTER })

        // 7. Half-sibling
        assertTrue(RelationshipGraphEngine.findAllRelationships(self.id, halfSibling.id, people, rels).any { it.kinshipKey == KinshipKey.HALF_BROTHER })

        // 8. Step-parent
        assertTrue(RelationshipGraphEngine.findAllRelationships(self.id, stepParent.id, people, rels).any { it.kinshipKey == KinshipKey.STEP_MOTHER })

        // 9. Adoptive child
        assertTrue(RelationshipGraphEngine.findAllRelationships(self.id, adoptiveSon.id, people, rels).any { it.kinshipKey == KinshipKey.ADOPTIVE_SON })

        // 10. Divorced ex-spouse
        assertTrue(RelationshipGraphEngine.findAllRelationships(self.id, exSpouse.id, people, rels).any { it.kinshipKey == KinshipKey.FORMER_WIFE })

        // 11. Paternal Parallel Cousin
        assertTrue(RelationshipGraphEngine.findAllRelationships(self.id, cousinParallel.id, people, rels).any { it.kinshipKey == KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE })

        // 12. MULTIPLE RELATION NAMES FOR ONE PERSON (Arjun = Cross-Cousin + Brother-in-Law + Mentee/Custom)!
        val arjunRelations = RelationshipGraphEngine.findAllRelationships(self.id, crossCousinAndBil.id, people, rels)
        assertTrue("Expected at least 3 distinct relations for Arjun, got ${arjunRelations.map { it.displayTitle }}", arjunRelations.size >= 3)
        assertTrue(arjunRelations.any { it.kinshipKey == KinshipKey.CROSS_COUSIN_MALE })
        assertTrue(arjunRelations.any { it.kinshipKey == KinshipKey.BROTHER_IN_LAW })
        assertTrue(arjunRelations.any { it.kinshipKey == KinshipKey.CUSTOM && it.displayTitle == "Mentee" })

        // 13. Direct sibling fallback
        val fb = RelationshipGraphEngine.findAllRelationships(sibFallbackA.id, sibFallbackB.id, people, rels)
        assertTrue(fb.any { it.kinshipKey == KinshipKey.YOUNGER_BROTHER })

        // 14. Reference person switching flips perspective
        val revElder = RelationshipGraphEngine.findAllRelationships(sister.id, self.id, people, rels)
        assertTrue(revElder.any { it.kinshipKey == KinshipKey.ELDER_BROTHER })

        // 15. Hidden relative guard blocks non-visible paths
        val hiddenGuestView = RelationshipGraphEngine.findAllRelationships(self.id, hiddenDescendant.id, people, rels, includeHidden = false)
        assertEquals(KinshipKey.NO_VISIBLE_CONNECTION, hiddenGuestView.first().kinshipKey)

        // 16. Cycle prevention blocks making self parent of patGpa
        assertTrue(RelationshipGraphEngine.wouldCreateParentCycle(rels, self.id, patGpa.id))
        assertFalse(RelationshipGraphEngine.wouldCreateParentCycle(rels, patGpa.id, adoptiveSon.id))

        // 17. Duplicate detection
        val dups = RelationshipGraphEngine.findPotentialDuplicates(people, "Karthik", "1968-03-14")
        assertTrue(dups.any { it.id == father.id })

        // 18. Safe deletion impact preview
        val trees = listOf(FamilyTree(id = "t1", treeName = "Main", personIds = listOf(father.id, self.id)))
        val preview = RelationshipGraphEngine.previewPersonDeletion(father.id, people, rels, trees)
        assertNotNull(preview)
        assertTrue(preview!!.affectedRelationships.isNotEmpty())
        assertTrue(preview.affectedTrees.isNotEmpty())
    }
}
