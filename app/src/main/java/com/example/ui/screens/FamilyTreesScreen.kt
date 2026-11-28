package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CoupleGroupingHelper
import com.example.domain.engine.FamilyBlockKind
import com.example.domain.engine.FamilyDisplayUnit
import com.example.domain.model.BiologicalStatus
import com.example.domain.model.EdgeColorToken
import com.example.domain.model.EdgeLineStyle
import com.example.domain.model.FamilyTree
import com.example.domain.model.Gender
import com.example.domain.model.PartnershipStatus
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.domain.model.RelationshipType
import com.example.domain.model.ResolvedRelation
import com.example.domain.model.TreeViewMode
import com.example.domain.model.VisualMode
import com.example.ui.components.AvatarBadge
import com.example.ui.theme.HeritageNavy
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.SageTeal
import com.example.ui.theme.VioletPlum
import com.example.ui.theme.WarmGold
import com.example.ui.viewmodel.WorkspaceData
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyTreesScreen(
    data: WorkspaceData,
    treeViewMode: TreeViewMode,
    visualMode: VisualMode,
    onTreeViewModeChange: (TreeViewMode) -> Unit,
    onVisualModeChange: (VisualMode) -> Unit,
    onSwitchTree: (String) -> Unit,
    onOpenCreateTreeDialog: () -> Unit,
    onToggleArchiveTree: (FamilyTree) -> Unit,
    onDeleteTree: (String) -> Unit,
    onAddExistingPersonToTree: (FamilyTree, String) -> Unit,
    onMergeTrees: (FamilyTree, FamilyTree, Boolean) -> Unit,
    onConnectViaMarriage: (String, String) -> Unit,
    onShareTreeInvite: (String, String, String) -> Unit,
    onOpenPerson: (String) -> Unit,
    onAddCustomRelation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var treeSearch by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(false) }
    var showTreeActionsDialog by remember { mutableStateOf(false) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var showMarriageBridgeDialog by remember { mutableStateOf(false) }
    var showLinkExistingDialog by remember { mutableStateOf(false) }
    var showShareDialog by remember { mutableStateOf(false) }
    var highlightedPersonId by remember(data.referencePerson?.id) { mutableStateOf(data.referencePerson?.id) }

    val filteredTrees = remember(data.trees, treeSearch, showArchived) {
        data.trees.filter { tree ->
            (showArchived || !tree.archived) &&
                (treeSearch.isBlank() ||
                    tree.treeName.contains(treeSearch, ignoreCase = true) ||
                    tree.branchCategory.contains(treeSearch, ignoreCase = true))
        }
    }

    val visiblePersons = data.visiblePersonsInView
    val visibleIdSet = remember(visiblePersons) { visiblePersons.map { it.id }.toSet() }
    val visibleRels = remember(data.relationships, visibleIdSet) {
        data.relationships.filter { it.personAId in visibleIdSet && it.personBId in visibleIdSet }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Top Tree Manager Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Family Trees & Network",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = onOpenCreateTreeDialog,
                            modifier = Modifier.testTag("trees_new_button"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Tree")
                        }
                        if (data.activeTree != null) {
                            OutlinedButton(
                                onClick = { showTreeActionsDialog = true },
                                modifier = Modifier.testTag("tree_manage_actions_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Manage")
                            }
                        }
                    }
                }

                // Tree Search + Archived Filter + Branch Chips
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = treeSearch,
                        onValueChange = { treeSearch = it },
                        placeholder = { Text("Search trees...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = showArchived,
                        onClick = { showArchived = !showArchived },
                        label = { Text("Archived") }
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredTrees, key = { it.id }) { tree ->
                        FilterChip(
                            selected = tree.id == data.activeTree?.id,
                            onClick = { onSwitchTree(tree.id) },
                            label = {
                                Text(
                                    text = if (tree.archived) "${tree.treeName} (Archived)" else "${tree.treeName} (${tree.personIds.size})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                // View Scope + Visualization Toggle
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TreeViewMode.entries.forEach { mode ->
                        FilterChip(
                            selected = treeViewMode == mode,
                            onClick = { onTreeViewModeChange(mode) },
                            label = { Text(mode.displayLabel) }
                        )
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    VisualMode.entries.forEachIndexed { index, mode ->
                        SegmentedButton(
                            selected = visualMode == mode,
                            onClick = { onVisualModeChange(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index, VisualMode.entries.size),
                            icon = {
                                Icon(
                                    imageVector = if (mode == VisualMode.TRADITIONAL_TREE) Icons.Filled.AccountTree else Icons.Filled.Hub,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        ) {
                            Text(mode.displayLabel)
                        }
                    }
                }
            }
        }

        // Interactive Visualization Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
        ) {
            if (visiblePersons.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No relatives in this branch yet. Add or link a relative!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                InteractiveGraphCanvas(
                    persons = visiblePersons,
                    relationships = visibleRels,
                    referencePersonId = data.referencePerson?.id,
                    highlightedPersonId = highlightedPersonId,
                    relationsByPersonId = data.relationsByPersonId,
                    visualMode = visualMode,
                    onNodeClick = { person ->
                        highlightedPersonId = person.id
                        onOpenPerson(person.id)
                    }
                )
            }

            // Legend overlay
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot("Parent-Child", HeritageNavy)
                    LegendDot("Marriage", RoseCoral)
                    LegendDot("Custom", VioletPlum)
                }
            }

            // Quick add custom relation button on graph
            Button(
                onClick = onAddCustomRelation,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .testTag("graph_add_custom_relation")
            ) {
                Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Custom Link")
            }
        }
    }

    // Active Tree Management Dialog
    val activeTree = data.activeTree
    if (showTreeActionsDialog && activeTree != null) {
        AlertDialog(
            onDismissRequest = { showTreeActionsDialog = false },
            title = { Text("Manage \"${activeTree.treeName}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = activeTree.description.ifBlank { "Category: ${activeTree.branchCategory} • ${activeTree.personIds.size} members" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            showTreeActionsDialog = false
                            showLinkExistingDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Link, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add Existing Relative (No Duplicate)")
                    }
                    OutlinedButton(
                        onClick = {
                            showTreeActionsDialog = false
                            showMarriageBridgeDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Favorite, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Connect Branch via Marriage")
                    }
                    if (data.trees.size >= 2) {
                        OutlinedButton(
                            onClick = {
                                showTreeActionsDialog = false
                                showMergeDialog = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.CallMerge, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Merge With Another Tree")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showTreeActionsDialog = false
                            showShareDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Share Tree Invitation")
                    }
                    OutlinedButton(
                        onClick = {
                            onToggleArchiveTree(activeTree)
                            showTreeActionsDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            if (activeTree.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (activeTree.archived) "Unarchive Tree" else "Archive Tree")
                    }
                    if (data.trees.size > 1) {
                        TextButton(
                            onClick = {
                                onDeleteTree(activeTree.id)
                                showTreeActionsDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text("Delete Tree", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showTreeActionsDialog = false }) { Text("Done") }
            }
        )
    }

    if (showLinkExistingDialog && activeTree != null) {
        val candidates = data.persons.filter { it.id !in activeTree.personIds }
        AlertDialog(
            onDismissRequest = { showLinkExistingDialog = false },
            title = { Text("Link Relative to ${activeTree.treeName}") },
            text = {
                if (candidates.isEmpty()) {
                    Text("All existing relatives are already linked to this tree.")
                } else {
                    LazyColumn(modifier = Modifier.height(260.dp)) {
                        items(candidates, key = { it.id }) { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onAddExistingPersonToTree(activeTree, p.id)
                                        showLinkExistingDialog = false
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AvatarBadge(p, size = 36.dp)
                                Column {
                                    Text(p.fullName, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        data.relationsByPersonId[p.id]?.firstOrNull()?.displayTitle ?: "Relative",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLinkExistingDialog = false }) { Text("Close") } }
        )
    }

    if (showMergeDialog && activeTree != null) {
        val others = data.trees.filter { it.id != activeTree.id }
        var targetTree by remember { mutableStateOf(others.firstOrNull()) }
        var archiveAfter by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showMergeDialog = false },
            title = { Text("Merge \"${activeTree.treeName}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select the destination tree. Shared Person IDs are deduplicated automatically.")
                    others.forEach { t ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { targetTree = t }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(checked = targetTree?.id == t.id, onCheckedChange = { targetTree = t })
                            Text("${t.treeName} (${t.personIds.size} members)")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = archiveAfter, onCheckedChange = { archiveAfter = it })
                        Text("Archive \"${activeTree.treeName}\" after merge")
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = targetTree != null,
                    onClick = {
                        targetTree?.let { onMergeTrees(activeTree, it, archiveAfter) }
                        showMergeDialog = false
                    }
                ) { Text("Merge Trees") }
            },
            dismissButton = { TextButton(onClick = { showMergeDialog = false }) { Text("Cancel") } }
        )
    }

    if (showMarriageBridgeDialog && data.persons.size >= 2) {
        var personA by remember { mutableStateOf(data.persons.first()) }
        var personB by remember { mutableStateOf(data.persons.last()) }
        var expA by remember { mutableStateOf(false) }
        var expB by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showMarriageBridgeDialog = false },
            title = { Text("Connect Branches via Marriage") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Select two people from any branches to create a marriage partnership edge.", style = MaterialTheme.typography.bodySmall)
                    ExposedDropdownMenuBox(expanded = expA, onExpandedChange = { expA = it }) {
                        OutlinedTextField(
                            value = personA.fullName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Partner 1") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expA) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expA, onDismissRequest = { expA = false }) {
                            data.persons.forEach { p ->
                                DropdownMenuItem(text = { Text(p.fullName) }, onClick = { personA = p; expA = false })
                            }
                        }
                    }
                    ExposedDropdownMenuBox(expanded = expB, onExpandedChange = { expB = it }) {
                        OutlinedTextField(
                            value = personB.fullName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Partner 2") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expB) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expB, onDismissRequest = { expB = false }) {
                            data.persons.forEach { p ->
                                DropdownMenuItem(text = { Text(p.fullName) }, onClick = { personB = p; expB = false })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = personA.id != personB.id,
                    onClick = {
                        onConnectViaMarriage(personA.id, personB.id)
                        showMarriageBridgeDialog = false
                    }
                ) { Text("Connect") }
            },
            dismissButton = { TextButton(onClick = { showMarriageBridgeDialog = false }) { Text("Cancel") } }
        )
    }

    if (showShareDialog && activeTree != null) {
        var role by remember { mutableStateOf("VIEWER") }
        var email by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showShareDialog = false },
            title = { Text("Share \"${activeTree.treeName}\"") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Generate an invite code with role-based permissions:", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("VIEWER", "CONTRIBUTOR", "EDITOR").forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
                        }
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Collaborator Email (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onShareTreeInvite(activeTree.id, role, email)
                    showShareDialog = false
                }) { Text("Create Invite") }
            },
            dismissButton = { TextButton(onClick = { showShareDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(5.dp))
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun InteractiveGraphCanvas(
    persons: List<Person>,
    relationships: List<Relationship>,
    referencePersonId: String?,
    highlightedPersonId: String?,
    relationsByPersonId: Map<String, List<ResolvedRelation>>,
    visualMode: VisualMode,
    onNodeClick: (Person) -> Unit,
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    val unitPositions = remember { mutableStateMapOf<String, Offset>() }
    var splitUnitIds by remember { mutableStateOf(setOf<String>()) }

    val displayUnits = remember(persons, relationships, referencePersonId) {
        CoupleGroupingHelper.buildDisplayUnits(
            persons = persons,
            relationships = relationships,
            referencePersonId = referencePersonId
        )
    }

    val familyBlockByPersonId = remember(displayUnits) {
        buildMap {
            displayUnits.filterIsInstance<FamilyDisplayUnit.FamilyBlock>().forEach { block ->
                block.members.forEach { member -> put(member.id, block) }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val splitColGapPx = with(density) { 176.dp.toPx() }
        val splitRowGapPx = with(density) { 128.dp.toPx() }
        val mergeAboveRowPx = with(density) { 80.dp.toPx() }

        val splitLayoutsByUnitId = remember(displayUnits, splitColGapPx, splitRowGapPx, mergeAboveRowPx) {
            displayUnits.filterIsInstance<FamilyDisplayUnit.FamilyBlock>().associate { block ->
                block.unitId to computeSplitMemberOffsets(
                    block = block,
                    colGapPx = splitColGapPx,
                    rowGapPx = splitRowGapPx,
                    mergeAboveRowPx = mergeAboveRowPx
                )
            }
        }

        // Compute deterministic unit layout whenever units/mode/size change
        LaunchedEffect(displayUnits.map { it.unitId }, relationships.size, referencePersonId, visualMode, widthPx, heightPx) {
            unitPositions.clear()
            if (visualMode == VisualMode.TRADITIONAL_TREE) {
                val levels = computeGenerationLevels(persons, relationships, referencePersonId)
                val byLevel = displayUnits.groupBy { unit ->
                    when (unit) {
                        is FamilyDisplayUnit.Single -> levels[unit.person.id] ?: 0
                        is FamilyDisplayUnit.FamilyBlock -> {
                            val bLevel = unit.headPartnerB?.let { levels[it.id] }
                            val aLevel = levels[unit.headPartnerA.id] ?: 0
                            if (bLevel != null) minOf(aLevel, bLevel) else aLevel
                        }
                    }
                }.toSortedMap()
                val levelKeys = byLevel.keys.toList()
                val vGap = 240f
                val hGap = 360f
                val startY = 120f
                levelKeys.forEachIndexed { lvlIdx, lvl ->
                    val row = byLevel[lvl].orEmpty()
                    val rowWidth = (row.size - 1) * hGap
                    val startX = (widthPx / 2f) - (rowWidth / 2f)
                    row.forEachIndexed { colIdx, unit ->
                        unitPositions[unit.unitId] = Offset(
                            x = startX + colIdx * hGap,
                            y = startY + lvlIdx * vGap
                        )
                    }
                }
            } else {
                // Network Graph: reference unit at center, others distributed across concentric rings
                val cx = widthPx / 2f
                val cy = heightPx / 2f
                val centerUnit = displayUnits.firstOrNull { unit ->
                    when (unit) {
                        is FamilyDisplayUnit.Single -> unit.person.id == referencePersonId
                        is FamilyDisplayUnit.FamilyBlock -> unit.contains(referencePersonId ?: "")
                    }
                } ?: displayUnits.firstOrNull()
                val others = displayUnits.filter { it.unitId != centerUnit?.unitId }
                if (centerUnit != null) unitPositions[centerUnit.unitId] = Offset(cx, cy)
                others.forEachIndexed { idx, unit ->
                    val ring = if (idx < 6) 1 else 2
                    val countInRing = if (ring == 1) minOf(6, others.size) else maxOf(1, others.size - 6)
                    val idxInRing = if (ring == 1) idx else idx - 6
                    val radius = if (ring == 1) 290f else 490f
                    val angle = (2.0 * PI * idxInRing / countInRing) - (PI / 2.0)
                    unitPositions[unit.unitId] = Offset(
                        x = cx + (radius * cos(angle)).toFloat(),
                        y = cy + (radius * sin(angle)).toFloat()
                    )
                }
            }
            panOffset = Offset.Zero
            zoom = 0.85f
        }

        val highlightedEdgeIds = remember(highlightedPersonId, relationsByPersonId) {
            relationsByPersonId[highlightedPersonId]?.flatMap { rel -> rel.steps.map { it.relationshipId } }?.toSet() ?: emptySet()
        }

        fun screenPosForPerson(personId: String): Offset? {
            val block = familyBlockByPersonId[personId]
            return if (block != null) {
                val base = unitPositions[block.unitId] ?: return null
                val screenBase = Offset(base.x * zoom + panOffset.x, base.y * zoom + panOffset.y)
                if (block.unitId in splitUnitIds) {
                    val delta = splitLayoutsByUnitId[block.unitId]?.memberOffsets?.get(personId) ?: Offset.Zero
                    Offset(screenBase.x + delta.x, screenBase.y + delta.y)
                } else {
                    screenBase
                }
            } else {
                val base = unitPositions[personId] ?: return null
                Offset(base.x * zoom + panOffset.x, base.y * zoom + panOffset.y)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(0.45f, 2.2f)
                        panOffset += pan
                    }
                }
        ) {
            // Layer 1: Framed Family Enclosure Containers for any expanded (Split) FamilyBlocks
            displayUnits.filterIsInstance<FamilyDisplayUnit.FamilyBlock>().forEach { unit ->
                if (unit.unitId !in splitUnitIds) return@forEach
                val rawPos = unitPositions[unit.unitId] ?: Offset.Zero
                val sx = rawPos.x * zoom + panOffset.x
                val sy = rawPos.y * zoom + panOffset.y
                val splitLayout = splitLayoutsByUnitId[unit.unitId] ?: return@forEach
                val accentColor = if (unit.isMarriedUnit) RoseCoral else HeritageNavy
                val halfCardW = with(density) { 81.dp.toPx() }
                val halfCardH = with(density) { 56.dp.toPx() }
                val padX = with(density) { 18.dp.toPx() }
                val headerPadTop = with(density) { 46.dp.toPx() }
                val padBottom = with(density) { 18.dp.toPx() }

                val minX = (splitLayout.memberOffsets.values.minOfOrNull { it.x } ?: 0f) - halfCardW - padX
                val maxX = (splitLayout.memberOffsets.values.maxOfOrNull { it.x } ?: 0f) + halfCardW + padX
                val minY = (splitLayout.memberOffsets.values.minOfOrNull { it.y } ?: 0f) - halfCardH - headerPadTop
                val maxY = (splitLayout.memberOffsets.values.maxOfOrNull { it.y } ?: 0f) + halfCardH + padBottom

                val boxW = with(density) { (maxX - minX).toDp() }
                val boxH = with(density) { (maxY - minY).toDp() }
                val boxTitle = when (unit.blockKind) {
                    FamilyBlockKind.MARRIED_COUPLE -> "${unit.headPartnerA.fullName} & ${unit.headPartnerB?.fullName}"
                    FamilyBlockKind.MARRIED_NUCLEAR_FAMILY -> "${unit.headPartnerA.fullName} & ${unit.headPartnerB?.fullName} • Children (${unit.unmarriedDependents.size})"
                    FamilyBlockKind.SINGLE_PARENT_FAMILY -> "${unit.headPartnerA.fullName}'s Family • Children (${unit.unmarriedDependents.size})"
                    FamilyBlockKind.SIBLING_HOUSEHOLD -> "Siblings (${unit.members.size})"
                }

                Surface(
                    color = accentColor.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (sx + minX).roundToInt(),
                                (sy + minY).roundToInt()
                            )
                        }
                        .width(boxW)
                        .height(boxH)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = boxTitle,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .testTag("graph_merge_family_${unit.unitId}")
                                .clickable { splitUnitIds = splitUnitIds - unit.unitId }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CallMerge,
                                    contentDescription = "Merge family block",
                                    tint = accentColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Merge",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Layer 2: Designer Genealogy Connectors (Split-Family Pedigree Rails + Smooth Cubic Bezier External Curves)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val railStroke = Stroke(
                    width = 5f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )

                // 2A. Draw clean internal pedigree T-connectors inside every expanded (Split) FamilyBlock
                displayUnits.filterIsInstance<FamilyDisplayUnit.FamilyBlock>().forEach { block ->
                    if (block.unitId !in splitUnitIds) return@forEach

                    val posHeadA = screenPosForPerson(block.headPartnerA.id) ?: return@forEach
                    val posHeadB = block.headPartnerB?.let { screenPosForPerson(it.id) }

                    // Marriage bridge + central heart hub between spouses
                    if (block.isMarriedUnit && posHeadB != null) {
                        drawLine(
                            color = RoseCoral.copy(alpha = 0.85f),
                            start = posHeadA,
                            end = posHeadB,
                            strokeWidth = 6f,
                            cap = StrokeCap.Round
                        )
                        val mid = Offset((posHeadA.x + posHeadB.x) / 2f, (posHeadA.y + posHeadB.y) / 2f)
                        drawCircle(color = Color.White, radius = 12f, center = mid)
                        drawCircle(color = RoseCoral, radius = 9f, center = mid)
                        drawCircle(color = Color.White, radius = 3.5f, center = mid)
                    }

                    val deps = block.unmarriedDependents
                    if (deps.isNotEmpty()) {
                        val depPositions = deps.mapNotNull { dep -> screenPosForPerson(dep.id) }
                        if (block.blockKind == FamilyBlockKind.SIBLING_HOUSEHOLD) {
                            // Unmarried sibling household horizontal tie rail
                            val allPos = listOf(posHeadA) + depPositions
                            val minX = allPos.minOf { it.x }
                            val maxX = allPos.maxOf { it.x }
                            val railY = allPos.minOf { it.y } - 42f
                            if (maxX > minX) {
                                val sibPath = Path().apply {
                                    allPos.forEach { pt ->
                                        moveTo(pt.x, pt.y)
                                        lineTo(pt.x, railY)
                                    }
                                    moveTo(minX, railY)
                                    lineTo(maxX, railY)
                                }
                                drawPath(
                                    path = sibPath,
                                    color = WarmGold.copy(alpha = 0.85f),
                                    style = railStroke
                                )
                                allPos.forEach { pt ->
                                    drawCircle(color = WarmGold, radius = 5f, center = Offset(pt.x, railY))
                                }
                            }
                        } else if (depPositions.isNotEmpty()) {
                            // Crisp Pedigree T-Rail from parent stem (marriage midpoint or single parent) to children
                            val stemX = if (posHeadB != null) (posHeadA.x + posHeadB.x) / 2f else posHeadA.x
                            val stemY = if (posHeadB != null) (posHeadA.y + posHeadB.y) / 2f else posHeadA.y
                            val firstChildRowY = depPositions.minOf { it.y }
                            val railY = (stemY + firstChildRowY) / 2f

                            val railMinX = minOf(stemX, depPositions.minOf { it.x })
                            val railMaxX = maxOf(stemX, depPositions.maxOf { it.x })

                            val treePath = Path().apply {
                                // Stem down from parents
                                moveTo(stemX, stemY)
                                lineTo(stemX, railY)
                                // Horizontal distribution rail
                                moveTo(railMinX, railY)
                                lineTo(railMaxX, railY)
                                // Smooth vertical drop to each child (supports 1 or 2 child rows cleanly)
                                depPositions.forEach { childPt ->
                                    if (kotlin.math.abs(childPt.y - firstChildRowY) < 20f) {
                                        moveTo(childPt.x, railY)
                                        lineTo(childPt.x, childPt.y)
                                    } else {
                                        // 2nd row child: curved elbow around the first row gap
                                        val midDropY = railY + (childPt.y - railY) * 0.55f
                                        moveTo(childPt.x, railY)
                                        cubicTo(
                                            childPt.x, midDropY,
                                            childPt.x, midDropY,
                                            childPt.x, childPt.y
                                        )
                                    }
                                }
                            }
                            drawPath(
                                path = treePath,
                                color = HeritageNavy.copy(alpha = 0.85f),
                                style = railStroke
                            )
                            drawCircle(color = HeritageNavy, radius = 6f, center = Offset(stemX, railY))
                            depPositions.forEach { childPt ->
                                drawCircle(color = HeritageNavy, radius = 4.5f, center = Offset(childPt.x, railY))
                            }
                        }
                    }
                }

                // 2B. Draw external / inter-block connections (deduplicated per visual endpoint pair so parents don't stack)
                val drawnVisualPairs = mutableSetOf<String>()
                relationships.forEach { rel ->
                    val blockA = familyBlockByPersonId[rel.personAId]
                    val blockB = familyBlockByPersonId[rel.personBId]
                    // Internal edges of a FamilyBlock are either hidden (merged) or already drawn by the pedigree T-rail above
                    if (blockA != null && blockA.unitId == blockB?.unitId) {
                        if (rel.typeEnum != RelationshipType.CUSTOM) return@forEach
                    }

                    val sA = screenPosForPerson(rel.personAId) ?: return@forEach
                    val sB = screenPosForPerson(rel.personBId) ?: return@forEach
                    if (sA == sB) return@forEach

                    val unitKeyA = CoupleGroupingHelper.unitIdForPerson(rel.personAId, displayUnits, splitUnitIds)
                    val unitKeyB = CoupleGroupingHelper.unitIdForPerson(rel.personBId, displayUnits, splitUnitIds)
                    val pairKey = if (rel.typeEnum == RelationshipType.CUSTOM) {
                        "custom_${rel.id}"
                    } else {
                        "${rel.typeEnum.name}_${minOf(unitKeyA, unitKeyB)}_${maxOf(unitKeyA, unitKeyB)}"
                    }
                    if (!drawnVisualPairs.add(pairKey)) return@forEach

                    val isHighlighted = rel.id in highlightedEdgeIds
                    val baseColor = when (rel.typeEnum) {
                        RelationshipType.PARENT_CHILD -> HeritageNavy
                        RelationshipType.PARTNERSHIP -> RoseCoral
                        RelationshipType.GUARDIANSHIP -> SageTeal
                        RelationshipType.SIBLING_FALLBACK -> WarmGold
                        RelationshipType.CUSTOM -> Color(EdgeColorToken.safeValueOf(rel.customColorToken).hex)
                    }
                    val strokeColor = if (isHighlighted) baseColor else baseColor.copy(alpha = 0.68f)
                    val strokeWidth = if (isHighlighted) 6.5f else 4.2f
                    val lineStyle = if (rel.typeEnum == RelationshipType.CUSTOM) {
                        EdgeLineStyle.safeValueOf(rel.customLineStyle)
                    } else if (rel.bioEnum != BiologicalStatus.BIOLOGICAL || rel.partnershipEnum == PartnershipStatus.DIVORCED) {
                        EdgeLineStyle.DASHED
                    } else {
                        EdgeLineStyle.SOLID
                    }
                    val pathEffect = when (lineStyle) {
                        EdgeLineStyle.DASHED -> PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                        EdgeLineStyle.DOTTED -> PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f)
                        EdgeLineStyle.SOLID -> null
                    }

                    val curvePath = Path().apply {
                        moveTo(sA.x, sA.y)
                        if (visualMode == VisualMode.TRADITIONAL_TREE) {
                            val midY = (sA.y + sB.y) / 2f
                            cubicTo(sA.x, midY, sB.x, midY, sB.x, sB.y)
                        } else {
                            val midX = (sA.x + sB.x) / 2f
                            val midY = (sA.y + sB.y) / 2f
                            val dx = sB.x - sA.x
                            val dy = sB.y - sA.y
                            quadraticTo(midX - dy * 0.14f, midY + dx * 0.14f, sB.x, sB.y)
                        }
                    }
                    drawPath(
                        path = curvePath,
                        color = strokeColor,
                        style = Stroke(
                            width = strokeWidth,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = pathEffect
                        )
                    )
                }
            }

            // Render Interactive Node Cards (Single Unconnected Persons + Unified/Split Family Blocks)
            displayUnits.forEach { unit ->
                val rawPos = unitPositions[unit.unitId] ?: Offset.Zero
                val sx = rawPos.x * zoom + panOffset.x
                val sy = rawPos.y * zoom + panOffset.y

                when (unit) {
                    is FamilyDisplayUnit.Single -> {
                        val person = unit.person
                        val cardW = 156.dp
                        val cardHalfW = with(density) { (cardW / 2).toPx() }
                        val cardHalfH = with(density) { 42.dp.toPx() }

                        val rels = relationsByPersonId[person.id].orEmpty()
                        val primaryTitle = if (person.id == referencePersonId) "Self (Reference)"
                        else if (rels.size > 1) "${rels.first().displayTitle} (+${rels.size - 1})"
                        else rels.firstOrNull()?.displayTitle ?: "Relative"

                        val isRef = person.id == referencePersonId
                        val isHighlighted = person.id == highlightedPersonId

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isRef) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                width = if (isRef || isHighlighted) 2.dp else 1.dp,
                                color = if (isRef) MaterialTheme.colorScheme.primary else if (isHighlighted) WarmGold else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .offset { IntOffset((sx - cardHalfW).roundToInt(), (sy - cardHalfH).roundToInt()) }
                                .width(cardW)
                                .testTag("graph_node_${person.id}")
                                .pointerInput(unit.unitId, visualMode) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        val current = unitPositions[unit.unitId] ?: Offset.Zero
                                        unitPositions[unit.unitId] = current + (dragAmount / zoom)
                                    }
                                }
                                .clickable { onNodeClick(person) }
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AvatarBadge(person = person, size = 34.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = person.fullName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = primaryTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rels.size > 1) WarmGold else MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    is FamilyDisplayUnit.FamilyBlock -> {
                        val unitId = unit.unitId
                        val isSplit = unitId in splitUnitIds
                        val containsRef = unit.contains(referencePersonId ?: "")
                        val containsHighlighted = unit.contains(highlightedPersonId ?: "")
                        val accentColor = if (unit.isMarriedUnit) RoseCoral else HeritageNavy

                        if (!isSplit) {
                            // ONE SINGLE UNIFIED FAMILY BLOCK
                            val blockW = 240.dp
                            val blockHalfW = with(density) { (blockW / 2).toPx() }
                            val blockHalfH = with(density) { 48.dp.toPx() }
                            val headA = unit.headPartnerA
                            val headB = unit.headPartnerB
                            val deps = unit.unmarriedDependents
                            val visibleAvatars = unit.members.take(3)
                            val extraCount = (unit.members.size - visibleAvatars.size).coerceAtLeast(0)

                            val headerText = if (headB != null) {
                                val base = "${headA.fullName} & ${headB.fullName}"
                                if (deps.isNotEmpty()) "$base (+${deps.size})" else base
                            } else {
                                "${headA.fullName}'s Family"
                            }

                            val subLabel = if (headB != null) {
                                val labelA = if (headA.id == referencePersonId) "Self"
                                else relationsByPersonId[headA.id]?.firstOrNull()?.displayTitle ?: "Partner"
                                val labelB = if (headB.id == referencePersonId) "Self"
                                else relationsByPersonId[headB.id]?.firstOrNull()?.displayTitle ?: "Spouse"
                                if (deps.isNotEmpty()) "$labelA & $labelB • ${deps.size} unmarried"
                                else "$labelA & $labelB"
                            } else {
                                "Family • ${unit.members.size} unmarried"
                            }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (containsRef) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    width = if (containsRef || containsHighlighted) 2.dp else 1.5.dp,
                                    color = if (containsRef) MaterialTheme.colorScheme.primary else accentColor
                                ),
                                modifier = Modifier
                                    .offset { IntOffset((sx - blockHalfW).roundToInt(), (sy - blockHalfH).roundToInt()) }
                                    .width(blockW)
                                    .testTag("graph_family_node_$unitId")
                                    .pointerInput(unitId, visualMode) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val current = unitPositions[unitId] ?: Offset.Zero
                                            unitPositions[unitId] = current + (dragAmount / zoom)
                                        }
                                    }
                                    .clickable {
                                        splitUnitIds = splitUnitIds + unitId
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val avatarStripW = when (visibleAvatars.size) {
                                        1 -> 34.dp
                                        2 -> 52.dp
                                        else -> if (extraCount > 0) 80.dp else 68.dp
                                    }
                                    Box(modifier = Modifier.width(avatarStripW), contentAlignment = Alignment.CenterStart) {
                                        visibleAvatars.forEachIndexed { idx, member ->
                                            AvatarBadge(
                                                person = member,
                                                size = 30.dp,
                                                modifier = Modifier
                                                    .offset(x = (idx * 17).dp)
                                                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                            )
                                        }
                                        if (extraCount > 0) {
                                            Surface(
                                                color = accentColor,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .offset(x = (visibleAvatars.size * 17).dp)
                                                    .size(22.dp)
                                                    .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "+$extraCount",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = headerText,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = subLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentColor,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.OpenInFull,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = "Tap to split (${unit.members.size})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // SPLIT VIEW: Expand ALL members of this FamilyBlock inside the Layer-1 enclosure
                            val splitLayout = splitLayoutsByUnitId[unitId]
                            val splitCardW = 162.dp
                            val splitHalfW = with(density) { (splitCardW / 2).toPx() }
                            val splitHalfH = with(density) { 56.dp.toPx() }

                            unit.members.forEach { member ->
                                val relOffset = splitLayout?.memberOffsets?.get(member.id) ?: Offset.Zero
                                SplitGraphPersonCard(
                                    person = member,
                                    isReference = member.id == referencePersonId,
                                    accentColor = accentColor,
                                    relations = relationsByPersonId[member.id].orEmpty(),
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (sx + relOffset.x - splitHalfW).roundToInt(),
                                                (sy + relOffset.y - splitHalfH).roundToInt()
                                            )
                                        }
                                        .width(splitCardW)
                                        .testTag("graph_split_member_${unitId}_${member.id}")
                                        .pointerInput(unitId, visualMode) {
                                            detectDragGestures { change, dragAmount ->
                                                change.consume()
                                                val current = unitPositions[unitId] ?: Offset.Zero
                                                unitPositions[unitId] = current + (dragAmount / zoom)
                                            }
                                        }
                                        .clickable { onNodeClick(member) }
                                )
                            }
                        }
                    }
                }
            }

            // Zoom Controls
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            ) {
                Row {
                    IconButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(2.2f) }) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in")
                    }
                    IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.45f) }) {
                        Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out")
                    }
                    IconButton(onClick = { zoom = 0.9f; panOffset = Offset.Zero }) {
                        Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Reset graph view")
                    }
                }
            }
        }
    }
}

