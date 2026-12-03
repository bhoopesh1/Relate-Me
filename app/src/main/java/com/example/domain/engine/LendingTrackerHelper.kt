package com.example.domain.engine

import com.example.domain.model.AppDateFormat
import com.example.domain.model.LendingDirection
import com.example.domain.model.LendingRecord
import com.example.domain.model.Person
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class LendingFilter(val displayLabel: String) {
    ALL("All"),
    ACTIVE("Pending"),
    LENT("Lent"),
    BORROWED("Borrowed"),
    RETURNED("Returned")
}

data class ReturnScheduleBadge(
    val label: String,
    val isOverdue: Boolean,
    val isDueSoon: Boolean,
    val isReturned: Boolean,
    val dayDelta: Int? = null,
)

/**
 * Pure domain logic for sorting lending/borrowing records in returning-date order,
 * filtering by direction/status/search query, searching persons, and computing due badges.
 */
object LendingTrackerHelper {

    val suggestedThings: List<String> = listOf(
        "Pen",
        "Money",
        "Bag",
        "Car",
        "Solder",
        "Tools",
        "Keys",
        "Book",
        "Charger",
        "Jewelry"
    )

    fun sortByReturnDate(records: List<LendingRecord>): List<LendingRecord> =
        records.sortedWith(
            compareBy<LendingRecord>(
                { DateFormatHelper.chronologicalSortKey(it.returnDate) },
                { it.returned },
                { DateFormatHelper.chronologicalSortKey(it.givenOrTakenDate) },
                { it.itemName.trim().lowercase() },
                { it.id }
            )
        )

    fun filterRecords(
        records: List<LendingRecord>,
        filter: LendingFilter,
        query: String,
        personMap: Map<String, Person>,
        displayNameByPersonId: Map<String, String> = emptyMap(),
        dateFormat: AppDateFormat = AppDateFormat.DD_MM_YYYY,
    ): List<LendingRecord> {
        val byTab = when (filter) {
            LendingFilter.ALL -> records
            LendingFilter.ACTIVE -> records.filter { !it.returned }
            LendingFilter.LENT -> records.filter { it.directionEnum == LendingDirection.LENT }
            LendingFilter.BORROWED -> records.filter { it.directionEnum == LendingDirection.BORROWED }
            LendingFilter.RETURNED -> records.filter { it.returned }
        }
        val cleanQuery = query.trim().lowercase()
        val matched = if (cleanQuery.isEmpty()) {
            byTab
        } else {
            byTab.filter { rec ->
                val linkedPerson = personMap[rec.personId]
                val resolvedName = linkedPerson?.let {
                    PersonNameDisambiguator.displayName(it, displayNameByPersonId)
                }.orEmpty()
                val rawCity = linkedPerson?.city.orEmpty()
                val rawDistrict = linkedPerson?.district.orEmpty()
                val givenFormatted = DateFormatHelper.formatDate(rec.givenOrTakenDate, dateFormat)
                val returnFormatted = DateFormatHelper.formatDate(rec.returnDate, dateFormat)

                rec.itemName.lowercase().contains(cleanQuery) ||
                    rec.notes.lowercase().contains(cleanQuery) ||
                    rec.personNameSnapshot.lowercase().contains(cleanQuery) ||
                    resolvedName.lowercase().contains(cleanQuery) ||
                    (linkedPerson?.nickname?.lowercase()?.contains(cleanQuery) == true) ||
                    rawCity.lowercase().contains(cleanQuery) ||
                    rawDistrict.lowercase().contains(cleanQuery) ||
                    rec.givenOrTakenDate.lowercase().contains(cleanQuery) ||
                    givenFormatted.lowercase().contains(cleanQuery) ||
                    rec.returnDate.lowercase().contains(cleanQuery) ||
                    returnFormatted.lowercase().contains(cleanQuery)
            }
        }
        return sortByReturnDate(matched)
    }

