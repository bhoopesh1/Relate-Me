package com.example.domain.i18n

import com.example.domain.model.CallingNameTargetType
import com.example.domain.model.CustomCallingName
import com.example.domain.model.FamilyTree
import com.example.domain.model.KinshipKey
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.domain.model.ResolvedRelation
import com.example.domain.model.VerificationStatus

enum class TerminologyLayer(val label: String) {
    CUSTOM("Custom Family Name"),
    REGIONAL("Regional Term"),
    STANDARD("Standard Term"),
    DESCRIPTION("Structural Description")
}

data class ResolvedCallingName(
    val languageCode: String,
    val languageName: String,
    val displayTerm: String,
    val transliteration: String,
    val pronunciation: String,
    val layer: TerminologyLayer,
    val verificationStatus: VerificationStatus,
    val culturalNotes: String = "",
    val customEntryId: String? = null,
    val allOptionsInLanguage: List<String> = emptyList(),
)

object CallingNameResolver {

    /**
     * Resolves calling name for a given relation & optional target person using strict 3-layer priority:
     * 1. User's Preferred Custom Calling Name (person or relationship or kinshipKey)
     * 2. Regional Term matching user's regionCode
     * 3. Standard Term for the language
     * 4. Labeled structural description fallback (never modifies the underlying relationship).
     */
    fun resolveForLanguage(
        relation: ResolvedRelation,
        targetPersonId: String,
        languageCode: String,
        regionCode: String,
        customNames: List<CustomCallingName>,
    ): ResolvedCallingName {
        val langInfo = LanguageRegistry.byCode(languageCode)

        // 1. Check Custom Calling Names (person-specific -> relationship-specific -> kinship-key-specific)
        val matchingCustoms = customNames.filter {
            it.languageCode.equals(languageCode, ignoreCase = true) && (
                (it.targetType == CallingNameTargetType.PERSON.name && it.targetId == targetPersonId) ||
                    (relation.customRelationId != null && it.targetType == CallingNameTargetType.RELATIONSHIP.name && it.targetId == relation.customRelationId) ||
                    (it.targetType == CallingNameTargetType.KINSHIP_KEY.name && it.targetId == relation.kinshipKey.name)
                )
        }
        val preferredCustom = matchingCustoms.firstOrNull { it.preferred } ?: matchingCustoms.firstOrNull()

        val catalogEntries = KinshipTerminologyCatalog.seedEntries.filter {
            it.kinshipKey == relation.kinshipKey && it.languageCode.equals(languageCode, ignoreCase = true)
        }
        val regionalEntry = catalogEntries.firstOrNull {
            it.regionCode.equals(regionCode, ignoreCase = true) && it.regionalTerm.isNotBlank()
        }
        val standardEntry = catalogEntries.firstOrNull()

        val allOptions = buildList {
            matchingCustoms.forEach { add("${it.callingName} (Custom)") }
            regionalEntry?.regionalTerm?.takeIf { it.isNotBlank() }?.let { add("$it (Regional)") }
            standardEntry?.standardTerm?.takeIf { it.isNotBlank() }?.let { add("$it (Standard)") }
        }.distinct()

        if (preferredCustom != null) {
            return ResolvedCallingName(
                languageCode = langInfo.code,
                languageName = langInfo.nativeName,
                displayTerm = preferredCustom.callingName,
                transliteration = preferredCustom.transliteration,
                pronunciation = preferredCustom.pronunciation,
                layer = TerminologyLayer.CUSTOM,
                verificationStatus = VerificationStatus.VERIFIED,
                culturalNotes = preferredCustom.familyTradition.ifBlank { "Custom family calling name" },
                customEntryId = preferredCustom.id,
                allOptionsInLanguage = allOptions
            )
        }

        // If custom relationship edge without language catalog entry
        if (relation.kinshipKey == KinshipKey.CUSTOM && !relation.customForwardOrInverseLabel.isNullOrBlank()) {
            return ResolvedCallingName(
                languageCode = langInfo.code,
                languageName = langInfo.nativeName,
                displayTerm = relation.customForwardOrInverseLabel,
                transliteration = relation.customForwardOrInverseLabel,
                pronunciation = "",
                layer = TerminologyLayer.CUSTOM,
                verificationStatus = VerificationStatus.VERIFIED,
                culturalNotes = "Custom defined relationship",
                allOptionsInLanguage = listOf(relation.customForwardOrInverseLabel)
            )
        }

        if (regionalEntry != null) {
            return ResolvedCallingName(
                languageCode = langInfo.code,
                languageName = langInfo.nativeName,
                displayTerm = regionalEntry.regionalTerm,
                transliteration = regionalEntry.transliteration,
                pronunciation = regionalEntry.pronunciation,
                layer = TerminologyLayer.REGIONAL,
                verificationStatus = regionalEntry.verificationStatus,
                culturalNotes = regionalEntry.culturalNotes,
                allOptionsInLanguage = allOptions
            )
        }

        if (standardEntry != null) {
            return ResolvedCallingName(
                languageCode = langInfo.code,
                languageName = langInfo.nativeName,
                displayTerm = standardEntry.standardTerm,
                transliteration = standardEntry.transliteration,
                pronunciation = standardEntry.pronunciation,
                layer = TerminologyLayer.STANDARD,
                verificationStatus = standardEntry.verificationStatus,
                culturalNotes = standardEntry.culturalNotes,
                allOptionsInLanguage = allOptions
            )
        }

        return ResolvedCallingName(
            languageCode = langInfo.code,
            languageName = langInfo.nativeName,
            displayTerm = "[Description] ${relation.displayTitle}",
            transliteration = relation.chainDescription,
            pronunciation = "",
            layer = TerminologyLayer.DESCRIPTION,
            verificationStatus = VerificationStatus.UNVERIFIED,
            culturalNotes = "No verified calling term yet in ${langInfo.englishName}; showing structural description.",
            allOptionsInLanguage = allOptions
        )
    }