private data class SplitBlockLayout(
    val memberOffsets: Map<String, Offset>,
    val mergePillOffsetY: Float,
)

private fun computeSplitMemberOffsets(
    block: FamilyDisplayUnit.FamilyBlock,
    colGapPx: Float,
    rowGapPx: Float,
    mergeAboveRowPx: Float,
): SplitBlockLayout {
    val rows: List<List<Person>> = if (block.isMarriedUnit && block.headPartnerB != null) {
        val heads = listOf(block.headPartnerA, block.headPartnerB)
        if (block.unmarriedDependents.isEmpty()) {
            listOf(heads)
        } else {
            val childCols = if (block.unmarriedDependents.size >= 3) 3 else 2
            listOf(heads) + block.unmarriedDependents.chunked(childCols)
        }
    } else {
        val cols = if (block.members.size <= 3) block.members.size.coerceAtLeast(1) else 2
        block.members.chunked(cols)
    }

    val offsets = mutableMapOf<String, Offset>()
    val firstRowY = -((rows.size - 1) * rowGapPx) / 2f
    rows.forEachIndexed { rowIdx, rowMembers ->
        val y = firstRowY + rowIdx * rowGapPx
        val startX = -((rowMembers.size - 1) * colGapPx) / 2f
        rowMembers.forEachIndexed { colIdx, person ->
            offsets[person.id] = Offset(startX + colIdx * colGapPx, y)
        }
    }
    return SplitBlockLayout(
        memberOffsets = offsets,
        mergePillOffsetY = firstRowY - mergeAboveRowPx
    )
}

