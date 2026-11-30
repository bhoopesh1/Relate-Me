package com.example.domain.model

enum class Gender(val displayLabel: String) {
    MALE("Male"),
    FEMALE("Female"),
    NON_BINARY("Non-binary"),
    OTHER("Other"),
    UNKNOWN("Unknown");

    companion object {
        fun safeValueOf(raw: String?): Gender =
            entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }
}

enum class BirthOrder(val displayLabel: String) {
    ELDER("Elder"),
    YOUNGER("Younger"),
    UNKNOWN("Unknown");

    companion object {
        fun safeValueOf(raw: String?): BirthOrder =
            entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }
}

enum class RelationshipType(val displayLabel: String) {
    PARENT_CHILD("Parent → Child"),
    PARTNERSHIP("Spouse / Partner"),
    GUARDIANSHIP("Guardian → Ward"),
    SIBLING_FALLBACK("Sibling (Parents Unknown)"),
    CUSTOM("Custom Relationship");

    companion object {
        fun safeValueOf(raw: String?): RelationshipType =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class BiologicalStatus(val displayLabel: String) {
    BIOLOGICAL("Biological"),
    ADOPTIVE("Adoptive"),
    STEP("Step"),
    FOSTER("Foster"),
    LEGAL("Legal"),
    CEREMONIAL("Ceremonial"),
    SOCIAL("Social / Chosen"),
    UNKNOWN("Unknown");

    companion object {
        fun safeValueOf(raw: String?): BiologicalStatus =
            entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }
}

enum class PartnershipStatus(val displayLabel: String) {
    NONE("N/A"),
    MARRIED("Married"),
    DIVORCED("Divorced"),
    SEPARATED("Separated"),
    WIDOWED("Widowed");

    companion object {
        fun safeValueOf(raw: String?): PartnershipStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class CallingNameTargetType {
    PERSON,
    KINSHIP_KEY,
    RELATIONSHIP;

    companion object {
        fun safeValueOf(raw: String?): CallingNameTargetType =
            entries.firstOrNull { it.name == raw } ?: PERSON
    }
}

enum class EventType(val displayLabel: String) {
    BIRTHDAY("Birthday"),
    WEDDING_ANNIVERSARY("Wedding Anniversary"),
    DEATH_ANNIVERSARY("Remembrance Day"),
    FAMILY_FUNCTION("Family Function"),
    CUSTOM("Custom Event");

    companion object {
        fun safeValueOf(raw: String?): EventType =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class MemoryType(val displayLabel: String) {
    PHOTO("Photo"),
    STORY("Story"),
    TRADITION("Family Tradition"),
    EVENT("Family Event"),
    VOICE_NOTE("Voice Note");

    companion object {
        fun safeValueOf(raw: String?): MemoryType =
            entries.firstOrNull { it.name == raw } ?: STORY
    }
}

enum class ThemeMode(val displayLabel: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode");

    companion object {
        fun safeValueOf(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class TreeViewMode(val displayLabel: String) {
    SINGLE_BRANCH("This Branch"),
    FULL_NETWORK("Full Family Network"),
    ANCESTOR_TREE("Ancestors"),
    DESCENDANT_TREE("Descendants")
}

enum class VisualMode(val displayLabel: String) {
    TRADITIONAL_TREE("Tree View"),
    NETWORK_GRAPH("Network Graph")
}

enum class EdgeColorToken(val displayLabel: String, val hex: Long) {
    NAVY("Heritage Navy", 0xFF1E3A8A),
    TEAL("Sage Teal", 0xFF0D9488),
    CORAL("Rose Coral", 0xFFE11D48),
    GOLD("Warm Gold", 0xFFD97706),
    PURPLE("Royal Plum", 0xFF7C3AED),
    SLATE("Soft Slate", 0xFF64748B);

    companion object {
        fun safeValueOf(raw: String?): EdgeColorToken =
            entries.firstOrNull { it.name == raw } ?: GOLD
    }
}

enum class EdgeLineStyle(val displayLabel: String) {
    SOLID("Solid"),
    DASHED("Dashed"),
    DOTTED("Dotted");

    companion object {
        fun safeValueOf(raw: String?): EdgeLineStyle =
            entries.firstOrNull { it.name == raw } ?: SOLID
    }
}

enum class VerificationStatus(val displayLabel: String) {
    VERIFIED("Verified"),
    COMMUNITY_REVIEW("Needs Native Review"),
    UNVERIFIED("Unverified Seed")
}

enum class SpaceKind(val displayLabel: String) {
    FAMILY("Family Space"),
    ALTERNATE("Alternate Space • Friends & Custom")
}

