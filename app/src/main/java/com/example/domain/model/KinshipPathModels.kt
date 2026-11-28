package com.example.domain.model

/**
 * Structured deterministic kinship keys preserving branch (paternal vs maternal),
 * seniority (elder vs younger), gender, and biological/adoptive/step/custom modifiers.
 */
enum class KinshipKey(val defaultEnglishTitle: String, val structuralChain: String) {
    SELF("Self", "Self"),

    // Direct
    FATHER("Father", "Father"),
    MOTHER("Mother", "Mother"),
    ADOPTIVE_FATHER("Adoptive Father", "Adoptive Father"),
    ADOPTIVE_MOTHER("Adoptive Mother", "Adoptive Mother"),
    FOSTER_FATHER("Foster Father", "Foster Father"),
    FOSTER_MOTHER("Foster Mother", "Foster Mother"),
    STEP_FATHER("Stepfather", "Mother's Husband"),
    STEP_MOTHER("Stepmother", "Father's Wife"),
    SON("Son", "Son"),
    DAUGHTER("Daughter", "Daughter"),
    ADOPTIVE_SON("Adoptive Son", "Adoptive Son"),
    ADOPTIVE_DAUGHTER("Adoptive Daughter", "Adoptive Daughter"),
    FOSTER_CHILD("Foster Child", "Foster Child"),
    STEP_SON("Stepson", "Spouse's Son"),
    STEP_DAUGHTER("Stepdaughter", "Spouse's Daughter"),

    // Siblings
    ELDER_BROTHER("Elder Brother", "Elder Brother"),
    YOUNGER_BROTHER("Younger Brother", "Younger Brother"),
    BROTHER("Brother", "Brother"),
    ELDER_SISTER("Elder Sister", "Elder Sister"),
    YOUNGER_SISTER("Younger Sister", "Younger Sister"),
    SISTER("Sister", "Sister"),
    HALF_BROTHER("Half-Brother", "Half-Brother"),
    HALF_SISTER("Half-Sister", "Half-Sister"),
    STEP_BROTHER("Stepbrother", "Parent's Spouse's Son"),
    STEP_SISTER("Stepsister", "Parent's Spouse's Daughter"),

    // Partnerships
    HUSBAND("Husband", "Husband"),
    WIFE("Wife", "Wife"),
    SPOUSE("Spouse", "Spouse"),
    FORMER_HUSBAND("Former Husband", "Former Husband"),
    FORMER_WIFE("Former Wife", "Former Wife"),
    FORMER_SPOUSE("Former Spouse", "Former Spouse"),

    // Grandparents & Great-grandparents
    PATERNAL_GRANDFATHER("Paternal Grandfather", "Father's Father"),
    PATERNAL_GRANDMOTHER("Paternal Grandmother", "Father's Mother"),
    MATERNAL_GRANDFATHER("Maternal Grandfather", "Mother's Father"),
    MATERNAL_GRANDMOTHER("Maternal Grandmother", "Mother's Mother"),
    GREAT_GRANDFATHER("Great-Grandfather", "Grandparent's Father"),
    GREAT_GRANDMOTHER("Great-Grandmother", "Grandparent's Mother"),
    GRANDSON("Grandson", "Child's Son"),
    GRANDDAUGHTER("Granddaughter", "Child's Daughter"),

    // Uncles & Aunts (preserving elder/younger and paternal/maternal)
    PATERNAL_ELDER_UNCLE("Paternal Uncle (Elder)", "Father's Elder Brother"),
    PATERNAL_YOUNGER_UNCLE("Paternal Uncle (Younger)", "Father's Younger Brother"),
    PATERNAL_UNCLE("Paternal Uncle", "Father's Brother"),
    PATERNAL_AUNT("Paternal Aunt", "Father's Sister"),
    PATERNAL_UNCLE_WIFE_ELDER("Aunt (Father's Elder Brother's Wife)", "Father's Elder Brother's Wife"),
    PATERNAL_UNCLE_WIFE_YOUNGER("Aunt (Father's Younger Brother's Wife)", "Father's Younger Brother's Wife"),
    PATERNAL_AUNT_HUSBAND("Uncle (Father's Sister's Husband)", "Father's Sister's Husband"),

    MATERNAL_UNCLE("Maternal Uncle", "Mother's Brother"),
    MATERNAL_UNCLE_WIFE("Aunt (Mother's Brother's Wife)", "Mother's Brother's Wife"),
    MATERNAL_ELDER_AUNT("Maternal Aunt (Elder)", "Mother's Elder Sister"),
    MATERNAL_YOUNGER_AUNT("Maternal Aunt (Younger)", "Mother's Younger Sister"),
    MATERNAL_AUNT("Maternal Aunt", "Mother's Sister"),
    MATERNAL_AUNT_HUSBAND("Uncle (Mother's Sister's Husband)", "Mother's Sister's Husband"),

