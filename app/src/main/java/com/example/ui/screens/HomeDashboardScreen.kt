package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CoupleGroupingHelper
import com.example.domain.engine.FamilyDisplayUnit
import com.example.domain.engine.PersonNameDisambiguator
import com.example.domain.i18n.LanguageRegistry
import com.example.domain.model.FamilyTree
import com.example.ui.components.FamilyBlockSummaryCard
import com.example.ui.components.PersonSummaryCard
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
    modifier: Modifier = Modifier,
) {
    var refMenuExpanded by remember { mutableStateOf(false) }
    var splitUnitIds by remember { mutableStateOf(setOf<String>()) }
    val displayUnits = remember(data.persons, data.relationships, data.referencePerson?.id) {
        CoupleGroupingHelper.buildDisplayUnits(
            persons = data.persons,
            relationships = data.relationships,
            referencePersonId = data.referencePerson?.id
        )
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
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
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
                                    text = "Every Relationship Has a Name • ${LanguageRegistry.byCode(primaryLang).nativeName} & ${LanguageRegistry.byCode(secondaryLang).nativeName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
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

                        // Reference Person Picker ("Viewing all relationships relative to:")
                        Box {
                            Surface(
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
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
                            StatPill("${data.trees.count { !it.archived }} Trees", Modifier.weight(1f))
                            StatPill("${data.persons.size} Relatives", Modifier.weight(1f))
                            StatPill("${data.relationships.size} Links", Modifier.weight(1f))
                        }
                    }
                }
            }

            // Guest Mode local banner
            if (data.isGuestMode) {
                item {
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

            // Sample Extended Family Onboarding Card if workspace is new
            if (data.persons.size <= 2) {
                item {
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
            item {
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
                            title = "Add Relative",
                            subtitle = "Manual profile",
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
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Family Trees (${data.trees.count { !it.archived }})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = onCreateTreeClick,
                                modifier = Modifier.testTag("home_create_tree_button"),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("New Tree")
                            }
                            FilledTonalButton(
                                onClick = onOpenTreesClick,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Explore")
                            }
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(data.trees.filter { !it.archived }, key = { it.id }) { tree ->
                            TreeSwitcherCard(
                                tree = tree,
                                isSelected = tree.id == data.activeTree?.id,
                                onClick = { onSwitchTree(tree.id) },
                                onEditClick = { onEditTreeClick(tree) }
                            )
                        }
                    }
                }
            }

            // Upcoming Events snippet
            if (data.events.isNotEmpty()) {
                item {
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
                                    text = "Upcoming Family Milestones",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            data.events.take(3).forEach { evt ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = evt.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = evt.eventDate,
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Family Members (${data.persons.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "All relation names shown below",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(displayUnits, key = { it.unitId }) { unit ->
                when (unit) {
                    is FamilyDisplayUnit.Single -> {
                        val person = unit.person
                        val rels = data.relationsByPersonId[person.id].orEmpty()
                        val calling = data.callingNamesByPersonId[person.id].orEmpty()
                        val branches = data.trees.filter { !it.archived && person.id in it.personIds }.map { it.treeName }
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
                                data.trees.filter { !it.archived && pid in it.personIds }.map { it.treeName }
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
            .width(220.dp)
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
