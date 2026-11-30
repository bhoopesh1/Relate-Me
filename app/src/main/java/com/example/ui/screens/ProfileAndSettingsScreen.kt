package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BackupImportPreview
import com.example.domain.i18n.KinshipTerminologyCatalog
import com.example.domain.i18n.LanguageRegistry
import com.example.domain.model.SpaceHelper
import com.example.domain.model.ThemeMode
import com.example.ui.viewmodel.WorkspaceData

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileAndSettingsScreen(
    data: WorkspaceData,
    primaryLang: String,
    secondaryLang: String,
    comparisonLangs: List<String>,
    regionCode: String,
    themeMode: ThemeMode,
    rtlPreviewEnabled: Boolean,
    exportJsonOutput: String?,
    importPreview: BackupImportPreview?,
    lastInviteSecret: String?,
    onUpdateLanguages: (String, String, List<String>, String) -> Unit,
    onUpdateTheme: (ThemeMode, Boolean) -> Unit,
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
                                            onClick = { onDeleteAlternateSpace(sp.id) },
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

            // Theme & RTL Settings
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Appearance & RTL Layout", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = themeMode == mode,
                                    onClick = { onUpdateTheme(mode, rtlPreviewEnabled) },
                                    label = { Text(mode.displayLabel) }
                                )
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
                                onCheckedChange = { onUpdateTheme(themeMode, it) },
                                modifier = Modifier.testTag("rtl_preview_switch")
                            )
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
        val selected = remember { mutableStateListOf<String>().apply { addAll(comparisonLangs) } }
        AlertDialog(
            onDismissRequest = { showComparisonDialog = false },
            title = { Text("Comparison Languages") },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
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
        AlertDialog(
            onDismissRequest = onClearExportJson,
            title = { Text("Relate-Me Backup JSON") },
            text = {
                OutlinedTextField(
                    value = exportJsonOutput,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth().height(260.dp)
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
        var rawJson by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = {
                onCancelImport()
                showImportDialog = false
            },
            title = { Text("Import Family Backup JSON") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rawJson,
                        onValueChange = { rawJson = it },
                        label = { Text("Paste Relate-Me Backup JSON") },
                        modifier = Modifier.fillMaxWidth().height(180.dp)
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
}
