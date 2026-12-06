package com.example.domain.engine

import com.example.domain.model.FamilyMemory

object PersonMemoriesHelper {

    /**
     * Returns all special memories linked to [personId], ordered strictly newest-first
     * so adding a new memory always pushes older memories downward.
     */
    fun memoriesForPerson(
        personId: String,
        allMemories: List<FamilyMemory>,
    ): List<FamilyMemory> {
        if (personId.isBlank() || allMemories.isEmpty()) return emptyList()
        return sortNewestFirst(
            allMemories.filter { mem -> personId in mem.linkedPersonIds }
        )
    }

    /**
     * Sorts memories strictly newest-first by creation timestamp ([FamilyMemory.effectiveSortMillis]),
     * falling back to [FamilyMemory.eventDate] so newly added memories push older ones below.
     */
    fun sortNewestFirst(memories: List<FamilyMemory>): List<FamilyMemory> =
        memories.sortedWith(
            compareByDescending<FamilyMemory> { it.effectiveSortMillis }
                .thenByDescending { it.eventDate }
                .thenByDescending { it.id }
        )

    /**
     * Precomputes how many special memories are stored in each person's folder.
     */
    fun memoryCountByPersonId(memories: List<FamilyMemory>): Map<String, Int> {
        if (memories.isEmpty()) return emptyMap()
        val counts = HashMap<String, Int>(memories.size * 2)
        memories.forEach { memory ->
            memory.linkedPersonIds.asSequence()
                .filter { it.isNotBlank() }
                .distinct()
                .forEach { pid ->
                    counts[pid] = (counts[pid] ?: 0) + 1
                }
        }
        return counts
    }

    /**
     * Derives a non-empty Firestore-compliant title when the user writes a memory note
     * without filling in the optional short headline field.
     */
    fun resolveMemoryTitle(rawTitle: String, rawStory: String): String {
        val cleanTitle = rawTitle.trim().take(160)
        if (cleanTitle.isNotBlank()) return cleanTitle
        val firstLine = rawStory.trim().lineSequence().firstOrNull()?.trim().orEmpty()
        if (firstLine.isBlank()) return ""
        return if (firstLine.length <= 56) firstLine else "${firstLine.take(53).trimEnd()}…"
    }
}
