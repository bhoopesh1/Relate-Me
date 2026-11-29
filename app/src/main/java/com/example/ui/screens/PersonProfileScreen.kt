package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.CoupleGroupingHelper
import com.example.domain.engine.PersonNameDisambiguator
import com.example.domain.model.BiologicalStatus
import com.example.domain.model.DeletionImpactPreview
import com.example.domain.model.FamilyTree
import com.example.domain.model.Gender
import com.example.domain.model.PartnershipStatus
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.domain.model.RelationshipType
import com.example.ui.components.AvatarBadge
import com.example.ui.components.RelationNameStackBlock
import com.example.ui.theme.DeceasedAccent
import com.example.ui.theme.DeceasedContainer
import com.example.ui.theme.DeceasedSurface
import com.example.ui.theme.LivingAccent
import com.example.ui.theme.LivingContainer
import com.example.ui.theme.LivingSurface
import com.example.ui.viewmodel.WorkspaceData

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PersonProfileScreen(
    person: Person,
    data: WorkspaceData,
    onBack: () -> Unit,
    onEditPerson: (Person) -> Unit,
    onSetAsReference: (String) -> Unit,
    onAddAnotherRelation: (String) -> Unit,
    onAddDirectRelative: (targetPersonId: String, defaultRole: String) -> Unit = { _, _ -> },
    onUpdateBirthOrderRank: (Person, Long) -> Unit = { _, _ -> },
    onCreateNewFamilyTreeForPerson: (Person) -> Unit = {},
    onEditTreeDetails: (FamilyTree) -> Unit = {},
    onViewPersonTree: (treeId: String?, personId: String) -> Unit = { _, _ -> },
    onOpenPerson: (String) -> Unit = {},
    onEditRelationship: (Relationship) -> Unit = {},
    onDeleteRelationship: (String) -> Unit,
    onLinkToTree: (FamilyTree, String) -> Unit,
    onPreviewDeletion: (String) -> DeletionImpactPreview?,
    onConfirmDeletePerson: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var deletionPreview by remember { mutableStateOf<DeletionImpactPreview?>(null) }
    var showLinkTreeDialog by remember { mutableStateOf(false) }
    var showEditChildOrderDialog by remember { mutableStateOf(false) }

    val relations = data.relationsByPersonId[person.id].orEmpty()
    val callingPairs = data.callingNamesByPersonId[person.id].orEmpty()
    val privateContact = data.privateContacts.firstOrNull { it.personId == person.id }
    val memberTrees = data.trees.filter { person.id in it.personIds }
    val unlinkedTrees = data.trees.filter { !it.archived && person.id !in it.personIds }
    val directEdges = data.relationships.filter { it.personAId == person.id || it.personBId == person.id }
    val personMap = remember(data.persons) { data.persons.associateBy { it.id } }
    val linkedMemories = data.memories.filter { person.id in it.linkedPersonIds }
    val linkedEvents = data.events.filter { it.personId == person.id }

    val personDisplayName = PersonNameDisambiguator.displayName(person, data.displayNameByPersonId)
    val refDisplayName = data.referencePerson?.let {
        PersonNameDisambiguator.displayName(it, data.displayNameByPersonId)
    } ?: "You"

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(personDisplayName, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEditPerson(person) }, modifier = Modifier.testTag("profile_edit_button")) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit relative")
                    }
                    IconButton(
                        onClick = { deletionPreview = onPreviewDeletion(person.id) },
                        modifier = Modifier.testTag("profile_delete_button")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete relative", tint = MaterialTheme.colorScheme.error)
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Profile Card
                item {
                    val heroContainer = if (person.living) LivingSurface else DeceasedSurface
                    val heroBorder = if (person.living) LivingAccent.copy(alpha = 0.55f) else DeceasedAccent.copy(alpha = 0.55f)
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = heroContainer),
                        border = BorderStroke(1.2.dp, heroBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                AvatarBadge(person = person, size = 68.dp)
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = personDisplayName,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (person.birthOrderRank > 0L) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("profile_birth_order_badge")
                                            ) {
                                                Text(
                                                    text = "#${person.birthOrderRank}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (person.nickname.isNotBlank()) {
                                        Text(
                                            text = "Known as \"${person.nickname}\"",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    val statusParts = listOfNotNull(
                                        person.genderEnum.displayLabel,
                                        CoupleGroupingHelper.formatOrdinalChildOrder(person.birthOrderRank).takeIf { it.isNotBlank() }
                                            ?: person.birthOrderEnum.takeIf { it.name != "UNKNOWN" }?.let { "${it.displayLabel} sibling order" }
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (statusParts.isNotEmpty()) {
                                            Text(
                                                text = statusParts.joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            color = if (person.living) LivingContainer else DeceasedContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (person.living) "Alive" else "Deceased",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (person.living) LivingAccent else DeceasedAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val bioFacts = listOfNotNull(
                                person.birthDate.takeIf { it.isNotBlank() }?.let { "Born: $it" },
                                person.deathDate.takeIf { it.isNotBlank() }?.let { "Passed: $it" },
                                listOf(person.city, person.country).filter { it.isNotBlank() }.joinToString(", ").takeIf { it.isNotBlank() }?.let { "Location: $it" },
                                person.occupation.takeIf { it.isNotBlank() }?.let { "Role: $it" }
                            )
                            if (bioFacts.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    bioFacts.forEach { fact ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = fact,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (person.notes.isNotBlank()) {
                                Text(text = person.notes, style = MaterialTheme.typography.bodyMedium)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (data.referencePerson?.id != person.id) {
                                    OutlinedButton(
                                        onClick = { onSetAsReference(person.id) },
                                        modifier = Modifier.testTag("set_reference_person_button")
                                    ) {
                                        Icon(Icons.Filled.PersonPin, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("View Family as ${person.fullName.substringBefore(" ")}")
                                    }
                                }
                            }
                        }
                    }
                }

                // Dedicated Child Birth Order Card (view & separately edit child's birth order number)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.testTag("profile_child_order_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = if (person.birthOrderRank > 0L) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = if (person.birthOrderRank > 0L) "#${person.birthOrderRank}" else "--",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (person.birthOrderRank > 0L) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("profile_child_order_number_text")
                                    )
                                }
                                Column {
                                    Text(
                                        text = "Child Birth Order",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (person.birthOrderRank > 0L) {
                                            "${CoupleGroupingHelper.formatOrdinalChildOrder(person.birthOrderRank)} in family"
                                        } else {
                                            "Order number not assigned"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showEditChildOrderDialog = true },
                                modifier = Modifier.testTag("profile_edit_child_order_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Order")
                            }
                        }
                    }
                }

                // Direct Add Relative Card (add Child, Parent, Spouse, Sibling directly from this profile)
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Add Relative for $personDisplayName",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Create a new profile directly linked to ${person.fullName.substringBefore(" ")} and add them to your tree.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onAddDirectRelative(person.id, "CHILD_OF") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_add_relative_button")
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Add New Relative")
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    Triple("CHILD_OF", "+ Child", "profile_quick_add_child"),
                                    Triple("PARENT_OF", "+ Parent", "profile_quick_add_parent"),
                                    Triple("SPOUSE_OF", "+ Spouse", "profile_quick_add_spouse"),
                                    Triple("SIBLING_OF", "+ Sibling", "profile_quick_add_sibling")
                                ).forEach { (roleCode, label, tag) ->
                                    AssistChip(
                                        onClick = { onAddDirectRelative(person.id, roleCode) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag(tag)
                                    )
                                }
                            }
                        }
                    }
                }

                // ALL Active Relationship Names & Calling Names (Stacked Down Below)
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Relationship Names to $refDisplayName",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Every valid blood, marriage & custom link stacked below",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            RelationNameStackBlock(
                                relations = relations,
                                callingPairs = callingPairs,
                                compact = false
                            )

                            OutlinedButton(
                                onClick = { onAddAnotherRelation(person.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_add_another_relation_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Another / Custom Relation")
                            }
                        }
                    }
                }

                // Tree Memberships (Zero-Duplicate Multi-Tree + Create New & View Tree Actions)
                item {
                    val preferredPersonTree = memberTrees.firstOrNull {
                        it.referencePersonId == person.id || it.treeName.contains(person.fullName, ignoreCase = true)
                    } ?: memberTrees.firstOrNull()

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Family Trees & Branches (${memberTrees.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (unlinkedTrees.isNotEmpty()) {
                                    AssistChip(
                                        onClick = { showLinkTreeDialog = true },
                                        label = { Text("Link to Tree") },
                                        leadingIcon = { Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                        modifier = Modifier.testTag("profile_link_existing_tree_button")
                                    )
                                }
                            }
                            if (memberTrees.isEmpty()) {
                                Text("Not attached to a named branch yet.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    memberTrees.forEach { t ->
                                        AssistChip(
                                            onClick = { onViewPersonTree(t.id, person.id) },
                                            label = { Text(t.treeName) },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Filled.AccountTree,
                                                    contentDescription = "Open ${t.treeName}",
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            },
                                            modifier = Modifier.testTag("profile_tree_chip_${t.id}")
                                        )
                                    }
                                }
                                val treesWithDesc = memberTrees.filter { it.description.isNotBlank() }
                                if (treesWithDesc.isNotEmpty()) {
                                    treesWithDesc.forEach { t ->
                                        Text(
                                            text = "${t.treeName}: ${t.description}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                preferredPersonTree?.let { targetTree ->
                                    TextButton(
                                        onClick = { onEditTreeDetails(targetTree) },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                        modifier = Modifier.testTag("profile_edit_tree_info_button")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (targetTree.description.isBlank()) {
                                                "Add Description to \"${targetTree.treeName}\""
                                            } else {
                                                "Edit \"${targetTree.treeName}\" Info"
                                            }
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onCreateNewFamilyTreeForPerson(person) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_create_family_tree_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("New Family Tree", maxLines = 1)
                                }
                                Button(
                                    onClick = { onViewPersonTree(preferredPersonTree?.id, person.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_view_family_tree_button")
                                ) {
                                    Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("View Family Tree", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Direct Stored Connections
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Direct Connections (${directEdges.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                AssistChip(
                                    onClick = { onAddDirectRelative(person.id, "CHILD_OF") },
                                    label = { Text("Add Relative") },
                                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    modifier = Modifier.testTag("profile_connections_add_relative_button")
                                )
                            }
                            if (directEdges.isEmpty()) {
                                Text("No direct stored links yet. Use Add Relative above to create and connect family members.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                directEdges.forEach { rel ->
                                    val otherId = if (rel.personAId == person.id) rel.personBId else rel.personAId
                                    val otherPerson = personMap[otherId]
                                    val otherName = otherPerson?.let {
                                        PersonNameDisambiguator.displayName(it, data.displayNameByPersonId)
                                    } ?: "Relative"
                                    val otherGender = otherPerson?.genderEnum ?: Gender.UNKNOWN
                                    val bioPrefix = when (rel.bioEnum) {
                                        BiologicalStatus.ADOPTIVE -> "Adoptive "
                                        BiologicalStatus.STEP -> "Step-"
                                        BiologicalStatus.FOSTER -> "Foster "
                                        else -> ""
                                    }
                                    val baseLabel = when (rel.typeEnum) {
                                        RelationshipType.PARENT_CHILD -> {
                                            if (rel.personAId == person.id) {
                                                // otherPerson is child
                                                bioPrefix + when (otherGender) {
                                                    Gender.MALE -> "Son"
                                                    Gender.FEMALE -> "Daughter"
                                                    else -> "Child"
                                                }
                                            } else {
                                                // otherPerson is parent
                                                bioPrefix + when (otherGender) {
                                                    Gender.MALE -> "Father"
                                                    Gender.FEMALE -> "Mother"
                                                    else -> "Parent"
                                                }
                                            }
                                        }
                                        RelationshipType.PARTNERSHIP -> {
                                            val pPrefix = when (rel.partnershipEnum) {
                                                PartnershipStatus.DIVORCED -> "Former "
                                                PartnershipStatus.SEPARATED -> "Separated "
                                                PartnershipStatus.WIDOWED -> "Late "
                                                else -> ""
                                            }
                                            pPrefix + when (otherGender) {
                                                Gender.MALE -> "Husband"
                                                Gender.FEMALE -> "Wife"
                                                else -> "Spouse"
                                            }
                                        }
                                        RelationshipType.SIBLING_FALLBACK -> {
                                            val sMod = if (rel.bioEnum == BiologicalStatus.STEP) "Step-" else ""
                                            sMod + when (otherGender) {
                                                Gender.MALE -> "Brother"
                                                Gender.FEMALE -> "Sister"
                                                else -> "Sibling"
                                            }
                                        }
                                        RelationshipType.GUARDIANSHIP -> {
                                            if (rel.personAId == person.id) {
                                                when (otherGender) {
                                                    Gender.MALE -> "Male Ward"
                                                    Gender.FEMALE -> "Female Ward"
                                                    else -> "Ward"
                                                }
                                            } else {
                                                when (otherGender) {
                                                    Gender.MALE -> "Male Guardian"
                                                    Gender.FEMALE -> "Female Guardian"
                                                    else -> "Guardian"
                                                }
                                            }
                                        }
                                        RelationshipType.CUSTOM -> {
                                            val rawLabel = if (rel.personAId == person.id) {
                                                rel.customForwardLabel
                                            } else {
                                                rel.customInverseLabel.ifBlank { rel.customForwardLabel }
                                            }
                                            rawLabel.ifBlank { "Custom Relation" }
                                        }
                                    }
                                    val statusParts = buildList {
                                        add(baseLabel)
                                        if (rel.typeEnum == RelationshipType.PARTNERSHIP && rel.partnershipEnum != PartnershipStatus.NONE) {
                                            add(rel.partnershipEnum.displayLabel)
                                        }
                                        if (rel.typeEnum != RelationshipType.CUSTOM && rel.bioEnum != BiologicalStatus.BIOLOGICAL) {
                                            add(rel.bioEnum.displayLabel)
                                        }
                                        if (rel.startDate.isNotBlank()) add("Since ${rel.startDate}")
                                        if (rel.endDate.isNotBlank()) add("Ended ${rel.endDate}")
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenPerson(otherId) }
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(otherName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                text = statusParts.joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (rel.notes.isNotBlank()) {
                                                Text(
                                                    text = rel.notes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onEditRelationship(rel) },
                                                modifier = Modifier.testTag("profile_edit_relation_${rel.id}")
                                            ) {
                                                Icon(
                                                    Icons.Filled.Edit,
                                                    contentDescription = "Edit relation status & details",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            IconButton(onClick = { onDeleteRelationship(rel.id) }) {
                                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove link", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Owner-only Private Contact Card
                if (privateContact != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Private Contact (Owner-Only)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                                if (privateContact.phone.isNotBlank()) Text("Phone: ${privateContact.phone}", style = MaterialTheme.typography.bodyMedium)
                                if (privateContact.email.isNotBlank()) Text("Email: ${privateContact.email}", style = MaterialTheme.typography.bodyMedium)
                                if (privateContact.privateNotes.isNotBlank()) Text("Private Notes: ${privateContact.privateNotes}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // Linked Events & Memories
                if (linkedEvents.isNotEmpty() || linkedMemories.isNotEmpty()) {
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
                                Text("Events & Memories", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                linkedEvents.forEach { evt ->
                                    Text("• ${evt.title} (${evt.eventDate})", style = MaterialTheme.typography.bodyMedium)
                                }
                                linkedMemories.forEach { mem ->
                                    Text("• ${mem.title} (${mem.memoryType})", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLinkTreeDialog) {
        AlertDialog(
            onDismissRequest = { showLinkTreeDialog = false },
            title = { Text("Link $personDisplayName to Tree") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    unlinkedTrees.forEach { tree ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onLinkToTree(tree, person.id)
                                    showLinkTreeDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(tree.treeName, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLinkTreeDialog = false }) { Text("Close") } }
        )
    }

    if (showEditChildOrderDialog) {
        var draftRank by remember(person.id, person.birthOrderRank) {
            mutableLongStateOf(person.birthOrderRank)
        }
        val siblingPeers = remember(person.id, data.persons, data.relationships) {
            val parentIds = data.relationships
                .filter { it.typeEnum == RelationshipType.PARENT_CHILD && it.personBId == person.id }
                .map { it.personAId }
                .toSet()
            val peerIds = if (parentIds.isNotEmpty()) {
                data.relationships
                    .filter { it.typeEnum == RelationshipType.PARENT_CHILD && it.personAId in parentIds }
                    .map { it.personBId }
                    .toSet()
            } else emptySet()
            data.persons
                .filter { it.id in peerIds && it.id != person.id }
                .sortedWith(compareBy({ if (it.birthOrderRank > 0L) 0 else 1 }, { it.birthOrderRank }, { it.fullName }))
        }

        AlertDialog(
            onDismissRequest = { showEditChildOrderDialog = false },
            title = { Text("Edit Child Order • $personDisplayName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Choose this child's birth order number (#1 = 1st child, #2 = 2nd child, etc.).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = draftRank == 0L,
                            onClick = { draftRank = 0L },
                            label = { Text("None") },
                            modifier = Modifier.testTag("edit_order_chip_none")
                        )
                        (1L..6L).forEach { r ->
                            FilterChip(
                                selected = draftRank == r,
                                onClick = { draftRank = r },
                                label = { Text("#$r") },
                                modifier = Modifier.testTag("edit_order_chip_$r")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            enabled = draftRank > 0L,
                            onClick = { draftRank = (draftRank - 1L).coerceAtLeast(0L) },
                            modifier = Modifier.testTag("edit_order_dec_button")
                        ) { Text("-") }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (draftRank > 0L) {
                                    "#$draftRank • ${CoupleGroupingHelper.formatOrdinalChildOrder(draftRank)}"
                                } else {
                                    "Not assigned"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                        OutlinedButton(
                            enabled = draftRank < 99L,
                            onClick = { draftRank = (draftRank + 1L).coerceAtMost(99L) },
                            modifier = Modifier.testTag("edit_order_inc_button")
                        ) { Text("+") }
                    }
                    if (siblingPeers.isNotEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Other children in same family:",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                siblingPeers.forEach { sib ->
                                    val sibTag = if (sib.birthOrderRank > 0L) "#${sib.birthOrderRank}" else "No #"
                                    val sibLabel = PersonNameDisambiguator.displayName(sib, data.displayNameByPersonId)
                                    Text(
                                        text = "$sibTag • $sibLabel",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateBirthOrderRank(person, draftRank)
                        showEditChildOrderDialog = false
                    },
                    modifier = Modifier.testTag("confirm_edit_child_order_button")
                ) { Text("Save Order") }
            },
            dismissButton = {
                TextButton(onClick = { showEditChildOrderDialog = false }) { Text("Cancel") }
            }
        )
    }

    deletionPreview?.let { preview ->
        val previewName = PersonNameDisambiguator.displayName(preview.person, data.displayNameByPersonId)
        AlertDialog(
            onDismissRequest = { deletionPreview = null },
            title = { Text("Remove $previewName?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = preview.orphanedConnectionsWarning
                            ?: "This will remove $previewName from your space.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Affected relationships: ${preview.affectedRelationships.size} • Affected trees: ${preview.affectedTrees.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onConfirmDeletePerson(preview.person.id)
                        deletionPreview = null
                    }
                ) { Text("Confirm Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletionPreview = null }) { Text("Cancel") }
            }
        )
    }
}
