package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.BackupImportPreview
import com.example.domain.i18n.KinshipTerminologyCatalog
import com.example.domain.i18n.LanguageRegistry
import com.example.domain.model.AppDateFormat
import com.example.domain.model.AppThemePalette
import com.example.domain.model.ConnectionStyleConfig
import com.example.domain.model.ConnectionStyleSpec
import com.example.domain.model.CustomRelationTemplate
import com.example.domain.model.EdgeColorToken
import com.example.domain.model.EdgeLineStyle
import com.example.domain.model.RelationshipType
import com.example.domain.model.SpaceHelper
import com.example.domain.model.ThemeMode
import com.example.domain.model.VisualMode
import com.example.ui.components.ConnectionStylePreviewLine
import com.example.ui.theme.LocalAdaptiveScreenMetrics
import com.example.ui.theme.responsiveDialogModifier
import com.example.ui.viewmodel.WorkspaceData

private data class ConnectionPresetSeed(
    val templateName: String,
    val forwardLabel: String,
    val inverseLabel: String,
    val symmetric: Boolean,
    val category: String,
    val color: EdgeColorToken,
    val style: EdgeLineStyle,
)

private val BUILTIN_CONNECTION_PRESETS = listOf(
    ConnectionPresetSeed("Best Friend", "Best Friend", "Best Friend", true, "Friends", EdgeColorToken.TEAL, EdgeLineStyle.GLOW),
    ConnectionPresetSeed("Godparent & Godchild", "Godparent", "Godchild", false, "Ceremonial", EdgeColorToken.GOLD, EdgeLineStyle.DOUBLE),
    ConnectionPresetSeed("Chosen Sibling", "Chosen Sibling", "Chosen Sibling", true, "Chosen Family", EdgeColorToken.CORAL, EdgeLineStyle.WAVE),
    ConnectionPresetSeed("Mentor / Guide", "Mentor", "Mentee", false, "Community", EdgeColorToken.PURPLE, EdgeLineStyle.ARROW),
    ConnectionPresetSeed("Distant Relative", "Distant Relative", "Distant Relative", true, "Distant Kin", EdgeColorToken.SLATE, EdgeLineStyle.DASH_DOT),
    ConnectionPresetSeed("Business Partner", "Business Partner", "Business Partner", true, "Work", EdgeColorToken.NAVY, EdgeLineStyle.DOUBLE),
    ConnectionPresetSeed("Neighbor", "Neighbor", "Neighbor", true, "Community", EdgeColorToken.EMERALD, EdgeLineStyle.DOTTED),
    ConnectionPresetSeed("Caretaker / Support", "Caretaker", "In Care Of", false, "Support", EdgeColorToken.ROSE, EdgeLineStyle.ARROW)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileAndSettingsScreen(
    data: WorkspaceData,
    primaryLang: String,
    secondaryLang: String,
    comparisonLangs: List<String>,
    regionCode: String,
    themeMode: ThemeMode,
    themePalette: AppThemePalette = AppThemePalette.HERITAGE_NAVY,
    dateFormat: AppDateFormat = AppDateFormat.DD_MM_YYYY,
    visualMode: VisualMode = VisualMode.TRADITIONAL_TREE,
    connectionStyleConfig: ConnectionStyleConfig = ConnectionStyleConfig(),
    rtlPreviewEnabled: Boolean,
    exportJsonOutput: String?,
    importPreview: BackupImportPreview?,
    lastInviteSecret: String?,
    onUpdateLanguages: (String, String, List<String>, String) -> Unit,
    onUpdateTheme: (ThemeMode, AppThemePalette, Boolean) -> Unit,
    onUpdateDateFormat: (AppDateFormat) -> Unit = {},
    onVisualModeChange: (VisualMode) -> Unit = {},
    onUpdateConnectionStyles: (ConnectionStyleConfig) -> Unit = {},
    onSaveOrUpdateCustomTemplate: (
        existing: CustomRelationTemplate?,
        templateName: String,
        forwardLabel: String,
        inverseLabel: String,
        symmetric: Boolean,
        categoryTag: String,
        colorToken: EdgeColorToken,
        lineStyle: EdgeLineStyle,
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onDeleteCustomTemplate: (String) -> Unit = {},
    onExportJson: () -> Unit,
    onClearExportJson: () -> Unit,
    onPreviewImportJson: (String) -> Unit,
    onConfirmImport: () -> Unit,
    onCancelImport: () -> Unit,
    onRevokeInvite: (String) -> Unit,
    onDismissConflict: (String) -> Unit,
    onSignOut: () -> Unit,
    onSignInToSync: () -> Unit = {},
    onOpenSpacesManager: () -> Unit = {},
    onCreateAlternateSpace: () -> Unit = {},
    onSwitchSpace: (String) -> Unit = {},
    onDeleteAlternateSpace: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var expPrimary by remember { mutableStateOf(false) }
    var expSecondary by remember { mutableStateOf(false) }
    var expRegion by remember { mutableStateOf(false) }
    var showComparisonDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var editingBuiltInType by remember { mutableStateOf<RelationshipType?>(null) }
    var editingNonBioStyle by remember { mutableStateOf(false) }
    var showTemplateEditorDialog by remember { mutableStateOf(false) }
    var editingTemplate by remember { mutableStateOf<CustomRelationTemplate?>(null) }
    var pendingDeleteSpace by remember { mutableStateOf<com.example.domain.model.FamilySpace?>(null) }
    var pendingDeleteTemplate by remember { mutableStateOf<CustomRelationTemplate?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Languages, Backup & Settings",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // User Account Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (data.isGuestMode) "Guest Mode (Local Storage)" else data.userProfile.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (data.isGuestMode) {
                                        "Stored privately on this device. Sign in with Google to sync & invite family."
                                    } else {
                                        "Space: ${data.space.spaceName}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!data.isGuestMode) {
                                OutlinedButton(
                                    onClick = onSignOut,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sign Out")
                                }
                            }
                        }

                        if (data.isGuestMode) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onSignInToSync,
                                    modifier = Modifier.weight(1f).testTag("guest_upgrade_signin_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Sign In to Sync")
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    modifier = Modifier.testTag("sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Exit Guest")
                                }
                            }
                        }
                    }
                }
            }

            // Spaces & Alternate Workspaces Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Diversity3, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Spaces & Alternate Boards (${data.spaces.size.coerceAtLeast(1)})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = onCreateAlternateSpace,
                                modifier = Modifier.testTag("settings_create_alternate_space_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Space")
                            }
                        }
                        Text(
                            text = "Keep friends and custom distant relatives in separate spaces. Unconnected people appear as standalone blocks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        data.spaces.forEach { sp ->
                            val isActive = sp.id == data.space.id
                            val isAlt = SpaceHelper.isAlternateSpace(sp)
                            Surface(
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_space_${sp.id}")
                                    .clickable { onSwitchSpace(sp.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sp.spaceName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isAlt) "Alternate Space • Friends & Custom Blocks" else "Primary Family Space",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isActive) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "Active",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    } else {
                                        TextButton(onClick = { onSwitchSpace(sp.id) }) {
                                            Text("Switch")
                                        }
                                    }
                                    if (isAlt) {
                                        IconButton(
                                            onClick = { pendingDeleteSpace = sp },
                                            modifier = Modifier.testTag("settings_delete_space_${sp.id}")
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete ${sp.spaceName}",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (data.spaces.size > 1) {
                            TextButton(
                                onClick = onOpenSpacesManager,
                                modifier = Modifier.testTag("settings_open_spaces_manager_button")
                            ) {
                                Text("Open Spaces Manager")
                            }
                        }
                    }
                }
            }

            // Global Multilingual System Settings (25 languages + completeness + regional convention)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Global Multilingual Kinship System (25 Languages)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        ExposedDropdownMenuBox(expanded = expPrimary, onExpandedChange = { expPrimary = it }) {
                            val pInfo = LanguageRegistry.byCode(primaryLang)
                            val pct = KinshipTerminologyCatalog.completenessPercentForLanguage(primaryLang)
                            OutlinedTextField(
                                value = "${pInfo.englishName} (${pInfo.nativeName}) — $pct% coverage",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Primary Language") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expPrimary) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = expPrimary, onDismissRequest = { expPrimary = false }) {
                                LanguageRegistry.allLanguages.forEach { l ->
                                    val c = KinshipTerminologyCatalog.completenessPercentForLanguage(l.code)
                                    DropdownMenuItem(
                                        text = { Text("${l.englishName} (${l.nativeName}) • $c%") },
                                        onClick = {
                                            expPrimary = false
                                            onUpdateLanguages(l.code, secondaryLang, comparisonLangs, regionCode)
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(expanded = expSecondary, onExpandedChange = { expSecondary = it }) {
                            val sInfo = LanguageRegistry.byCode(secondaryLang)
                            val pct = KinshipTerminologyCatalog.completenessPercentForLanguage(secondaryLang)
                            OutlinedTextField(
                                value = "${sInfo.englishName} (${sInfo.nativeName}) — $pct% coverage",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Secondary Language") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expSecondary) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = expSecondary, onDismissRequest = { expSecondary = false }) {
                                LanguageRegistry.allLanguages.forEach { l ->
                                    val c = KinshipTerminologyCatalog.completenessPercentForLanguage(l.code)
                                    DropdownMenuItem(
                                        text = { Text("${l.englishName} (${l.nativeName}) • $c%") },
                                        onClick = {
                                            expSecondary = false
                                            onUpdateLanguages(primaryLang, l.code, comparisonLangs, regionCode)
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(expanded = expRegion, onExpandedChange = { expRegion = it }) {
                            val reg = LanguageRegistry.regionalProfiles.firstOrNull { it.code == regionCode }
                                ?: LanguageRegistry.regionalProfiles.first()
                            OutlinedTextField(
                                value = reg.displayName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Regional Cultural Tradition") },
                                supportingText = { Text(reg.description) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expRegion) },
                                modifier = Modifier.menuAnchor().fillMaxWidth()
                            )
                            ExposedDropdownMenu(expanded = expRegion, onDismissRequest = { expRegion = false }) {
                                LanguageRegistry.regionalProfiles.forEach { r ->
                                    DropdownMenuItem(
                                        text = { Text(r.displayName) },
                                        onClick = {
                                            expRegion = false
                                            onUpdateLanguages(primaryLang, secondaryLang, comparisonLangs, r.code)
                                        }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Comparison Languages (${comparisonLangs.size}):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                comparisonLangs.forEach { code ->
                                    val info = LanguageRegistry.byCode(code)
                                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = "${info.nativeName} (${KinshipTerminologyCatalog.completenessPercentForLanguage(code)}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedButton(onClick = { showComparisonDialog = true }) {
                                Text("Choose Comparison Languages")
                            }
                        }
                    }
                }
            }

            // Theme & Appearance Settings (Brightness Mode + 6 Color Palettes + RTL)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Appearance & Multiple Themes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text("Brightness Mode:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onUpdateTheme(mode, themePalette, rtlPreviewEnabled) },
                                    label = { Text(mode.displayLabel) },
                                    modifier = Modifier.testTag("settings_theme_mode_${mode.name}")
                                )
                            }
                        }

                        Text("Color Theme Palette:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        AppThemePalette.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { palette ->
                                    val isSelected = themePalette == palette
                                    Surface(
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onUpdateTheme(themeMode, palette, rtlPreviewEnabled) }
                                            .testTag("settings_theme_palette_${palette.name}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    listOf(
                                                        palette.previewPrimaryHex,
                                                        palette.previewSecondaryHex,
                                                        palette.previewTertiaryHex
                                                    ).forEach { hex ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(14.dp)
                                                                .clip(CircleShape)
                                                                .background(Color(hex))
                                                        )
                                                    }
                                                }
                                                if (isSelected) {
                                                    Icon(
                                                        Icons.Filled.CheckCircle,
                                                        contentDescription = "Selected theme",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = palette.displayLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = palette.description,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("RTL Layout Mode (Arabic / Urdu)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text("Automatically active when Arabic or Urdu is primary, or toggle manually.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = rtlPreviewEnabled,
                                onCheckedChange = { onUpdateTheme(themeMode, themePalette, it) },
                                modifier = Modifier.testTag("rtl_preview_switch")
                            )
                        }
                    }
                }
            }

            // Date Display & Input Format
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.testTag("settings_date_format_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Date Format",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Choose how birthdays, anniversaries, death dates, and event dates are displayed and entered across the app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        AppDateFormat.entries.forEach { fmt ->
                            val selected = dateFormat == fmt
                            Surface(
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onUpdateDateFormat(fmt) }
                                    .testTag("settings_date_format_${fmt.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = fmt.patternLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = fmt.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = fmt.example,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            Icons.Filled.CheckCircle,
                                            contentDescription = "Selected date format",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Tree & Star Visualization Styles (5 interactive layouts)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.testTag("settings_tree_styles_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Tree & Star Visualization Styles (5)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Switch between Classic Tree, Network Ring, orbiting Stars, Constellations, and Real Tree. In Star Orbit, Constellation, and Real Tree styles, tapping any node reveals its own connected branches.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        VisualMode.entries.forEach { mode ->
                            val selected = visualMode == mode
                            val modeIcon = when (mode) {
                                VisualMode.TRADITIONAL_TREE -> Icons.Filled.AccountTree
                                VisualMode.NETWORK_GRAPH -> Icons.Filled.Hub
                                VisualMode.STAR_ORBIT -> Icons.Filled.AutoAwesome
                                VisualMode.CONSTELLATION -> Icons.Filled.Grain
                                VisualMode.REAL_TREE -> Icons.Filled.Park
                            }
                            Surface(
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onVisualModeChange(mode) }
                                    .testTag("settings_visual_mode_${mode.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        shape = CircleShape,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = modeIcon,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = mode.displayLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = mode.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected tree style",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Connection Forms & Line Styles Settings Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.testTag("settings_connection_forms_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text("Connection Forms & Line Styles", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = { onUpdateConnectionStyles(ConnectionStyleConfig()) },
                                modifier = Modifier.testTag("settings_reset_connection_styles_button")
                            ) {
                                Text("Reset")
                            }
                        }
                        Text(
                            text = "Customize how family, marriage, custom, and non-biological links are drawn across trees, plus edit reusable connection forms.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Built-in connection type styles
                        RelationshipType.entries.forEach { rType ->
                            val spec = connectionStyleConfig.specFor(rType)
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingBuiltInType = rType }
                                    .testTag("settings_connection_type_${rType.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ConnectionStylePreviewLine(
                                        color = Color(spec.colorToken.hex),
                                        lineStyle = spec.lineStyle
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rType.displayLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "${spec.lineStyle.displayLabel} • ${spec.colorToken.displayLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { editingBuiltInType = rType },
                                        modifier = Modifier.testTag("settings_edit_connection_style_${rType.name}")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit ${rType.displayLabel} style", tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }

                        // Step / Adoptive / Divorced override line form
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingNonBioStyle = true }
                                .testTag("settings_connection_non_bio_style")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ConnectionStylePreviewLine(
                                    color = MaterialTheme.colorScheme.secondary,
                                    lineStyle = connectionStyleConfig.nonBioOverrideStyle
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Step / Adoptive / Divorced", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Line form: ${connectionStyleConfig.nonBioOverrideStyle.displayLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { editingNonBioStyle = true },
                                    modifier = Modifier.testTag("settings_edit_non_bio_style_button")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit non-biological line form", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        // Custom Connection Forms Library
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Custom Connection Forms (${data.customTemplates.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = {
                                    editingTemplate = null
                                    showTemplateEditorDialog = true
                                },
                                modifier = Modifier.testTag("settings_add_connection_form_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Form")
                            }
                        }

                        val availablePresets = remember(data.customTemplates) {
                            val existingNames = data.customTemplates.map { it.forwardLabel.lowercase() }.toSet()
                            BUILTIN_CONNECTION_PRESETS.filter { it.forwardLabel.lowercase() !in existingNames }
                        }
                        if (availablePresets.isNotEmpty()) {
                            Text("Quick Add Connection Forms:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                availablePresets.forEach { preset ->
                                    AssistChip(
                                        onClick = {
                                            onSaveOrUpdateCustomTemplate(
                                                null,
                                                preset.templateName,
                                                preset.forwardLabel,
                                                preset.inverseLabel,
                                                preset.symmetric,
                                                preset.category,
                                                preset.color,
                                                preset.style
                                            )
                                        },
                                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                        label = { Text("${preset.forwardLabel} (${preset.style.displayLabel})") }
                                    )
                                }
                            }
                        }

                        if (data.customTemplates.isEmpty()) {
                            Text(
                                text = "No saved connection forms in this space yet. Tap Quick Add above or New Form to create your own.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            data.customTemplates.forEach { tpl ->
                                val tplColor = EdgeColorToken.safeValueOf(tpl.colorToken)
                                val tplStyle = EdgeLineStyle.safeValueOf(tpl.lineStyle)
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_template_${tpl.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ConnectionStylePreviewLine(
                                            color = Color(tplColor.hex),
                                            lineStyle = tplStyle
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tpl.templateName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            val pairText = if (tpl.symmetric) tpl.forwardLabel else "${tpl.forwardLabel} ↔ ${tpl.inverseLabel}"
                                            Text(
                                                text = "$pairText • ${tpl.categoryTag} • ${tplStyle.displayLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                editingTemplate = tpl
                                                showTemplateEditorDialog = true
                                            },
                                            modifier = Modifier.testTag("settings_edit_template_${tpl.id}")
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit ${tpl.templateName}", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        IconButton(
                                            onClick = { pendingDeleteTemplate = tpl },
                                            modifier = Modifier.testTag("settings_delete_template_${tpl.id}")
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${tpl.templateName}", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sync Status, Offline Queue & Conflicts
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = if (data.conflicts.isNotEmpty()) Icons.Filled.SyncProblem else Icons.Filled.CloudDone,
                                contentDescription = null,
                                tint = if (data.conflicts.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                            )
                            Text("Sync & Collaboration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "Pending offline edits: ${data.pendingMutations.size} • Version conflicts: ${data.conflicts.size} • Invitations: ${data.invitations.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!lastInviteSecret.isNullOrBlank()) {
                            Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = "Latest Invite Code: $lastInviteSecret",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        data.invitations.forEach { inv ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${inv.role} invite (${inv.status})", style = MaterialTheme.typography.bodySmall)
                                if (inv.status == "PENDING") {
                                    TextButton(onClick = { onRevokeInvite(inv.id) }) { Text("Revoke") }
                                }
                            }
                        }
                        data.conflicts.forEach { conflict ->
                            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("${conflict.entityTitle}: ${conflict.remoteSummary}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text(conflict.localSummary, style = MaterialTheme.typography.labelSmall)
                                    TextButton(onClick = { onDismissConflict(conflict.id) }) { Text("Acknowledge Remote Version") }
                                }
                            }
                        }
                    }
                }
            }

            // JSON Backup Export & Import
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Portable JSON Backup & Restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Export all trees, profiles, custom relations, calling names, events, and memories as validated JSON.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onExportJson,
                                modifier = Modifier.weight(1f).testTag("export_backup_button")
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export JSON")
                            }
                            OutlinedButton(
                                onClick = { showImportDialog = true },
                                modifier = Modifier.weight(1f).testTag("import_backup_button")
                            ) {
                                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import JSON")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComparisonDialog) {
        val adaptiveMetrics = LocalAdaptiveScreenMetrics.current
        val selected = remember { mutableStateListOf<String>().apply { addAll(comparisonLangs) } }
        AlertDialog(
            onDismissRequest = { showComparisonDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = responsiveDialogModifier(),
            title = { Text("Comparison Languages") },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = adaptiveMetrics.dialogMaxBodyHeight)) {
                    items(LanguageRegistry.allLanguages.size) { idx ->
                        val lang = LanguageRegistry.allLanguages[idx]
                        val checked = lang.code in selected
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (checked) selected.remove(lang.code) else selected.add(lang.code) }
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { if (it) selected.add(lang.code) else selected.remove(lang.code) })
                            Text("${lang.englishName} (${lang.nativeName}) — ${KinshipTerminologyCatalog.completenessPercentForLanguage(lang.code)}%")
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateLanguages(primaryLang, secondaryLang, selected.toList(), regionCode)
                    showComparisonDialog = false
                }) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { showComparisonDialog = false }) { Text("Cancel") } }
        )
    }

    if (!exportJsonOutput.isNullOrBlank()) {
        val adaptiveMetrics = LocalAdaptiveScreenMetrics.current
        AlertDialog(
            onDismissRequest = onClearExportJson,
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = responsiveDialogModifier(),
            title = { Text("Relate-Me Backup JSON") },
            text = {
                OutlinedTextField(
                    value = exportJsonOutput,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = adaptiveMetrics.dialogMaxBodyHeight)
                )
            },
            confirmButton = {
                Button(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_SUBJECT, "Relate-Me Family Backup")
                        putExtra(Intent.EXTRA_TEXT, exportJsonOutput)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Relate-Me JSON Backup"))
                }) { Text("Share JSON") }
            },
            dismissButton = { TextButton(onClick = onClearExportJson) { Text("Close") } }
        )
    }

    if (showImportDialog) {
        val adaptiveMetrics = LocalAdaptiveScreenMetrics.current
        var rawJson by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {
                onCancelImport()
                showImportDialog = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = responsiveDialogModifier(),
            title = { Text("Import Family Backup JSON") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = adaptiveMetrics.dialogMaxBodyHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = rawJson,
                        onValueChange = { rawJson = it },
                        label = { Text("Paste Relate-Me Backup JSON") },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 110.dp, max = 200.dp)
                    )
                    if (importPreview != null) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp)) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Validated: ${importPreview.newTreeCount} tree(s), ${importPreview.newPersonCount} people, ${importPreview.newRelationshipCount} links",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                if (importPreview.duplicatePersonNames.isNotEmpty()) {
                                    Text(
                                        text = "Duplicate check: matches existing ${importPreview.duplicatePersonNames.joinToString()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (importPreview == null) {
                    Button(enabled = rawJson.isNotBlank(), onClick = { onPreviewImportJson(rawJson) }) {
                        Text("Validate & Check Duplicates")
                    }
                } else {
                    Button(onClick = {
                        onConfirmImport()
                        showImportDialog = false
                    }) { Text("Import Now") }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onCancelImport()
                    showImportDialog = false
                }) { Text("Cancel") }
            }
        )
    }

    editingBuiltInType?.let { targetType ->
        val adaptiveMetrics = LocalAdaptiveScreenMetrics.current
        val currentSpec = connectionStyleConfig.specFor(targetType)
        var pickedStyle by remember(targetType) { mutableStateOf(currentSpec.lineStyle) }
        var pickedColor by remember(targetType) { mutableStateOf(currentSpec.colorToken) }
        AlertDialog(
            onDismissRequest = { editingBuiltInType = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = responsiveDialogModifier(),
            title = { Text("Edit ${targetType.displayLabel} Style") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = adaptiveMetrics.dialogMaxBodyHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Preview:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        ConnectionStylePreviewLine(color = Color(pickedColor.hex), lineStyle = pickedStyle)
                    }
                    Text("Line Color:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EdgeColorToken.entries.forEach { ct ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(ct.hex))
                                    .border(
                                        width = if (pickedColor == ct) 2.5.dp else 1.dp,
                                        color = if (pickedColor == ct) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { pickedColor = ct }
                            )
                        }
                    }
                    Text("Connection Form:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EdgeLineStyle.entries.forEach { ls ->
                            FilterChip(
                                selected = pickedStyle == ls,
                                onClick = { pickedStyle = ls },
                                label = { Text(ls.displayLabel) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateConnectionStyles(
                            connectionStyleConfig.withSpec(
                                targetType,
                                ConnectionStyleSpec(pickedStyle, pickedColor)
                            )
                        )
                        editingBuiltInType = null
                    }
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { editingBuiltInType = null }) { Text("Cancel") } }
        )
    }

    if (editingNonBioStyle) {
        val adaptiveMetrics = LocalAdaptiveScreenMetrics.current
        var pickedStyle by remember { mutableStateOf(connectionStyleConfig.nonBioOverrideStyle) }
        AlertDialog(
            onDismissRequest = { editingNonBioStyle = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = responsiveDialogModifier(),
            title = { Text("Step / Adoptive / Divorced Form") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = adaptiveMetrics.dialogMaxBodyHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Preview:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        ConnectionStylePreviewLine(
                            color = MaterialTheme.colorScheme.secondary,
                            lineStyle = pickedStyle
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        EdgeLineStyle.entries.forEach { ls ->
                            FilterChip(
                                selected = pickedStyle == ls,
                                onClick = { pickedStyle = ls },
                                label = { Text(ls.displayLabel) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateConnectionStyles(connectionStyleConfig.copy(nonBioOverrideStyle = pickedStyle))
                        editingNonBioStyle = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { editingNonBioStyle = false }) { Text("Cancel") } }
        )
    }

    if (showTemplateEditorDialog) {
        val existing = editingTemplate
        var tplName by remember(existing?.id) { mutableStateOf(existing?.templateName.orEmpty()) }
        var fwdLabel by remember(existing?.id) { mutableStateOf(existing?.forwardLabel.orEmpty()) }
        var invLabel by remember(existing?.id) { mutableStateOf(existing?.inverseLabel.orEmpty()) }
        var symmetric by remember(existing?.id) { mutableStateOf(existing?.symmetric ?: true) }
        var categoryTag by remember(existing?.id) { mutableStateOf(existing?.categoryTag ?: "Custom") }
        var colorToken by remember(existing?.id) { mutableStateOf(EdgeColorToken.safeValueOf(existing?.colorToken)) }
        var lineStyle by remember(existing?.id) { mutableStateOf(EdgeLineStyle.safeValueOf(existing?.lineStyle)) }

        val adaptiveMetrics = LocalAdaptiveScreenMetrics.current
        AlertDialog(
            onDismissRequest = { showTemplateEditorDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = responsiveDialogModifier(),
            title = { Text(if (existing == null) "New Connection Form" else "Edit Connection Form") },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = adaptiveMetrics.dialogMaxBodyHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = tplName,
                            onValueChange = { tplName = it },
                            label = { Text("Form Name *") },
                            placeholder = { Text("e.g. Childhood Friend, Godparent") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier.fillMaxWidth().testTag("settings_template_name_input")
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = fwdLabel,
                            onValueChange = { fwdLabel = it },
                            label = { Text("Forward Label (A → B) *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier.fillMaxWidth().testTag("settings_template_forward_input")
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Same label both directions")
                            Switch(checked = symmetric, onCheckedChange = { symmetric = it })
                        }
                        if (!symmetric) {
                            OutlinedTextField(
                                value = invLabel,
                                onValueChange = { invLabel = it },
                                label = { Text("Reverse Label (B → A)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                modifier = Modifier.fillMaxWidth().testTag("settings_template_inverse_input")
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = categoryTag,
                            onValueChange = { categoryTag = it },
                            label = { Text("Category") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Line Preview:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            ConnectionStylePreviewLine(color = Color(colorToken.hex), lineStyle = lineStyle)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EdgeColorToken.entries.forEach { ct ->
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(ct.hex))
                                        .border(
                                            width = if (colorToken == ct) 2.5.dp else 1.dp,
                                            color = if (colorToken == ct) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { colorToken = ct }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EdgeLineStyle.entries.forEach { ls ->
                                FilterChip(
                                    selected = lineStyle == ls,
                                    onClick = { lineStyle = ls },
                                    label = { Text(ls.displayLabel) }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = tplName.isNotBlank() && fwdLabel.isNotBlank(),
                    onClick = {
                        onSaveOrUpdateCustomTemplate(
                            existing,
                            tplName.trim(),
                            fwdLabel.trim(),
                            if (symmetric) fwdLabel.trim() else invLabel.trim().ifBlank { fwdLabel.trim() },
                            symmetric,
                            categoryTag.trim().ifBlank { "Custom" },
                            colorToken,
                            lineStyle
                        )
                        showTemplateEditorDialog = false
                    },
                    modifier = Modifier.testTag("settings_save_template_button")
                ) { Text("Save Form") }
            },
            dismissButton = {
                TextButton(onClick = { showTemplateEditorDialog = false }) { Text("Cancel") }
            }
        )
    }

    pendingDeleteSpace?.let { sp ->
        com.example.ui.components.ConfirmDeleteDialog(
            title = "Delete \"${sp.spaceName}\"?",
            message = "This removes this alternate space and its people, blocks, and custom links. Your primary family space stays safe.",
            confirmLabel = "Delete Space",
            confirmTestTag = "confirm_settings_delete_space_button",
            onConfirm = { onDeleteAlternateSpace(sp.id) },
            onDismiss = { pendingDeleteSpace = null }
        )
    }

    pendingDeleteTemplate?.let { tpl ->
        com.example.ui.components.ConfirmDeleteDialog(
            title = "Delete \"${tpl.templateName}\"?",
            message = "This removes this custom connection form template from your presets. Existing links already on the tree are kept.",
            confirmLabel = "Delete Form",
            confirmTestTag = "confirm_settings_delete_template_button",
            onConfirm = { onDeleteCustomTemplate(tpl.id) },
            onDismiss = { pendingDeleteTemplate = null }
        )
    }
}
