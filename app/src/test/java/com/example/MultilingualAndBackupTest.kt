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
}
