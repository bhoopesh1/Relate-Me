package com.example.domain.i18n

import com.example.domain.model.KinshipKey
import com.example.domain.model.VerificationStatus

data class TerminologyEntry(
    val terminologyId: String,
    val kinshipKey: KinshipKey,
    val languageCode: String,
    val countryCode: String = "GLOBAL",
    val regionCode: String = "GLOBAL",
    val standardTerm: String,
    val regionalTerm: String = "",
    val transliteration: String = "",
    val pronunciation: String = "",
    val genderContext: String = "",
    val ageContext: String = "",
    val culturalNotes: String = "",
    val verificationStatus: VerificationStatus = VerificationStatus.UNVERIFIED,
)

object KinshipTerminologyCatalog {

    private fun entry(
        key: KinshipKey,
        lang: String,
        std: String,
        translit: String = "",
        pron: String = "",
        reg: String = "",
        region: String = "GLOBAL",
        notes: String = "",
        status: VerificationStatus = VerificationStatus.COMMUNITY_REVIEW,
    ) = TerminologyEntry(
        terminologyId = "${key.name}_${lang}_$region",
        kinshipKey = key,
        languageCode = lang,
        regionCode = region,
        standardTerm = std,
        regionalTerm = reg,
        transliteration = translit,
        pronunciation = pron,
        culturalNotes = notes,
        verificationStatus = status
    )

