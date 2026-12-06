package com.example.domain.engine

import com.example.data.local.CachedMemoryEntity
import com.example.domain.model.FamilyMemory
import org.junit.Assert.assertEquals
import org.junit.Test

class PersonMemoriesHelperTest {

    @Test
    fun `adding newer memory pushes older memories below regardless of eventDate`() {
        val older = FamilyMemory(
            id = "mem_1",
            title = "College Graduation",
            description = "Proud family moment",
            eventDate = "2024-06-15",
            linkedPersonIds = listOf("p_arjun"),
            createdAtMillis = 1_000L
        )
        val newerWithEarlierEventDate = FamilyMemory(
            id = "mem_2",
            title = "Childhood Bicycle Trip",
            description = "Remembering an older childhood memory just written today",
            eventDate = "2008-03-10",
            linkedPersonIds = listOf("p_arjun"),
            createdAtMillis = 2_000L
        )
        val newest = FamilyMemory(
            id = "mem_3",
            title = "Sunday Filter Coffee",
            description = "Quick afternoon memory",
            eventDate = "2024-06-15",
            linkedPersonIds = listOf("p_arjun"),
            createdAtMillis = 3_000L
        )
        val otherPersonMem = FamilyMemory(
            id = "mem_4",
            title = "Someone Else",
            eventDate = "2026-01-01",
            linkedPersonIds = listOf("p_other"),
            createdAtMillis = 9_999L
        )

        val folder = PersonMemoriesHelper.memoriesForPerson(
            personId = "p_arjun",
            allMemories = listOf(older, otherPersonMem, newerWithEarlierEventDate, newest)
        )

        assertEquals(listOf("mem_3", "mem_2", "mem_1"), folder.map { it.id })
    }

    @Test
    fun `memoryCountByPersonId counts distinct people across memories`() {
        val m1 = FamilyMemory(id = "m1", title = "A", linkedPersonIds = listOf("p1", "p2", "p1"))
        val m2 = FamilyMemory(id = "m2", title = "B", linkedPersonIds = listOf("p1"))
        val counts = PersonMemoriesHelper.memoryCountByPersonId(listOf(m1, m2))

        assertEquals(2, counts["p1"])
        assertEquals(1, counts["p2"])
        assertEquals(null, counts["p3"])
    }

    @Test
    fun `CachedMemoryEntity round-trips createdAtMillis faithfully`() {
        val domain = FamilyMemory(
            id = "mem_cache",
            spaceId = "space_1",
            ownerId = "u1",
            title = "Festival Dinner",
            description = "Everyone gathered together",
            eventDate = "2026-11-01",
            linkedPersonIds = listOf("p1", "p2"),
            createdAtMillis = 1790000123456L
        )

        val restored = CachedMemoryEntity.fromDomain(domain).toDomain()

        assertEquals(1790000123456L, restored.createdAtMillis)
        assertEquals(listOf("p1", "p2"), restored.linkedPersonIds)
        assertEquals("Festival Dinner", restored.title)
    }

    @Test
    fun `resolveMemoryTitle uses explicit title or derives from story`() {
        assertEquals("Ooty Trip", PersonMemoriesHelper.resolveMemoryTitle("  Ooty Trip ", "Long story"))
        assertEquals("Rainy evening chai together", PersonMemoriesHelper.resolveMemoryTitle("", "Rainy evening chai together\nSecond line"))
        assertEquals("", PersonMemoriesHelper.resolveMemoryTitle("   ", "   "))
    }
}
