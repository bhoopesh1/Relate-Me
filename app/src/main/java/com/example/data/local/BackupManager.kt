package com.example.data.local

import com.example.domain.engine.RelationshipGraphEngine
import com.example.domain.model.CustomCallingName
import com.example.domain.model.CustomRelationTemplate
import com.example.domain.model.FamilyEvent
import com.example.domain.model.FamilyMemory
import com.example.domain.model.FamilyTree
import com.example.domain.model.LendingRecord
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class BackupTreeDto(
    val id: String = "",
    val treeName: String = "",
    val description: String = "",
    val branchCategory: String = "CUSTOM",
    val referencePersonId: String = "",
    val rootPersonIds: List<String> = emptyList(),
    val personIds: List<String> = emptyList(),
    val archived: Boolean = false,
    val approvalRequired: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class BackupPersonDto(
    val id: String = "",
    val fullName: String = "",
    val nickname: String = "",
    val gender: String = "UNKNOWN",
    val birthDate: String = "",
    val deathDate: String = "",
    val birthOrder: String = "UNKNOWN",
    val birthOrderRank: Long = 0L,
    val living: Boolean = true,
    val photoUri: String = "",
    val country: String = "",
    val state: String = "",
    val district: String = "",
    val city: String = "",
    val occupation: String = "",
    val languagesSpoken: List<String> = emptyList(),
    val notes: String = "",
    val hiddenFromGuests: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class BackupRelationshipDto(
    val id: String = "",
    val personAId: String = "",
    val personBId: String = "",
    val relationshipType: String = "CUSTOM",
    val biologicalStatus: String = "UNKNOWN",
    val partnershipStatus: String = "NONE",
    val startDate: String = "",
    val endDate: String = "",
    val customForwardLabel: String = "",
    val customInverseLabel: String = "",
    val symmetric: Boolean = false,
    val customCategory: String = "",
    val customColorToken: String = "GOLD",
    val customLineStyle: String = "DASHED",
    val customTemplateId: String = "",
    val notes: String = "",
)

@JsonClass(generateAdapter = true)
data class BackupCustomTemplateDto(
    val id: String = "",
    val templateName: String = "",
    val forwardLabel: String = "",
    val inverseLabel: String = "",
    val symmetric: Boolean = false,
    val categoryTag: String = "Custom",
    val colorToken: String = "GOLD",
    val lineStyle: String = "DASHED",
)

@JsonClass(generateAdapter = true)
data class BackupCallingNameDto(
    val id: String = "",
    val targetType: String = "PERSON",
    val targetId: String = "",
    val languageCode: String = "en",
    val callingName: String = "",
    val transliteration: String = "",
    val pronunciation: String = "",
    val familyTradition: String = "",
    val preferred: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class BackupEventDto(
    val id: String = "",
    val personId: String = "",
    val title: String = "",
    val eventType: String = "CUSTOM",
    val eventDate: String = "",
    val timezoneId: String = "UTC",
    val description: String = "",
    val reminderEnabled: Boolean = true,
)

@JsonClass(generateAdapter = true)
data class BackupMemoryDto(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val memoryType: String = "STORY",
    val eventDate: String = "",
    val mediaUri: String = "",
    val voiceNoteUri: String = "",
    val linkedPersonIds: List<String> = emptyList(),
    val createdAtMillis: Long = 0L,
)

@JsonClass(generateAdapter = true)
data class BackupLendingRecordDto(
    val id: String = "",
    val personId: String = "",
    val personNameSnapshot: String = "",
    val direction: String = "LENT",
    val itemName: String = "",
    val notes: String = "",
    val givenOrTakenDate: String = "",
    val returnDate: String = "",
    val returned: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class BackupDocumentDto(
    val schemaVersion: Int = 1,
    val app: String = "Relate-Me",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val trees: List<BackupTreeDto> = emptyList(),
    val persons: List<BackupPersonDto> = emptyList(),
    val relationships: List<BackupRelationshipDto> = emptyList(),
    val customTemplates: List<BackupCustomTemplateDto> = emptyList(),
    val callingNames: List<BackupCallingNameDto> = emptyList(),
    val events: List<BackupEventDto> = emptyList(),
    val memories: List<BackupMemoryDto> = emptyList(),
    val lendingRecords: List<BackupLendingRecordDto> = emptyList(),
)

data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val trees: List<FamilyTree>,
    val persons: List<Person>,
    val relationships: List<Relationship>,
    val customTemplates: List<CustomRelationTemplate>,
    val callingNames: List<CustomCallingName>,
    val events: List<FamilyEvent>,
    val memories: List<FamilyMemory>,
    val lendingRecords: List<LendingRecord> = emptyList(),
)

data class BackupImportPreview(
    val payload: BackupPayload,
    val duplicatePersonNames: List<String>,
    val newPersonCount: Int,
    val newTreeCount: Int,
    val newRelationshipCount: Int,
)

object BackupManager {

    private const val CURRENT_SCHEMA = 1

    private val moshi: Moshi by lazy {
        Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    }

    private val adapter by lazy {
        moshi.adapter(BackupDocumentDto::class.java).indent("  ")
    }

    fun exportToJson(
        trees: List<FamilyTree>,
        persons: List<Person>,
        relationships: List<Relationship>,
        customTemplates: List<CustomRelationTemplate>,
        callingNames: List<CustomCallingName>,
        events: List<FamilyEvent>,
        memories: List<FamilyMemory>,
        lendingRecords: List<LendingRecord> = emptyList(),
    ): String {
        val doc = BackupDocumentDto(
            schemaVersion = CURRENT_SCHEMA,
            app = "Relate-Me",
            exportedAtMillis = System.currentTimeMillis(),
            trees = trees.map {
                BackupTreeDto(
                    id = it.id,
                    treeName = it.treeName,
                    description = it.description,
                    branchCategory = it.branchCategory,
                    referencePersonId = it.referencePersonId,
                    rootPersonIds = it.rootPersonIds,
                    personIds = it.personIds,
                    archived = it.archived,
                    approvalRequired = it.approvalRequired
                )
            },
            persons = persons.map {
                BackupPersonDto(
                    id = it.id,
                    fullName = it.fullName,
                    nickname = it.nickname,
                    gender = it.gender,
                    birthDate = it.birthDate,
                    deathDate = it.deathDate,
                    birthOrder = it.birthOrder,
                    birthOrderRank = it.birthOrderRank,
                    living = it.living,
                    photoUri = it.photoUri,
                    country = it.country,
                    state = it.state,
                    district = it.district,
                    city = it.city,
                    occupation = it.occupation,
                    languagesSpoken = it.languagesSpoken,
                    notes = it.notes,
                    hiddenFromGuests = it.hiddenFromGuests
                )
            },
            relationships = relationships.map {
                BackupRelationshipDto(
                    id = it.id,
                    personAId = it.personAId,
                    personBId = it.personBId,
                    relationshipType = it.relationshipType,
                    biologicalStatus = it.biologicalStatus,
                    partnershipStatus = it.partnershipStatus,
                    startDate = it.startDate,
                    endDate = it.endDate,
                    customForwardLabel = it.customForwardLabel,
                    customInverseLabel = it.customInverseLabel,
                    symmetric = it.symmetric,
                    customCategory = it.customCategory,
                    customColorToken = it.customColorToken,
                    customLineStyle = it.customLineStyle,
                    customTemplateId = it.customTemplateId,
                    notes = it.notes
                )
            },
            customTemplates = customTemplates.map {
                BackupCustomTemplateDto(
                    id = it.id,
                    templateName = it.templateName,
                    forwardLabel = it.forwardLabel,
                    inverseLabel = it.inverseLabel,
                    symmetric = it.symmetric,
                    categoryTag = it.categoryTag,
                    colorToken = it.colorToken,
                    lineStyle = it.lineStyle
                )
            },
            callingNames = callingNames.map {
                BackupCallingNameDto(
                    id = it.id,
                    targetType = it.targetType,
                    targetId = it.targetId,
                    languageCode = it.languageCode,
                    callingName = it.callingName,
                    transliteration = it.transliteration,
                    pronunciation = it.pronunciation,
                    familyTradition = it.familyTradition,
                    preferred = it.preferred
                )
            },
            events = events.map {
                BackupEventDto(
                    id = it.id,
                    personId = it.personId,
                    title = it.title,
                    eventType = it.eventType,
                    eventDate = it.eventDate,
                    timezoneId = it.timezoneId,
                    description = it.description,
                    reminderEnabled = it.reminderEnabled
                )
            },
            memories = memories.map {
                BackupMemoryDto(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    memoryType = it.memoryType,
                    eventDate = it.eventDate,
                    mediaUri = it.mediaUri,
                    voiceNoteUri = it.voiceNoteUri,
                    linkedPersonIds = it.linkedPersonIds,
                    createdAtMillis = it.effectiveSortMillis
                )
            },
            lendingRecords = lendingRecords.map {
                BackupLendingRecordDto(
                    id = it.id,
                    personId = it.personId,
                    personNameSnapshot = it.personNameSnapshot,
                    direction = it.direction,
                    itemName = it.itemName,
                    notes = it.notes,
                    givenOrTakenDate = it.givenOrTakenDate,
                    returnDate = it.returnDate,
                    returned = it.returned
                )
            }
        )
        return adapter.toJson(doc)
    }

    fun parseAndPreviewImport(
        jsonString: String,
        existingPersons: List<Person>,
    ): Result<BackupImportPreview> {
        return try {
            val doc = adapter.fromJson(jsonString)
                ?: return Result.failure(IllegalArgumentException("Empty or unreadable JSON backup."))
            if (doc.schemaVersion <= 0 || doc.schemaVersion > CURRENT_SCHEMA) {
                return Result.failure(IllegalArgumentException("Unsupported or missing backup schemaVersion."))
            }

            val trees = doc.trees.map {
                FamilyTree(
                    id = it.id,
                    treeName = it.treeName.ifBlank { "Imported Branch" },
                    description = it.description,
                    branchCategory = it.branchCategory,
                    referencePersonId = it.referencePersonId,
                    rootPersonIds = it.rootPersonIds,
                    personIds = it.personIds,
                    archived = it.archived,
                    approvalRequired = it.approvalRequired
                )
            }

            val persons = doc.persons.map {
                require(it.fullName.isNotBlank()) { "Every person record in backup must have a non-empty fullName." }
                Person(
                    id = it.id,
                    fullName = it.fullName,
                    nickname = it.nickname,
                    gender = it.gender,
                    birthDate = it.birthDate,
                    deathDate = it.deathDate,
                    birthOrder = it.birthOrder,
                    birthOrderRank = it.birthOrderRank,
                    living = it.living,
                    photoUri = it.photoUri,
                    country = it.country,
                    state = it.state,
                    district = it.district,
                    city = it.city,
                    occupation = it.occupation,
                    languagesSpoken = it.languagesSpoken,
                    notes = it.notes,
                    hiddenFromGuests = it.hiddenFromGuests
                )
            }

            val rels = doc.relationships.map {
                Relationship(
                    id = it.id,
                    personAId = it.personAId,
                    personBId = it.personBId,
                    relationshipType = it.relationshipType,
                    biologicalStatus = it.biologicalStatus,
                    partnershipStatus = it.partnershipStatus,
                    startDate = it.startDate,
                    endDate = it.endDate,
                    customForwardLabel = it.customForwardLabel,
                    customInverseLabel = it.customInverseLabel,
                    symmetric = it.symmetric,
                    customCategory = it.customCategory,
                    customColorToken = it.customColorToken,
                    customLineStyle = it.customLineStyle,
                    customTemplateId = it.customTemplateId,
                    notes = it.notes
                )
            }

            val templates = doc.customTemplates.map {
                CustomRelationTemplate(
                    id = it.id,
                    templateName = it.templateName,
                    forwardLabel = it.forwardLabel,
                    inverseLabel = it.inverseLabel,
                    symmetric = it.symmetric,
                    categoryTag = it.categoryTag,
                    colorToken = it.colorToken,
                    lineStyle = it.lineStyle
                )
            }

            val names = doc.callingNames.map {
                CustomCallingName(
                    id = it.id,
                    targetType = it.targetType,
                    targetId = it.targetId,
                    languageCode = it.languageCode,
                    callingName = it.callingName,
                    transliteration = it.transliteration,
                    pronunciation = it.pronunciation,
                    familyTradition = it.familyTradition,
                    preferred = it.preferred
                )
            }

            val events = doc.events.map {
                FamilyEvent(
                    id = it.id,
                    personId = it.personId,
                    title = it.title,
                    eventType = it.eventType,
                    eventDate = it.eventDate,
                    timezoneId = it.timezoneId,
                    description = it.description,
                    reminderEnabled = it.reminderEnabled
                )
            }

            val memories = doc.memories.map {
                FamilyMemory(
                    id = it.id,
                    title = it.title,
                    description = it.description,
                    memoryType = it.memoryType,
                    eventDate = it.eventDate,
                    mediaUri = it.mediaUri,
                    voiceNoteUri = it.voiceNoteUri,
                    linkedPersonIds = it.linkedPersonIds,
                    createdAtMillis = it.createdAtMillis
                )
            }

            val lending = doc.lendingRecords.map {
                LendingRecord(
                    id = it.id,
                    personId = it.personId,
                    personNameSnapshot = it.personNameSnapshot,
                    direction = it.direction,
                    itemName = it.itemName,
                    notes = it.notes,
                    givenOrTakenDate = it.givenOrTakenDate,
                    returnDate = it.returnDate,
                    returned = it.returned
                )
            }

            val duplicateNames = persons.mapNotNull { candidate ->
                val matches = RelationshipGraphEngine.findPotentialDuplicates(
                    existingPersons,
                    candidate.fullName,
                    candidate.birthDate
                )
                if (matches.isNotEmpty()) candidate.fullName else null
            }.distinct()

            val payload = BackupPayload(
                schemaVersion = doc.schemaVersion,
                exportedAtMillis = doc.exportedAtMillis,
                trees = trees,
                persons = persons,
                relationships = rels,
                customTemplates = templates,
                callingNames = names,
                events = events,
                memories = memories,
                lendingRecords = lending
            )

            Result.success(
                BackupImportPreview(
                    payload = payload,
                    duplicatePersonNames = duplicateNames,
                    newPersonCount = persons.size,
                    newTreeCount = trees.size,
                    newRelationshipCount = rels.size
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid backup JSON: ${e.message ?: "malformed structure"}"))
        }
    }
}
