package com.example

import com.example.domain.engine.CoupleGroupingHelper
import com.example.domain.engine.FamilyDisplayUnit
import com.example.domain.engine.FamilyGraphLayoutHelper
import com.example.domain.model.PartnershipStatus
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.domain.model.RelationshipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyGraphLayoutTest {

    @Test
    fun `custom cross-generation edge does not flatten parent-child generation levels`() {
        val grandpa = Person(id = "gp", fullName = "Ramaswamy")
        val parent = Person(id = "p", fullName = "Santhi")
        val child = Person(id = "c", fullName = "Chandru")

        val rels = listOf(
            Relationship(id = "r1", personAId = grandpa.id, personBId = parent.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            Relationship(id = "r2", personAId = parent.id, personBId = child.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            // Custom cross-generation link directly between grandpa and grandchild
            Relationship(
                id = "r3",
                personAId = grandpa.id,
                personBId = child.id,
                relationshipType = RelationshipType.CUSTOM.name,
                customForwardLabel = "Mentor"
            )
        )

        val levels = FamilyGraphLayoutHelper.computeGenerationLevels(
            persons = listOf(grandpa, parent, child),
            relationships = rels,
            referencePersonId = grandpa.id
        )

        assertEquals(0, levels["gp"])
        assertEquals(1, levels["p"])
        assertEquals(2, levels["c"])
    }

    @Test
    fun `disconnected secondary family component preserves its own parent-child hierarchy`() {
        val self = Person(id = "self", fullName = "Me")
        val extGrandpa = Person(id = "egp", fullName = "Grandpa B")
        val extParent = Person(id = "ep", fullName = "Parent B")
        val extChild = Person(id = "ec", fullName = "Child B")

        val rels = listOf(
            Relationship(id = "r1", personAId = extGrandpa.id, personBId = extParent.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            Relationship(id = "r2", personAId = extParent.id, personBId = extChild.id, relationshipType = RelationshipType.PARENT_CHILD.name)
        )

        val levels = FamilyGraphLayoutHelper.computeGenerationLevels(
            persons = listOf(self, extGrandpa, extParent, extChild),
            relationships = rels,
            referencePersonId = self.id
        )

        assertEquals(0, levels["self"])
        assertTrue((levels.getValue("ep")) > levels.getValue("egp"))
        assertTrue((levels.getValue("ec")) > levels.getValue("ep"))
        assertEquals(levels.getValue("egp") + 1, levels.getValue("ep"))
        assertEquals(levels.getValue("ep") + 1, levels.getValue("ec"))
    }

    @Test
    fun `guardianship bridge places ward one generation below guardian`() {
        val guardian = Person(id = "g", fullName = "Uncle")
        val ward = Person(id = "w", fullName = "Ward")
        val wardChild = Person(id = "wc", fullName = "Ward Child")

        val rels = listOf(
            Relationship(id = "g1", personAId = guardian.id, personBId = ward.id, relationshipType = RelationshipType.GUARDIANSHIP.name),
            Relationship(id = "pc1", personAId = ward.id, personBId = wardChild.id, relationshipType = RelationshipType.PARENT_CHILD.name)
        )

        val levels = FamilyGraphLayoutHelper.computeGenerationLevels(
            persons = listOf(guardian, ward, wardChild),
            relationships = rels,
            referencePersonId = guardian.id
        )

        assertEquals(0, levels["g"])
        assertEquals(1, levels["w"])
        assertEquals(2, levels["wc"])
    }

    @Test
    fun `barycenter row ordering aligns married child branches under their respective parents`() {
        val leftParent = Person(id = "lp", fullName = "Left Parent")
        val rightParent = Person(id = "rp", fullName = "Right Parent")
        val rightChild = Person(id = "rc", fullName = "Right Child")
        val rightSpouse = Person(id = "rs", fullName = "Right Spouse")
        val leftChild = Person(id = "lc", fullName = "Left Child")
        val leftSpouse = Person(id = "ls", fullName = "Left Spouse")

        // Note: rightChild appears BEFORE leftChild in person input list, so unsorted row 1 would cross lines!
        val persons = listOf(leftParent, rightParent, rightChild, rightSpouse, leftChild, leftSpouse)
        val rels = listOf(
            Relationship(id = "sib", personAId = leftParent.id, personBId = rightParent.id, relationshipType = RelationshipType.CUSTOM.name),
            Relationship(id = "m_r", personAId = rightChild.id, personBId = rightSpouse.id, relationshipType = RelationshipType.PARTNERSHIP.name, partnershipStatus = PartnershipStatus.MARRIED.name),
            Relationship(id = "m_l", personAId = leftChild.id, personBId = leftSpouse.id, relationshipType = RelationshipType.PARTNERSHIP.name, partnershipStatus = PartnershipStatus.MARRIED.name),
            Relationship(id = "pc_r", personAId = rightParent.id, personBId = rightChild.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            Relationship(id = "pc_l", personAId = leftParent.id, personBId = leftChild.id, relationshipType = RelationshipType.PARENT_CHILD.name)
        )

        val units = CoupleGroupingHelper.buildDisplayUnits(persons, rels, referencePersonId = leftParent.id)
        val levels = FamilyGraphLayoutHelper.computeGenerationLevels(persons, rels, referencePersonId = leftParent.id)
        val orderedRows = FamilyGraphLayoutHelper.buildOrderedGenerationRows(units, rels, levels)

        val row0 = orderedRows.first { it.first == 0 }.second
        val row1 = orderedRows.first { it.first == 1 }.second

        assertEquals(listOf("lp", "rp"), row0.map { (it as FamilyDisplayUnit.Single).person.id })
        // Barycenter puts leftChild's block first (under lp at slot 0) and rightChild's block second (under rp at slot 1)
        assertTrue(row1[0].members.any { it.id == "lc" })
        assertTrue(row1[1].members.any { it.id == "rc" })
    }
}
