package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.relateYouPrefs by preferencesDataStore(name = "relate_you_prefs")

data class LocalAppPreferences(
    val primaryLanguage: String = "en",
    val secondaryLanguage: String = "ta",
    val comparisonLanguages: List<String> = listOf("hi", "te", "ml", "kn"),
    val regionCode: String = "IN-TN",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val rtlPreviewEnabled: Boolean = false,
    val activeSpaceId: String = "",
    val activeTreeId: String = "",
    val referencePersonId: String = "",
    val includeHiddenForSelf: Boolean = true,
    val guestModeEnabled: Boolean = false,
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val PRIMARY_LANG = stringPreferencesKey("primary_language")
        val SECONDARY_LANG = stringPreferencesKey("secondary_language")
        val COMPARISON_LANGS = stringPreferencesKey("comparison_languages")
        val REGION_CODE = stringPreferencesKey("region_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val RTL_PREVIEW = booleanPreferencesKey("rtl_preview")
        val ACTIVE_SPACE_ID = stringPreferencesKey("active_space_id")
        val ACTIVE_TREE_ID = stringPreferencesKey("active_tree_id")
        val REF_PERSON_ID = stringPreferencesKey("reference_person_id")
        val INCLUDE_HIDDEN = booleanPreferencesKey("include_hidden")
        val GUEST_MODE = booleanPreferencesKey("guest_mode_enabled")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.relateYouPrefs.data.map { prefs ->
        LocalAppPreferences(
            primaryLanguage = prefs[Keys.PRIMARY_LANG] ?: "en",
            secondaryLanguage = prefs[Keys.SECONDARY_LANG] ?: "ta",
            comparisonLanguages = (prefs[Keys.COMPARISON_LANGS] ?: "hi,te,ml,kn")
                .split(",").filter { it.isNotBlank() },
            regionCode = prefs[Keys.REGION_CODE] ?: "IN-TN",
            themeMode = ThemeMode.safeValueOf(prefs[Keys.THEME_MODE]),
            rtlPreviewEnabled = prefs[Keys.RTL_PREVIEW] ?: false,
            activeSpaceId = prefs[Keys.ACTIVE_SPACE_ID] ?: "",
            activeTreeId = prefs[Keys.ACTIVE_TREE_ID] ?: "",
            referencePersonId = prefs[Keys.REF_PERSON_ID] ?: "",
            includeHiddenForSelf = prefs[Keys.INCLUDE_HIDDEN] ?: true,
            guestModeEnabled = prefs[Keys.GUEST_MODE] ?: false
        )
    }

    suspend fun updateLanguages(primary: String, secondary: String, comparison: List<String>, regionCode: String) {
        context.relateYouPrefs.edit {
            it[Keys.PRIMARY_LANG] = primary
            it[Keys.SECONDARY_LANG] = secondary
            it[Keys.COMPARISON_LANGS] = comparison.distinct().joinToString(",")
            it[Keys.REGION_CODE] = regionCode
        }
    }

    suspend fun updateTheme(themeMode: ThemeMode, rtlPreview: Boolean) {
        context.relateYouPrefs.edit {
            it[Keys.THEME_MODE] = themeMode.name
            it[Keys.RTL_PREVIEW] = rtlPreview
        }
    }

    suspend fun setActiveSpaceId(spaceId: String) {
        context.relateYouPrefs.edit { it[Keys.ACTIVE_SPACE_ID] = spaceId }
    }

    suspend fun switchActiveSpacePrefs(spaceId: String, referencePersonId: String) {
        context.relateYouPrefs.edit {
            it[Keys.ACTIVE_SPACE_ID] = spaceId
            it[Keys.ACTIVE_TREE_ID] = ""
            it[Keys.REF_PERSON_ID] = referencePersonId
        }
    }

    suspend fun setActiveTreeId(treeId: String) {
        context.relateYouPrefs.edit { it[Keys.ACTIVE_TREE_ID] = treeId }
    }

    suspend fun setReferencePersonId(personId: String) {
        context.relateYouPrefs.edit { it[Keys.REF_PERSON_ID] = personId }
    }

    suspend fun setIncludeHidden(includeHidden: Boolean) {
        context.relateYouPrefs.edit { it[Keys.INCLUDE_HIDDEN] = includeHidden }
    }

    suspend fun setGuestModeEnabled(enabled: Boolean) {
        context.relateYouPrefs.edit { it[Keys.GUEST_MODE] = enabled }
    }
}