    fun searchPersons(
        persons: List<Person>,
        query: String,
        displayNameByPersonId: Map<String, String> = emptyMap(),
    ): List<Person> {
        val clean = query.trim().lowercase()
        val filtered = if (clean.isEmpty()) {
            persons
        } else {
            persons.filter { p ->
                val disp = PersonNameDisambiguator.displayName(p, displayNameByPersonId)
                p.fullName.lowercase().contains(clean) ||
                    disp.lowercase().contains(clean) ||
                    p.nickname.lowercase().contains(clean) ||
                    p.city.lowercase().contains(clean) ||
                    p.district.lowercase().contains(clean) ||
                    p.state.lowercase().contains(clean) ||
                    p.occupation.lowercase().contains(clean)
            }
        }
        return filtered.sortedBy {
            PersonNameDisambiguator.displayName(it, displayNameByPersonId).lowercase()
        }
    }

    fun resolvePersonName(
        record: LendingRecord,
        personMap: Map<String, Person>,
        displayNameByPersonId: Map<String, String> = emptyMap(),
    ): String {
        val person = personMap[record.personId]
        return when {
            person != null -> PersonNameDisambiguator.displayName(person, displayNameByPersonId)
            record.personNameSnapshot.isNotBlank() -> record.personNameSnapshot
            else -> "Unassigned Person"
        }
    }

    fun computeReturnBadge(
        record: LendingRecord,
        referenceDateYmd: Triple<Int, Int, Int> = todayYmd(),
    ): ReturnScheduleBadge {
        if (record.returned) {
            return ReturnScheduleBadge(
                label = "Returned ✓",
                isOverdue = false,
                isDueSoon = false,
                isReturned = true,
                dayDelta = null
            )
        }
        val raw = record.returnDate.trim()
        if (raw.isBlank()) {
            return ReturnScheduleBadge(
                label = "No return date",
                isOverdue = false,
                isDueSoon = false,
                isReturned = false,
                dayDelta = null
            )
        }
        val parts = DateFormatHelper.parseDateParts(raw)
        val y = parts?.year
        val m = parts?.month
        val d = parts?.day
        if (y == null || m == null || d == null) {
            return ReturnScheduleBadge(
                label = "Return pending",
                isOverdue = false,
                isDueSoon = false,
                isReturned = false,
                dayDelta = null
            )
        }

        val targetCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, y)
            set(Calendar.MONTH, (m - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, d.coerceIn(1, 31))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val refCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, referenceDateYmd.first)
            set(Calendar.MONTH, (referenceDateYmd.second - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, referenceDateYmd.third.coerceIn(1, 31))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffDays = TimeUnit.MILLISECONDS.toDays(targetCal.timeInMillis - refCal.timeInMillis).toInt()
        return when {
            diffDays < 0 -> ReturnScheduleBadge(
                label = "Overdue ${-diffDays}d",
                isOverdue = true,
                isDueSoon = false,
                isReturned = false,
                dayDelta = diffDays
            )
            diffDays == 0 -> ReturnScheduleBadge(
                label = "Due today",
                isOverdue = false,
                isDueSoon = true,
                isReturned = false,
                dayDelta = 0
            )
            diffDays == 1 -> ReturnScheduleBadge(
                label = "Due tomorrow",
                isOverdue = false,
                isDueSoon = true,
                isReturned = false,
                dayDelta = 1
            )
            diffDays <= 7 -> ReturnScheduleBadge(
                label = "In ${diffDays}d",
                isOverdue = false,
                isDueSoon = true,
                isReturned = false,
                dayDelta = diffDays
            )
            else -> ReturnScheduleBadge(
                label = "In ${diffDays}d",
                isOverdue = false,
                isDueSoon = false,
                isReturned = false,
                dayDelta = diffDays
            )
        }
    }

    fun todayIso(): String {
        val (y, m, d) = todayYmd()
        return "${y.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
    }

    fun offsetDaysFromTodayIso(days: Int): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, days) }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return "${y.toString().padStart(4, '0')}-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
    }

    fun todayYmd(): Triple<Int, Int, Int> {
        val cal = Calendar.getInstance()
        return Triple(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