    /**
     * Collects ALL calling names for a person across languages and custom aliases (stacked down below).
     */
    fun resolveAllCallingNamesForPerson(
        relations: List<ResolvedRelation>,
        personId: String,
        languages: List<String>,
        regionCode: String,
        customNames: List<CustomCallingName>,
    ): List<Pair<ResolvedRelation, List<ResolvedCallingName>>> {
        return relations.map { rel ->
            val resolvedPerLang = languages.distinct().map { lang ->
                resolveForLanguage(rel, personId, lang, regionCode, customNames)
            }
            rel to resolvedPerLang
        }
    }

    /**
     * Searches persons across names, nicknames, city, country, tree names,
     * relationship titles, AND all multilingual calling names (native scripts + transliterations).
     */
    fun searchPersonsMultilingual(
        query: String,
        persons: List<Person>,
        trees: List<FamilyTree>,
        customNames: List<CustomCallingName>,
        relationsByPersonId: Map<String, List<ResolvedRelation>>,
        activeLanguages: List<String>,
        regionCode: String,
    ): List<Person> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return persons
        return persons.filter { person ->
            val treeNames = trees.filter { person.id in it.personIds }.map { it.treeName }
            val rels = relationsByPersonId[person.id].orEmpty()
            val customMatches = customNames.filter {
                it.targetType == CallingNameTargetType.PERSON.name && it.targetId == person.id
            }
            val resolvedTerms = rels.flatMap { rel ->
                activeLanguages.map { lang ->
                    resolveForLanguage(rel, person.id, lang, regionCode, customNames)
                }
            }
            val searchable = buildList {
                add(person.fullName)
                add(person.nickname)
                add(person.city)
                add(person.country)
                add(person.occupation)
                addAll(treeNames)
                rels.forEach {
                    add(it.displayTitle)
                    add(it.chainDescription)
                }
                customMatches.forEach {
                    add(it.callingName)
                    add(it.transliteration)
                }
                resolvedTerms.forEach {
                    add(it.displayTerm)
                    add(it.transliteration)
                }
            }
            searchable.any { it.lowercase().contains(q) }
        }
    }
}