    val seedEntries: List<TerminologyEntry> = listOf(
        // --- FATHER ---
        entry(KinshipKey.FATHER, "en", "Father", "Father", "fah-ther", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "ta", "அப்பா", "Appa", "ap-paa", reg = "தந்தை", region = "IN-TN", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "hi", "पिताजी", "Pitaji", "pi-taa-jee", reg = "पापा", region = "IN-NORTH", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "te", "నాన్న", "Nanna", "naan-na", region = "IN-AP-TS", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "ml", "അച്ഛൻ", "Achan", "ach-chan", region = "IN-KL", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "kn", "ಅಪ್ಪ", "Appa", "ap-pa", region = "IN-KA", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "ar", "أب", "Ab", "ab", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.FATHER, "es", "Padre", "Padre", "pah-dre", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "fr", "Père", "Pere", "pehr", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "de", "Vater", "Vater", "fah-ter", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "ja", "父 / お父さん", "Otousan", "o-toh-san", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "ko", "아버지", "Abeoji", "ah-buh-jee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FATHER, "zh", "爸爸", "Baba", "bah-bah", status = VerificationStatus.VERIFIED),

        // --- MOTHER ---
        entry(KinshipKey.MOTHER, "en", "Mother", "Mother", "muh-ther", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "ta", "அம்மா", "Amma", "am-maa", reg = "தாய்", region = "IN-TN", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "hi", "माताजी", "Mataji", "maa-taa-jee", reg = "माँ", region = "IN-NORTH", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "te", "అమ్మ", "Amma", "am-ma", region = "IN-AP-TS", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "ml", "അമ്മ", "Amma", "am-ma", region = "IN-KL", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "kn", "ಅಮ್ಮ", "Amma", "am-ma", region = "IN-KA", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "ar", "أم", "Umm", "oom", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MOTHER, "es", "Madre", "Madre", "mah-dre", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "fr", "Mère", "Mere", "mehr", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "de", "Mutter", "Mutter", "moo-ter", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "ja", "母 / お母さん", "Okaasan", "o-kaa-san", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "ko", "어머니", "Eomeoni", "uh-muh-nee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MOTHER, "zh", "妈妈", "Mama", "mah-mah", status = VerificationStatus.VERIFIED),

        // --- PATERNAL ELDER UNCLE ---
        entry(KinshipKey.PATERNAL_ELDER_UNCLE, "en", "Paternal Uncle (Elder)", "Paternal Uncle", "uhng-kuhl", notes = "Father's elder brother", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_ELDER_UNCLE, "ta", "பெரியப்பா", "Periyappa", "pe-ri-yap-paa", reg = "பெரியப்பா", region = "IN-TN", notes = "Father's elder brother", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_ELDER_UNCLE, "hi", "ताऊजी", "Tauji", "taa-oo-jee", region = "IN-NORTH", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_ELDER_UNCLE, "te", "పెదనాన్న", "Pedananna", "pe-da-naan-na", region = "IN-AP-TS", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_ELDER_UNCLE, "ml", "വല്യച്ഛൻ", "Valyachan", "val-yach-chan", reg = "വല്യച്ഛൻ", region = "IN-KL", notes = "Regional usage varies across Kerala", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_ELDER_UNCLE, "kn", "ದೊಡ್ಡಪ್ಪ", "Doddappa", "dod-dap-pa", region = "IN-KA", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_ELDER_UNCLE, "ar", "عم أكبر", "Amm Akbar", "amm ak-bar", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_ELDER_UNCLE, "es", "Tío paterno mayor", "Tio paterno", "tee-oh", status = VerificationStatus.COMMUNITY_REVIEW),

        // --- PATERNAL YOUNGER UNCLE ---
        entry(KinshipKey.PATERNAL_YOUNGER_UNCLE, "en", "Paternal Uncle (Younger)", "Paternal Uncle", "uhng-kuhl", notes = "Father's younger brother", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_YOUNGER_UNCLE, "ta", "சித்தப்பா", "Chithappa", "chit-thap-paa", reg = "சின்னப்பா", region = "IN-TN-KONGU", notes = "Chithappa (standard) / Chinnappa (Kongu & Jaffna)", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_YOUNGER_UNCLE, "hi", "चाचाजी", "Chachaji", "chaa-chaa-jee", region = "IN-NORTH", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_YOUNGER_UNCLE, "te", "బాబాయి", "Babai", "baa-baai", reg = "చిన్నాన్న", region = "IN-AP-TS", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_YOUNGER_UNCLE, "ml", "ഇളയച്ഛൻ", "Ilayachan", "i-la-yach-chan", reg = "ചെറിയച്ഛൻ", region = "IN-KL", notes = "Calling form (Ilayachan/Cheriyachan); distinct from descriptive 'Achante anujan'", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_YOUNGER_UNCLE, "kn", "ಚಿಕ್ಕಪ್ಪ", "Chikkappa", "chik-kap-pa", region = "IN-KA", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_YOUNGER_UNCLE, "ar", "عم أصغر", "Amm Asghar", "amm as-ghar", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_YOUNGER_UNCLE, "es", "Tío paterno menor", "Tio paterno", "tee-oh", status = VerificationStatus.COMMUNITY_REVIEW),

        // --- PATERNAL UNCLE (unknown age order) ---
        entry(KinshipKey.PATERNAL_UNCLE, "en", "Paternal Uncle", "Paternal Uncle", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_UNCLE, "ta", "பெரியப்பா / சித்தப்பா", "Periyappa / Chithappa", "", notes = "Add father's birth order to distinguish", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_UNCLE, "hi", "ताऊ / चाचा", "Tau / Chacha", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_UNCLE, "te", "పెదనాన్న / బాబాయి", "Pedananna / Babai", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_UNCLE, "ml", "വല്യച്ഛൻ / ഇളയച്ഛൻ", "Valyachan / Ilayachan", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_UNCLE, "kn", "ದೊಡ್ಡಪ್ಪ / ಚಿಕ್ಕಪ್ಪ", "Doddappa / Chikkappa", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_UNCLE, "ar", "عم", "Amm", "amm", status = VerificationStatus.VERIFIED),

        // --- PATERNAL AUNT ---
        entry(KinshipKey.PATERNAL_AUNT, "en", "Paternal Aunt", "Paternal Aunt", "aunt", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_AUNT, "ta", "அத்தை", "Athai", "at-thai", region = "IN-TN", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_AUNT, "hi", "बुआ", "Bua", "boo-aa", region = "IN-NORTH", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_AUNT, "te", "మేనత్త", "Menatta", "meh-nat-ta", region = "IN-AP-TS", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_AUNT, "ml", "അമ്മായി", "Ammayi", "am-maa-yi", region = "IN-KL", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_AUNT, "kn", "ಅತ್ತೆ", "Atte", "at-te", region = "IN-KA", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_AUNT, "ar", "عمة", "Amma", "am-mah", status = VerificationStatus.VERIFIED),

        // --- MATERNAL UNCLE ---
        entry(KinshipKey.MATERNAL_UNCLE, "en", "Maternal Uncle", "Maternal Uncle", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_UNCLE, "ta", "மாமா", "Mama", "maa-maa", reg = "தாய்மாமன்", region = "IN-TN", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_UNCLE, "hi", "मामाजी", "Mamaji", "maa-maa-jee", region = "IN-NORTH", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_UNCLE, "te", "మామయ్య", "Mamayya", "maa-may-ya", region = "IN-AP-TS", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_UNCLE, "ml", "അമ്മാവൻ", "Ammavan", "am-maa-van", region = "IN-KL", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_UNCLE, "kn", "ಮಾವ", "Mava", "maa-va", reg = "ಸೋದರಮಾವ", region = "IN-KA", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_UNCLE, "ar", "خال", "Khal", "khaal", status = VerificationStatus.VERIFIED),

        // --- MATERNAL AUNT (ELDER / YOUNGER / GENERAL) ---
        entry(KinshipKey.MATERNAL_ELDER_AUNT, "en", "Maternal Aunt (Elder)", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_ELDER_AUNT, "ta", "பெரியம்மா", "Periyamma", "pe-ri-yam-maa", region = "IN-TN", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_ELDER_AUNT, "hi", "मौसीजी (बड़ी)", "Badi Mausi", "ba-dee mau-see", region = "IN-NORTH", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_ELDER_AUNT, "te", "పెద్దమ్మ", "Peddamma", "ped-dam-ma", region = "IN-AP-TS", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_ELDER_AUNT, "ml", "വല്യമ്മ", "Valyamma", "val-yam-ma", region = "IN-KL", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MATERNAL_ELDER_AUNT, "kn", "ದೊಡ್ಡಮ್ಮ", "Doddamma", "dod-dam-ma", region = "IN-KA", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.MATERNAL_YOUNGER_AUNT, "en", "Maternal Aunt (Younger)", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_YOUNGER_AUNT, "ta", "சித்தி", "Chithi", "chit-thi", reg = "சின்னம்மா", region = "IN-TN-KONGU", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_YOUNGER_AUNT, "hi", "मौसीजी (छोटी)", "Chhoti Mausi", "chho-tee mau-see", region = "IN-NORTH", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_YOUNGER_AUNT, "te", "పిన్ని", "Pinni", "pin-ni", region = "IN-AP-TS", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_YOUNGER_AUNT, "ml", "കൊച്ചമ്മ", "Kochamma", "koch-cham-ma", reg = "ചെറിയമ്മ", region = "IN-KL", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MATERNAL_YOUNGER_AUNT, "kn", "ಚಿಕ್ಕಮ್ಮ", "Chikkamma", "chik-kam-ma", region = "IN-KA", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.MATERNAL_AUNT, "en", "Maternal Aunt", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_AUNT, "ta", "பெரியம்மா / சித்தி", "Periyamma / Chithi", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MATERNAL_AUNT, "hi", "मौसी", "Mausi", "mau-see", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_AUNT, "te", "పెద్దమ్మ / పిన్ని", "Peddamma / Pinni", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MATERNAL_AUNT, "ml", "വല്യമ്മ / കൊച്ചമ്മ", "Valyamma / Kochamma", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MATERNAL_AUNT, "kn", "ದೊಡ್ಡಮ್ಮ / ಚಿಕ್ಕಮ್ಮ", "Doddamma / Chikkamma", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MATERNAL_AUNT, "ar", "خالة", "Khala", "khaa-lah", status = VerificationStatus.VERIFIED),

        // --- GRANDPARENTS ---
        entry(KinshipKey.PATERNAL_GRANDFATHER, "en", "Paternal Grandfather", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_GRANDFATHER, "ta", "தாத்தா", "Thatha", "thaa-thaa", reg = "அப்பப்பா", region = "LK-TA", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_GRANDFATHER, "hi", "दादाजी", "Dadaji", "daa-daa-jee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_GRANDFATHER, "te", "తాతయ్య", "Tatayya", "taa-tay-ya", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_GRANDFATHER, "ml", "അപ്പൂപ്പൻ", "Appooppan", "ap-poop-pan", reg = "മുത്തച്ഛൻ", region = "IN-KL", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_GRANDFATHER, "kn", "ತಾತ", "Taata", "taa-ta", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_GRANDFATHER, "ar", "جد (من جهة الأب)", "Jadd", "jadd", status = VerificationStatus.COMMUNITY_REVIEW),

        entry(KinshipKey.PATERNAL_GRANDMOTHER, "en", "Paternal Grandmother", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_GRANDMOTHER, "ta", "பாட்டி", "Paatti", "paat-ti", reg = "அப்பம்மா", region = "LK-TA", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_GRANDMOTHER, "hi", "दादीजी", "Dadiji", "daa-dee-jee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_GRANDMOTHER, "te", "నానమ్మ", "Nanamma", "naa-nam-ma", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_GRANDMOTHER, "ml", "അമ്മൂമ്മ", "Ammoomma", "am-moom-ma", reg = "മുത്തശ്ശി", region = "IN-KL", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_GRANDMOTHER, "kn", "ಅಜ್ಜಿ", "Ajji", "aj-ji", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_GRANDMOTHER, "ar", "جدة", "Jadda", "jad-dah", status = VerificationStatus.COMMUNITY_REVIEW),

        entry(KinshipKey.MATERNAL_GRANDFATHER, "en", "Maternal Grandfather", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_GRANDFATHER, "ta", "தாத்தா", "Thatha", "thaa-thaa", reg = "அம்மப்பா", region = "LK-TA", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_GRANDFATHER, "hi", "नानाजी", "Nanaji", "naa-naa-jee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_GRANDFATHER, "te", "తాతయ్య", "Tatayya", "taa-tay-ya", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_GRANDFATHER, "ml", "അമ്മൂപ്പൻ", "Ammooppan", "am-moop-pan", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MATERNAL_GRANDFATHER, "kn", "ತಾತ", "Taata", "taa-ta", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.MATERNAL_GRANDMOTHER, "en", "Maternal Grandmother", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_GRANDMOTHER, "ta", "பாட்டி", "Paatti", "paat-ti", reg = "அம்மம்மா", region = "LK-TA", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_GRANDMOTHER, "hi", "नानीजी", "Naniji", "naa-nee-jee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_GRANDMOTHER, "te", "అమ్మమ్మ", "Ammamma", "am-mam-ma", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_GRANDMOTHER, "ml", "അമ്മൂമ്മ", "Ammoomma", "am-moom-ma", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MATERNAL_GRANDMOTHER, "kn", "ಅಜ್ಜಿ", "Ajji", "aj-ji", status = VerificationStatus.VERIFIED),

        // --- SIBLINGS ---
        entry(KinshipKey.ELDER_BROTHER, "en", "Elder Brother", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ELDER_BROTHER, "ta", "அண்ணன்", "Annan", "an-nan", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ELDER_BROTHER, "hi", "बड़े भैया", "Bade Bhaiya", "ba-de bhai-yaa", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ELDER_BROTHER, "te", "అన్నయ్య", "Annayya", "an-nay-ya", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ELDER_BROTHER, "ml", "ചേട്ടൻ", "Chettan", "chet-tan", reg = "ഏട്ടൻ", region = "IN-KL", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ELDER_BROTHER, "kn", "ಅಣ್ಣ", "Anna", "an-na", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.YOUNGER_BROTHER, "en", "Younger Brother", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.YOUNGER_BROTHER, "ta", "தம்பி", "Thambi", "tham-bi", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.YOUNGER_BROTHER, "hi", "छोटा भाई", "Chhota Bhai", "chho-taa bhaa-ee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.YOUNGER_BROTHER, "te", "తమ్ముడు", "Thammudu", "tham-mu-du", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.YOUNGER_BROTHER, "ml", "അനുജൻ", "Anujan", "a-nu-jan", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.YOUNGER_BROTHER, "kn", "ತಮ್ಮ", "Tamma", "tam-ma", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.ELDER_SISTER, "en", "Elder Sister", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ELDER_SISTER, "ta", "அக்கா", "Akka", "ak-kaa", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ELDER_SISTER, "hi", "दीदी", "Didi", "dee-dee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ELDER_SISTER, "te", "అక్క", "Akka", "ak-ka", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ELDER_SISTER, "ml", "ചേച്ചി", "Chechi", "che-chi", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ELDER_SISTER, "kn", "ಅಕ್ಕ", "Akka", "ak-ka", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.YOUNGER_SISTER, "en", "Younger Sister", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.YOUNGER_SISTER, "ta", "தங்கை", "Thangai", "than-gai", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.YOUNGER_SISTER, "hi", "छोटी बहन", "Chhoti Behan", "chho-tee be-han", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.YOUNGER_SISTER, "te", "చెల్లి", "Chelli", "chel-li", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.YOUNGER_SISTER, "ml", "അനുജത്തി", "Anujathi", "a-nu-ja-thi", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.YOUNGER_SISTER, "kn", "ತಂಗಿ", "Tangi", "tan-gi", status = VerificationStatus.VERIFIED),

        // --- COUSINS (preserving South Indian parallel vs cross distinction!) ---
        entry(KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE, "en", "Cousin (Father's Brother's Son)", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE, "ta", "அண்ணன் / தம்பி (சித்தப்பா/பெரியப்பா மகன்)", "Annan / Thambi", "", notes = "Treated as brother in Tamil kinship", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE, "hi", "चचेरा भाई", "Chachera Bhai", "cha-che-raa bhaa-ee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE, "te", "అన్నయ్య / తమ్ముడు (పెదనాన్న/బాబాయి కొడుకు)", "Annayya / Thammudu", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE, "ml", "ചേട്ടൻ / അനിയൻ", "Chettan / Aniyan", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.PATERNAL_PARALLEL_COUSIN_MALE, "kn", "ಅಣ್ಣ / ತಮ್ಮ", "Anna / Tamma", "", status = VerificationStatus.COMMUNITY_REVIEW),

        entry(KinshipKey.MATERNAL_PARALLEL_COUSIN_FEMALE, "en", "Cousin (Mother's Sister's Daughter)", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_PARALLEL_COUSIN_FEMALE, "ta", "அக்கா / தங்கை (பெரியம்மா/சித்தி மகள்)", "Akka / Thangai", "", notes = "Treated as sister in Tamil kinship", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_PARALLEL_COUSIN_FEMALE, "hi", "मौसेरी बहन", "Mauseri Behan", "mau-se-ree be-han", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.MATERNAL_PARALLEL_COUSIN_FEMALE, "te", "అక్క / చెల్లి", "Akka / Chelli", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MATERNAL_PARALLEL_COUSIN_FEMALE, "ml", "ചേച്ചി / അനുജത്തി", "Chechi / Anujathi", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.MATERNAL_PARALLEL_COUSIN_FEMALE, "kn", "ಅಕ್ಕ / ತಂಗಿ", "Akka / Tangi", "", status = VerificationStatus.COMMUNITY_REVIEW),

        entry(KinshipKey.CROSS_COUSIN_MALE, "en", "Cross-Cousin (Male)", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.CROSS_COUSIN_MALE, "ta", "அத்தான் / மச்சான்", "Aththan / Machaan", "", notes = "Father's sister's or mother's brother's son", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.CROSS_COUSIN_MALE, "hi", "ममेरा / फुफेरा भाई", "Mamera / Phuphera Bhai", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.CROSS_COUSIN_MALE, "te", "బావ / మరది", "Bava / Maradi", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.CROSS_COUSIN_MALE, "ml", "മച്ചാൻ", "Machan", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.CROSS_COUSIN_MALE, "kn", "ಬಾವ / ಮೈದುನ", "Bava / Maiduna", "", status = VerificationStatus.COMMUNITY_REVIEW),

        entry(KinshipKey.CROSS_COUSIN_FEMALE, "en", "Cross-Cousin (Female)", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.CROSS_COUSIN_FEMALE, "ta", "மதினி / மச்சினிச்சி", "Mathini / Machini", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.CROSS_COUSIN_FEMALE, "hi", "ममेरी / फुफेरी बहन", "Mameri / Phupheri Behan", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.CROSS_COUSIN_FEMALE, "te", "మరదలు / వదిన", "Maradalu / Vadina", "", status = VerificationStatus.VERIFIED),

        // --- IN-LAWS & GREAT UNCLE ---
        entry(KinshipKey.SPOUSE_ELDER_BROTHER, "en", "Brother-in-Law (Spouse's Elder Brother)", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SPOUSE_ELDER_BROTHER, "ta", "மச்சான் / அத்தான்", "Machaan / Aththan", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.SPOUSE_ELDER_BROTHER, "hi", "जेठ / साला", "Jeth / Sala", "", notes = "Jeth (husband's elder brother), Sala (wife's brother)", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.SPOUSE_ELDER_BROTHER, "te", "బావ", "Bava", "", status = VerificationStatus.COMMUNITY_REVIEW),

        entry(KinshipKey.BROTHER_IN_LAW, "en", "Brother-in-Law", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.BROTHER_IN_LAW, "ta", "மச்சான் / அத்தான்", "Machaan / Aththan", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.BROTHER_IN_LAW, "hi", "साला / जीजा / देवर", "Sala / Jija / Devar", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.BROTHER_IN_LAW, "te", "బావ / బావమరిది", "Bava / Bavamardi", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.BROTHER_IN_LAW, "ml", "അളിയൻ", "Aliyan", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.BROTHER_IN_LAW, "kn", "ಬಾವ / ಮೈದುನ", "Bava / Maiduna", "", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.SPOUSE_ELDER_SISTER, "en", "Sister-in-Law (Spouse's Elder Sister)", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SPOUSE_ELDER_SISTER, "ta", "மதினி / அண்ணி", "Mathini / Anni", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.SPOUSE_ELDER_SISTER, "hi", "ननद / साली", "Nanad / Sali", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.SPOUSE_ELDER_SISTER, "te", "వదిన / మరదలు", "Vadina / Maradalu", "", status = VerificationStatus.COMMUNITY_REVIEW),

        entry(KinshipKey.SISTER_IN_LAW, "en", "Sister-in-Law", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SISTER_IN_LAW, "ta", "அண்ணி / நாத்தனார் / மச்சினி", "Anni / Naathanaar / Machini", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SISTER_IN_LAW, "hi", "भाभी / साली / ननद", "Bhabhi / Sali / Nanad", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SISTER_IN_LAW, "te", "వదిన / మరదలు", "Vadina / Maradalu", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SISTER_IN_LAW, "ml", "നാത്തൂൻ / ഏട്ടത്തി", "Nathoon / Ettathi", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.SISTER_IN_LAW, "kn", "ಅತ್ತಿಗೆ / ನಾದಿನಿ", "Attige / Nadini", "", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.GREAT_UNCLE, "en", "Great-Uncle (Grandfather's Brother)", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.GREAT_UNCLE, "ta", "பெரிய தாத்தா / சின்ன தாத்தா", "Periya Thatha / Chinna Thatha", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.GREAT_UNCLE, "hi", "बड़े दादा / छोटे दादा", "Bade Dada / Chhote Dada", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.GREAT_UNCLE, "te", "పెద్ద తాతయ్య / చిన్న తాతయ్య", "Pedda Tatayya / Chinna Tatayya", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.GREAT_UNCLE, "ml", "വല്യപ്പൂപ്പൻ / ചെറിയപ്പൂപ്പൻ", "Valyappooppan / Cheriyappooppan", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.GREAT_UNCLE, "kn", "ದೊಡ್ಡ ತಾತ / ಚಿಕ್ಕ ತಾತ", "Dodda Taata / Chikka Taata", "", status = VerificationStatus.COMMUNITY_REVIEW),

        // --- SPOUSE / CHILD / HALF / STEP / ADOPTIVE ---
        entry(KinshipKey.HUSBAND, "en", "Husband", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.HUSBAND, "ta", "கணவர்", "Kanavar", "ka-na-var", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.HUSBAND, "hi", "पति", "Pati", "pa-ti", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.HUSBAND, "te", "భర్త", "Bharta", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.HUSBAND, "ml", "ഭർത്താവ്", "Bharthavu", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.HUSBAND, "kn", "ಗಂಡ", "Ganda", "", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.WIFE, "en", "Wife", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.WIFE, "ta", "மனைவி", "Manaivi", "ma-nai-vi", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.WIFE, "hi", "पत्नी", "Patni", "pat-nee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.WIFE, "te", "భార్య", "Bharya", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.WIFE, "ml", "ഭാര്യ", "Bharya", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.WIFE, "kn", "ಹೆಂಡತಿ", "Hendathi", "", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.SON, "en", "Son", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SON, "ta", "மகன்", "Magan", "ma-gan", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SON, "hi", "बेटा", "Beta", "be-taa", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SON, "te", "కొడుకు", "Koduku", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SON, "ml", "മകൻ", "Makan", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.SON, "kn", "ಮಗ", "Maga", "", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.DAUGHTER, "en", "Daughter", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.DAUGHTER, "ta", "மகள்", "Magal", "ma-gal", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.DAUGHTER, "hi", "बेटी", "Beti", "be-tee", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.DAUGHTER, "te", "కూతురు", "Koothuru", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.DAUGHTER, "ml", "മകൾ", "Makal", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.DAUGHTER, "kn", "ಮಗಳು", "Magalu", "", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.HALF_BROTHER, "en", "Half-Brother", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.HALF_BROTHER, "ta", "ஒன்றுவிட்ட சகோதரன்", "Ondruvitta Sagotharan", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.HALF_BROTHER, "hi", "सौतेला भाई (एक साझा अभिभावक)", "Sautela Bhai", "", status = VerificationStatus.COMMUNITY_REVIEW),

        entry(KinshipKey.STEP_MOTHER, "en", "Stepmother", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.STEP_MOTHER, "ta", "சிற்றன்னை / வளர்ப்புத் தாய்", "Chitrannai", "", status = VerificationStatus.COMMUNITY_REVIEW),
        entry(KinshipKey.STEP_MOTHER, "hi", "सौतेली माँ", "Sauteli Maa", "", status = VerificationStatus.COMMUNITY_REVIEW),

        entry(KinshipKey.ADOPTIVE_SON, "en", "Adoptive Son", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ADOPTIVE_SON, "ta", "தத்து மகன்", "Thaththu Magan", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.ADOPTIVE_SON, "hi", "दत्तक पुत्र", "Dattak Putra", "", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.FORMER_WIFE, "en", "Former Wife", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FORMER_WIFE, "ta", "முன்னாள் மனைவி", "Munnaal Manaivi", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FORMER_WIFE, "hi", "पूर्व पत्नी", "Poorv Patni", "", status = VerificationStatus.VERIFIED),

        entry(KinshipKey.FORMER_HUSBAND, "en", "Former Husband", "", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FORMER_HUSBAND, "ta", "முன்னாள் கணவர்", "Munnaal Kanavar", "", status = VerificationStatus.VERIFIED),
        entry(KinshipKey.FORMER_HUSBAND, "hi", "पूर्व पति", "Poorv Pati", "", status = VerificationStatus.VERIFIED),
    )

    fun completenessPercentForLanguage(languageCode: String): Int {
        val coreKeys = listOf(
            KinshipKey.FATHER, KinshipKey.MOTHER, KinshipKey.SON, KinshipKey.DAUGHTER,
            KinshipKey.ELDER_BROTHER, KinshipKey.YOUNGER_BROTHER, KinshipKey.ELDER_SISTER, KinshipKey.YOUNGER_SISTER,
            KinshipKey.HUSBAND, KinshipKey.WIFE,
            KinshipKey.PATERNAL_GRANDFATHER, KinshipKey.PATERNAL_GRANDMOTHER,
            KinshipKey.MATERNAL_GRANDFATHER, KinshipKey.MATERNAL_GRANDMOTHER,
            KinshipKey.PATERNAL_ELDER_UNCLE, KinshipKey.PATERNAL_YOUNGER_UNCLE,
            KinshipKey.MATERNAL_UNCLE, KinshipKey.MATERNAL_AUNT,
            KinshipKey.BROTHER_IN_LAW, KinshipKey.SISTER_IN_LAW
        )
        val covered = seedEntries.filter { it.languageCode.equals(languageCode, ignoreCase = true) }
            .map { it.kinshipKey }
            .toSet()
        if (covered.isEmpty()) return 0
        val count = coreKeys.count { it in covered }
        return ((count.toFloat() / coreKeys.size.toFloat()) * 100f).toInt().coerceIn(5, 100)
    }
}
