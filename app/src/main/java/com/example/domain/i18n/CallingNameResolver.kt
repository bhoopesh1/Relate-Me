package com.example.domain.i18n

import com.example.domain.engine.RelationshipGraphEngine
import com.example.domain.model.CallingNameTargetType
import com.example.domain.model.CustomCallingName
import com.example.domain.model.FamilyTree
import com.example.domain.model.Gender
import com.example.domain.model.KinshipKey
import com.example.domain.model.KinshipStep
import com.example.domain.model.Person
import com.example.domain.model.RelationshipType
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

    private data class DualStateTerm(
        val term: String,
        val transliteration: String = "",
        val pronunciation: String = "",
        val notes: String = "",
    )

    private sealed interface StepAtom {
        val fromId: String
        val toId: String
        val tag: String

        data class Parent(override val fromId: String, override val toId: String) : StepAtom {
            override val tag: String = "P"
        }
        data class Child(override val fromId: String, override val toId: String) : StepAtom {
            override val tag: String = "C"
        }
        data class Spouse(override val fromId: String, override val toId: String) : StepAtom {
            override val tag: String = "S"
        }
        data class Sibling(override val fromId: String, override val toId: String) : StepAtom {
            override val tag: String = "SIB"
        }
        data class Other(override val fromId: String, override val toId: String) : StepAtom {
            override val tag: String = "OTHER"
        }
    }

    /**
     * Resolves calling name for a given relation & target person using strict 3-layer priority,
     * enhanced with link-aware 2-state disambiguation when `fromPersonId` / `personById` / `relation.steps`
     * determine a single cultural state (e.g. Hindi भतीजा vs भांजा, देवर vs साला, Tamil மருமகன் vs சகோதர மகன்,
     * கொழுந்தன் vs மச்சான், நாத்தனார் vs மச்சினி, அண்ணன் vs தம்பி).
     */
    fun resolveForLanguage(
        relation: ResolvedRelation,
        targetPersonId: String,
        languageCode: String,
        regionCode: String,
        customNames: List<CustomCallingName>,
        fromPersonId: String? = null,
        personById: Map<String, Person> = emptyMap(),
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

        val resolvedFromId = fromPersonId ?: relation.steps.firstOrNull()?.fromPersonId
        val fromPerson = resolvedFromId?.let { personById[it] }
        val toPerson = personById[targetPersonId]
            ?: relation.steps.lastOrNull()?.toPersonId?.let { personById[it] }
        val atoms = normalizeSteps(relation.steps, relation.kinshipKey)

        // Narrow generic keys to exact specific KinshipKey when link participants give age/gender
        val effectiveKey = narrowKinshipKeyByLink(
            key = relation.kinshipKey,
            fromPerson = fromPerson,
            toPerson = toPerson,
            atoms = atoms,
            personById = personById
        )

        val catalogEntries = KinshipTerminologyCatalog.entriesFor(effectiveKey, languageCode)
        val regionalEntry = catalogEntries.firstOrNull {
            it.regionCode.equals(regionCode, ignoreCase = true) && it.regionalTerm.isNotBlank()
        }
        val standardEntry = catalogEntries.firstOrNull()

        // Resolve link-specific single state for 2-state / multi-state languages (ta, hi, te, ml, kn)
        val linkSpecificTerm = resolveLinkSpecificDualState(
            key = effectiveKey,
            languageCode = languageCode.lowercase(),
            regionCode = regionCode,
            fromPerson = fromPerson,
            toPerson = toPerson,
            atoms = atoms,
            personById = personById
        )

        val allOptions = buildList {
            matchingCustoms.forEach { add("${it.callingName} (Custom)") }
            linkSpecificTerm?.term?.takeIf { it.isNotBlank() }?.let { add("$it (Link-Specific)") }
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

        // Regional entry still wins over standard/link-generic when regional term is specific
        if (regionalEntry != null && linkSpecificTerm == null) {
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

        if (linkSpecificTerm != null) {
            // Respect regional variant if regionalEntry doesn't contain a dual-state slash
            if (regionalEntry != null && !regionalEntry.regionalTerm.contains("/")) {
                return ResolvedCallingName(
                    languageCode = langInfo.code,
                    languageName = langInfo.nativeName,
                    displayTerm = regionalEntry.regionalTerm,
                    transliteration = regionalEntry.transliteration,
                    pronunciation = regionalEntry.pronunciation,
                    layer = TerminologyLayer.REGIONAL,
                    verificationStatus = regionalEntry.verificationStatus,
                    culturalNotes = linkSpecificTerm.notes.ifBlank { regionalEntry.culturalNotes },
                    allOptionsInLanguage = allOptions
                )
            }
            return ResolvedCallingName(
                languageCode = langInfo.code,
                languageName = langInfo.nativeName,
                displayTerm = linkSpecificTerm.term,
                transliteration = linkSpecificTerm.transliteration,
                pronunciation = linkSpecificTerm.pronunciation,
                layer = TerminologyLayer.STANDARD,
                verificationStatus = VerificationStatus.VERIFIED,
                culturalNotes = linkSpecificTerm.notes,
                allOptionsInLanguage = allOptions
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

        if (languageCode.equals("en", ignoreCase = true) || relation.kinshipKey == KinshipKey.EXTENDED_RELATIVE) {
            return ResolvedCallingName(
                languageCode = langInfo.code,
                languageName = langInfo.nativeName,
                displayTerm = relation.displayTitle,
                transliteration = relation.displayTitle,
                pronunciation = "",
                layer = if (languageCode.equals("en", ignoreCase = true)) TerminologyLayer.STANDARD else TerminologyLayer.DESCRIPTION,
                verificationStatus = VerificationStatus.COMMUNITY_REVIEW,
                culturalNotes = relation.explanation.ifBlank { relation.chainDescription },
                allOptionsInLanguage = (allOptions + "${relation.displayTitle} (Clear Relation)").distinct()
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
        fromPersonId: String? = null,
        personById: Map<String, Person> = emptyMap(),
    ): List<Pair<ResolvedRelation, List<ResolvedCallingName>>> {
        return relations.map { rel ->
            val resolvedPerLang = languages.distinct().map { lang ->
                resolveForLanguage(
                    relation = rel,
                    targetPersonId = personId,
                    languageCode = lang,
                    regionCode = regionCode,
                    customNames = customNames,
                    fromPersonId = fromPersonId,
                    personById = personById
                )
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
        displayNameByPersonId: Map<String, String> = emptyMap(),
    ): List<Person> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return persons
        val personMap = persons.associateBy { it.id }
        return persons.filter { person ->
            val memberTrees = trees.filter { person.id in it.personIds }
            val rels = relationsByPersonId[person.id].orEmpty()
            val customMatches = customNames.filter {
                it.targetType == CallingNameTargetType.PERSON.name && it.targetId == person.id
            }
            val resolvedTerms = rels.flatMap { rel ->
                activeLanguages.map { lang ->
                    resolveForLanguage(
                        relation = rel,
                        targetPersonId = person.id,
                        languageCode = lang,
                        regionCode = regionCode,
                        customNames = customNames,
                        fromPersonId = rel.steps.firstOrNull()?.fromPersonId,
                        personById = personMap
                    )
                }
            }
            val searchable = buildList {
                add(person.fullName)
                displayNameByPersonId[person.id]?.let { add(it) }
                add(person.nickname)
                add(person.city)
                add(person.country)
                add(person.occupation)
                memberTrees.forEach {
                    add(it.treeName)
                    if (it.description.isNotBlank()) add(it.description)
                }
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

    private fun normalizeSteps(steps: List<KinshipStep>, key: KinshipKey): List<StepAtom> {
        if (steps.isEmpty()) return emptyList()
        val atoms = steps.map { s ->
            when (s.relationshipType) {
                RelationshipType.PARENT_CHILD -> {
                    val isUp = s.stepTitle.contains("Father", ignoreCase = true) ||
                        s.stepTitle.contains("Mother", ignoreCase = true) ||
                        s.stepTitle.contains("Parent", ignoreCase = true)
                    if (isUp) StepAtom.Parent(s.fromPersonId, s.toPersonId)
                    else StepAtom.Child(s.fromPersonId, s.toPersonId)
                }
                RelationshipType.PARTNERSHIP -> StepAtom.Spouse(s.fromPersonId, s.toPersonId)
                RelationshipType.SIBLING_FALLBACK -> StepAtom.Sibling(s.fromPersonId, s.toPersonId)
                else -> StepAtom.Other(s.fromPersonId, s.toPersonId)
            }
        }.toMutableList()

        val isStepKey = key == KinshipKey.STEP_BROTHER || key == KinshipKey.STEP_SISTER ||
            key == KinshipKey.STEP_FATHER || key == KinshipKey.STEP_MOTHER ||
            key == KinshipKey.STEP_SON || key == KinshipKey.STEP_DAUGHTER ||
            key == KinshipKey.STEP_GRANDFATHER || key == KinshipKey.STEP_GRANDMOTHER

        if (!isStepKey && atoms.size >= 3) {
            // Mirror RelationshipGraphEngine co-parent bridging (P + S -> P, S + C -> C)
            var changed = true
            while (changed && atoms.size >= 3) {
                changed = false
                var i = 0
                while (i < atoms.size - 1) {
                    val cur = atoms[i]
                    val nxt = atoms[i + 1]
                    if (cur is StepAtom.Parent && nxt is StepAtom.Spouse && i + 2 <= atoms.lastIndex && atoms[i + 2] is StepAtom.Child) {
                        atoms[i] = StepAtom.Parent(cur.fromId, nxt.toId)
                        atoms.removeAt(i + 1)
                        changed = true
                        continue
                    }
                    if (cur is StepAtom.Spouse && nxt is StepAtom.Child && i > 0 && atoms[i - 1] is StepAtom.Parent) {
                        atoms[i] = StepAtom.Child(cur.fromId, nxt.toId)
                        atoms.removeAt(i + 1)
                        changed = true
                        continue
                    }
                    i++
                }
            }
            // Collapse Parent + Child into Sibling inside multi-hop paths
            changed = true
            while (changed && atoms.size >= 3) {
                changed = false
                var i = 0
                while (i < atoms.size - 1) {
                    val cur = atoms[i]
                    val nxt = atoms[i + 1]
                    if (cur is StepAtom.Parent && nxt is StepAtom.Child && cur.fromId != nxt.toId) {
                        atoms[i] = StepAtom.Sibling(cur.fromId, nxt.toId)
                        atoms.removeAt(i + 1)
                        changed = true
                        break
                    }
                    i++
                }
            }
        }
        return atoms
    }

    private fun narrowKinshipKeyByLink(
        key: KinshipKey,
        fromPerson: Person?,
        toPerson: Person?,
        atoms: List<StepAtom>,
        personById: Map<String, Person>,
    ): KinshipKey {
        return when (key) {
            KinshipKey.BROTHER -> {
                val elder = if (toPerson != null && fromPerson != null) {
                    RelationshipGraphEngine.determineIsElder(toPerson, fromPerson)
                } else null
                when (elder) {
                    true -> KinshipKey.ELDER_BROTHER
                    false -> KinshipKey.YOUNGER_BROTHER
                    null -> key
                }
            }
            KinshipKey.SISTER -> {
                val elder = if (toPerson != null && fromPerson != null) {
                    RelationshipGraphEngine.determineIsElder(toPerson, fromPerson)
                } else null
                when (elder) {
                    true -> KinshipKey.ELDER_SISTER
                    false -> KinshipKey.YOUNGER_SISTER
                    null -> key
                }
            }
            KinshipKey.PATERNAL_UNCLE -> {
                val parent = atoms.firstOrNull { it is StepAtom.Parent }?.toId?.let { personById[it] }
                val elder = if (toPerson != null && parent != null) {
                    RelationshipGraphEngine.determineIsElder(toPerson, parent)
                } else null
                when (elder) {
                    true -> KinshipKey.PATERNAL_ELDER_UNCLE
                    false -> KinshipKey.PATERNAL_YOUNGER_UNCLE
                    null -> key
                }
            }
            KinshipKey.MATERNAL_AUNT -> {
                val parent = atoms.firstOrNull { it is StepAtom.Parent }?.toId?.let { personById[it] }
                val elder = if (toPerson != null && parent != null) {
                    RelationshipGraphEngine.determineIsElder(toPerson, parent)
                } else null
                when (elder) {
                    true -> KinshipKey.MATERNAL_ELDER_AUNT
                    false -> KinshipKey.MATERNAL_YOUNGER_AUNT
                    null -> key
                }
            }
            KinshipKey.PATERNAL_AUNT -> {
                // If reached via Father -> Brother -> Wife, narrow to Elder/Younger Uncle's Wife when possible
                val tags = atoms.map { it.tag }
                if (tags == listOf("P", "SIB", "S")) {
                    val father = personById[atoms[0].toId]
                    val uncle = personById[atoms[1].toId]
                    if (uncle?.genderEnum == Gender.MALE && father != null) {
                        when (RelationshipGraphEngine.determineIsElder(uncle, father)) {
                            true -> KinshipKey.PATERNAL_UNCLE_WIFE_ELDER
                            false -> KinshipKey.PATERNAL_UNCLE_WIFE_YOUNGER
                            null -> key
                        }
                    } else key
                } else key
            }
            KinshipKey.SPOUSE -> when (toPerson?.genderEnum) {
                Gender.MALE -> KinshipKey.HUSBAND
                Gender.FEMALE -> KinshipKey.WIFE
                else -> key
            }
            KinshipKey.FORMER_SPOUSE -> when (toPerson?.genderEnum) {
                Gender.MALE -> KinshipKey.FORMER_HUSBAND
                Gender.FEMALE -> KinshipKey.FORMER_WIFE
                else -> key
            }
            KinshipKey.CO_PARENT_IN_LAW -> when (toPerson?.genderEnum) {
                Gender.MALE -> KinshipKey.CO_FATHER_IN_LAW
                Gender.FEMALE -> KinshipKey.CO_MOTHER_IN_LAW
                else -> key
            }
            else -> key
        }
    }

    private fun resolveLinkSpecificDualState(
        key: KinshipKey,
        languageCode: String,
        regionCode: String,
        fromPerson: Person?,
        toPerson: Person?,
        atoms: List<StepAtom>,
        personById: Map<String, Person>,
    ): DualStateTerm? {
        if (languageCode !in setOf("ta", "hi", "te", "ml", "kn")) return null
        val tags = atoms.map { it.tag }

        return when (key) {
            // --- 1. PATERNAL AUNT BY MARRIAGE (Father's Brother's Wife with unknown uncle age order) ---
            KinshipKey.PATERNAL_AUNT -> {
                if (tags == listOf("P", "SIB", "S")) {
                    val uncle = personById[atoms[1].toId]
                    if (uncle?.genderEnum == Gender.MALE) {
                        when (languageCode) {
                            "ta" -> DualStateTerm("பெரியம்மா / சித்தி", "Periyamma / Chithi", notes = "Father's brother's wife")
                            "hi" -> DualStateTerm("ताईजी / चाचीजी", "Taiji / Chachiji", notes = "Father's brother's wife")
                            "te" -> DualStateTerm("పెద్దమ్మ / పిన్ని", "Peddamma / Pinni", notes = "Father's brother's wife")
                            "ml" -> DualStateTerm("വല്യമ്മ / കൊച്ചമ്മ", "Valyamma / Kochamma", notes = "Father's brother's wife")
                            "kn" -> DualStateTerm("ದೊಡ್ಡಮ್ಮ / ಚಿಕ್ಕಮ್ಮ", "Doddamma / Chikkamma", notes = "Father's brother's wife")
                            else -> null
                        }
                    } else null
                } else null
            }

            // --- 2. NEPHEW & NIECE (Same-sex vs Opposite-sex in South Indian; Brother vs Sister's child in Hindi) ---
            KinshipKey.NEPHEW, KinshipKey.NIECE -> {
                val isMaleTarget = key == KinshipKey.NEPHEW
                val sib = atoms.firstOrNull { it is StepAtom.Sibling }?.toId?.let { personById[it] }
                    ?: atoms.dropLast(1).lastOrNull()?.toId?.let { personById[it] }
                val sibGender = sib?.genderEnum ?: Gender.UNKNOWN
                if (sibGender == Gender.UNKNOWN) return null

                when (languageCode) {
                    "hi" -> if (sibGender == Gender.MALE) {
                        if (isMaleTarget) DualStateTerm("भतीजा", "Bhatija", "bha-tee-jaa", "Brother's son")
                        else DualStateTerm("भतीजी", "Bhatiji", "bha-tee-jee", "Brother's daughter")
                    } else {
                        if (isMaleTarget) DualStateTerm("भांजा", "Bhanja", "bhaan-jaa", "Sister's son")
                        else DualStateTerm("भांजी", "Bhanji", "bhaan-jee", "Sister's daughter")
                    }
                    "ta" -> {
                        val selfG = fromPerson?.genderEnum ?: Gender.UNKNOWN
                        if (selfG == Gender.UNKNOWN) null
                        else if (selfG != sibGender) {
                            if (isMaleTarget) DualStateTerm("மருமகன்", "Marumagan", notes = "Cross-sibling's son")
                            else DualStateTerm("மருமகள்", "Marumagal", notes = "Cross-sibling's daughter")
                        } else if (sibGender == Gender.MALE) {
                            if (isMaleTarget) DualStateTerm("சகோதர மகன்", "Sagothara Magan", notes = "Brother's son")
                            else DualStateTerm("சகோதர மகள்", "Sagothara Magal", notes = "Brother's daughter")
                        } else {
                            if (isMaleTarget) DualStateTerm("சகோதரி மகன்", "Sagothari Magan", notes = "Sister's son")
                            else DualStateTerm("சகோதரி மகள்", "Sagothari Magal", notes = "Sister's daughter")
                        }
                    }
                    "te" -> {
                        val selfG = fromPerson?.genderEnum ?: Gender.UNKNOWN
                        if (selfG == Gender.UNKNOWN) null
                        else if (selfG != sibGender) {
                            if (isMaleTarget) DualStateTerm("మేనల్లుడు", "Menalludu", notes = "Cross-sibling's son")
                            else DualStateTerm("మేనకోడలు", "Menakodalu", notes = "Cross-sibling's daughter")
                        } else if (sibGender == Gender.MALE) {
                            val sibElder = if (sib != null && fromPerson != null) RelationshipGraphEngine.determineIsElder(sib, fromPerson) else null
                            when (sibElder) {
                                true -> if (isMaleTarget) DualStateTerm("అన్న కొడుకు", "Anna Koduku", notes = "Elder brother's son")
                                else DualStateTerm("అన్న కూతురు", "Anna Koothuru", notes = "Elder brother's daughter")
                                false -> if (isMaleTarget) DualStateTerm("తమ్ముడు కొడుకు", "Thammudu Koduku", notes = "Younger brother's son")
                                else DualStateTerm("తమ్ముడు కూతురు", "Thammudu Koothuru", notes = "Younger brother's daughter")
                                null -> if (isMaleTarget) DualStateTerm("సోదరుని కొడుకు", "Sodaruni Koduku", notes = "Brother's son")
                                else DualStateTerm("సోదరుని కూతురు", "Sodaruni Koothuru", notes = "Brother's daughter")
                            }
                        } else {
                            if (isMaleTarget) DualStateTerm("సోదరి కొడుకు", "Sodari Koduku", notes = "Sister's son")
                            else DualStateTerm("సోదరి కూతురు", "Sodari Koothuru", notes = "Sister's daughter")
                        }
                    }
                    "ml" -> {
                        val selfG = fromPerson?.genderEnum ?: Gender.UNKNOWN
                        if (selfG == Gender.UNKNOWN) null
                        else if (selfG != sibGender) {
                            if (isMaleTarget) DualStateTerm("മരുമകൻ", "Marumakan", notes = "Cross-sibling's son")
                            else DualStateTerm("മരുമകൾ", "Marumakal", notes = "Cross-sibling's daughter")
                        } else if (sibGender == Gender.MALE) {
                            if (isMaleTarget) DualStateTerm("സഹോദരപുത്രൻ", "Sahodaraputhran", notes = "Brother's son")
                            else DualStateTerm("സഹോദരപുത്രി", "Sahodaraputhri", notes = "Brother's daughter")
                        } else {
                            if (isMaleTarget) DualStateTerm("സഹോദരീപുത്രൻ", "Sahodareeputhran", notes = "Sister's son")
                            else DualStateTerm("സഹോദരീപുത്രി", "Sahodareeputhri", notes = "Sister's daughter")
                        }
                    }
                    "kn" -> {
                        val selfG = fromPerson?.genderEnum ?: Gender.UNKNOWN
                        if (selfG == Gender.UNKNOWN) null
                        else if (selfG != sibGender) {
                            if (isMaleTarget) DualStateTerm("ಸೋದರಳಿಯ", "Sodaraliya", notes = "Cross-sibling's son")
                            else DualStateTerm("ಸೋದರ ಸೊಸೆ", "Sodara Sose", notes = "Cross-sibling's daughter")
                        } else if (sibGender == Gender.MALE) {
                            val sibElder = if (sib != null && fromPerson != null) RelationshipGraphEngine.determineIsElder(sib, fromPerson) else null
                            when (sibElder) {
                                true -> if (isMaleTarget) DualStateTerm("ಅಣ್ಣನ ಮಗ", "Annana Maga", notes = "Elder brother's son")
                                else DualStateTerm("ಅಣ್ಣನ ಮಗಳು", "Annana Magalu", notes = "Elder brother's daughter")
                                false -> if (isMaleTarget) DualStateTerm("ತಮ್ಮನ ಮಗ", "Tammana Maga", notes = "Younger brother's son")
                                else DualStateTerm("ತಮ್ಮನ ಮಗಳು", "Tammana Magalu", notes = "Younger brother's daughter")
                                null -> if (isMaleTarget) DualStateTerm("ಸಹೋದರನ ಮಗ", "Sahodarana Maga", notes = "Brother's son")
                                else DualStateTerm("ಸಹೋದರನ ಮಗಳು", "Sahodarana Magalu", notes = "Brother's daughter")
                            }
                        } else {
                            if (isMaleTarget) DualStateTerm("ಸಹೋದರಿಯ ಮಗ", "Sahodariya Maga", notes = "Sister's son")
                            else DualStateTerm("ಸಹೋದರಿಯ ಮಗಳು", "Sahodariya Magalu", notes = "Sister's daughter")
                        }
                    }
                    else -> null
                }
            }

            // --- 3. NEPHEW/NIECE BY MARRIAGE & GRAND-NEPHEW/NIECE & SPOUSE'S NEPHEW/NIECE ---
            KinshipKey.NEPHEW_WIFE, KinshipKey.NIECE_HUSBAND,
            KinshipKey.GRAND_NEPHEW, KinshipKey.GRAND_NIECE -> {
                if (languageCode != "hi") return null
                val sib = atoms.firstOrNull { it is StepAtom.Sibling }?.toId?.let { personById[it] } ?: return null
                when (key) {
                    KinshipKey.NEPHEW_WIFE -> when (sib.genderEnum) {
                        Gender.MALE -> DualStateTerm("भतीजे की बहू", "Bhatije ki Bahu", notes = "Brother's son's wife")
                        Gender.FEMALE -> DualStateTerm("भांजे की बहू", "Bhanje ki Bahu", notes = "Sister's son's wife")
                        else -> null
                    }
                    KinshipKey.NIECE_HUSBAND -> when (sib.genderEnum) {
                        Gender.MALE -> DualStateTerm("भतीजी का दामाद", "Bhatiji ka Damad", notes = "Brother's daughter's husband")
                        Gender.FEMALE -> DualStateTerm("भांजी का दामाद", "Bhanji ka Damad", notes = "Sister's daughter's husband")
                        else -> null
                    }
                    KinshipKey.GRAND_NEPHEW -> when (sib.genderEnum) {
                        Gender.MALE -> DualStateTerm("भतीजे का बेटा", "Bhatije ka Beta", notes = "Brother's grandson")
                        Gender.FEMALE -> DualStateTerm("भांजे का बेटा", "Bhanje ka Beta", notes = "Sister's grandson")
                        else -> null
                    }
                    KinshipKey.GRAND_NIECE -> when (sib.genderEnum) {
                        Gender.MALE -> DualStateTerm("भतीजे की बेटी", "Bhatije ki Beti", notes = "Brother's granddaughter")
                        Gender.FEMALE -> DualStateTerm("भांजे की बेटी", "Bhanje ki Beti", notes = "Sister's granddaughter")
                        else -> null
                    }
                    else -> null
                }
            }

            KinshipKey.SPOUSE_NEPHEW, KinshipKey.SPOUSE_NIECE -> {
                val spouse = atoms.firstOrNull { it is StepAtom.Spouse }?.toId?.let { personById[it] }
                val sib = atoms.firstOrNull { it is StepAtom.Sibling }?.toId?.let { personById[it] } ?: return null
                val isMaleTarget = key == KinshipKey.SPOUSE_NEPHEW
                when (languageCode) {
                    "hi" -> when (sib.genderEnum) {
                        Gender.MALE -> if (isMaleTarget) DualStateTerm("भतीजा", "Bhatija", notes = "Spouse's brother's son")
                        else DualStateTerm("भतीजी", "Bhatiji", notes = "Spouse's brother's daughter")
                        Gender.FEMALE -> if (isMaleTarget) DualStateTerm("भांजा", "Bhanja", notes = "Spouse's sister's son")
                        else DualStateTerm("भांजी", "Bhanji", notes = "Spouse's sister's daughter")
                        else -> null
                    }
                    "ta" -> {
                        val spG = spouse?.genderEnum ?: Gender.UNKNOWN
                        if (spG == Gender.UNKNOWN || sib.genderEnum == Gender.UNKNOWN) null
                        else if (spG != sib.genderEnum) {
                            if (isMaleTarget) DualStateTerm("மருமகன்", "Marumagan", notes = "Spouse's opposite-sex sibling's son")
                            else DualStateTerm("மருமகள்", "Marumagal", notes = "Spouse's opposite-sex sibling's daughter")
                        } else {
                            if (isMaleTarget) DualStateTerm("மகன் (மச்சினி/சகோதர பிள்ளை)", "Magan", notes = "Spouse's same-sex sibling's son")
                            else DualStateTerm("மகள் (மச்சினி/சகோதர பிள்ளை)", "Magal", notes = "Spouse's same-sex sibling's daughter")
                        }
                    }
                    "kn" -> {
                        val spG = spouse?.genderEnum ?: Gender.UNKNOWN
                        if (spG == Gender.UNKNOWN || sib.genderEnum == Gender.UNKNOWN) null
                        else if (spG != sib.genderEnum) {
                            if (isMaleTarget) DualStateTerm("ಅಳಿಯ", "Aliya", notes = "Spouse's cross-sibling's son")
                            else DualStateTerm("ಸೊಸೆ", "Sose", notes = "Spouse's cross-sibling's daughter")
                        } else {
                            if (isMaleTarget) DualStateTerm("ಮಗ", "Maga", notes = "Spouse's parallel-sibling's son")
                            else DualStateTerm("ಮಗಳು", "Magalu", notes = "Spouse's parallel-sibling's daughter")
                        }
                    }
                    else -> null
                }
            }

            // --- 4. GRANDCHILDREN & GREAT-GRANDCHILDREN (Hindi Son's vs Daughter's line) ---
            KinshipKey.GRANDSON, KinshipKey.GRANDDAUGHTER,
            KinshipKey.GREAT_GRANDSON, KinshipKey.GREAT_GRANDDAUGHTER -> {
                if (languageCode != "hi") return null
                val firstChild = atoms.firstOrNull { it is StepAtom.Child }?.toId?.let { personById[it] } ?: return null
                when (firstChild.genderEnum) {
                    Gender.MALE -> when (key) {
                        KinshipKey.GRANDSON -> DualStateTerm("पोता", "Pota", "po-taa", "Son's son")
                        KinshipKey.GRANDDAUGHTER -> DualStateTerm("पोती", "Poti", "po-tee", "Son's daughter")
                        KinshipKey.GREAT_GRANDSON -> DualStateTerm("परपोता", "Parpota", notes = "Son's grandson")
                        KinshipKey.GREAT_GRANDDAUGHTER -> DualStateTerm("परपोती", "Parpoti", notes = "Son's granddaughter")
                        else -> null
                    }
                    Gender.FEMALE -> when (key) {
                        KinshipKey.GRANDSON -> DualStateTerm("नाती", "Nati", "naa-tee", "Daughter's son")
                        KinshipKey.GRANDDAUGHTER -> DualStateTerm("नातिन", "Natin", "naa-tin", "Daughter's daughter")
                        KinshipKey.GREAT_GRANDSON -> DualStateTerm("परनाती", "Parnati", notes = "Daughter's grandson")
                        KinshipKey.GREAT_GRANDDAUGHTER -> DualStateTerm("परनातिन", "Parnatin", notes = "Daughter's granddaughter")
                        else -> null
                    }
                    else -> null
                }
            }

            // --- 5. GREAT-GRANDPARENTS & SPOUSE'S GRANDPARENTS (Hindi Paternal vs Maternal) ---
            KinshipKey.GREAT_GRANDFATHER, KinshipKey.GREAT_GRANDMOTHER -> {
                if (languageCode != "hi") return null
                val parent = atoms.firstOrNull { it is StepAtom.Parent }?.toId?.let { personById[it] } ?: return null
                when (parent.genderEnum) {
                    Gender.MALE -> if (key == KinshipKey.GREAT_GRANDFATHER) DualStateTerm("परदादा", "Pardada", notes = "Paternal great-grandfather")
                    else DualStateTerm("परदादी", "Pardadi", notes = "Paternal great-grandmother")
                    Gender.FEMALE -> if (key == KinshipKey.GREAT_GRANDFATHER) DualStateTerm("परनाना", "Parnana", notes = "Maternal great-grandfather")
                    else DualStateTerm("परनानी", "Parnani", notes = "Maternal great-grandmother")
                    else -> null
                }
            }

            KinshipKey.SPOUSE_GRANDFATHER, KinshipKey.SPOUSE_GRANDMOTHER -> {
                val spouseParent = atoms.drop(1).firstOrNull { it is StepAtom.Parent }?.toId?.let { personById[it] } ?: return null
                when (languageCode) {
                    "hi" -> when (spouseParent.genderEnum) {
                        Gender.MALE -> if (key == KinshipKey.SPOUSE_GRANDFATHER) DualStateTerm("दादा ससुर", "Dada Sasur", notes = "Spouse's paternal grandfather")
                        else DualStateTerm("दादी सास", "Dadi Saas", notes = "Spouse's paternal grandmother")
                        Gender.FEMALE -> if (key == KinshipKey.SPOUSE_GRANDFATHER) DualStateTerm("नाना ससुर", "Nana Sasur", notes = "Spouse's maternal grandfather")
                        else DualStateTerm("नानी सास", "Nani Saas", notes = "Spouse's maternal grandmother")
                        else -> null
                    }
                    "te" -> if (key == KinshipKey.SPOUSE_GRANDMOTHER) {
                        when (spouseParent.genderEnum) {
                            Gender.MALE -> DualStateTerm("నానమ్మ", "Nanamma", notes = "Spouse's paternal grandmother")
                            Gender.FEMALE -> DualStateTerm("అమ్మమ్మ", "Ammamma", notes = "Spouse's maternal grandmother")
                            else -> null
                        }
                    } else null
                    else -> null
                }
            }

            // --- 6. GREAT-UNCLE & GREAT-AUNT ---
            KinshipKey.GREAT_UNCLE, KinshipKey.GREAT_AUNT,
            KinshipKey.GREAT_UNCLE_WIFE, KinshipKey.GREAT_AUNT_HUSBAND -> {
                val parent = atoms.getOrNull(0)?.toId?.let { personById[it] }
                val grandparent = atoms.getOrNull(1)?.toId?.let { personById[it] }
                val sibTarget = if (key == KinshipKey.GREAT_UNCLE_WIFE || key == KinshipKey.GREAT_AUNT_HUSBAND) {
                    atoms.dropLast(1).lastOrNull()?.toId?.let { personById[it] }
                } else {
                    toPerson
                }
                val elder = if (sibTarget != null && grandparent != null) {
                    RelationshipGraphEngine.determineIsElder(sibTarget, grandparent)
                } else null
                val isMaternal = parent?.genderEnum == Gender.FEMALE

                when (languageCode) {
                    "ta" -> when (key) {
                        KinshipKey.GREAT_UNCLE -> when (elder) {
                            true -> DualStateTerm("பெரிய தாத்தா", "Periya Thatha", notes = "Elder great-uncle")
                            false -> DualStateTerm("சின்ன தாத்தா", "Chinna Thatha", notes = "Younger great-uncle")
                            null -> null
                        }
                        KinshipKey.GREAT_AUNT, KinshipKey.GREAT_UNCLE_WIFE -> when (elder) {
                            true -> DualStateTerm("பெரிய பாட்டி", "Periya Paatti", notes = "Elder great-aunt")
                            false -> DualStateTerm("சின்ன பாட்டி", "Chinna Paatti", notes = "Younger great-aunt")
                            null -> null
                        }
                        else -> null
                    }
                    "hi" -> when (key) {
                        KinshipKey.GREAT_UNCLE -> {
                            val base = if (isMaternal) "नाना" else "दादा"
                            when (elder) {
                                true -> DualStateTerm("बड़े $base", if (isMaternal) "Bade Nana" else "Bade Dada")
                                false -> DualStateTerm("छोटे $base", if (isMaternal) "Chhote Nana" else "Chhote Dada")
                                null -> DualStateTerm("${base}जी", if (isMaternal) "Nanaji" else "Dadaji")
                            }
                        }
                        KinshipKey.GREAT_AUNT -> {
                            val base = if (isMaternal) "नानी" else "दादी"
                            DualStateTerm("$base की बहन", if (isMaternal) "Nani ki Behan" else "Dadi ki Behan")
                        }
                        KinshipKey.GREAT_UNCLE_WIFE -> {
                            val base = if (isMaternal) "नानी" else "दादी"
                            when (elder) {
                                true -> DualStateTerm("बड़ी $base", if (isMaternal) "Badi Nani" else "Badi Dadi")
                                false -> DualStateTerm("छोटी $base", if (isMaternal) "Chhoti Nani" else "Chhoti Dadi")
                                null -> DualStateTerm("${base}जी", if (isMaternal) "Naniji" else "Dadiji")
                            }
                        }
                        KinshipKey.GREAT_AUNT_HUSBAND -> DualStateTerm(
                            if (isMaternal) "मौसा नाना" else "फूफा दादा",
                            if (isMaternal) "Mausa Nana" else "Phupha Dada"
                        )
                        else -> null
                    }
                    "te" -> when (key) {
                        KinshipKey.GREAT_UNCLE -> when (elder) {
                            true -> DualStateTerm("పెద్ద తాతయ్య", "Pedda Tatayya")
                            false -> DualStateTerm("చిన్న తాతయ్య", "Chinna Tatayya")
                            null -> null
                        }
                        KinshipKey.GREAT_AUNT -> when (elder) {
                            true -> DualStateTerm("పెద్దమ్మమ్మ", "Peddammamma")
                            false -> DualStateTerm("చిన్నమ్మమ్మ", "Chinnammamma")
                            null -> null
                        }
                        KinshipKey.GREAT_UNCLE_WIFE -> when (elder) {
                            true -> DualStateTerm("పెద్ద నానమ్మ", "Pedda Nanamma")
                            false -> DualStateTerm("చిన్న నానమ్మ", "Chinna Nanamma")
                            null -> null
                        }
                        else -> null
                    }
                    "ml" -> if (key == KinshipKey.GREAT_UNCLE) {
                        when (elder) {
                            true -> DualStateTerm("വല്യപ്പൂപ്പൻ", "Valyappooppan")
                            false -> DualStateTerm("ചെറിയപ്പൂപ്പൻ", "Cheriyappooppan")
                            null -> null
                        }
                    } else null
                    "kn" -> when (key) {
                        KinshipKey.GREAT_UNCLE -> when (elder) {
                            true -> DualStateTerm("ದೊಡ್ಡ ತಾತ", "Dodda Taata")
                            false -> DualStateTerm("ಚಿಕ್ಕ ತಾತ", "Chikka Taata")
                            null -> null
                        }
                        KinshipKey.GREAT_AUNT, KinshipKey.GREAT_UNCLE_WIFE -> when (elder) {
                            true -> DualStateTerm("ದೊಡ್ಡಜ್ಜಿ", "Doddajji")
                            false -> DualStateTerm("ಚಿಕ್ಕಜ್ಜಿ", "Chikkajji")
                            null -> null
                        }
                        else -> null
                    }
                    else -> null
                }
            }

            // --- 7. MATERNAL AUNT'S HUSBAND (Mother's elder/younger sister's husband) ---
            KinshipKey.MATERNAL_AUNT_HUSBAND -> {
                val mother = atoms.getOrNull(0)?.toId?.let { personById[it] }
                val aunt = atoms.getOrNull(1)?.toId?.let { personById[it] }
                val elder = if (mother != null && aunt != null) RelationshipGraphEngine.determineIsElder(aunt, mother) else null
                if (elder == null) return null
                when (languageCode) {
                    "ta" -> if (elder) DualStateTerm("பெரியப்பா", "Periyappa", notes = "Mother's elder sister's husband")
                    else if (regionCode.equals("IN-TN-KONGU", ignoreCase = true)) DualStateTerm("சின்னப்பா", "Chinnappa", notes = "Mother's younger sister's husband (Kongu)")
                    else DualStateTerm("சித்தப்பா", "Chithappa", notes = "Mother's younger sister's husband")
                    "te" -> if (elder) DualStateTerm("పెదనాన్న", "Pedananna") else DualStateTerm("బాబాయి", "Babai")
                    "ml" -> if (elder) DualStateTerm("വല്യച്ഛൻ", "Valyachan") else DualStateTerm("കൊച്ചച്ഛൻ", "Kochachan")
                    "kn" -> if (elder) DualStateTerm("ದೊಡ್ಡಪ್ಪ", "Doddappa") else DualStateTerm("ಚಿಕ್ಕಪ್ಪ", "Chikkappa")
                    else -> null
                }
            }

            // --- 8. PARALLEL & GENERAL COUSINS (Elder vs Younger in ta/te/ml/kn; branch in hi) ---
            KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE,
            KinshipKey.MATERNAL_PARALLEL_COUSIN_MALE,
            KinshipKey.COUSIN_MALE,
            KinshipKey.SECOND_COUSIN_MALE,
            KinshipKey.PATERNAL_PARALLEL_COUSIN_FEMALE,
            KinshipKey.MATERNAL_PARALLEL_COUSIN_FEMALE,
            KinshipKey.COUSIN_FEMALE,
            KinshipKey.SECOND_COUSIN_FEMALE -> {
                val isMale = key == KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE ||
                    key == KinshipKey.MATERNAL_PARALLEL_COUSIN_MALE ||
                    key == KinshipKey.COUSIN_MALE ||
                    key == KinshipKey.SECOND_COUSIN_MALE
                val elder = if (toPerson != null && fromPerson != null) {
                    RelationshipGraphEngine.determineIsElder(toPerson, fromPerson)
                } else null

                if (languageCode == "hi" && (key == KinshipKey.COUSIN_MALE || key == KinshipKey.COUSIN_FEMALE)) {
                    val parent = atoms.getOrNull(0)?.toId?.let { personById[it] }
                    val ua = atoms.getOrNull(1)?.toId?.let { personById[it] }
                    return when {
                        parent?.genderEnum == Gender.MALE && ua?.genderEnum == Gender.MALE ->
                            if (isMale) DualStateTerm("चचेरा भाई", "Chachera Bhai") else DualStateTerm("चचेरी बहन", "Chacheri Behan")
                        parent?.genderEnum == Gender.FEMALE && ua?.genderEnum == Gender.FEMALE ->
                            if (isMale) DualStateTerm("मौसेरा भाई", "Mausera Bhai") else DualStateTerm("मौसेरी बहन", "Mauseri Behan")
                        parent?.genderEnum == Gender.MALE && ua?.genderEnum == Gender.FEMALE ->
                            if (isMale) DualStateTerm("फुफेरा भाई", "Phuphera Bhai") else DualStateTerm("फुफेरी बहन", "Phupheri Behan")
                        parent?.genderEnum == Gender.FEMALE && ua?.genderEnum == Gender.MALE ->
                            if (isMale) DualStateTerm("ममेरा भाई", "Mamera Bhai") else DualStateTerm("ममेरी बहन", "Mameri Behan")
                        else -> null
                    }
                }

                if (elder == null) return null
                when (languageCode) {
                    "ta" -> if (isMale) {
                        if (elder) DualStateTerm("அண்ணன்", "Annan", "an-nan", "Elder cousin brother")
                        else DualStateTerm("தம்பி", "Thambi", "tham-bi", "Younger cousin brother")
                    } else {
                        if (elder) DualStateTerm("அக்கா", "Akka", "ak-kaa", "Elder cousin sister")
                        else DualStateTerm("தங்கை", "Thangai", "than-gai", "Younger cousin sister")
                    }
                    "te" -> if (isMale) {
                        if (elder) DualStateTerm("అన్నయ్య", "Annayya") else DualStateTerm("తమ్ముడు", "Thammudu")
                    } else {
                        if (elder) DualStateTerm("అక్క", "Akka") else DualStateTerm("చెల్లి", "Chelli")
                    }
                    "ml" -> if (isMale) {
                        if (elder) DualStateTerm("ചേട്ടൻ", "Chettan") else DualStateTerm("അനിയൻ", "Aniyan")
                    } else {
                        if (elder) DualStateTerm("ചേച്ചി", "Chechi") else DualStateTerm("അനുജത്തി", "Anujathi")
                    }
                    "kn" -> if (isMale) {
                        if (elder) DualStateTerm("ಅಣ್ಣ", "Anna") else DualStateTerm("ತಮ್ಮ", "Tamma")
                    } else {
                        if (elder) DualStateTerm("ಅಕ್ಕ", "Akka") else DualStateTerm("ತಂಗಿ", "Tangi")
                    }
                    else -> null
                }
            }

            // --- 9. CROSS-COUSINS (Father's sister vs Mother's brother in hi; Elder vs Younger in ta/te/kn) ---
            KinshipKey.CROSS_COUSIN_MALE, KinshipKey.CROSS_COUSIN_FEMALE -> {
                val isMale = key == KinshipKey.CROSS_COUSIN_MALE
                val parent = atoms.getOrNull(0)?.toId?.let { personById[it] }
                val ua = atoms.getOrNull(1)?.toId?.let { personById[it] }
                val isFatherSister = parent?.genderEnum == Gender.MALE || ua?.genderEnum == Gender.FEMALE
                val isMotherBrother = parent?.genderEnum == Gender.FEMALE || ua?.genderEnum == Gender.MALE
                val elder = if (toPerson != null && fromPerson != null) {
                    RelationshipGraphEngine.determineIsElder(toPerson, fromPerson)
                } else null

                when (languageCode) {
                    "hi" -> when {
                        isFatherSister && !isMotherBrother ->
                            if (isMale) DualStateTerm("फुफेरा भाई", "Phuphera Bhai", notes = "Father's sister's son")
                            else DualStateTerm("फुफेरी बहन", "Phupheri Behan", notes = "Father's sister's daughter")
                        isMotherBrother && !isFatherSister ->
                            if (isMale) DualStateTerm("ममेरा भाई", "Mamera Bhai", notes = "Mother's brother's son")
                            else DualStateTerm("ममेरी बहन", "Mameri Behan", notes = "Mother's brother's daughter")
                        else -> null
                    }
                    "ta" -> when (elder) {
                        true -> if (isMale) DualStateTerm("அத்தான்", "Aththan", notes = "Elder cross-cousin (male)")
                        else DualStateTerm("மதினி", "Mathini", notes = "Elder cross-cousin (female)")
                        false -> if (isMale) DualStateTerm("மச்சான்", "Machaan", notes = "Younger cross-cousin (male)")
                        else DualStateTerm("மச்சினிச்சி", "Machinichchi", notes = "Younger cross-cousin (female)")
                        null -> null
                    }
                    "te" -> when (elder) {
                        true -> if (isMale) DualStateTerm("బావ", "Bava") else DualStateTerm("వదిన", "Vadina")
                        false -> if (isMale) DualStateTerm("మరది", "Maradi") else DualStateTerm("మరదలు", "Maradalu")
                        null -> null
                    }
                    "kn" -> when (elder) {
                        true -> if (isMale) DualStateTerm("ಬಾವ", "Bava") else DualStateTerm("ಅತ್ತಿಗೆ", "Attige")
                        false -> if (isMale) DualStateTerm("ಮೈದುನ", "Maiduna") else DualStateTerm("ನಾದಿನಿ", "Nadini")
                        null -> null
                    }
                    else -> null
                }
            }

            // --- 10. BROTHERS-IN-LAW (Sister's Husband vs Wife's Brother vs Husband's Elder/Younger Brother) ---
            KinshipKey.BROTHER_IN_LAW,
            KinshipKey.SPOUSE_ELDER_BROTHER,
            KinshipKey.SPOUSE_YOUNGER_BROTHER -> {
                if (tags == listOf("SIB", "S")) {
                    // Path: Sibling (Sister) -> Spouse (Brother-in-law)
                    val sister = personById[atoms[0].toId]
                    val sisElder = if (sister != null && fromPerson != null) {
                        RelationshipGraphEngine.determineIsElder(sister, fromPerson)
                    } else null
                    when (languageCode) {
                        "hi" -> DualStateTerm(
                            term = if (sisElder == false) "बहनोई (जीजा)" else "जीजाजी",
                            transliteration = if (sisElder == false) "Bahnoi" else "Jijaji",
                            notes = "Sister's husband"
                        )
                        "ta" -> when (sisElder) {
                            true -> DualStateTerm("அத்தான்", "Aththan", notes = "Elder sister's husband")
                            false -> DualStateTerm("மச்சான்", "Machaan", notes = "Younger sister's husband")
                            null -> DualStateTerm("அத்தான் / மச்சான்", "Aththan / Machaan", notes = "Sister's husband")
                        }
                        "te" -> when (sisElder) {
                            true -> DualStateTerm("బావ", "Bava", notes = "Elder sister's husband")
                            false -> DualStateTerm("మరది", "Maradi", notes = "Younger sister's husband")
                            null -> DualStateTerm("బావ", "Bava", notes = "Sister's husband")
                        }
                        "kn" -> when (sisElder) {
                            true -> DualStateTerm("ಬಾವ", "Bava", notes = "Elder sister's husband")
                            false -> DualStateTerm("ಮೈದುನ", "Maiduna", notes = "Younger sister's husband")
                            null -> DualStateTerm("ಬಾವ", "Bava", notes = "Sister's husband")
                        }
                        else -> null
                    }
                } else if (tags.firstOrNull() == "S") {
                    // Path: Spouse -> Spouse's Brother
                    val spouse = personById[atoms[0].toId]
                    val isWifeSide = fromPerson?.genderEnum == Gender.MALE || spouse?.genderEnum == Gender.FEMALE
                    val isHusbandSide = !isWifeSide && (fromPerson?.genderEnum == Gender.FEMALE || spouse?.genderEnum == Gender.MALE)
                    val elderVsSpouse = when (key) {
                        KinshipKey.SPOUSE_ELDER_BROTHER -> true
                        KinshipKey.SPOUSE_YOUNGER_BROTHER -> false
                        else -> if (toPerson != null && spouse != null) {
                            RelationshipGraphEngine.determineIsElder(toPerson, spouse)
                        } else null
                    }

                    when {
                        isWifeSide -> when (languageCode) {
                            "hi" -> DualStateTerm("साला", "Sala", "saa-laa", "Wife's brother")
                            "ta" -> DualStateTerm("மச்சான்", "Machaan", "ma-chaan", "Wife's brother")
                            "te" -> if (elderVsSpouse == true) DualStateTerm("బావ", "Bava", notes = "Wife's elder brother")
                            else DualStateTerm("బావమరిది", "Bavamardi", notes = "Wife's younger brother")
                            "ml" -> DualStateTerm("അളിയൻ", "Aliyan", notes = "Wife's brother")
                            "kn" -> when (elderVsSpouse) {
                                true -> DualStateTerm("ಬಾವ", "Bava", notes = "Wife's elder brother")
                                false -> DualStateTerm("ಮೈದುನ", "Maiduna", notes = "Wife's younger brother")
                                null -> DualStateTerm("ಬಾವ / ಮೈದುನ", "Bava / Maiduna", notes = "Wife's brother")
                            }
                            else -> null
                        }
                        isHusbandSide -> when (languageCode) {
                            "hi" -> when (elderVsSpouse) {
                                true -> DualStateTerm("जेठ", "Jeth", "jeth", "Husband's elder brother")
                                false -> DualStateTerm("देवर", "Devar", "de-var", "Husband's younger brother")
                                null -> DualStateTerm("जेठ / देवर", "Jeth / Devar", notes = "Husband's brother")
                            }
                            "ta" -> when (elderVsSpouse) {
                                true -> DualStateTerm("அத்தான்", "Aththan", notes = "Husband's elder brother")
                                false -> DualStateTerm("கொழுந்தன்", "Kozhunthan", notes = "Husband's younger brother")
                                null -> DualStateTerm("அத்தான் / கொழுந்தன்", "Aththan / Kozhunthan", notes = "Husband's brother")
                            }
                            "te" -> when (elderVsSpouse) {
                                true -> DualStateTerm("బావ", "Bava", notes = "Husband's elder brother")
                                false -> DualStateTerm("మరిది", "Maridi", notes = "Husband's younger brother")
                                null -> DualStateTerm("బావ / మరిది", "Bava / Maridi", notes = "Husband's brother")
                            }
                            "ml" -> when (elderVsSpouse) {
                                true -> DualStateTerm("ചേട്ടൻ", "Chettan", notes = "Husband's elder brother")
                                false -> DualStateTerm("അനിയൻ", "Aniyan", notes = "Husband's younger brother")
                                null -> DualStateTerm("അളിയൻ", "Aliyan", notes = "Husband's brother")
                            }
                            "kn" -> when (elderVsSpouse) {
                                true -> DualStateTerm("ಭಾವ", "Bhava", notes = "Husband's elder brother")
                                false -> DualStateTerm("ಮೈದುನ", "Maiduna", notes = "Husband's younger brother")
                                null -> DualStateTerm("ಭಾವ / ಮೈದುನ", "Bhava / Maiduna", notes = "Husband's brother")
                            }
                            else -> null
                        }
                        else -> null
                    }
                } else null
            }

            // --- 11. SISTERS-IN-LAW (Brother's Wife vs Wife's Sister vs Husband's Sister) ---
            KinshipKey.SISTER_IN_LAW,
            KinshipKey.SPOUSE_ELDER_SISTER,
            KinshipKey.SPOUSE_YOUNGER_SISTER -> {
                if (tags == listOf("SIB", "S")) {
                    // Path: Sibling (Brother) -> Spouse (Sister-in-law)
                    val brother = personById[atoms[0].toId]
                    val broElder = if (brother != null && fromPerson != null) {
                        RelationshipGraphEngine.determineIsElder(brother, fromPerson)
                    } else null
                    when (languageCode) {
                        "hi" -> DualStateTerm("भाभी", "Bhabhi", "bhaa-bhee", "Brother's wife")
                        "ta" -> when (broElder) {
                            true -> DualStateTerm("அண்ணி", "Anni", notes = "Elder brother's wife")
                            false -> DualStateTerm("மதினி", "Mathini", notes = "Younger brother's wife")
                            null -> DualStateTerm("அண்ணி", "Anni", notes = "Brother's wife")
                        }
                        "te" -> when (broElder) {
                            true -> DualStateTerm("వదిన", "Vadina", notes = "Elder brother's wife")
                            false -> DualStateTerm("మరదలు", "Maradalu", notes = "Younger brother's wife")
                            null -> DualStateTerm("వదిన", "Vadina", notes = "Brother's wife")
                        }
                        "ml" -> when (broElder) {
                            true -> DualStateTerm("ഏട്ടത്തി", "Ettathi", notes = "Elder brother's wife")
                            false -> DualStateTerm("അനുജത്തി", "Anujathi", notes = "Younger brother's wife")
                            null -> DualStateTerm("ഏട്ടത്തി", "Ettathi", notes = "Brother's wife")
                        }
                        "kn" -> when (broElder) {
                            true -> DualStateTerm("ಅತ್ತಿಗೆ", "Attige", notes = "Elder brother's wife")
                            false -> DualStateTerm("ನಾದಿನಿ", "Nadini", notes = "Younger brother's wife")
                            null -> DualStateTerm("ಅತ್ತಿಗೆ", "Attige", notes = "Brother's wife")
                        }
                        else -> null
                    }
                } else if (tags.firstOrNull() == "S") {
                    // Path: Spouse -> Spouse's Sister
                    val spouse = personById[atoms[0].toId]
                    val isWifeSide = fromPerson?.genderEnum == Gender.MALE || spouse?.genderEnum == Gender.FEMALE
                    val isHusbandSide = !isWifeSide && (fromPerson?.genderEnum == Gender.FEMALE || spouse?.genderEnum == Gender.MALE)
                    val elderVsSpouse = when (key) {
                        KinshipKey.SPOUSE_ELDER_SISTER -> true
                        KinshipKey.SPOUSE_YOUNGER_SISTER -> false
                        else -> if (toPerson != null && spouse != null) {
                            RelationshipGraphEngine.determineIsElder(toPerson, spouse)
                        } else null
                    }

                    when {
                        isWifeSide -> when (languageCode) {
                            "hi" -> DualStateTerm("साली", "Sali", "saa-lee", "Wife's sister")
                            "ta" -> if (elderVsSpouse == true) DualStateTerm("மதினி", "Mathini", notes = "Wife's elder sister")
                            else DualStateTerm("மச்சினி", "Machini", notes = "Wife's younger sister")
                            "te" -> if (elderVsSpouse == true) DualStateTerm("వదిన", "Vadina", notes = "Wife's elder sister")
                            else DualStateTerm("మరదలు", "Maradalu", notes = "Wife's younger sister")
                            "ml" -> if (elderVsSpouse == true) DualStateTerm("ചേച്ചി", "Chechi", notes = "Wife's elder sister")
                            else DualStateTerm("നാത്തൂൻ", "Nathoon", notes = "Wife's younger sister")
                            "kn" -> if (elderVsSpouse == true) DualStateTerm("ಅತ್ತಿಗೆ", "Attige", notes = "Wife's elder sister")
                            else DualStateTerm("ನಾದಿನಿ", "Nadini", notes = "Wife's younger sister")
                            else -> null
                        }
                        isHusbandSide -> when (languageCode) {
                            "hi" -> DualStateTerm("ननद", "Nanad", "na-nad", "Husband's sister")
                            "ta" -> DualStateTerm("நாத்தனார்", "Naathanaar", notes = "Husband's sister")
                            "te" -> if (elderVsSpouse == true) DualStateTerm("వదిన", "Vadina", notes = "Husband's elder sister")
                            else DualStateTerm("మరదలు", "Maradalu", notes = "Husband's younger sister")
                            "ml" -> DualStateTerm("നാത്തൂൻ", "Nathoon", notes = "Husband's sister")
                            "kn" -> if (elderVsSpouse == true) DualStateTerm("ಅತ್ತಿಗೆ", "Attige", notes = "Husband's elder sister")
                            else DualStateTerm("ನಾದಿನಿ", "Nadini", notes = "Husband's younger sister")
                            else -> null
                        }
                        else -> null
                    }
                } else null
            }

            // --- 12. CO-SISTER (Husband's Elder Brother's Wife vs Younger Brother's Wife) ---
            KinshipKey.CO_SISTER -> {
                val spouse = atoms.getOrNull(0)?.toId?.let { personById[it] }
                val spouseSib = atoms.getOrNull(1)?.toId?.let { personById[it] }
                val elder = if (spouse != null && spouseSib != null) {
                    RelationshipGraphEngine.determineIsElder(spouseSib, spouse)
                } else null
                if (elder == null) return null
                when (languageCode) {
                    "hi" -> if (elder) DualStateTerm("जेठानी", "Jethani", notes = "Husband's elder brother's wife")
                    else DualStateTerm("देवरानी", "Devrani", notes = "Husband's younger brother's wife")
                    "ml" -> if (elder) DualStateTerm("ഏട്ടത്തി", "Ettathi")
                    else DualStateTerm("അനുജത്തി", "Anujathi")
                    else -> null
                }
            }

            // --- 13. COUSIN-IN-LAW (Cousin's Husband / Wife) ---
            KinshipKey.COUSIN_IN_LAW_MALE, KinshipKey.COUSIN_IN_LAW_FEMALE -> {
                val isMaleTarget = key == KinshipKey.COUSIN_IN_LAW_MALE
                val cousin = atoms.dropLast(1).lastOrNull()?.toId?.let { personById[it] }
                val elder = if (cousin != null && fromPerson != null) {
                    RelationshipGraphEngine.determineIsElder(cousin, fromPerson)
                } else null
                if (elder == null) return null
                when (languageCode) {
                    "ta" -> if (isMaleTarget) {
                        if (elder) DualStateTerm("அத்தான்", "Aththan") else DualStateTerm("மச்சான்", "Machaan")
                    } else {
                        if (elder) DualStateTerm("அண்ணி", "Anni") else DualStateTerm("மதினி", "Mathini")
                    }
                    "te" -> if (isMaleTarget) {
                        if (elder) DualStateTerm("బావ", "Bava") else DualStateTerm("మరది", "Maradi")
                    } else {
                        if (elder) DualStateTerm("వదిన", "Vadina") else DualStateTerm("మరదలు", "Maradalu")
                    }
                    "ml" -> if (!isMaleTarget) {
                        if (elder) DualStateTerm("ഏട്ടത്തി", "Ettathi") else DualStateTerm("നാത്തൂൻ", "Nathoon")
                    } else null
                    "kn" -> if (isMaleTarget) {
                        if (elder) DualStateTerm("ಭಾವ", "Bhava") else DualStateTerm("ಮೈದುನ", "Maiduna")
                    } else {
                        if (elder) DualStateTerm("ಅತ್ತಿಗೆ", "Attige") else DualStateTerm("ನಾದಿನಿ", "Nadini")
                    }
                    else -> null
                }
            }

            // --- 14. SPOUSE'S COUSIN & SIBLING'S SPOUSE'S SIBLING ---
            KinshipKey.SPOUSE_COUSIN_MALE, KinshipKey.SPOUSE_COUSIN_FEMALE -> {
                val isMaleTarget = key == KinshipKey.SPOUSE_COUSIN_MALE
                val spouse = atoms.firstOrNull { it is StepAtom.Spouse }?.toId?.let { personById[it] } ?: return null
                val isWifeSide = fromPerson?.genderEnum == Gender.MALE || spouse.genderEnum == Gender.FEMALE
                val isHusbandSide = !isWifeSide && (fromPerson?.genderEnum == Gender.FEMALE || spouse.genderEnum == Gender.MALE)
                val elder = if (toPerson != null) RelationshipGraphEngine.determineIsElder(toPerson, spouse) else null
                when {
                    isWifeSide -> when (languageCode) {
                        "hi" -> if (isMaleTarget) DualStateTerm("साला", "Sala") else DualStateTerm("साली", "Sali")
                        "ta" -> if (isMaleTarget) DualStateTerm("மச்சான்", "Machaan")
                        else if (elder == true) DualStateTerm("மதினி", "Mathini") else DualStateTerm("மச்சினி", "Machini")
                        else -> null
                    }
                    isHusbandSide -> when (languageCode) {
                        "hi" -> if (!isMaleTarget) DualStateTerm("ननद", "Nanad")
                        else when (elder) {
                            true -> DualStateTerm("जेठ", "Jeth")
                            false -> DualStateTerm("देवर", "Devar")
                            null -> null
                        }
                        "ta" -> if (!isMaleTarget) DualStateTerm("நாத்தனார்", "Naathanaar")
                        else when (elder) {
                            true -> DualStateTerm("அத்தான்", "Aththan")
                            false -> DualStateTerm("கொழுந்தன்", "Kozhunthan")
                            null -> null
                        }
                        else -> null
                    }
                    else -> null
                }
            }

            KinshipKey.SIBLING_SPOUSE_BROTHER, KinshipKey.SIBLING_SPOUSE_SISTER -> {
                val isMaleTarget = key == KinshipKey.SIBLING_SPOUSE_BROTHER
                val sibling = atoms.getOrNull(0)?.toId?.let { personById[it] }
                val sibSpouse = atoms.getOrNull(1)?.toId?.let { personById[it] }
                val elder = if (toPerson != null && sibSpouse != null) {
                    RelationshipGraphEngine.determineIsElder(toPerson, sibSpouse)
                } else null
                when (sibling?.genderEnum) {
                    Gender.MALE -> when (languageCode) {
                        "hi" -> if (isMaleTarget) DualStateTerm("साला (भाभी का भाई)", "Sala") else DualStateTerm("साली (भाभी की बहन)", "Sali")
                        "ta" -> if (isMaleTarget) DualStateTerm("மச்சான்", "Machaan") else DualStateTerm("மச்சினி", "Machini")
                        else -> null
                    }
                    Gender.FEMALE -> when (languageCode) {
                        "hi" -> if (!isMaleTarget) DualStateTerm("ननद (बहन की ननद)", "Nanad")
                        else when (elder) {
                            true -> DualStateTerm("जेठ (बहन के जेठ)", "Jeth")
                            false -> DualStateTerm("देवर (बहन के देवर)", "Devar")
                            null -> DualStateTerm("देवर / जेठ", "Devar / Jeth")
                        }
                        "ta" -> if (!isMaleTarget) DualStateTerm("நாத்தனார்", "Naathanaar")
                        else when (elder) {
                            true -> DualStateTerm("அத்தான்", "Aththan")
                            false -> DualStateTerm("கொழுந்தன்", "Kozhunthan")
                            null -> DualStateTerm("கொழுந்தன் / அத்தான்", "Kozhunthan / Aththan")
                        }
                        else -> null
                    }
                    else -> null
                }
            }

            // --- 15. FIRST COUSIN ONCE REMOVED (Up & Down) ---
            KinshipKey.FIRST_COUSIN_ONCE_REMOVED_DOWN_MALE,
            KinshipKey.FIRST_COUSIN_ONCE_REMOVED_DOWN_FEMALE -> {
                val isMaleTarget = key == KinshipKey.FIRST_COUSIN_ONCE_REMOVED_DOWN_MALE
                val cousin = atoms.dropLast(1).lastOrNull()?.toId?.let { personById[it] } ?: return null
                if (cousin.genderEnum == Gender.UNKNOWN) return null
                when (languageCode) {
                    "hi" -> if (cousin.genderEnum == Gender.MALE) {
                        if (isMaleTarget) DualStateTerm("भतीजा", "Bhatija", notes = "Male cousin's son")
                        else DualStateTerm("भतीजी", "Bhatiji", notes = "Male cousin's daughter")
                    } else {
                        if (isMaleTarget) DualStateTerm("भांजा", "Bhanja", notes = "Female cousin's son")
                        else DualStateTerm("भांजी", "Bhanji", notes = "Female cousin's daughter")
                    }
                    "ta", "te", "ml", "kn" -> {
                        val selfG = fromPerson?.genderEnum ?: Gender.UNKNOWN
                        if (selfG == Gender.UNKNOWN) null
                        else if (selfG != cousin.genderEnum) {
                            when (languageCode) {
                                "ta" -> if (isMaleTarget) DualStateTerm("மருமகன்", "Marumagan") else DualStateTerm("மருமகள்", "Marumagal")
                                "te" -> if (isMaleTarget) DualStateTerm("మేనల్లుడు", "Menalludu") else DualStateTerm("మేనకోడలు", "Menakodalu")
                                "ml" -> if (isMaleTarget) DualStateTerm("മരുമകൻ", "Marumakan") else DualStateTerm("മരുമകൾ", "Marumakal")
                                "kn" -> if (isMaleTarget) DualStateTerm("ಸೋದರಳಿಯ", "Sodaraliya") else DualStateTerm("ಸೋದರ ಸೊಸೆ", "Sodara Sose")
                                else -> null
                            }
                        } else {
                            when (languageCode) {
                                "ta" -> if (isMaleTarget) DualStateTerm("மகன் (உறவினர் மகன்)", "Magan") else DualStateTerm("மகள் (உறவினர் மகள்)", "Magal")
                                "te" -> if (isMaleTarget) DualStateTerm("కొడుకు (కజిన్ కొడుకు)", "Koduku") else DualStateTerm("కూతురు (కజిన్ కూతురు)", "Koothuru")
                                "ml" -> if (isMaleTarget) DualStateTerm("മകൻ (കസിന്റെ മകൻ)", "Makan") else DualStateTerm("മകൾ (കസിന്റെ മകൾ)", "Makal")
                                "kn" -> if (isMaleTarget) DualStateTerm("ಮಗ (ಕಸಿನ್ ಮಗ)", "Maga") else DualStateTerm("ಮಗಳು (ಕಸಿನ್ ಮಗಳು)", "Magalu")
                                else -> null
                            }
                        }
                    }
                    else -> null
                }
            }

            KinshipKey.FIRST_COUSIN_ONCE_REMOVED_UP_MALE,
            KinshipKey.FIRST_COUSIN_ONCE_REMOVED_UP_FEMALE -> {
                val isMaleTarget = key == KinshipKey.FIRST_COUSIN_ONCE_REMOVED_UP_MALE
                val parent = atoms.firstOrNull { it is StepAtom.Parent }?.toId?.let { personById[it] } ?: return null
                if (parent.genderEnum == Gender.UNKNOWN) return null
                val elder = if (toPerson != null) RelationshipGraphEngine.determineIsElder(toPerson, parent) else null
                if (parent.genderEnum == Gender.MALE) {
                    if (isMaleTarget) {
                        when (languageCode) {
                            "ta" -> when (elder) {
                                true -> DualStateTerm("பெரியப்பா", "Periyappa")
                                false -> DualStateTerm("சித்தப்பா", "Chithappa")
                                null -> DualStateTerm("பெரியப்பா / சித்தப்பா", "Periyappa / Chithappa")
                            }
                            "hi" -> when (elder) {
                                true -> DualStateTerm("ताऊजी", "Tauji")
                                false -> DualStateTerm("चाचाजी", "Chachaji")
                                null -> DualStateTerm("चाचा / ताऊ", "Chacha / Tau")
                            }
                            "te" -> when (elder) {
                                true -> DualStateTerm("పెదనాన్న", "Pedananna")
                                false -> DualStateTerm("బాబాయి", "Babai")
                                null -> null
                            }
                            "ml" -> when (elder) {
                                true -> DualStateTerm("വല്യച്ഛൻ", "Valyachan")
                                false -> DualStateTerm("ഇളയച്ഛൻ", "Ilayachan")
                                null -> null
                            }
                            "kn" -> when (elder) {
                                true -> DualStateTerm("ದೊಡ್ಡಪ್ಪ", "Doddappa")
                                false -> DualStateTerm("ಚಿಕ್ಕಪ್ಪ", "Chikkappa")
                                null -> null
                            }
                            else -> null
                        }
                    } else {
                        when (languageCode) {
                            "ta" -> DualStateTerm("அத்தை", "Athai")
                            "hi" -> DualStateTerm("बुआ", "Bua")
                            "te" -> DualStateTerm("మేనత్త", "Menatta")
                            "ml" -> DualStateTerm("അമ്മായി", "Ammayi")
                            "kn" -> DualStateTerm("ಅತ್ತೆ", "Atte")
                            else -> null
                        }
                    }
                } else {
                    if (isMaleTarget) {
                        when (languageCode) {
                            "ta" -> DualStateTerm("மாமா", "Mama")
                            "hi" -> DualStateTerm("मामाजी", "Mamaji")
                            "te" -> DualStateTerm("మామయ్య", "Mamayya")
                            "ml" -> DualStateTerm("അമ്മാവൻ", "Ammavan")
                            "kn" -> DualStateTerm("ಮಾವ", "Mava")
                            else -> null
                        }
                    } else {
                        when (languageCode) {
                            "ta" -> when (elder) {
                                true -> DualStateTerm("பெரியம்மா", "Periyamma")
                                false -> DualStateTerm("சித்தி", "Chithi")
                                null -> DualStateTerm("பெரியம்மா / சித்தி", "Periyamma / Chithi")
                            }
                            "hi" -> DualStateTerm("मौसीजी", "Mausiji")
                            "te" -> when (elder) {
                                true -> DualStateTerm("పెద్దమ్మ", "Peddamma")
                                false -> DualStateTerm("పిన్ని", "Pinni")
                                null -> null
                            }
                            "ml" -> when (elder) {
                                true -> DualStateTerm("വല്യമ്മ", "Valyamma")
                                false -> DualStateTerm("കൊച്ചമ്മ", "Kochamma")
                                null -> null
                            }
                            "kn" -> when (elder) {
                                true -> DualStateTerm("ದೊಡ್ಡಮ್ಮ", "Doddamma")
                                false -> DualStateTerm("ಚಿಕ್ಕಮ್ಮ", "Chikkamma")
                                null -> null
                            }
                            else -> null
                        }
                    }
                }
            }

            else -> null
        }
    }
}
