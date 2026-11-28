package com.example.domain.engine

import com.example.domain.model.BiologicalStatus
import com.example.domain.model.BirthOrder
import com.example.domain.model.DeletionImpactPreview
import com.example.domain.model.EdgeColorToken
import com.example.domain.model.EdgeLineStyle
import com.example.domain.model.FamilyTree
import com.example.domain.model.Gender
import com.example.domain.model.KinshipKey
import com.example.domain.model.KinshipStep
import com.example.domain.model.PartnershipStatus
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.domain.model.RelationshipType
import com.example.domain.model.ResolvedRelation

/**
 * Pure deterministic graph engine for kinship resolution, cycle detection,
 * privacy-respecting subgraph traversal, and multi-relation path discovery.
 */
object RelationshipGraphEngine {

    private data class TraversalEdge(
        val fromId: String,
        val toId: String,
        val rel: Relationship,
        val kind: EdgeKind,
        val stepLabel: String,
    )

    private enum class EdgeKind {
        UP_PARENT,       // child -> parent
        DOWN_CHILD,      // parent -> child
        SPOUSE,          // active or widowed partnership
        EX_SPOUSE,       // divorced / separated
        SIBLING_DIRECT,  // fallback sibling edge when parents unknown
        GUARDIAN_UP,     // ward -> guardian
        WARD_DOWN,       // guardian -> ward
        CUSTOM_FORWARD,  // personA -> personB
        CUSTOM_INVERSE   // personB -> personA
    }