@Composable
private fun SplitGraphPersonCard(
    person: Person,
    isReference: Boolean,
    accentColor: Color,
    relations: List<ResolvedRelation>,
    modifier: Modifier = Modifier,
) {
    val primaryRel = if (isReference) "Self (Reference)"
    else if (relations.size > 1) "${relations.first().displayTitle} (+${relations.size - 1})"
    else relations.firstOrNull()?.displayTitle ?: "Relative"

    val detailsLine = listOfNotNull(
        person.genderEnum.displayLabel.takeIf { person.genderEnum != Gender.UNKNOWN },
        person.birthDate.takeIf { it.isNotBlank() }?.let { "b. ${it.take(4)}" },
        person.city.takeIf { it.isNotBlank() },
        person.occupation.takeIf { it.isNotBlank() }
    ).joinToString(" • ").ifBlank { if (person.living) "Living" else "Remembered" }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isReference) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.5.dp, if (isReference) MaterialTheme.colorScheme.primary else accentColor.copy(alpha = 0.75f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AvatarBadge(person = person, size = 30.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = person.fullName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = primaryRel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (relations.size > 1) WarmGold else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = detailsLine,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Tap for full profile →",
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private fun computeGenerationLevels(
    persons: List<Person>,
    relationships: List<Relationship>,
    referencePersonId: String?,
): Map<String, Int> {
    val levels = mutableMapOf<String, Int>()
    val startId = referencePersonId ?: persons.firstOrNull()?.id ?: return levels
    levels[startId] = 0
    val queue = ArrayDeque<String>().apply { add(startId) }
    while (queue.isNotEmpty()) {
        val curr = queue.removeFirst()
        val lvl = levels[curr] ?: 0
        relationships.forEach { rel ->
            when (rel.typeEnum) {
                RelationshipType.PARENT_CHILD -> {
                    if (rel.personAId == curr && rel.personBId !in levels) {
                        levels[rel.personBId] = lvl + 1
                        queue.add(rel.personBId)
                    } else if (rel.personBId == curr && rel.personAId !in levels) {
                        levels[rel.personAId] = lvl - 1
                        queue.add(rel.personAId)
                    }
                }
                RelationshipType.PARTNERSHIP, RelationshipType.SIBLING_FALLBACK, RelationshipType.CUSTOM, RelationshipType.GUARDIANSHIP -> {
                    if (rel.personAId == curr && rel.personBId !in levels) {
                        levels[rel.personBId] = lvl
                        queue.add(rel.personBId)
                    } else if (rel.personBId == curr && rel.personAId !in levels) {
                        levels[rel.personAId] = lvl
                        queue.add(rel.personAId)
                    }
                }
            }
        }
    }
    persons.forEach { if (it.id !in levels) levels[it.id] = 0 }
    return levels
}
