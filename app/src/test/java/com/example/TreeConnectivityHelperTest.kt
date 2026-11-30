package com.example

import com.example.domain.engine.TreeConnectivityHelper
import com.example.domain.i18n.CallingNameResolver
import com.example.domain.model.FamilyTree
import com.example.domain.model.PartnershipStatus
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.domain.model.RelationshipType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TreeConnectivityHelperTest {

    @Test
    fun `trees bridged by shared member or relationship are connected while disjoint trees stay unconnected`() {
        val me = Person(id = "me", fullName = "Chandru")
        val spouse = Person(id = "sp", fullName = "Harshini")
        val spouseFather = Person(id = "sf", fullName = "Ramaswamy")
        val sharedBridge = Person(id = "br", fullName = "Santhi")
        val cousinInLinkedTree = Person(id = "co", fullName = "Nithya")
        val stranger = Person(id = "st", fullName = "Vikram")
        val strangerChild = Person(id = "stc", fullName = "Aravind")

        val mainTree = FamilyTree(
            id = "t_main",
            treeName = "Immediate Family",
            referencePersonId = me.id,
            personIds = listOf(me.id, spouse.id, sharedBridge.id)
        )
        // Bridged via marriage relationship edge: spouse -> spouseFather
        val inLawTree = FamilyTree(
            id = "t_inlaw",
            treeName = "In-Law Branch",
            personIds = listOf(spouseFather.id)
        )
        // Bridged via shared member: sharedBridge
        val maternalTree = FamilyTree(
            id = "t_mat",
            treeName = "Maternal Branch",
            personIds = listOf(sharedBridge.id, cousinInLinkedTree.id)
        )
        // Completely disconnected tree with no shared member or relationship edge
        val unrelatedTree = FamilyTree(
            id = "t_unrel",
            treeName = "Neighborhood Group",
            personIds = listOf(stranger.id, strangerChild.id)
        )

        val rels = listOf(
            Relationship(
                id = "r_mar",
                personAId = me.id,
                personBId = spouse.id,
                relationshipType = RelationshipType.PARTNERSHIP.name,
                partnershipStatus = PartnershipStatus.MARRIED.name
            ),
            Relationship(
                id = "r_inlaw",
                personAId = spouseFather.id,
                personBId = spouse.id,
                relationshipType = RelationshipType.PARENT_CHILD.name
            ),
            Relationship(
                id = "r_unrel_pc",
                personAId = stranger.id,
                personBId = strangerChild.id,
                relationshipType = RelationshipType.PARENT_CHILD.name
            )
        )

        val scope = TreeConnectivityHelper.computeScope(
            activeTree = mainTree,
            allTrees = listOf(mainTree, inLawTree, maternalTree, unrelatedTree),
            allRelationships = rels
        )

        assertEquals(setOf(mainTree.id, inLawTree.id, maternalTree.id), scope.connectedTreeIds)
        assertEquals(setOf(unrelatedTree.id), scope.unconnectedTreeIds)
        assertTrue(spouseFather.id in scope.connectedPersonIds)
        assertTrue(cousinInLinkedTree.id in scope.connectedPersonIds)
        assertFalse(stranger.id in scope.connectedPersonIds)
        assertFalse(strangerChild.id in scope.connectedPersonIds)
    }

    @Test
    fun `search scoped to connected persons finds cross-tree relatives and excludes disconnected trees`() {
        val me = Person(id = "me", fullName = "Chandru")
        val linkedRelative = Person(id = "lr", fullName = "Ramaswamy", city = "Madurai")
        val unconnectedRelative = Person(id = "ur", fullName = "Ramaswamy", city = "Madurai")

        val treeA = FamilyTree(
            id = "t_a",
            treeName = "Tree A",
            personIds = listOf(me.id)
        )
        val treeB = FamilyTree(
            id = "t_b",
            treeName = "Tree B",
            description = "Paternal lineage",
            personIds = listOf(linkedRelative.id)
        )
        val treeC = FamilyTree(
            id = "t_c",
            treeName = "Tree C",
            description = "Unconnected lineage",
            personIds = listOf(unconnectedRelative.id)
        )

        val bridgeRel = Relationship(
            id = "r_bridge",
            personAId = linkedRelative.id,
            personBId = me.id,
            relationshipType = RelationshipType.PARENT_CHILD.name
        )

        val scope = TreeConnectivityHelper.computeScope(
            activeTree = treeA,
            allTrees = listOf(treeA, treeB, treeC),
            allRelationships = listOf(bridgeRel)
        )

        val allPersons = listOf(me, linkedRelative, unconnectedRelative)
        val connectedPersons = allPersons.filter { it.id in scope.connectedPersonIds }

        val results = CallingNameResolver.searchPersonsMultilingual(
            query = "Ramaswamy",
            persons = connectedPersons,
            trees = listOf(treeA, treeB, treeC),
            customNames = emptyList(),
            relationsByPersonId = emptyMap(),
            activeLanguages = listOf("en"),
            regionCode = "IN"
        )

        assertEquals(listOf(linkedRelative.id), results.map { it.id })
    }

    @Test
    fun `empty active tree does not block searching existing trees`() {
        val alice = Person(id = "a", fullName = "Alice")
        val emptyActive = FamilyTree(id = "t_empty", treeName = "New Tree", personIds = emptyList())
        val existingTree = FamilyTree(id = "t_existing", treeName = "Existing", personIds = listOf(alice.id))

        val scope = TreeConnectivityHelper.computeScope(
            activeTree = emptyActive,
            allTrees = listOf(emptyActive, existingTree),
            allRelationships = emptyList()
        )

        assertEquals(setOf(emptyActive.id, existingTree.id), scope.connectedTreeIds)
        assertTrue(scope.unconnectedTreeIds.isEmpty())
        assertTrue(alice.id in scope.connectedPersonIds)
    }

    @Test
    fun `partitionImmediateAndOtherTrees always puts My Immediate Family first and groups remaining trees`() {
        val harshiniTree = FamilyTree(
            id = "t_harshini",
            treeName = "Harshini",
            branchCategory = "IN_LAW"
        )
        val immediateTree = FamilyTree(
            id = "t_core",
            treeName = "My Immediate Family",
            branchCategory = "CORE"
        )
        val ramaswamyTree = FamilyTree(
            id = "t_rama",
            treeName = "Ramaswamy's father and co Family",
            branchCategory = "EXTENDED"
        )
        val archivedTree = FamilyTree(
            id = "t_archived",
            treeName = "Archived Branch",
            branchCategory = "EXTENDED",
            archived = true
        )

        val defaultPartition = TreeConnectivityHelper.partitionImmediateAndOtherTrees(
            trees = listOf(harshiniTree, ramaswamyTree, immediateTree, archivedTree),
            includeArchived = false
        )

        assertEquals(immediateTree.id, defaultPartition.primaryImmediateTree?.id)
        assertEquals(
            listOf(harshiniTree.id, ramaswamyTree.id),
            defaultPartition.otherTrees.map { it.id }
        )

        val withArchived = TreeConnectivityHelper.partitionImmediateAndOtherTrees(
            trees = listOf(harshiniTree, archivedTree, immediateTree),
            includeArchived = true
        )
        assertEquals(immediateTree.id, withArchived.primaryImmediateTree?.id)
        assertEquals(
            listOf(harshiniTree.id, archivedTree.id),
            withArchived.otherTrees.map { it.id }
        )
    }

    @Test
    fun `partitionImmediateAndOtherTrees falls back to spaceSelfPersonId when immediate tree was renamed`() {
        val alphaTree = FamilyTree(
            id = "t_alpha",
            treeName = "Alpha Branch",
            branchCategory = "EXTENDED",
            referencePersonId = "other"
        )
        val selfTree = FamilyTree(
            id = "t_self",
            treeName = "Chandru Home Branch",
            branchCategory = "EXTENDED",
            referencePersonId = "me_self"
        )

        val partitioned = TreeConnectivityHelper.partitionImmediateAndOtherTrees(
            trees = listOf(alphaTree, selfTree),
            spaceSelfPersonId = "me_self"
        )

        assertEquals(selfTree.id, partitioned.primaryImmediateTree?.id)
        assertEquals(listOf(alphaTree.id), partitioned.otherTrees.map { it.id })
    }
}