    /**
     * Prevents circular parent-child loops (e.g. making a descendant an ancestor).
     */
    fun wouldCreateParentCycle(
        relationships: List<Relationship>,
        proposedParentId: String,
        proposedChildId: String,
    ): Boolean {
        if (proposedParentId == proposedChildId) return true
        // If proposedChildId is already an ancestor of proposedParentId, adding parent->child creates a cycle.
        val parentsByChild = mutableMapOf<String, MutableList<String>>()
        relationships.filter { it.typeEnum == RelationshipType.PARENT_CHILD }.forEach { rel ->
            parentsByChild.getOrPut(rel.personBId) { mutableListOf() }.add(rel.personAId)
        }
        val visited = mutableSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(proposedParentId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current == proposedChildId) return true
            if (!visited.add(current)) continue
            parentsByChild[current]?.forEach { ancestor ->
                if (!visited.contains(ancestor)) queue.add(ancestor)
            }
        }
        return false
    }

    fun findPotentialDuplicates(
        persons: List<Person>,
        candidateName: String,
        candidateBirthDate: String = "",
    ): List<Person> {
        val normalized = candidateName.trim().lowercase()
        if (normalized.isEmpty()) return emptyList()
        return persons.filter { person ->
            val pName = person.fullName.trim().lowercase()
            val pNick = person.nickname.trim().lowercase()
            val nameSimilar = pName == normalized ||
                pNick == normalized ||
                (normalized.length >= 3 && (pName.contains(normalized) || normalized.contains(pName)))
            val birthMatches = candidateBirthDate.isNotBlank() &&
                person.birthDate.isNotBlank() &&
                person.birthDate.take(4) == candidateBirthDate.take(4)
            nameSimilar || birthMatches
        }
    }

    fun previewPersonDeletion(
        personId: String,
        persons: List<Person>,
        relationships: List<Relationship>,
        trees: List<FamilyTree>,
    ): DeletionImpactPreview? {
        val target = persons.firstOrNull { it.id == personId } ?: return null
        val affectedRels = relationships.filter { it.personAId == personId || it.personBId == personId }
        val affectedTrees = trees.filter { personId in it.personIds || personId in it.rootPersonIds || personId == it.referencePersonId }
        val hasParents = affectedRels.any { it.typeEnum == RelationshipType.PARENT_CHILD && it.personBId == personId }
        val hasChildren = affectedRels.any { it.typeEnum == RelationshipType.PARENT_CHILD && it.personAId == personId }
        val warning = when {
            hasParents && hasChildren ->
                "Removing ${target.fullName} will unlink ${affectedRels.size} connection(s) and disconnect ancestors from descendants unless parents/children are re-linked."
            affectedRels.isNotEmpty() ->
                "Removing ${target.fullName} will delete ${affectedRels.size} direct relationship record(s) across ${affectedTrees.size} tree(s)."
            else -> null
        }
        return DeletionImpactPreview(
            person = target,
            affectedRelationships = affectedRels,
            affectedTrees = affectedTrees,
            orphanedConnectionsWarning = warning
        )
    }

    /**
     * Computes ALL valid relationship names and paths between two visible people.
     * Supports multiple relation names for one person (e.g. blood + marriage + custom).
     */
    fun findAllRelationships(
        fromPersonId: String,
        toPersonId: String,
        allPersons: List<Person>,
        allRelationships: List<Relationship>,
        includeHidden: Boolean = true,
        maxDepth: Int = 5,
    ): List<ResolvedRelation> {
        val visiblePersons = if (includeHidden) allPersons else allPersons.filter { !it.hiddenFromGuests }
        val personMap = visiblePersons.associateBy { it.id }
        val fromPerson = personMap[fromPersonId]
        val toPerson = personMap[toPersonId]
        if (fromPerson == null || toPerson == null) {
            return listOf(
                ResolvedRelation(
                    kinshipKey = KinshipKey.NO_VISIBLE_CONNECTION,
                    displayTitle = KinshipKey.NO_VISIBLE_CONNECTION.defaultEnglishTitle,
                    chainDescription = "No visible connection",
                    explanation = "One or both profiles are hidden or missing from your visible trees.",
                    steps = emptyList(),
                    missingLinkHint = "Check tree visibility permissions or add the missing relative profile.",
                    priorityScore = 999
                )
            )
        }
        if (fromPersonId == toPersonId) {
            return listOf(
                ResolvedRelation(
                    kinshipKey = KinshipKey.SELF,
                    displayTitle = KinshipKey.SELF.defaultEnglishTitle,
                    chainDescription = fromPerson.fullName,
                    explanation = "${fromPerson.fullName} is the current reference person.",
                    steps = emptyList(),
                    priorityScore = 0
                )
            )
        }

        val visibleRels = allRelationships.filter {
            personMap.containsKey(it.personAId) && personMap.containsKey(it.personBId)
        }
        val adjacency = buildAdjacency(visibleRels, personMap)

        // Collect all simple paths up to maxDepth
        val foundPaths = mutableListOf<List<TraversalEdge>>()
        val currentPath = mutableListOf<TraversalEdge>()
        val visited = mutableSetOf(fromPersonId)

        fun dfs(currentId: String, depth: Int) {
            if (depth > maxDepth) return
            val edges = adjacency[currentId].orEmpty()
            for (edge in edges) {
                if (edge.toId in visited) continue
                currentPath.add(edge)
                if (edge.toId == toPersonId) {
                    foundPaths.add(currentPath.toList())
                } else if (depth < maxDepth) {
                    visited.add(edge.toId)
                    dfs(edge.toId, depth + 1)
                    visited.remove(edge.toId)
                }
                currentPath.removeAt(currentPath.lastIndex)
            }
        }

        dfs(fromPersonId, 1)

        if (foundPaths.isEmpty()) {
            val missingHint = if (!includeHidden && allPersons.any { it.id == toPersonId && it.hiddenFromGuests }) {
                "No visible connection was found because a linking relative is hidden from guests."
            } else {
                "No visible connection was found. Add a parent, spouse, or custom link to connect ${fromPerson.fullName} and ${toPerson.fullName}."
            }
            return listOf(
                ResolvedRelation(
                    kinshipKey = KinshipKey.NO_VISIBLE_CONNECTION,
                    displayTitle = KinshipKey.NO_VISIBLE_CONNECTION.defaultEnglishTitle,
                    chainDescription = "${fromPerson.fullName} ? ${toPerson.fullName}",
                    explanation = missingHint,
                    steps = emptyList(),
                    missingLinkHint = missingHint,
                    priorityScore = 999
                )
            )
        }

        val resolved = foundPaths.mapNotNull { path ->
            classifyPath(fromPerson, toPerson, path, personMap, visibleRels)
        }

        // Deduplicate canonical kinship keys while keeping all genuinely distinct relation names stacked!
        return resolved
            .sortedWith(compareBy<ResolvedRelation> { it.priorityScore }.thenBy { it.steps.size })
            .distinctBy {
                if (it.kinshipKey == KinshipKey.CUSTOM || it.kinshipKey == KinshipKey.EXTENDED_RELATIVE) {
                    "${it.kinshipKey.name}|${it.customRelationId ?: ""}|${it.displayTitle}|${it.steps.size}"
                } else {
                    it.kinshipKey.name
                }
            }
    }

    private fun buildAdjacency(
        rels: List<Relationship>,
        personMap: Map<String, Person>,
    ): Map<String, List<TraversalEdge>> {
        val adj = mutableMapOf<String, MutableList<TraversalEdge>>()
        for (rel in rels) {
            val a = personMap[rel.personAId] ?: continue
            val b = personMap[rel.personBId] ?: continue
            when (rel.typeEnum) {
                RelationshipType.PARENT_CHILD -> {
                    val parentRole = when (a.genderEnum) {
                        Gender.MALE -> "Father"
                        Gender.FEMALE -> "Mother"
                        else -> "Parent"
                    }
                    val childRole = when (b.genderEnum) {
                        Gender.MALE -> "Son"
                        Gender.FEMALE -> "Daughter"
                        else -> "Child"
                    }
                    val mod = bioPrefix(rel.bioEnum)
                    adj.getOrPut(a.id) { mutableListOf() }.add(
                        TraversalEdge(a.id, b.id, rel, EdgeKind.DOWN_CHILD, "$mod$childRole")
                    )
                    adj.getOrPut(b.id) { mutableListOf() }.add(
                        TraversalEdge(b.id, a.id, rel, EdgeKind.UP_PARENT, "$mod$parentRole")
                    )
                }

                RelationshipType.PARTNERSHIP -> {
                    val isEnded = rel.partnershipEnum == PartnershipStatus.DIVORCED ||
                        rel.partnershipEnum == PartnershipStatus.SEPARATED
                    val kind = if (isEnded) EdgeKind.EX_SPOUSE else EdgeKind.SPOUSE
                    val prefix = when (rel.partnershipEnum) {
                        PartnershipStatus.DIVORCED -> "Former "
                        PartnershipStatus.SEPARATED -> "Separated "
                        PartnershipStatus.WIDOWED -> "Late "
                        else -> ""
                    }
                    val labelAB = prefix + when (b.genderEnum) {
                        Gender.FEMALE -> "Wife"
                        Gender.MALE -> "Husband"
                        else -> "Spouse"
                    }
                    val labelBA = prefix + when (a.genderEnum) {
                        Gender.FEMALE -> "Wife"
                        Gender.MALE -> "Husband"
                        else -> "Spouse"
                    }
                    adj.getOrPut(a.id) { mutableListOf() }.add(
                        TraversalEdge(a.id, b.id, rel, kind, labelAB)
                    )
                    adj.getOrPut(b.id) { mutableListOf() }.add(
                        TraversalEdge(b.id, a.id, rel, kind, labelBA)
                    )
                }

                RelationshipType.SIBLING_FALLBACK -> {
                    val mod = if (rel.bioEnum == BiologicalStatus.STEP) "Step-"
                    else if (rel.bioEnum == BiologicalStatus.UNKNOWN) ""
                    else ""
                    val labelAB = mod + when (b.genderEnum) {
                        Gender.MALE -> "Brother"
                        Gender.FEMALE -> "Sister"
                        else -> "Sibling"
                    }
                    val labelBA = mod + when (a.genderEnum) {
                        Gender.MALE -> "Brother"
                        Gender.FEMALE -> "Sister"
                        else -> "Sibling"
                    }
                    adj.getOrPut(a.id) { mutableListOf() }.add(
                        TraversalEdge(a.id, b.id, rel, EdgeKind.SIBLING_DIRECT, labelAB)
                    )
                    adj.getOrPut(b.id) { mutableListOf() }.add(
                        TraversalEdge(b.id, a.id, rel, EdgeKind.SIBLING_DIRECT, labelBA)
                    )
                }

                RelationshipType.GUARDIANSHIP -> {
                    adj.getOrPut(a.id) { mutableListOf() }.add(
                        TraversalEdge(a.id, b.id, rel, EdgeKind.WARD_DOWN, "Ward")
                    )
                    adj.getOrPut(b.id) { mutableListOf() }.add(
                        TraversalEdge(b.id, a.id, rel, EdgeKind.GUARDIAN_UP, "Guardian")
                    )
                }

                RelationshipType.CUSTOM -> {
                    val forward = rel.customForwardLabel.ifBlank { "Custom Relation" }
                    val inverse = if (rel.symmetric) forward else rel.customInverseLabel.ifBlank { forward }
                    adj.getOrPut(a.id) { mutableListOf() }.add(
                        TraversalEdge(a.id, b.id, rel, EdgeKind.CUSTOM_FORWARD, forward)
                    )
                    adj.getOrPut(b.id) { mutableListOf() }.add(
                        TraversalEdge(b.id, a.id, rel, EdgeKind.CUSTOM_INVERSE, inverse)
                    )
                }
            }
        }
        return adj
    }

    private fun bioPrefix(status: BiologicalStatus): String = when (status) {
        BiologicalStatus.ADOPTIVE -> "Adoptive "
        BiologicalStatus.STEP -> "Step-"
        BiologicalStatus.FOSTER -> "Foster "
        else -> ""
    }

    private fun classifyPath(
        from: Person,
        to: Person,
        path: List<TraversalEdge>,
        personMap: Map<String, Person>,
        allRels: List<Relationship>,
    ): ResolvedRelation? {
        val steps = path.map { e ->
            KinshipStep(
                fromPersonId = e.fromId,
                toPersonId = e.toId,
                relationshipId = e.rel.id,
                stepTitle = e.stepLabel,
                relationshipType = e.rel.typeEnum,
                biologicalStatus = e.rel.bioEnum,
                partnershipStatus = e.rel.partnershipEnum,
                customLabel = if (e.rel.typeEnum == RelationshipType.CUSTOM) e.stepLabel else ""
            )
        }
        val chainText = buildString {
            append(from.fullName)
            path.forEach { e ->
                val targetName = personMap[e.toId]?.fullName ?: "Relative"
                append(" → (${e.stepLabel}) $targetName")
            }
        }

        // Handle direct 1-hop CUSTOM relationship first
        if (path.size == 1 && (path[0].kind == EdgeKind.CUSTOM_FORWARD || path[0].kind == EdgeKind.CUSTOM_INVERSE)) {
            val e = path[0]
            val label = e.stepLabel
            return ResolvedRelation(
                kinshipKey = KinshipKey.CUSTOM,
                displayTitle = label,
                chainDescription = chainText,
                explanation = "${to.fullName} has a custom relationship ($label) with ${from.fullName}.",
                steps = steps,
                biologicalModifier = e.rel.bioEnum.displayLabel,
                customColorToken = EdgeColorToken.safeValueOf(e.rel.customColorToken),
                customLineStyle = EdgeLineStyle.safeValueOf(e.rel.customLineStyle),
                priorityScore = 25,
                customRelationId = e.rel.id,
                customForwardOrInverseLabel = label
            )
        }

        val kinds = path.map { it.kind }

        // 1-hop direct
        if (path.size == 1) {
            val e = path[0]
            return when (e.kind) {
                EdgeKind.UP_PARENT -> classifyParent(from, to, e, chainText, steps)
                EdgeKind.DOWN_CHILD -> classifyChild(from, to, e, chainText, steps)
                EdgeKind.SPOUSE -> classifySpouse(from, to, e, ended = false, chainText, steps)
                EdgeKind.EX_SPOUSE -> classifySpouse(from, to, e, ended = true, chainText, steps)
                EdgeKind.GUARDIAN_UP -> buildResolved(KinshipKey.GUARDIAN, chainText, steps, "${to.fullName} is ${from.fullName}'s guardian.", 22)
                EdgeKind.WARD_DOWN -> buildResolved(KinshipKey.WARD, chainText, steps, "${to.fullName} is under ${from.fullName}'s guardianship.", 22)
                EdgeKind.SIBLING_DIRECT -> classifyDirectSiblingFallback(from, to, e, chainText, steps)
                else -> null
            }
        }

        // 2-hop patterns
        if (path.size == 2) {
            val k0 = kinds[0]
            val k1 = kinds[1]
            // Siblings via shared parent (UP_PARENT -> DOWN_CHILD)
            if (k0 == EdgeKind.UP_PARENT && k1 == EdgeKind.DOWN_CHILD) {
                return classifySiblingViaParent(from, to, path, chainText, steps, allRels)
            }
            // Grandparent (UP_PARENT -> UP_PARENT)
            if (k0 == EdgeKind.UP_PARENT && k1 == EdgeKind.UP_PARENT) {
                val p = personMap[path[0].toId]
                val isPaternal = p?.genderEnum == Gender.MALE
                val isMaternal = p?.genderEnum == Gender.FEMALE
                val key = when {
                    isPaternal && to.genderEnum == Gender.MALE -> KinshipKey.PATERNAL_GRANDFATHER
                    isPaternal && to.genderEnum == Gender.FEMALE -> KinshipKey.PATERNAL_GRANDMOTHER
                    isMaternal && to.genderEnum == Gender.MALE -> KinshipKey.MATERNAL_GRANDFATHER
                    isMaternal && to.genderEnum == Gender.FEMALE -> KinshipKey.MATERNAL_GRANDMOTHER
                    to.genderEnum == Gender.FEMALE -> KinshipKey.PATERNAL_GRANDMOTHER
                    else -> KinshipKey.PATERNAL_GRANDFATHER
                }
                return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s ${key.defaultEnglishTitle.lowercase()} via ${p?.fullName ?: "parent"}.", 12)
            }
            // Grandchild (DOWN_CHILD -> DOWN_CHILD)
            if (k0 == EdgeKind.DOWN_CHILD && k1 == EdgeKind.DOWN_CHILD) {
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.GRANDDAUGHTER else KinshipKey.GRANDSON
                return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s ${key.defaultEnglishTitle.lowercase()}.", 12)
            }
            // Step-parent (UP_PARENT -> SPOUSE) when spouse is NOT already biological parent
            if (k0 == EdgeKind.UP_PARENT && k1 == EdgeKind.SPOUSE) {
                val parentId = path[0].toId
                val isAlreadyParent = allRels.any {
                    it.typeEnum == RelationshipType.PARENT_CHILD && it.personAId == to.id && it.personBId == from.id
                }
                if (isAlreadyParent) return null // Avoid redundant step-parent label for biological co-parent
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.STEP_MOTHER else KinshipKey.STEP_FATHER
                return buildResolved(key, chainText, steps, "${to.fullName} is married to ${from.fullName}'s parent (${personMap[parentId]?.fullName ?: ""}).", 18, bioModifier = "Step")
            }
            // Step-child (SPOUSE -> DOWN_CHILD)
            if (k0 == EdgeKind.SPOUSE && k1 == EdgeKind.DOWN_CHILD) {
                val isAlreadyChild = allRels.any {
                    it.typeEnum == RelationshipType.PARENT_CHILD && it.personAId == from.id && it.personBId == to.id
                }
                if (isAlreadyChild) return null
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.STEP_DAUGHTER else KinshipKey.STEP_SON
                return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s spouse's child from another union.", 18, bioModifier = "Step")
            }
            // Parents-in-law (SPOUSE -> UP_PARENT)
            if (k0 == EdgeKind.SPOUSE && k1 == EdgeKind.UP_PARENT) {
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.MOTHER_IN_LAW else KinshipKey.FATHER_IN_LAW
                return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s spouse's parent.", 16)
            }
            // Child-in-law (DOWN_CHILD -> SPOUSE)
            if (k0 == EdgeKind.DOWN_CHILD && k1 == EdgeKind.SPOUSE) {
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.DAUGHTER_IN_LAW else KinshipKey.SON_IN_LAW
                return buildResolved(key, chainText, steps, "${to.fullName} is married to ${from.fullName}'s child.", 16)
            }
            // Direct sibling fallback + child -> Nephew/Niece
            if (k0 == EdgeKind.SIBLING_DIRECT && k1 == EdgeKind.DOWN_CHILD) {
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.NIECE else KinshipKey.NEPHEW
                return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s sibling's child.", 17)
            }
            // Parent + direct sibling fallback -> Uncle/Aunt
            if (k0 == EdgeKind.UP_PARENT && k1 == EdgeKind.SIBLING_DIRECT) {
                val parent = personMap[path[0].toId]
                return classifyUncleOrAunt(from, to, parent, path[1].rel, chainText, steps)
            }
            // Spouse + direct sibling fallback -> Brother/Sister-in-law
            if (k0 == EdgeKind.SPOUSE && k1 == EdgeKind.SIBLING_DIRECT) {
                val spouse = personMap[path[0].toId]
                return classifySpouseSibling(to, spouse, chainText, steps)
            }
            // Direct sibling fallback + Spouse -> Brother/Sister-in-law
            if (k0 == EdgeKind.SIBLING_DIRECT && k1 == EdgeKind.SPOUSE) {
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.SISTER_IN_LAW else KinshipKey.BROTHER_IN_LAW
                return buildResolved(key, chainText, steps, "${to.fullName} is married to ${from.fullName}'s sibling.", 17)
            }
            // Direct sibling fallback -> Parent => Parent
            if (k0 == EdgeKind.SIBLING_DIRECT && k1 == EdgeKind.UP_PARENT) {
                return classifyParent(from, to, path[1], chainText, steps)
            }
            // Direct child -> sibling fallback => Child
            if (k0 == EdgeKind.DOWN_CHILD && k1 == EdgeKind.SIBLING_DIRECT) {
                return classifyChild(from, to, path[1], chainText, steps)
            }
            // Sibling -> sibling fallback => Sibling
            if (k0 == EdgeKind.SIBLING_DIRECT && k1 == EdgeKind.SIBLING_DIRECT) {
                return classifyDirectSiblingFallback(from, to, path[1], chainText, steps)
            }
        }

        // 3-hop patterns
        if (path.size == 3) {
            // Uncle / Aunt via shared grandparent: UP_PARENT -> UP_PARENT -> DOWN_CHILD
            if (kinds == listOf(EdgeKind.UP_PARENT, EdgeKind.UP_PARENT, EdgeKind.DOWN_CHILD)) {
                val parent = personMap[path[0].toId]
                return classifyUncleOrAunt(from, to, parent, path[2].rel, chainText, steps)
            }
            // Nephew / Niece via shared parent: UP_PARENT -> DOWN_CHILD -> DOWN_CHILD
            if (kinds == listOf(EdgeKind.UP_PARENT, EdgeKind.DOWN_CHILD, EdgeKind.DOWN_CHILD)) {
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.NIECE else KinshipKey.NEPHEW
                return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s sibling's child.", 16)
            }
            // Great-grandparent: UP_PARENT -> UP_PARENT -> UP_PARENT
            if (kinds == listOf(EdgeKind.UP_PARENT, EdgeKind.UP_PARENT, EdgeKind.UP_PARENT)) {
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.GREAT_GRANDMOTHER else KinshipKey.GREAT_GRANDFATHER
                return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s ${key.defaultEnglishTitle.lowercase()}.", 19)
            }
            // Spouse's sibling via parent: SPOUSE -> UP_PARENT -> DOWN_CHILD
            if (kinds == listOf(EdgeKind.SPOUSE, EdgeKind.UP_PARENT, EdgeKind.DOWN_CHILD)) {
                val spouse = personMap[path[0].toId]
                return classifySpouseSibling(to, spouse, chainText, steps)
            }
            // Sibling's spouse via parent: UP_PARENT -> DOWN_CHILD -> SPOUSE
            if (kinds == listOf(EdgeKind.UP_PARENT, EdgeKind.DOWN_CHILD, EdgeKind.SPOUSE)) {
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.SISTER_IN_LAW else KinshipKey.BROTHER_IN_LAW
                return buildResolved(key, chainText, steps, "${to.fullName} is married to ${from.fullName}'s sibling.", 17)
            }
            // Step-sibling via parent -> spouse -> child (UP_PARENT -> SPOUSE -> DOWN_CHILD)
            if (kinds == listOf(EdgeKind.UP_PARENT, EdgeKind.SPOUSE, EdgeKind.DOWN_CHILD)) {
                val shareBiologicalParent = sharesAnyParent(from.id, to.id, allRels)
                if (!shareBiologicalParent) {
                    val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.STEP_SISTER else KinshipKey.STEP_BROTHER
                    return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s step-parent's child.", 21, bioModifier = "Step")
                }
            }
            // Parent + direct sibling + child -> Cousin!
            if (kinds == listOf(EdgeKind.UP_PARENT, EdgeKind.SIBLING_DIRECT, EdgeKind.DOWN_CHILD)) {
                val parent = personMap[path[0].toId]
                val uncleAunt = personMap[path[1].toId]
                return classifyCousin(from, to, parent, uncleAunt, chainText, steps)
            }
            // Great-uncle / Great-aunt via grandparent + sibling fallback
            if (kinds == listOf(EdgeKind.UP_PARENT, EdgeKind.UP_PARENT, EdgeKind.SIBLING_DIRECT)) {
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.GREAT_AUNT else KinshipKey.GREAT_UNCLE
                return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s grandparent's sibling.", 21)
            }
            // Sibling -> Parent -> Parent => Grandparent
            if (kinds == listOf(EdgeKind.SIBLING_DIRECT, EdgeKind.UP_PARENT, EdgeKind.UP_PARENT)) {
                val p = personMap[path[1].toId]
                val key = when {
                    p?.genderEnum == Gender.FEMALE && to.genderEnum == Gender.FEMALE -> KinshipKey.MATERNAL_GRANDMOTHER
                    p?.genderEnum == Gender.FEMALE -> KinshipKey.MATERNAL_GRANDFATHER
                    to.genderEnum == Gender.FEMALE -> KinshipKey.PATERNAL_GRANDMOTHER
                    else -> KinshipKey.PATERNAL_GRANDFATHER
                }
                return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s ${key.defaultEnglishTitle.lowercase()}.", 13)
            }
        }

        // 4-hop patterns
        if (path.size == 4) {
            // Cousin: UP_PARENT -> UP_PARENT -> DOWN_CHILD -> DOWN_CHILD
            if (kinds == listOf(EdgeKind.UP_PARENT, EdgeKind.UP_PARENT, EdgeKind.DOWN_CHILD, EdgeKind.DOWN_CHILD)) {
                val parent = personMap[path[0].toId]
                val uncleAunt = personMap[path[2].toId]
                return classifyCousin(from, to, parent, uncleAunt, chainText, steps)
            }
            // Great-uncle / Great-aunt: UP_PARENT -> UP_PARENT -> UP_PARENT -> DOWN_CHILD
            if (kinds == listOf(EdgeKind.UP_PARENT, EdgeKind.UP_PARENT, EdgeKind.UP_PARENT, EdgeKind.DOWN_CHILD)) {
                val key = if (to.genderEnum == Gender.FEMALE) KinshipKey.GREAT_AUNT else KinshipKey.GREAT_UNCLE
                return buildResolved(key, chainText, steps, "${to.fullName} is ${from.fullName}'s grandparent's sibling.", 21)
            }
            // Uncle's/Aunt's spouse: UP_PARENT -> UP_PARENT -> DOWN_CHILD -> SPOUSE
            if (kinds == listOf(EdgeKind.UP_PARENT, EdgeKind.UP_PARENT, EdgeKind.DOWN_CHILD, EdgeKind.SPOUSE)) {
                val parent = personMap[path[0].toId]
                val uncleAunt = personMap[path[2].toId]
                val key = classifyUncleAuntSpouse(parent, uncleAunt, to)
                return buildResolved(key, chainText, steps, "${to.fullName} is married to ${from.fullName}'s parent's sibling.", 20)
            }
        }

        // Generic multi-hop fallback (includes custom or long extended paths)
        val hasCustom = path.any { it.rel.typeEnum == RelationshipType.CUSTOM }
        val lastCustomLabel = path.lastOrNull { it.rel.typeEnum == RelationshipType.CUSTOM }?.stepLabel
        val title = if (hasCustom && !lastCustomLabel.isNullOrBlank()) {
            "Extended ($lastCustomLabel)"
        } else {
            "Extended Relative (${path.size} steps)"
        }
        return ResolvedRelation(
            kinshipKey = if (hasCustom) KinshipKey.CUSTOM else KinshipKey.EXTENDED_RELATIVE,
            displayTitle = title,
            chainDescription = chainText,
            explanation = "Connected via ${path.size} documented relationship steps.",
            steps = steps,
            priorityScore = 50 + path.size
        )
    }

    private fun classifyParent(
        from: Person,
        to: Person,
        edge: TraversalEdge,
        chainText: String,
        steps: List<KinshipStep>,
    ): ResolvedRelation {
        val bio = edge.rel.bioEnum
        val key = when (bio) {
            BiologicalStatus.ADOPTIVE -> if (to.genderEnum == Gender.FEMALE) KinshipKey.ADOPTIVE_MOTHER else KinshipKey.ADOPTIVE_FATHER
            BiologicalStatus.FOSTER -> if (to.genderEnum == Gender.FEMALE) KinshipKey.FOSTER_MOTHER else KinshipKey.FOSTER_FATHER
            BiologicalStatus.STEP -> if (to.genderEnum == Gender.FEMALE) KinshipKey.STEP_MOTHER else KinshipKey.STEP_FATHER
            else -> if (to.genderEnum == Gender.FEMALE) KinshipKey.MOTHER else KinshipKey.FATHER
        }
        return buildResolved(
            key = key,
            chainText = chainText,
            steps = steps,
            explanation = "${to.fullName} is ${from.fullName}'s ${key.defaultEnglishTitle.lowercase()} (${bio.displayLabel.lowercase()}).",
            priority = 1,
            bioModifier = if (bio == BiologicalStatus.BIOLOGICAL) "" else bio.displayLabel
        )
    }

    private fun classifyChild(
        from: Person,
        to: Person,
        edge: TraversalEdge,
        chainText: String,
        steps: List<KinshipStep>,
    ): ResolvedRelation {
        val bio = edge.rel.bioEnum
        val key = when (bio) {
            BiologicalStatus.ADOPTIVE -> if (to.genderEnum == Gender.FEMALE) KinshipKey.ADOPTIVE_DAUGHTER else KinshipKey.ADOPTIVE_SON
            BiologicalStatus.FOSTER -> KinshipKey.FOSTER_CHILD
            BiologicalStatus.STEP -> if (to.genderEnum == Gender.FEMALE) KinshipKey.STEP_DAUGHTER else KinshipKey.STEP_SON
            else -> if (to.genderEnum == Gender.FEMALE) KinshipKey.DAUGHTER else KinshipKey.SON
        }
        return buildResolved(
            key = key,
            chainText = chainText,
            steps = steps,
            explanation = "${to.fullName} is ${from.fullName}'s ${key.defaultEnglishTitle.lowercase()} (${bio.displayLabel.lowercase()}).",
            priority = 2,
            bioModifier = if (bio == BiologicalStatus.BIOLOGICAL) "" else bio.displayLabel
        )
    }

    private fun classifySpouse(
        from: Person,
        to: Person,
        edge: TraversalEdge,
        ended: Boolean,
        chainText: String,
        steps: List<KinshipStep>,
    ): ResolvedRelation {
        val key = if (ended) {
            when (to.genderEnum) {
                Gender.MALE -> KinshipKey.FORMER_HUSBAND
                Gender.FEMALE -> KinshipKey.FORMER_WIFE
                else -> KinshipKey.FORMER_SPOUSE
            }
        } else {
            when (to.genderEnum) {
                Gender.MALE -> KinshipKey.HUSBAND
                Gender.FEMALE -> KinshipKey.WIFE
                else -> KinshipKey.SPOUSE
            }
        }
        val statusText = edge.rel.partnershipEnum.displayLabel.lowercase()
        return buildResolved(
            key = key,
            chainText = chainText,
            steps = steps,
            explanation = "${to.fullName} and ${from.fullName} have a $statusText partnership.",
            priority = if (ended) 28 else 3
        )
    }

    private fun classifyDirectSiblingFallback(
        from: Person,
        to: Person,
        edge: TraversalEdge,
        chainText: String,
        steps: List<KinshipStep>,
    ): ResolvedRelation {
        val isHalf = edge.rel.bioEnum == BiologicalStatus.STEP // or marked half
        val elder = determineIsElder(to, from)
        val key = when {
            isHalf -> if (to.genderEnum == Gender.FEMALE) KinshipKey.HALF_SISTER else KinshipKey.HALF_BROTHER
            to.genderEnum == Gender.FEMALE && elder == true -> KinshipKey.ELDER_SISTER
            to.genderEnum == Gender.FEMALE && elder == false -> KinshipKey.YOUNGER_SISTER
            to.genderEnum == Gender.FEMALE -> KinshipKey.SISTER
            elder == true -> KinshipKey.ELDER_BROTHER
            elder == false -> KinshipKey.YOUNGER_BROTHER
            else -> KinshipKey.BROTHER
        }
        return ResolvedRelation(
            kinshipKey = key,
            displayTitle = key.defaultEnglishTitle,
            chainDescription = chainText,
            explanation = "${to.fullName} and ${from.fullName} are linked as siblings without recorded shared parents.",
            steps = steps,
            missingLinkHint = "Parent profiles are not recorded yet; stored as an explicit sibling link.",
            priorityScore = 6,
            needsAgeOrderConfirmation = elder == null
        )
    }

    private fun classifySiblingViaParent(
        from: Person,
        to: Person,
        path: List<TraversalEdge>,
        chainText: String,
        steps: List<KinshipStep>,
        allRels: List<Relationship>,
    ): ResolvedRelation {
        val fromParents = biologicalParentIds(from.id, allRels)
        val toParents = biologicalParentIds(to.id, allRels)
        val sharedParents = fromParents.intersect(toParents)
        val isHalf = fromParents.size >= 2 && toParents.size >= 2 && sharedParents.size == 1
        val isAdoptive = path.any { it.rel.bioEnum == BiologicalStatus.ADOPTIVE }
        val elder = determineIsElder(to, from)

        val key = when {
            isHalf && to.genderEnum == Gender.FEMALE -> KinshipKey.HALF_SISTER
            isHalf -> KinshipKey.HALF_BROTHER
            to.genderEnum == Gender.FEMALE && elder == true -> KinshipKey.ELDER_SISTER
            to.genderEnum == Gender.FEMALE && elder == false -> KinshipKey.YOUNGER_SISTER
            to.genderEnum == Gender.FEMALE -> KinshipKey.SISTER
            elder == true -> KinshipKey.ELDER_BROTHER
            elder == false -> KinshipKey.YOUNGER_BROTHER
            else -> KinshipKey.BROTHER
        }
        val modifier = when {
            isHalf -> "Half-sibling (1 shared parent)"
            isAdoptive -> "Adoptive sibling"
            else -> ""
        }
        return ResolvedRelation(
            kinshipKey = key,
            displayTitle = key.defaultEnglishTitle,
            chainDescription = chainText,
            explanation = if (isHalf) {
                "${to.fullName} and ${from.fullName} share one biological parent, making them half-siblings."
            } else {
                "${to.fullName} and ${from.fullName} share parent(s)."
            },
            steps = steps,
            biologicalModifier = modifier,
            priorityScore = if (isHalf) 8 else 5,
            needsAgeOrderConfirmation = elder == null && !isHalf
        )
    }

    private fun classifyUncleOrAunt(
        from: Person,
        to: Person,
        parent: Person?,
        siblingRel: Relationship,
        chainText: String,
        steps: List<KinshipStep>,
    ): ResolvedRelation {
        val isPaternal = parent?.genderEnum != Gender.FEMALE
        val elder = if (parent != null) determineIsElder(to, parent) else null
        val key = when {
            isPaternal && to.genderEnum == Gender.MALE && elder == true -> KinshipKey.PATERNAL_ELDER_UNCLE
            isPaternal && to.genderEnum == Gender.MALE && elder == false -> KinshipKey.PATERNAL_YOUNGER_UNCLE
            isPaternal && to.genderEnum == Gender.MALE -> KinshipKey.PATERNAL_UNCLE
            isPaternal && to.genderEnum == Gender.FEMALE -> KinshipKey.PATERNAL_AUNT
            !isPaternal && to.genderEnum == Gender.MALE -> KinshipKey.MATERNAL_UNCLE
            !isPaternal && to.genderEnum == Gender.FEMALE && elder == true -> KinshipKey.MATERNAL_ELDER_AUNT
            !isPaternal && to.genderEnum == Gender.FEMALE && elder == false -> KinshipKey.MATERNAL_YOUNGER_AUNT
            !isPaternal && to.genderEnum == Gender.FEMALE -> KinshipKey.MATERNAL_AUNT
            isPaternal -> KinshipKey.PATERNAL_UNCLE
            else -> KinshipKey.MATERNAL_UNCLE
        }
        val needsAge = elder == null && ((isPaternal && to.genderEnum == Gender.MALE) || (!isPaternal && to.genderEnum == Gender.FEMALE))
        return ResolvedRelation(
            kinshipKey = key,
            displayTitle = key.defaultEnglishTitle,
            chainDescription = chainText,
            explanation = "${to.fullName} is ${from.fullName}'s ${key.defaultEnglishTitle.lowercase()} via ${parent?.fullName ?: "parent"}.",
            steps = steps,
            biologicalModifier = if (siblingRel.bioEnum == BiologicalStatus.BIOLOGICAL) "" else siblingRel.bioEnum.displayLabel,
            priorityScore = 13,
            needsAgeOrderConfirmation = needsAge
        )
    }

    private fun classifyUncleAuntSpouse(
        parent: Person?,
        uncleAunt: Person?,
        to: Person,
    ): KinshipKey {
        val isPaternal = parent?.genderEnum != Gender.FEMALE
        return when {
            isPaternal && uncleAunt?.genderEnum == Gender.MALE -> {
                val elder = if (parent != null) determineIsElder(uncleAunt, parent) else null
                when (elder) {
                    true -> KinshipKey.PATERNAL_UNCLE_WIFE_ELDER
                    false -> KinshipKey.PATERNAL_UNCLE_WIFE_YOUNGER
                    null -> KinshipKey.PATERNAL_AUNT
                }
            }
            isPaternal && uncleAunt?.genderEnum == Gender.FEMALE -> KinshipKey.PATERNAL_AUNT_HUSBAND
            !isPaternal && uncleAunt?.genderEnum == Gender.MALE -> KinshipKey.MATERNAL_UNCLE_WIFE
            !isPaternal && uncleAunt?.genderEnum == Gender.FEMALE -> KinshipKey.MATERNAL_AUNT_HUSBAND
            to.genderEnum == Gender.FEMALE -> KinshipKey.PATERNAL_AUNT
            else -> KinshipKey.PATERNAL_UNCLE
        }
    }

    private fun classifyCousin(
        from: Person,
        to: Person,
        parent: Person?,
        uncleAunt: Person?,
        chainText: String,
        steps: List<KinshipStep>,
    ): ResolvedRelation {
        val pGender = parent?.genderEnum ?: Gender.UNKNOWN
        val uGender = uncleAunt?.genderEnum ?: Gender.UNKNOWN
        val key = when {
            pGender == Gender.MALE && uGender == Gender.MALE ->
                if (to.genderEnum == Gender.FEMALE) KinshipKey.PATERNAL_PARALLEL_COUSIN_FEMALE else KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE
            pGender == Gender.FEMALE && uGender == Gender.FEMALE ->
                if (to.genderEnum == Gender.FEMALE) KinshipKey.MATERNAL_PARALLEL_COUSIN_FEMALE else KinshipKey.MATERNAL_PARALLEL_COUSIN_MALE
            (pGender == Gender.MALE && uGender == Gender.FEMALE) || (pGender == Gender.FEMALE && uGender == Gender.MALE) ->
                if (to.genderEnum == Gender.FEMALE) KinshipKey.CROSS_COUSIN_FEMALE else KinshipKey.CROSS_COUSIN_MALE
            else -> KinshipKey.COUSIN
        }
        return buildResolved(
            key = key,
            chainText = chainText,
            steps = steps,
            explanation = "${to.fullName} is ${from.fullName}'s ${key.defaultEnglishTitle.lowercase()} (${parent?.fullName ?: "parent"} ↔ ${uncleAunt?.fullName ?: "parent's sibling"}).",
            priority = 15
        )
    }

    private fun classifySpouseSibling(
        to: Person,
        spouse: Person?,
        chainText: String,
        steps: List<KinshipStep>,
    ): ResolvedRelation {
        val elder = if (spouse != null) determineIsElder(to, spouse) else null
        val key = when {
            to.genderEnum == Gender.FEMALE && elder == true -> KinshipKey.SPOUSE_ELDER_SISTER
            to.genderEnum == Gender.FEMALE && elder == false -> KinshipKey.SPOUSE_YOUNGER_SISTER
            to.genderEnum == Gender.FEMALE -> KinshipKey.SISTER_IN_LAW
            to.genderEnum == Gender.MALE && elder == true -> KinshipKey.SPOUSE_ELDER_BROTHER
            to.genderEnum == Gender.MALE && elder == false -> KinshipKey.SPOUSE_YOUNGER_BROTHER
            else -> KinshipKey.BROTHER_IN_LAW
        }
        return ResolvedRelation(
            kinshipKey = key,
            displayTitle = key.defaultEnglishTitle,
            chainDescription = chainText,
            explanation = "${to.fullName} is ${spouse?.fullName ?: "your spouse"}'s sibling.",
            steps = steps,
            priorityScore = 17,
            needsAgeOrderConfirmation = elder == null
        )
    }

    /**
     * Returns true if `candidateElder` is older than `other`, false if younger, null if unknown.
     * Supports partial birth dates (e.g. "1968", "1968-05") AND explicit birthOrder/rank!
     */
    fun determineIsElder(candidateElder: Person, other: Person): Boolean? {
        val yearA = candidateElder.birthDate.take(4).toIntOrNull()
        val yearB = other.birthDate.take(4).toIntOrNull()
        if (yearA != null && yearB != null && yearA != yearB) {
            return yearA < yearB
        }
        if (candidateElder.birthDate.length >= 7 && other.birthDate.length >= 7 && candidateElder.birthDate != other.birthDate) {
            return candidateElder.birthDate < other.birthDate
        }
        if (candidateElder.birthOrderRank > 0L && other.birthOrderRank > 0L && candidateElder.birthOrderRank != other.birthOrderRank) {
            return candidateElder.birthOrderRank < other.birthOrderRank
        }
        return when (candidateElder.birthOrderEnum) {
            BirthOrder.ELDER -> true
            BirthOrder.YOUNGER -> false
            BirthOrder.UNKNOWN -> when (other.birthOrderEnum) {
                BirthOrder.ELDER -> false
                BirthOrder.YOUNGER -> true
                BirthOrder.UNKNOWN -> null
            }
        }
    }

    private fun biologicalParentIds(personId: String, rels: List<Relationship>): Set<String> =
        rels.filter {
            it.typeEnum == RelationshipType.PARENT_CHILD &&
                it.personBId == personId &&
                it.bioEnum == BiologicalStatus.BIOLOGICAL
        }.map { it.personAId }.toSet()

    private fun sharesAnyParent(aId: String, bId: String, rels: List<Relationship>): Boolean {
        val pa = rels.filter { it.typeEnum == RelationshipType.PARENT_CHILD && it.personBId == aId }.map { it.personAId }.toSet()
        val pb = rels.filter { it.typeEnum == RelationshipType.PARENT_CHILD && it.personBId == bId }.map { it.personAId }.toSet()
        return pa.intersect(pb).isNotEmpty()
    }

    private fun buildResolved(
        key: KinshipKey,
        chainText: String,
        steps: List<KinshipStep>,
        explanation: String,
        priority: Int,
        bioModifier: String = "",
    ): ResolvedRelation = ResolvedRelation(
        kinshipKey = key,
        displayTitle = key.defaultEnglishTitle,
        chainDescription = chainText,
        explanation = explanation,
        steps = steps,
        biologicalModifier = bioModifier,
        priorityScore = priority
    )

    // --- Smart Discovery Queries grounded strictly in visible data ---

    fun findCousins(
        referencePersonId: String,
        persons: List<Person>,
        relationships: List<Relationship>,
        includeHidden: Boolean = true,
    ): List<Pair<Person, List<ResolvedRelation>>> =
        persons.filter { it.id != referencePersonId }.mapNotNull { candidate ->
            val rels = findAllRelationships(referencePersonId, candidate.id, persons, relationships, includeHidden)
            val cousinRels = rels.filter {
                it.kinshipKey in setOf(
                    KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE,
                    KinshipKey.PATERNAL_PARALLEL_COUSIN_FEMALE,
                    KinshipKey.MATERNAL_PARALLEL_COUSIN_MALE,
                    KinshipKey.MATERNAL_PARALLEL_COUSIN_FEMALE,
                    KinshipKey.CROSS_COUSIN_MALE,
                    KinshipKey.CROSS_COUSIN_FEMALE,
                    KinshipKey.COUSIN
                )
            }
            if (cousinRels.isNotEmpty()) candidate to rels else null
        }

    fun findMothersSiblings(
        referencePersonId: String,
        persons: List<Person>,
        relationships: List<Relationship>,
        includeHidden: Boolean = true,
    ): List<Pair<Person, List<ResolvedRelation>>> =
        persons.filter { it.id != referencePersonId }.mapNotNull { candidate ->
            val rels = findAllRelationships(referencePersonId, candidate.id, persons, relationships, includeHidden)
            val matches = rels.filter {
                it.kinshipKey in setOf(
                    KinshipKey.MATERNAL_UNCLE,
                    KinshipKey.MATERNAL_ELDER_AUNT,
                    KinshipKey.MATERNAL_YOUNGER_AUNT,
                    KinshipKey.MATERNAL_AUNT
                )
            }
            if (matches.isNotEmpty()) candidate to rels else null
        }

    fun findConnectedThroughAncestor(
        ancestorPersonId: String,
        persons: List<Person>,
        relationships: List<Relationship>,
        includeHidden: Boolean = true,
    ): List<Person> {
        val visiblePersons = if (includeHidden) persons else persons.filter { !it.hiddenFromGuests }
        val map = visiblePersons.associateBy { it.id }
        val childrenMap = mutableMapOf<String, MutableList<String>>()
        relationships.filter {
            it.typeEnum == RelationshipType.PARENT_CHILD &&
                map.containsKey(it.personAId) && map.containsKey(it.personBId)
        }.forEach {
            childrenMap.getOrPut(it.personAId) { mutableListOf() }.add(it.personBId)
        }
        val result = mutableListOf<Person>()
        val visited = mutableSetOf(ancestorPersonId)
        val queue = ArrayDeque<String>()
        queue.add(ancestorPersonId)
        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            childrenMap[curr]?.forEach { childId ->
                if (visited.add(childId)) {
                    map[childId]?.let { result.add(it) }
                    queue.add(childId)
                }
            }
        }
        return result
    }
}
