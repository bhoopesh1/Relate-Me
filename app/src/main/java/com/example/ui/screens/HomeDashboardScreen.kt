package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CoupleGroupingHelper
import com.example.domain.engine.DateFormatHelper
import com.example.domain.engine.FamilyDisplayUnit
import com.example.domain.engine.FamilyGraphLayoutHelper
import com.example.domain.engine.MilestoneEventsHelper
import com.example.domain.engine.PersonNameDisambiguator
import com.example.domain.engine.TreeConnectivityHelper
import com.example.domain.i18n.LanguageRegistry
import com.example.domain.model.FamilySpace
import com.example.domain.model.FamilyTree
import com.example.domain.model.SpaceHelper
import com.example.ui.components.FamilyBlockSummaryCard
import com.example.ui.components.OtherFamiliesPickerDialog
import com.example.ui.components.PersonSummaryCard
import com.example.ui.theme.LocalAppDateFormat
import com.example.ui.viewmodel.WorkspaceData

@Composable
fun HomeDashboardScreen(
    data: WorkspaceData,
    primaryLang: String,
    secondaryLang: String,
    includeHiddenForSelf: Boolean,
    onSwitchTree: (String) -> Unit,
    onCreateTreeClick: () -> Unit,
    onEditFamilySpaceClick: () -> Unit = {},
    onEditTreeClick: (FamilyTree) -> Unit = {},
    onSwitchReferencePerson: (String) -> Unit,
    onToggleGuestPrivacy: (Boolean) -> Unit,
    onAddRelativeClick: () -> Unit,
    onDescribeRelativeClick: () -> Unit,
    onCustomRelationClick: () -> Unit,
    onOpenDiscoverClick: () -> Unit,
    onOpenTreesClick: () -> Unit,
    onOpenPersonClick: (String) -> Unit,
    onLoadSampleFamily: () -> Unit,
    onSignInToSyncClick: () -> Unit = {},
    onOpenSpacesManager: () -> Unit = {},
    onSwitchSpace: (String) -> Unit = {},
    onCreateAlternateSpaceClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var refMenuExpanded by remember { mutableStateOf(false) }
    var splitUnitIds by remember { mutableStateOf(setOf<String>()) }
    var showOtherFamiliesDialog by remember { mutableStateOf(false) }
    val partitionedTrees = remember(data.trees, data.space.selfPersonId) {
        TreeConnectivityHelper.partitionImmediateAndOtherTrees(
            trees = data.trees,
            includeArchived = false,
            spaceSelfPersonId = data.space.selfPersonId
        )
    }
    val displayUnits = remember(data.persons, data.relationships, data.referencePerson?.id) {
        val units = CoupleGroupingHelper.buildDisplayUnits(
            persons = data.persons,
            relationships = data.relationships,
            referencePersonId = data.referencePerson?.id
        )
        val levels = FamilyGraphLayoutHelper.computeGenerationLevels(
            persons = data.persons,
            relationships = data.relationships,
            referencePersonId = data.referencePerson?.id
        )
        FamilyGraphLayoutHelper.buildOrderedGenerationRows(
            displayUnits = units,
            relationships = data.relationships,
            levels = levels
        ).flatMap { it.second }
    }
    val branchNamesByPersonId = remember(data.trees) {
        buildMap<String, MutableList<String>> {
            data.trees.forEach { tree ->
                if (!tree.archived) {
                    tree.personIds.forEach { pid ->
                        getOrPut(pid) { mutableListOf() }.add(tree.treeName)
                    }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial Header & Perspective Switcher
            item(key = "home_hero_header") {
                val heroPrimary = MaterialTheme.colorScheme.primary
                val heroSecondary = MaterialTheme.colorScheme.secondary
                val heroBrush = remember(heroPrimary, heroSecondary) {
                    Brush.linearGradient(
                        colors = listOf(
                            heroPrimary,
                            lerp(heroPrimary, heroSecondary, 0.34f)
                        )
                    )
                }
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .background(heroBrush)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = data.space.spaceName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    IconButton(
                                        onClick = onEditFamilySpaceClick,
                                        modifier = Modifier.testTag("edit_family_space_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit family information",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (data.isAlternateSpace) {
                                        "Alternate Space • Friends & Custom Blocks"
                                    } else {
                                        "Every Relationship Has a Name • ${LanguageRegistry.byCode(primaryLang).nativeName} & ${LanguageRegistry.byCode(secondaryLang).nativeName}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .testTag("home_switch_space_button")
                                        .clickable(onClick = onOpenSpacesManager)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Diversity3,
                                            contentDescription = "Switch or create alternate space",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "Spaces (${data.spaces.size.coerceAtLeast(1)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .testTag("guest_privacy_toggle")
                                        .clickable { onToggleGuestPrivacy(!includeHiddenForSelf) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (includeHiddenForSelf) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                            contentDescription = "Toggle guest visibility preview",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (includeHiddenForSelf) "Owner View" else "Guest View",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        }

                        // Reference Person Picker ("Viewing all relationships relative to:")
                        Box {
                            Surface(
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag("reference_person_selector")
                                    .clickable { refMenuExpanded = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Viewing Relationships From Perspective Of",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
                                        )
                                        Text(
                                            text = data.referencePerson?.let {
                                                PersonNameDisambiguator.displayName(it, data.displayNameByPersonId)
                                            } ?: "Select Reference Person",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                    Text(
                                        text = "Switch",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = refMenuExpanded,
                                onDismissRequest = { refMenuExpanded = false }
                            ) {
                                data.persons.forEach { person ->
                                    DropdownMenuItem(
                                        text = { Text(PersonNameDisambiguator.displayName(person, data.displayNameByPersonId)) },
                                        onClick = {
                                            refMenuExpanded = false
                                            onSwitchReferencePerson(person.id)
                                        }
                                    )
                                }
                            }
                        }

                        // Compact stats
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatPill("${data.trees.count { !it.archived }} ${if (data.isAlternateSpace) "Boards" else "Trees"}", Modifier.weight(1f))
                            StatPill("${data.persons.size} ${if (data.isAlternateSpace) "Blocks" else "Relatives"}", Modifier.weight(1f))
                            StatPill("${data.relationships.size} Links", Modifier.weight(1f))
                        }
                    }
                }
            }

            // Alternate Spaces Switcher Strip (Friends & Custom Distant Relatives)
            item(key = "home_spaces_strip") {
                val alternateSpaces = data.spaces.filter { SpaceHelper.isAlternateSpace(it) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (alternateSpaces.isEmpty()) {
                                "Alternate Spaces (Friends & Custom)"
                            } else {
                                "Alternate Spaces (${alternateSpaces.size})"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onCreateAlternateSpaceClick,
                                modifier = Modifier.testTag("home_create_alternate_space_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Space", maxLines = 1, softWrap = false)
                            }
                            if (data.spaces.size > 1) {
                                FilledTonalButton(
                                    onClick = onOpenSpacesManager,
                                    modifier = Modifier.testTag("home_manage_spaces_button"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("Switch", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    if (alternateSpaces.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_empty_alternate_space_card")
                                .clickable(onClick = onCreateAlternateSpaceClick)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Diversity3,
                                            contentDescription = "Create alternate space",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Create Separate Spaces for Friends & Distant Relatives",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Unconnected people stay as clean standalone blocks with a No Direct Connection option.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(data.spaces, key = { it.id }) { sp ->
                                val isSelected = sp.id == data.space.id
                                val isAlt = SpaceHelper.isAlternateSpace(sp)
                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .widthIn(min = 160.dp, max = 210.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .testTag("home_space_chip_${sp.id}")
                                        .clickable { onSwitchSpace(sp.id) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (isAlt) "ALTERNATE" else "FAMILY",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isAlt) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = sp.spaceName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isSelected) "Active now" else if (isAlt) "Friends & Custom Blocks" else "Main family space",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Guest Mode local banner
            if (data.isGuestMode) {
                item(key = "home_guest_banner") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Guest Mode (Saved On-Device)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "All trees & relations work offline. Sign in with Google anytime to sync & collaborate.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            FilledTonalButton(
                                onClick = onSignInToSyncClick,
                                modifier = Modifier.testTag("home_guest_signin_button")
                            ) {
                                Text("Sign In")
                            }
                        }
                    }
                }
            }

            // Sample Extended Family Onboarding Card if primary family workspace is new
            if (!data.isAlternateSpace && data.persons.size <= 2) {
                item(key = "home_sample_onboarding") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Explore a 3-Generation Multilingual Family",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Populate Paternal, Maternal & In-Law trees with Periyappa, Mama, Cross-Cousin + Brother-in-Law (multi-relation), custom mentors, events, and memories.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(
                                onClick = onLoadSampleFamily,
                                modifier = Modifier.testTag("load_sample_family_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Load Sample 3-Generation Family")
                            }
                        }
                    }
                }
            }

            // Quick Actions Grid
            item(key = "home_quick_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quick Actions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionButton(
                            icon = Icons.Filled.PersonAdd,
                            title = if (data.isAlternateSpace) "Add Block / Person" else "Add Relative",
                            subtitle = if (data.isAlternateSpace) "Standalone or linked" else "Manual profile",
                            tag = "quick_add_relative",
                            onClick = onAddRelativeClick,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionButton(
                            icon = Icons.Filled.AutoAwesome,
                            title = "Describe Relative",
                            subtitle = "AI / natural phrasing",
                            tag = "quick_describe_relative",
                            onClick = onDescribeRelativeClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionButton(
                            icon = Icons.Filled.Hub,
                            title = "Custom Relation",
                            subtitle = "Customize labels & links",
                            tag = "quick_custom_relation",
                            onClick = onCustomRelationClick,
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionButton(
                            icon = Icons.Filled.Search,
                            title = "How Related?",
                            subtitle = "Paths & calling names",
                            tag = "quick_how_related",
                            onClick = onOpenDiscoverClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Multiple Family Trees Switcher
            item(key = "home_trees_switcher") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Family Trees (${data.trees.count { !it.archived }})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onCreateTreeClick,
                                modifier = Modifier.testTag("home_create_tree_button"),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Tree", maxLines = 1, softWrap = false)
                            }
                            FilledTonalButton(
                                onClick = onOpenTreesClick,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("Explore", maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val primaryTree = partitionedTrees.primaryImmediateTree
                        val otherTrees = partitionedTrees.otherTrees
                        val hasAnyOtherTrees = otherTrees.isNotEmpty() || data.trees.any { it.id != primaryTree?.id }
                        if (primaryTree != null) {
                            item(key = primaryTree.id) {
                                TreeSwitcherCard(
                                    tree = primaryTree,
                                    isSelected = primaryTree.id == data.activeTree?.id,
                                    onClick = { onSwitchTree(primaryTree.id) },
                                    onEditClick = { onEditTreeClick(primaryTree) }
                                )
                            }
                        }
                        if (hasAnyOtherTrees) {
                            item(key = "home_other_families") {
                                val activeOther = otherTrees.firstOrNull { it.id == data.activeTree?.id }
                                OtherFamiliesSummaryCard(
                                    otherCount = otherTrees.size,
                                    activeOtherTree = activeOther,
                                    previewNames = otherTrees.take(2).joinToString(", ") { it.treeName },
                                    onClick = { showOtherFamiliesDialog = true }
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming Birthdays & Milestones snippet (sorted from today)
            item(key = "home_upcoming_milestones") {
                val dateFormat = LocalAppDateFormat.current
                val upcomingMilestones = remember(
                    data.persons,
                    data.relationships,
                    data.events,
                    data.displayNameByPersonId,
                    dateFormat
                ) {
                    MilestoneEventsHelper.buildMilestones(
                        persons = data.persons,
                        relationships = data.relationships,
                        events = data.events,
                        displayNameByPersonId = data.displayNameByPersonId,
                        dateFormat = dateFormat
                    )
                }
                if (upcomingMilestones.isNotEmpty()) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Text(
                                    text = "Upcoming Birthdays & Milestones",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            upcomingMilestones.take(4).forEach { milestone ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenPersonClick(milestone.primaryPersonId) }
                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = milestone.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val daysTag = when (val d = milestone.daysUntilNext) {
                                        0 -> " • Today"
                                        1 -> " • Tomorrow"
                                        in 2..30 -> " • In ${d}d"
                                        else -> ""
                                    }
                                    Text(
                                        text = "${DateFormatHelper.formatDate(milestone.dateText, dateFormat)}$daysTag",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Relatives with ALL relation names & calling names stacked down below
            item(key = "home_members_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Family Members (${data.persons.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "All relation names shown below",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (displayUnits.isEmpty()) {
                item(key = "home_members_empty") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No members added yet in ${data.space.spaceName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tap Add Relative above to start building your family blocks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(displayUnits, key = { it.unitId }) { unit ->
                when (unit) {
                    is FamilyDisplayUnit.Single -> {
                        val person = unit.person
                        val rels = data.relationsByPersonId[person.id].orEmpty()
                        val calling = data.callingNamesByPersonId[person.id].orEmpty()
                        val branches = branchNamesByPersonId[person.id].orEmpty()
                        PersonSummaryCard(
                            person = person,
                            relations = rels,
                            callingPairs = calling,
                            branchNames = branches,
                            displayNameByPersonId = data.displayNameByPersonId,
                            onClick = { onOpenPersonClick(person.id) }
                        )
                    }

                    is FamilyDisplayUnit.FamilyBlock -> {
                        val unitId = unit.unitId
                        FamilyBlockSummaryCard(
                            block = unit,
                            isSplit = unitId in splitUnitIds,
                            referencePersonId = data.referencePerson?.id,
                            relationsByPersonId = data.relationsByPersonId,
                            callingNamesByPersonId = data.callingNamesByPersonId,
                            branchNamesForPerson = { pid ->
                                branchNamesByPersonId[pid].orEmpty()
                            },
                            displayNameByPersonId = data.displayNameByPersonId,
                            onToggleSplit = {
                                splitUnitIds = if (unitId in splitUnitIds) {
                                    splitUnitIds - unitId
                                } else {
                                    splitUnitIds + unitId
                                }
                            },
                            onOpenPerson = onOpenPersonClick
                        )
                    }
                }
            }
        }
    }

    if (showOtherFamiliesDialog) {
        OtherFamiliesPickerDialog(
            allTrees = data.trees,
            primaryTree = partitionedTrees.primaryImmediateTree,
            activeTreeId = data.activeTree?.id,
            allPersons = data.persons,
            allRelationships = data.relationships,
            displayNameByPersonId = data.displayNameByPersonId,
            onSelectTree = onSwitchTree,
            onCreateNewTree = onCreateTreeClick,
            onEditTree = onEditTreeClick,
            onDismiss = { showOtherFamiliesDialog = false }
        )
    }
}

@Composable
private fun OtherFamiliesSummaryCard(
    otherCount: Int,
    activeOtherTree: FamilyTree?,
    previewNames: String,
    onClick: () -> Unit,
) {
    val isSelected = activeOtherTree != null
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .widthIn(min = 170.dp, max = 230.dp)
            .testTag("home_other_families_card")
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Filled.Diversity3,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "OTHERS ($otherCount)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = "Open other families",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = activeOtherTree?.treeName ?: "Other Families",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (activeOtherTree != null) {
                    "Active (${activeOtherTree.personIds.size} members) • Tap to switch"
                } else if (previewNames.isNotBlank()) {
                    previewNames
                } else {
                    "Tap to select or search"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Tap to select or search",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun StatPill(text: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun QuickActionButton(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .defaultMinSize(minHeight = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .testTag(tag)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TreeSwitcherCard(
    tree: FamilyTree,
    isSelected: Boolean,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .widthIn(min = 170.dp, max = 230.dp)
            .clip(RoundedCornerShape(16.dp))
            .testTag("tree_card_${tree.id}")
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Filled.AccountTree,
                        contentDescription = null,
                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = tree.branchCategory,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "Edit ${tree.treeName} details",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(18.dp)
                        .testTag("home_edit_tree_${tree.id}")
                        .clickable(onClick = onEditClick)
                )
            }
            Text(
                text = tree.treeName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (tree.description.isNotBlank()) {
                Text(
                    text = tree.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${tree.personIds.size} linked members",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
