package com.example.domain.engine

import com.example.domain.model.FamilyTree
import com.example.domain.model.Relationship

data class TreeConnectivityScope(
    val connectedTreeIds: Set<String>,
    val directlyConnectedTreeIds: Set<String>,
    val unconnectedTreeIds: Set<String>,
    val connectedPersonIds: Set<String>,
)

data class PartitionedTrees(
    val primaryImmediateTree: FamilyTree?,
    val otherTrees: List<FamilyTree>,
)

/**
 * Computes which family trees are connected to [activeTree] either by sharing members
 * or by having a direct [Relationship] edge bridging members across trees.
 * Disjoint trees with no connection are isolated in [TreeConnectivityScope.unconnectedTreeIds].
 */
object TreeConnectivityHelper {

    fun isImmediateFamilyTree(tree: FamilyTree): Boolean =
        tree.branchCategory.equals("CORE", ignoreCase = true) ||
            tree.treeName.equals("My Immediate Family", ignoreCase = true)

    fun partitionImmediateAndOtherTrees(
        trees: List<FamilyTree>,
        includeArchived: Boolean = false,
        spaceSelfPersonId: String? = null,
    ): PartitionedTrees {
        val visible = if (includeArchived) trees else trees.filter { !it.archived }
        if (visible.isEmpty()) return PartitionedTrees(null, emptyList())
        val primary = visible.firstOrNull { !it.archived && isImmediateFamilyTree(it) }
            ?: visible.firstOrNull { isImmediateFamilyTree(it) }
            ?: visible.firstOrNull { !spaceSelfPersonId.isNullOrBlank() && it.referencePersonId == spaceSelfPersonId }
            ?: visible.first()
        val others = visible
            .filter { it.id != primary.id }
            .sortedWith(compareBy<FamilyTree> { it.archived }.thenBy { it.treeName.lowercase() })
        return PartitionedTrees(primaryImmediateTree = primary, otherTrees = others)
    }

    fun computeScope(
        activeTree: FamilyTree?,
        allTrees: List<FamilyTree>,
        allRelationships: List<Relationship>,
        includeArchived: Boolean = false,
    ): TreeConnectivityScope {
        val candidateTrees = if (includeArchived) allTrees else allTrees.filter { !it.archived }
        if (candidateTrees.isEmpty()) {
            val allRelPersonIds = allRelationships
                .flatMap { listOf(it.personAId, it.personBId) }
                .filter { it.isNotBlank() }
                .toSet()
            return TreeConnectivityScope(
                connectedTreeIds = emptySet(),
                directlyConnectedTreeIds = emptySet(),
                unconnectedTreeIds = emptySet(),
                connectedPersonIds = allRelPersonIds
            )
        }

        val membersByTreeId = candidateTrees.associate { tree ->
            tree.id to (
                tree.personIds +
                    tree.rootPersonIds +
                    listOfNotNull(tree.referencePersonId.takeIf { it.isNotBlank() })
                ).filter { it.isNotBlank() }.toSet()
        }

        val anchorTree = activeTree?.takeIf { candidateTrees.any { c -> c.id == it.id } }
            ?: candidateTrees.first()
        val anchorMembers = membersByTreeId[anchorTree.id].orEmpty()

        // If the active tree has no members yet, don't block search across existing trees.
        if (anchorMembers.isEmpty()) {
            val allIds = candidateTrees.map { it.id }.toSet()
            val allMembers = membersByTreeId.values.flatten().toSet()
            return TreeConnectivityScope(
                connectedTreeIds = allIds,
                directlyConnectedTreeIds = allIds,
                unconnectedTreeIds = emptySet(),
                connectedPersonIds = allMembers
            )
        }

        val relNeighbors = mutableMapOf<String, MutableSet<String>>()
        allRelationships.forEach { rel ->
            if (rel.personAId.isNotBlank() && rel.personBId.isNotBlank()) {
                relNeighbors.getOrPut(rel.personAId) { mutableSetOf() }.add(rel.personBId)
                relNeighbors.getOrPut(rel.personBId) { mutableSetOf() }.add(rel.personAId)
            }
        }

        fun treesShareDirectConnection(t1: FamilyTree, t2: FamilyTree): Boolean {
            if (t1.id == t2.id) return true
            val m1 = membersByTreeId[t1.id].orEmpty()
            val m2 = membersByTreeId[t2.id].orEmpty()
            if (m1.isEmpty() || m2.isEmpty()) return false
            if (m1.any { it in m2 }) return true
            return m1.any { p1 ->
                relNeighbors[p1].orEmpty().any { neighbor -> neighbor in m2 }
            }
        }

        val treeById = candidateTrees.associateBy { it.id }
        val directlyConnected = candidateTrees
            .filter { treesShareDirectConnection(anchorTree, it) }
            .map { it.id }
            .toSet()

        // Expand across directly connected trees in the same connected family network
        val connectedTreeIds = linkedSetOf(anchorTree.id)
        val queue = ArrayDeque<String>().apply { add(anchorTree.id) }
        while (queue.isNotEmpty()) {
            val currentId = queue.removeFirst()
            val currentTree = treeById[currentId] ?: continue
            candidateTrees.forEach { candidate ->
                if (candidate.id !in connectedTreeIds && treesShareDirectConnection(currentTree, candidate)) {
                    connectedTreeIds.add(candidate.id)
                    queue.add(candidate.id)
                }
            }
        }

        val unconnectedTreeIds = candidateTrees
            .map { it.id }
            .filter { it !in connectedTreeIds }
            .toSet()

        // Collect every person in any connected tree plus any person reachable by relationship edges
        val connectedPersonIds = linkedSetOf<String>()
        connectedTreeIds.forEach { tid ->
            connectedPersonIds.addAll(membersByTreeId[tid].orEmpty())
        }
        val personQueue = ArrayDeque<String>().apply { addAll(connectedPersonIds) }
        while (personQueue.isNotEmpty()) {
            val pid = personQueue.removeFirst()
            relNeighbors[pid].orEmpty().forEach { neighbor ->
                if (connectedPersonIds.add(neighbor)) {
                    personQueue.add(neighbor)
                }
            }
        }

        return TreeConnectivityScope(
            connectedTreeIds = connectedTreeIds,
            directlyConnectedTreeIds = directlyConnected,
            unconnectedTreeIds = unconnectedTreeIds,
            connectedPersonIds = connectedPersonIds
        )
    }
}
