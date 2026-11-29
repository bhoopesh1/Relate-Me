package com.example

import com.example.data.local.BackupManager
import com.example.domain.ai.RelativeDescriptionParser
import com.example.domain.i18n.CallingNameResolver
import com.example.domain.i18n.KinshipTerminologyCatalog
import com.example.domain.i18n.LanguageRegistry
import com.example.domain.i18n.TerminologyLayer
import com.example.domain.model.CallingNameTargetType
import com.example.domain.model.CustomCallingName
import com.example.domain.model.FamilyEvent
import com.example.domain.model.FamilyMemory
import com.example.domain.model.FamilyTree
import com.example.domain.model.Gender
import com.example.domain.model.KinshipKey
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.domain.model.RelationshipType
import com.example.domain.model.ResolvedRelation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MultilingualAndBackupTest {

    @Test
    fun `3-layer calling name resolution obeys custom then regional then standard then structural fallback`() {
        val relation = ResolvedRelation(
            kinshipKey = KinshipKey.PATERNAL_YOUNGER_UNCLE,
            displayTitle = "Paternal Uncle (Younger)",
            chainDescription = "Self -> Father -> Younger Brother",
            explanation = "Father's younger brother",
            steps = emptyList()
        )

        // Regional Kongu Tamil term vs Standard Tamil term
        val kongu = CallingNameResolver.resolveForLanguage(relation, "u1", "ta", "IN-TN-KONGU", emptyList())
        assertEquals("சின்னப்பா", kongu.displayTerm)
        assertEquals(TerminologyLayer.REGIONAL, kongu.layer)

        val stdTa = CallingNameResolver.resolveForLanguage(relation, "u1", "ta", "IN-TN", emptyList())
        assertEquals("சித்தப்பா", stdTa.displayTerm)
        assertEquals(TerminologyLayer.STANDARD, stdTa.layer)

        // Custom calling name overrides regional & standard
        val custom = CustomCallingName(
            id = "c1",
            targetType = CallingNameTargetType.PERSON.name,
            targetId = "u1",
            languageCode = "ta",
            callingName = "சித்தப்பா அண்ணன்",
            preferred = true
        )
        val overridden = CallingNameResolver.resolveForLanguage(relation, "u1", "ta", "IN-TN-KONGU", listOf(custom))
        assertEquals("சித்தப்பா அண்ணன்", overridden.displayTerm)
        assertEquals(TerminologyLayer.CUSTOM, overridden.layer)

        // Unseeded language produces labeled structural description without modifying underlying relation
        val fallback = CallingNameResolver.resolveForLanguage(relation, "u1", "ja", "GLOBAL", emptyList())
        assertEquals(TerminologyLayer.DESCRIPTION, fallback.layer)
        assertTrue(fallback.displayTerm.startsWith("[Description]"))
    }

    @Test
    fun `language registry covers 25 languages including rtl and completeness metrics`() {
        assertEquals(25, LanguageRegistry.allLanguages.size)
        assertTrue(LanguageRegistry.isRtlLanguage("ar"))
        assertTrue(LanguageRegistry.isRtlLanguage("ur"))
        assertTrue(KinshipTerminologyCatalog.completenessPercentForLanguage("ta") >= 90)
        assertTrue(KinshipTerminologyCatalog.completenessPercentForLanguage("hi") >= 90)
    }

    @Test
    fun `multilingual search matches native Tamil script`() {
        val uncle = Person(id = "u1", fullName = "Venkatesh", gender = Gender.MALE.name)
        val relMap = mapOf(
            "u1" to listOf(
                ResolvedRelation(
                    kinshipKey = KinshipKey.PATERNAL_ELDER_UNCLE,
                    displayTitle = "Paternal Uncle (Elder)",
                    chainDescription = "Father's Elder Brother",
                    explanation = "",
                    steps = emptyList()
                )
            )
        )
        val matches = CallingNameResolver.searchPersonsMultilingual(
            query = "பெரியப்பா",
            persons = listOf(uncle),
            trees = emptyList(),
            customNames = emptyList(),
            relationsByPersonId = relMap,
            activeLanguages = listOf("en", "ta"),
            regionCode = "IN-TN"
        )
        assertEquals(1, matches.size)
        assertEquals("Venkatesh", matches.first().fullName)
    }

    @Test
    fun `deterministic nl parser builds multi-hop chain without modifying data`() {
        val parser = RelativeDescriptionParser()
        val ref = Person(id = "self", fullName = "Aarav", gender = Gender.MALE.name)
        val proposal = parser.tryDeterministicParse(
            sentence = "He is my father's elder brother's son",
            referencePerson = ref,
            existingPersons = listOf(ref),
            existingRelationships = emptyList()
        )
        assertNotNull(proposal)
        assertEquals(3, proposal!!.newPersons.size)
        assertEquals(3, proposal.proposedEdges.size)
    }

    @Test
    fun `json backup export and import roundtrip detects duplicates`() {
        val p1 = Person(id = "p1", fullName = "Karthik Sundaram", birthDate = "1968-03-14", gender = Gender.MALE.name)
        val p2 = Person(id = "p2", fullName = "Aarav Karthik", birthDate = "1995-04-21", gender = Gender.MALE.name)
        val t1 = FamilyTree(id = "t1", treeName = "Father's Family", personIds = listOf("p1", "p2"))
        val r1 = Relationship(id = "r1", personAId = "p1", personBId = "p2", relationshipType = RelationshipType.PARENT_CHILD.name)
        val evt = FamilyEvent(id = "e1", personId = "p1", title = "Birthday", eventDate = "1968-03-14")
        val mem = FamilyMemory(id = "m1", title = "Reunion", linkedPersonIds = listOf("p1", "p2"))

        val json = BackupManager.exportToJson(listOf(t1), listOf(p1, p2), listOf(r1), emptyList(), emptyList(), listOf(evt), listOf(mem))
        val previewRes = BackupManager.parseAndPreviewImport(json, listOf(p1))
        assertTrue(previewRes.isSuccess)
        val preview = previewRes.getOrThrow()
        assertEquals(1, preview.newTreeCount)
        assertEquals(2, preview.newPersonCount)
        assertEquals(1, preview.newRelationshipCount)
        assertTrue("Karthik Sundaram" in preview.duplicatePersonNames)
    }

    @Test
    fun `primary languages resolve self, cousins, in-laws, and grand-kin without Description prefix`() {
        val primaryLangs = listOf("en", "ta", "hi", "te", "ml", "kn")
        val keys = listOf(
            KinshipKey.SELF to "Self",
            KinshipKey.SON_IN_LAW to "Son-in-Law",
            KinshipKey.DAUGHTER_IN_LAW to "Daughter-in-Law",
            KinshipKey.GRANDSON to "Grandson",
            KinshipKey.GRANDDAUGHTER_IN_LAW to "Granddaughter-in-Law",
            KinshipKey.CO_PARENT_IN_LAW to "Co-Parent-in-Law",
            KinshipKey.CO_FATHER_IN_LAW to "Co-Father-in-Law",
            KinshipKey.CO_MOTHER_IN_LAW to "Co-Mother-in-Law",
            KinshipKey.FOSTER_SON to "Foster Son",
            KinshipKey.FOSTER_DAUGHTER to "Foster Daughter",
            KinshipKey.GUARDIAN_FEMALE to "Guardian (Female)",
            KinshipKey.COUSIN_FEMALE to "Cousin (Sister)",
            KinshipKey.MATERNAL_PARALLEL_COUSIN_FEMALE to "Maternal Cousin (Female)"
        )

        for ((key, title) in keys) {
            val rel = ResolvedRelation(
                kinshipKey = key,
                displayTitle = title,
                chainDescription = "Self -> ...",
                explanation = title,
                steps = emptyList()
            )
            for (lang in primaryLangs) {
                val resolved = CallingNameResolver.resolveForLanguage(rel, "p1", lang, "GLOBAL", emptyList())
                assertTrue(
                    "Expected real term without [Description] for $key in $lang, got ${resolved.displayTerm}",
                    !resolved.displayTerm.startsWith("[Description]")
                )
                assertTrue(resolved.layer != TerminologyLayer.DESCRIPTION)
            }
        }

        // Composed clear description for EXTENDED_RELATIVE must not contain [Description]
        val composed = ResolvedRelation(
            kinshipKey = KinshipKey.EXTENDED_RELATIVE,
            displayTitle = "Cousin's Father-in-Law",
            chainDescription = "Self -> Mother -> Sister -> Daughter -> Husband -> Father",
            explanation = "Composed relation",
            steps = emptyList()
        )
        val composedEn = CallingNameResolver.resolveForLanguage(composed, "p2", "en", "GLOBAL", emptyList())
        val composedTa = CallingNameResolver.resolveForLanguage(composed, "p2", "ta", "GLOBAL", emptyList())
        assertEquals("Cousin's Father-in-Law", composedEn.displayTerm)
        assertEquals("Cousin's Father-in-Law", composedTa.displayTerm)
    }

    @Test
    fun `2-state calling names resolve single exact term from actual link path`() {
        val selfMale = Person(id = "self_m", fullName = "Arjun", birthDate = "1995-01-01", gender = Gender.MALE.name)
        val selfFemale = Person(id = "self_f", fullName = "Meera", birthDate = "1995-01-01", gender = Gender.FEMALE.name)
        val brother = Person(id = "bro", fullName = "Vikram", birthDate = "1992-01-01", gender = Gender.MALE.name)
        val sister = Person(id = "sis", fullName = "Priya", birthDate = "1998-01-01", gender = Gender.FEMALE.name)
        val brotherSon = Person(id = "bro_son", fullName = "Kavin", birthDate = "2020-01-01", gender = Gender.MALE.name)
        val sisterSon = Person(id = "sis_son", fullName = "Rohan", birthDate = "2021-01-01", gender = Gender.MALE.name)

        val wife = Person(id = "wife", fullName = "Divya", birthDate = "1996-01-01", gender = Gender.FEMALE.name)
        val wifeYoungerBro = Person(id = "w_ybro", fullName = "Karthik", birthDate = "1999-01-01", gender = Gender.MALE.name)
        val wifeYoungerSis = Person(id = "w_ysis", fullName = "Ananya", birthDate = "2000-01-01", gender = Gender.FEMALE.name)
        val husband = Person(id = "husb", fullName = "Suresh", birthDate = "1992-01-01", gender = Gender.MALE.name)
        val husbYoungerBro = Person(id = "h_ybro", fullName = "Bala", birthDate = "1995-01-01", gender = Gender.MALE.name)
        val husbYoungerSis = Person(id = "h_ysis", fullName = "Kavya", birthDate = "1996-01-01", gender = Gender.FEMALE.name)

        val father = Person(id = "father", fullName = "Ramesh", birthDate = "1965-01-01", gender = Gender.MALE.name)
        val mother = Person(id = "mother", fullName = "Lakshmi", birthDate = "1968-01-01", gender = Gender.FEMALE.name)
        val unclePat = Person(id = "u_pat", fullName = "Senthil", birthDate = "1967-01-01", gender = Gender.MALE.name)
        val mama = Person(id = "mama", fullName = "Mohan", birthDate = "1970-01-01", gender = Gender.MALE.name)
        val cousinPatElder = Person(id = "c_pat_e", fullName = "Praveen", birthDate = "1993-01-01", gender = Gender.MALE.name)
        val cousinPatYounger = Person(id = "c_pat_y", fullName = "Darshan", birthDate = "1999-01-01", gender = Gender.MALE.name)
        val crossCousinMamaSon = Person(id = "cc_mama", fullName = "Siddharth", birthDate = "1992-01-01", gender = Gender.MALE.name)
        val crossCousinBuaSon = Person(id = "cc_bua", fullName = "Harish", birthDate = "1998-01-01", gender = Gender.MALE.name)

        val persons = listOf(
            selfMale, selfFemale, brother, sister, brotherSon, sisterSon,
            wife, wifeYoungerBro, wifeYoungerSis, husband, husbYoungerBro, husbYoungerSis,
            father, mother, unclePat, mama, cousinPatElder, cousinPatYounger, crossCousinMamaSon, crossCousinBuaSon
        )
        val personMap = persons.associateBy { it.id }

        val rels = listOf(
            // SelfMale parents & siblings
            Relationship(id = "r1", personAId = father.id, personBId = selfMale.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            Relationship(id = "r2", personAId = father.id, personBId = brother.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            Relationship(id = "r3", personAId = father.id, personBId = sister.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            Relationship(id = "r4", personAId = mother.id, personBId = selfMale.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            Relationship(id = "r5", personAId = brother.id, personBId = brotherSon.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            Relationship(id = "r6", personAId = sister.id, personBId = sisterSon.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            // SelfMale <-> Wife & Wife's siblings
            Relationship(id = "r7", personAId = selfMale.id, personBId = wife.id, relationshipType = RelationshipType.PARTNERSHIP.name),
            Relationship(id = "r8", personAId = wife.id, personBId = wifeYoungerBro.id, relationshipType = RelationshipType.SIBLING_FALLBACK.name),
            Relationship(id = "r9", personAId = wife.id, personBId = wifeYoungerSis.id, relationshipType = RelationshipType.SIBLING_FALLBACK.name),
            // SelfFemale <-> Husband & Husband's siblings
            Relationship(id = "r10", personAId = selfFemale.id, personBId = husband.id, relationshipType = RelationshipType.PARTNERSHIP.name),
            Relationship(id = "r11", personAId = husband.id, personBId = husbYoungerBro.id, relationshipType = RelationshipType.SIBLING_FALLBACK.name),
            Relationship(id = "r12", personAId = husband.id, personBId = husbYoungerSis.id, relationshipType = RelationshipType.SIBLING_FALLBACK.name),
            // Cousins
            Relationship(id = "r13", personAId = father.id, personBId = unclePat.id, relationshipType = RelationshipType.SIBLING_FALLBACK.name),
            Relationship(id = "r14", personAId = unclePat.id, personBId = cousinPatElder.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            Relationship(id = "r15", personAId = unclePat.id, personBId = cousinPatYounger.id, relationshipType = RelationshipType.PARENT_CHILD.name),
            Relationship(id = "r16", personAId = mother.id, personBId = mama.id, relationshipType = RelationshipType.SIBLING_FALLBACK.name),
            Relationship(id = "r17", personAId = mama.id, personBId = crossCousinMamaSon.id, relationshipType = RelationshipType.PARENT_CHILD.name)
        )

        // Add father's sister (Bua) for cross-cousin Bua vs Mama test
        val bua = Person(id = "bua", fullName = "Shanthi", birthDate = "1970-01-01", gender = Gender.FEMALE.name)
        val allPersons = persons + bua
        val allPersonMap = allPersons.associateBy { it.id }
        val allRels = rels + listOf(
            Relationship(id = "r19", personAId = father.id, personBId = bua.id, relationshipType = RelationshipType.SIBLING_FALLBACK.name),
            Relationship(id = "r20", personAId = bua.id, personBId = crossCousinBuaSon.id, relationshipType = RelationshipType.PARENT_CHILD.name)
        )

        val relBroSon = com.example.domain.engine.RelationshipGraphEngine
            .findAllRelationships(selfMale.id, brotherSon.id, allPersons, allRels).first()
        val relSisSon = com.example.domain.engine.RelationshipGraphEngine
            .findAllRelationships(selfMale.id, sisterSon.id, allPersons, allRels).first()

        // Hindi: भतीजा (brother's son) vs भांजा (sister's son)
        assertEquals("भतीजा", CallingNameResolver.resolveForLanguage(relBroSon, brotherSon.id, "hi", "IN-NORTH", emptyList(), selfMale.id, allPersonMap).displayTerm)
        assertEquals("भांजा", CallingNameResolver.resolveForLanguage(relSisSon, sisterSon.id, "hi", "IN-NORTH", emptyList(), selfMale.id, allPersonMap).displayTerm)

        // Tamil: சகோதர மகன் (same-sex sibling's son) vs மருமகன் (opposite-sex sibling's son)
        assertEquals("சகோதர மகன்", CallingNameResolver.resolveForLanguage(relBroSon, brotherSon.id, "ta", "IN-TN", emptyList(), selfMale.id, allPersonMap).displayTerm)
        assertEquals("மருமகன்", CallingNameResolver.resolveForLanguage(relSisSon, sisterSon.id, "ta", "IN-TN", emptyList(), selfMale.id, allPersonMap).displayTerm)

        // In-laws: Wife's brother (साला / மச்சான்) vs Husband's younger brother (देवर / கொழுந்தன்)
        val relWifeYBro = com.example.domain.engine.RelationshipGraphEngine
            .findAllRelationships(selfMale.id, wifeYoungerBro.id, allPersons, allRels).first()
        val relHusbYBro = com.example.domain.engine.RelationshipGraphEngine
            .findAllRelationships(selfFemale.id, husbYoungerBro.id, allPersons, allRels).first()
        assertEquals("साला", CallingNameResolver.resolveForLanguage(relWifeYBro, wifeYoungerBro.id, "hi", "IN-NORTH", emptyList(), selfMale.id, allPersonMap).displayTerm)
        assertEquals("देवर", CallingNameResolver.resolveForLanguage(relHusbYBro, husbYoungerBro.id, "hi", "IN-NORTH", emptyList(), selfFemale.id, allPersonMap).displayTerm)
        assertEquals("மச்சான்", CallingNameResolver.resolveForLanguage(relWifeYBro, wifeYoungerBro.id, "ta", "IN-TN", emptyList(), selfMale.id, allPersonMap).displayTerm)
        assertEquals("கொழுந்தன்", CallingNameResolver.resolveForLanguage(relHusbYBro, husbYoungerBro.id, "ta", "IN-TN", emptyList(), selfFemale.id, allPersonMap).displayTerm)

        // Wife's younger sister (साली / மச்சினி) vs Husband's younger sister (ननद / நாத்தனார்)
        val relWifeYSis = com.example.domain.engine.RelationshipGraphEngine
            .findAllRelationships(selfMale.id, wifeYoungerSis.id, allPersons, allRels).first()
        val relHusbYSis = com.example.domain.engine.RelationshipGraphEngine
            .findAllRelationships(selfFemale.id, husbYoungerSis.id, allPersons, allRels).first()
        assertEquals("साली", CallingNameResolver.resolveForLanguage(relWifeYSis, wifeYoungerSis.id, "hi", "IN-NORTH", emptyList(), selfMale.id, allPersonMap).displayTerm)
        assertEquals("ननद", CallingNameResolver.resolveForLanguage(relHusbYSis, husbYoungerSis.id, "hi", "IN-NORTH", emptyList(), selfFemale.id, allPersonMap).displayTerm)
        assertEquals("மச்சினி", CallingNameResolver.resolveForLanguage(relWifeYSis, wifeYoungerSis.id, "ta", "IN-TN", emptyList(), selfMale.id, allPersonMap).displayTerm)
        assertEquals("நாத்தனார்", CallingNameResolver.resolveForLanguage(relHusbYSis, husbYoungerSis.id, "ta", "IN-TN", emptyList(), selfFemale.id, allPersonMap).displayTerm)

        // Parallel cousin elder (அண்ணன்) vs younger (தம்பி)
        val relPatCousinElder = com.example.domain.engine.RelationshipGraphEngine
            .findAllRelationships(selfMale.id, cousinPatElder.id, allPersons, allRels).first()
        val relPatCousinYounger = com.example.domain.engine.RelationshipGraphEngine
            .findAllRelationships(selfMale.id, cousinPatYounger.id, allPersons, allRels).first()
        assertEquals("அண்ணன்", CallingNameResolver.resolveForLanguage(relPatCousinElder, cousinPatElder.id, "ta", "IN-TN", emptyList(), selfMale.id, allPersonMap).displayTerm)
        assertEquals("தம்பி", CallingNameResolver.resolveForLanguage(relPatCousinYounger, cousinPatYounger.id, "ta", "IN-TN", emptyList(), selfMale.id, allPersonMap).displayTerm)

        // Cross-cousin Mother's brother's son (ममेरा भाई / அத்தான் elder) vs Father's sister's son (फुफेरा भाई / மச்சான் younger)
        val relMamaSon = com.example.domain.engine.RelationshipGraphEngine
            .findAllRelationships(selfMale.id, crossCousinMamaSon.id, allPersons, allRels).first()
        val relBuaSon = com.example.domain.engine.RelationshipGraphEngine
            .findAllRelationships(selfMale.id, crossCousinBuaSon.id, allPersons, allRels).first()
        assertEquals("ममेरा भाई", CallingNameResolver.resolveForLanguage(relMamaSon, crossCousinMamaSon.id, "hi", "IN-NORTH", emptyList(), selfMale.id, allPersonMap).displayTerm)
        assertEquals("फुफेरा भाई", CallingNameResolver.resolveForLanguage(relBuaSon, crossCousinBuaSon.id, "hi", "IN-NORTH", emptyList(), selfMale.id, allPersonMap).displayTerm)
        assertEquals("அத்தான்", CallingNameResolver.resolveForLanguage(relMamaSon, crossCousinMamaSon.id, "ta", "IN-TN", emptyList(), selfMale.id, allPersonMap).displayTerm)
        assertEquals("மச்சான்", CallingNameResolver.resolveForLanguage(relBuaSon, crossCousinBuaSon.id, "ta", "IN-TN", emptyList(), selfMale.id, allPersonMap).displayTerm)

        // determineIsElder returns null when both share identical ELDER/YOUNGER enum without dates/ranks
        val e1 = Person(id = "e1", fullName = "A", birthOrder = com.example.domain.model.BirthOrder.ELDER.name)
        val e2 = Person(id = "e2", fullName = "B", birthOrder = com.example.domain.model.BirthOrder.ELDER.name)
        assertEquals(null, com.example.domain.engine.RelationshipGraphEngine.determineIsElder(e1, e2))
    }
}