    GREAT_UNCLE("Great-Uncle", "Grandparent's Brother"),
    GREAT_AUNT("Great-Aunt", "Grandparent's Sister"),

    // Cousins
    PATERNAL_PARALLEL_COUSIN_MALE("Paternal Cousin (Brother)", "Father's Brother's Son"),
    PATERNAL_PARALLEL_COUSIN_FEMALE("Paternal Cousin (Sister)", "Father's Brother's Daughter"),
    MATERNAL_PARALLEL_COUSIN_MALE("Maternal Cousin (Brother)", "Mother's Sister's Son"),
    MATERNAL_PARALLEL_COUSIN_FEMALE("Maternal Cousin (Sister)", "Mother's Sister's Daughter"),
    CROSS_COUSIN_MALE("Cross-Cousin (Male)", "Father's Sister's / Mother's Brother's Son"),
    CROSS_COUSIN_FEMALE("Cross-Cousin (Female)", "Father's Sister's / Mother's Brother's Daughter"),
    COUSIN("Cousin", "Parent's Sibling's Child"),

    // Nephews & Nieces
    NEPHEW("Nephew", "Sibling's Son"),
    NIECE("Niece", "Sibling's Daughter"),

    // In-Laws
    FATHER_IN_LAW("Father-in-Law", "Spouse's Father"),
    MOTHER_IN_LAW("Mother-in-Law", "Spouse's Mother"),
    SPOUSE_ELDER_BROTHER("Brother-in-Law (Spouse's Elder Brother)", "Spouse's Elder Brother"),
    SPOUSE_YOUNGER_BROTHER("Brother-in-Law (Spouse's Younger Brother)", "Spouse's Younger Brother"),
    BROTHER_IN_LAW("Brother-in-Law", "Spouse's Brother / Sister's Husband"),
    SPOUSE_ELDER_SISTER("Sister-in-Law (Spouse's Elder Sister)", "Spouse's Elder Sister"),
    SPOUSE_YOUNGER_SISTER("Sister-in-Law (Spouse's Younger Sister)", "Spouse's Younger Sister"),
    SISTER_IN_LAW("Sister-in-Law", "Spouse's Sister / Brother's Wife"),
    SON_IN_LAW("Son-in-Law", "Daughter's Husband"),
    DAUGHTER_IN_LAW("Daughter-in-Law", "Son's Wife"),

    // Guardianship & Custom & Extended
    GUARDIAN("Guardian", "Legal / Care Guardian"),
    WARD("Ward", "Person Under Guardianship"),
    CUSTOM("Custom Relation", "Custom Connection"),
    EXTENDED_RELATIVE("Extended Relative", "Multi-hop Kinship Path"),
    NO_VISIBLE_CONNECTION("No Visible Connection", "No Visible Connection")
}

data class KinshipStep(
    val fromPersonId: String,
    val toPersonId: String,
    val relationshipId: String,
    val stepTitle: String,
    val relationshipType: RelationshipType,
    val biologicalStatus: BiologicalStatus,
    val partnershipStatus: PartnershipStatus = PartnershipStatus.NONE,
    val customLabel: String = "",
)

data class ResolvedRelation(
    val kinshipKey: KinshipKey,
    val displayTitle: String,
    val chainDescription: String,
    val explanation: String,
    val steps: List<KinshipStep>,
    val biologicalModifier: String = "",
    val customColorToken: EdgeColorToken? = null,
    val customLineStyle: EdgeLineStyle? = null,
    val missingLinkHint: String? = null,
    val priorityScore: Int = 100,
    val customRelationId: String? = null,
    val customForwardOrInverseLabel: String? = null,
    val needsAgeOrderConfirmation: Boolean = false,
)

data class DeletionImpactPreview(
    val person: Person,
    val affectedRelationships: List<Relationship>,
    val affectedTrees: List<FamilyTree>,
    val orphanedConnectionsWarning: String?,
)

data class ProposedRelativeNode(
    val tempId: String,
    val fullName: String,
    val gender: Gender,
    val birthOrder: BirthOrder = BirthOrder.UNKNOWN,
    val matchedExistingPerson: Person? = null,
)

data class ProposedEdge(
    val fromId: String,
    val toId: String,
    val type: RelationshipType,
    val biologicalStatus: BiologicalStatus = BiologicalStatus.BIOLOGICAL,
    val customLabel: String = "",
)

data class ProposedGraphChanges(
    val summary: String,
    val sourceSentence: String,
    val usedAi: Boolean,
    val referencePerson: Person?,
    val newPersons: List<ProposedRelativeNode>,
    val proposedEdges: List<ProposedEdge>,
    val duplicateWarnings: List<String>,
    val contradictionWarnings: List<String>,
)
