package com.example.domain.engine

import com.example.domain.model.BiologicalStatus
import com.example.domain.model.PartnershipStatus
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.domain.model.RelationshipType

sealed interface FamilyDisplayUnit {
    val unitId: String
    val members: List<Person>

    data class Single(val person: Person) : FamilyDisplayUnit {
        override val unitId: String = person.id
        override val members: List<Person> = listOf(person)
    }

    /**
     * A unified Family Block representing either:
     * - A married couple + any of their unmarried dependents (children/household), OR
     * - An unmarried family household (e.g., unmarried parent + unmarried children, or unmarried siblings).
     *
     * Whenever an unmarried member marries, they move out into their own separate married FamilyBlock.
     */
    data class FamilyBlock(
        override val unitId: String,
        val marriageRelationship: Relationship? = null,
        val headPartnerA: Person,
        val headPartnerB: Person? = null,
        val unmarriedDependents: List<Person> = emptyList(),
    ) : FamilyDisplayUnit {
        override val members: List<Person> = buildList {
            add(headPartnerA)
            if (headPartnerB != null && headPartnerB.id != headPartnerA.id) {
                add(headPartnerB)
            }
            unmarriedDependents.forEach { dep ->
                if (none { it.id == dep.id }) add(dep)
            }
        }

        val isMarriedUnit: Boolean
            get() = marriageRelationship != null && headPartnerB != null

        fun contains(personId: String): Boolean = members.any { it.id == personId }
    }
}

object CoupleGroupingHelper {

    fun isActiveMarriage(relationship: Relationship): Boolean {
        if (relationship.typeEnum != RelationshipType.PARTNERSHIP) return false
        return relationship.partnershipEnum == PartnershipStatus.MARRIED ||
            relationship.partnershipEnum == PartnershipStatus.NONE
    }

    private sealed interface FamilyOwner {
        data class Married(val unitId: String) : FamilyOwner
        data class UnmarriedRoot(val rootPersonId: String) : FamilyOwner
    }

    private data class MarriagePair(
        val unitId: String,
        val relationship: Relationship,
        val partnerA: Person,
        val partnerB: Person,
    )

    fun buildDisplayUnits(
        persons: List<Person>,
        relationships: List<Relationship>,
        referencePersonId: String? = null,
    ): List<FamilyDisplayUnit> {
        if (persons.isEmpty()) return emptyList()

        val personById = persons.associateBy { it.id }
        val indexById = persons.mapIndexed { idx, p -> p.id to idx }.toMap()

        // 1. Identify all active married couples; each active marriage creates a separate married FamilyBlock.
        val candidateMarriages = relationships
            .filter { rel ->
                isActiveMarriage(rel) &&
                    rel.personAId != rel.personBId &&
                    rel.personAId in personById &&
                    rel.personBId in personById
            }
            .sortedWith(
                compareByDescending<Relationship> {
                    it.personAId == referencePersonId || it.personBId == referencePersonId
                }.thenBy {
                    minOf(indexById[it.personAId] ?: Int.MAX_VALUE, indexById[it.personBId] ?: Int.MAX_VALUE)
                }
            )

        val pairedPersonIds = mutableSetOf<String>()
        val pairByUnitId = linkedMapOf<String, MarriagePair>()
        val pairByPersonId = mutableMapOf<String, MarriagePair>()

        for (rel in candidateMarriages) {
            if (rel.personAId in pairedPersonIds || rel.personBId in pairedPersonIds) continue
            val rawA = personById[rel.personAId] ?: continue
            val rawB = personById[rel.personBId] ?: continue

            val (firstPartner, secondPartner) = when {
                rawB.id == referencePersonId -> rawB to rawA
                rawA.id == referencePersonId -> rawA to rawB
                (indexById[rawA.id] ?: 0) <= (indexById[rawB.id] ?: 0) -> rawA to rawB
                else -> rawB to rawA
            }

            val unitId = "couple_${rel.id}"
            val pair = MarriagePair(
                unitId = unitId,
                relationship = rel,
                partnerA = firstPartner,
                partnerB = secondPartner
            )
            pairedPersonIds.add(firstPartner.id)
            pairedPersonIds.add(secondPartner.id)
            pairByUnitId[unitId] = pair
            pairByPersonId[firstPartner.id] = pair
            pairByPersonId[secondPartner.id] = pair
        }

        // 2. Build parent lookup for unmarried persons (preferring non-STEP links, falling back to STEP if needed).
        val allParentLinks = relationships.filter { rel ->
            rel.typeEnum == RelationshipType.PARENT_CHILD &&
                rel.personAId != rel.personBId &&
                rel.personAId in personById &&
                rel.personBId in personById
        }
        val nonStepParentsByChild = allParentLinks
            .filter { it.bioEnum != BiologicalStatus.STEP }
            .groupBy { it.personBId }
            .mapValues { (_, rels) -> rels.mapNotNull { personById[it.personAId] }.distinctBy { it.id } }
        val stepParentsByChild = allParentLinks
            .groupBy { it.personBId }
            .mapValues { (_, rels) -> rels.mapNotNull { personById[it.personAId] }.distinctBy { it.id } }

        // Choose at most ONE primary parent per unmarried child so divorced/separated parents never merge.
        val primaryParentOf = mutableMapOf<String, String>()
        for (person in persons) {
            if (person.id in pairedPersonIds) continue
            val parents = nonStepParentsByChild[person.id]?.takeIf { it.isNotEmpty() }
                ?: stepParentsByChild[person.id].orEmpty()
            if (parents.isEmpty()) continue

            val parentIds = parents.map { it.id }.toSet()
            val marriedCoupleParent = parents.firstOrNull { parent ->
                val pair = pairByPersonId[parent.id]
                pair != null && pair.partnerA.id in parentIds && pair.partnerB.id in parentIds
            }?.let { pairByPersonId[it.id]?.partnerA }

            val chosenParent = marriedCoupleParent
                ?: parents.firstOrNull { it.id in pairedPersonIds && it.id == referencePersonId }
                ?: parents.firstOrNull { it.id in pairedPersonIds }
                ?: parents.firstOrNull { it.id == referencePersonId }
                ?: parents.minByOrNull { indexById[it.id] ?: Int.MAX_VALUE }

            if (chosenParent != null) {
                primaryParentOf[person.id] = chosenParent.id
            }
        }

        // 3. Climb parent pointers to find the initial family owner for every person.
        fun resolveBaseOwner(personId: String): FamilyOwner {
            val visited = mutableSetOf<String>()
            var curr = personId
            while (true) {
                val married = pairByPersonId[curr]
                if (married != null) return FamilyOwner.Married(married.unitId)
                val parentId = primaryParentOf[curr]
                if (parentId == null || !visited.add(parentId)) {
                    return FamilyOwner.UnmarriedRoot(curr)
                }
                curr = parentId
            }
        }

        val ownerByPersonId = mutableMapOf<String, FamilyOwner>()
        for (person in persons) {
            ownerByPersonId[person.id] = resolveBaseOwner(person.id)
        }

        // 4. Unify unmarried sibling components (SIBLING_FALLBACK without STEP) when they aren't separated by marriage.
        val unmarriedSiblingEdges = relationships.filter { rel ->
            rel.typeEnum == RelationshipType.SIBLING_FALLBACK &&
                rel.bioEnum != BiologicalStatus.STEP &&
                rel.personAId != rel.personBId &&
                rel.personAId in personById &&
                rel.personBId in personById &&
                rel.personAId !in pairedPersonIds &&
                rel.personBId !in pairedPersonIds
        }

        for (rel in unmarriedSiblingEdges) {
            val ownerA = ownerByPersonId[rel.personAId] ?: continue
            val ownerB = ownerByPersonId[rel.personBId] ?: continue
            if (ownerA == ownerB) continue

            when {
                ownerA is FamilyOwner.UnmarriedRoot && ownerB is FamilyOwner.UnmarriedRoot -> {
                    val preferredRoot = when {
                        ownerA.rootPersonId == referencePersonId -> ownerA.rootPersonId
                        ownerB.rootPersonId == referencePersonId -> ownerB.rootPersonId
                        (indexById[ownerA.rootPersonId] ?: Int.MAX_VALUE) <=
                            (indexById[ownerB.rootPersonId] ?: Int.MAX_VALUE) -> ownerA.rootPersonId
                        else -> ownerB.rootPersonId
                    }
                    val absorbedRoot = if (preferredRoot == ownerA.rootPersonId) ownerB.rootPersonId else ownerA.rootPersonId
                    ownerByPersonId.entries.forEach { entry ->
                        if (entry.value == FamilyOwner.UnmarriedRoot(absorbedRoot)) {
                            entry.setValue(FamilyOwner.UnmarriedRoot(preferredRoot))
                        }
                    }
                }
                ownerA is FamilyOwner.Married && ownerB is FamilyOwner.UnmarriedRoot -> {
                    ownerByPersonId.entries.forEach { entry ->
                        if (entry.value == ownerB) entry.setValue(ownerA)
                    }
                }
                ownerB is FamilyOwner.Married && ownerA is FamilyOwner.UnmarriedRoot -> {
                    ownerByPersonId.entries.forEach { entry ->
                        if (entry.value == ownerA) entry.setValue(ownerB)
                    }
                }
            }
        }

        // 5. Assemble display units preserving deterministic member order.
        val marriedDependentsByUnitId = mutableMapOf<String, MutableList<Person>>()
        val unmarriedGroupsByRootId = linkedMapOf<String, MutableList<Person>>()

        for (person in persons) {
            when (val owner = ownerByPersonId[person.id]) {
                is FamilyOwner.Married -> {
                    val pair = pairByUnitId[owner.unitId]
                    if (pair != null && person.id != pair.partnerA.id && person.id != pair.partnerB.id) {
                        marriedDependentsByUnitId.getOrPut(owner.unitId) { mutableListOf() }.add(person)
                    }
                }
                is FamilyOwner.UnmarriedRoot -> {
                    unmarriedGroupsByRootId.getOrPut(owner.rootPersonId) { mutableListOf() }.add(person)
                }
                null -> Unit
            }
        }

        val emittedOwnerKeys = mutableSetOf<FamilyOwner>()
        val units = mutableListOf<FamilyDisplayUnit>()

        for (person in persons) {
            val owner = ownerByPersonId[person.id] ?: continue
            if (!emittedOwnerKeys.add(owner)) continue

            when (owner) {
                is FamilyOwner.Married -> {
                    val pair = pairByUnitId[owner.unitId] ?: continue
                    val deps = marriedDependentsByUnitId[owner.unitId].orEmpty()
                    units.add(
                        FamilyDisplayUnit.FamilyBlock(
                            unitId = pair.unitId,
                            marriageRelationship = pair.relationship,
                            headPartnerA = pair.partnerA,
                            headPartnerB = pair.partnerB,
                            unmarriedDependents = deps
                        )
                    )
                }
                is FamilyOwner.UnmarriedRoot -> {
                    val members = unmarriedGroupsByRootId[owner.rootPersonId].orEmpty()
                    if (members.size <= 1) {
                        val solo = members.firstOrNull() ?: person
                        units.add(FamilyDisplayUnit.Single(solo))
                    } else {
                        val head = personById[owner.rootPersonId] ?: members.first()
                        val dependents = members.filter { it.id != head.id }
                        units.add(
                            FamilyDisplayUnit.FamilyBlock(
                                unitId = "family_${head.id}",
                                marriageRelationship = null,
                                headPartnerA = head,
                                headPartnerB = null,
                                unmarriedDependents = dependents
                            )
                        )
                    }
                }
            }
        }

        return units
    }

    fun unitIdForPerson(
        personId: String,
        units: List<FamilyDisplayUnit>,
        splitUnitIds: Set<String> = emptySet(),
    ): String {
        val block = units.filterIsInstance<FamilyDisplayUnit.FamilyBlock>()
            .firstOrNull { it.contains(personId) }
        return if (block != null && block.unitId !in splitUnitIds && block.marriageRelationship?.id !in splitUnitIds) {
            block.unitId
        } else {
            personId
        }
    }
}
