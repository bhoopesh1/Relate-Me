package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.DeletionImpactPreview
import com.example.domain.model.FamilyTree
import com.example.domain.model.Person
import com.example.ui.components.AvatarBadge
import com.example.ui.components.RelationNameStackBlock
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
    onDeleteRelationship: (String) -> Unit,
    onLinkToTree: (FamilyTree, String) -> Unit,
    onPreviewDeletion: (String) -> DeletionImpactPreview?,
    onConfirmDeletePerson: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    var deletionPreview by remember { mutableStateOf<DeletionImpactPreview?>(null) }
    var showLinkTreeDialog by remember { mutableStateOf(false) }

    val relations = data.relationsByPersonId[person.id].orEmpty()
    val callingPairs = data.callingNamesByPersonId[person.id].orEmpty()
    val privateContact = data.privateContacts.firstOrNull { it.personId == person.id }
    val memberTrees = data.trees.filter { person.id in it.personIds }
    val unlinkedTrees = data.trees.filter { !it.archived && person.id !in it.personIds }
    val directEdges = data.relationships.filter { it.personAId == person.id || it.personBId == person.id }
    val personMap = remember(data.persons) { data.persons.associateBy { it.id } }
    val linkedMemories = data.memories.filter { person.id in it.linkedPersonIds }
    val linkedEvents = data.events.filter { it.personId == person.id }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(person.fullName, maxLines = 1) },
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
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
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
                                    Text(
                                        text = person.fullName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (person.nickname.isNotBlank()) {
                                        Text(
                                            text = "Known as \"${person.nickname}\"",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    val statusParts = listOfNotNull(
                                        person.genderEnum.displayLabel,
                                        person.birthOrderEnum.takeIf { it.name != "UNKNOWN" }?.let { "${it.displayLabel} sibling order" },
                                        if (person.living) "Living" else "In Loving Memory"
                                    )
                                    Text(
                                        text = statusParts.joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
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
                                        text = "Relationship Names to ${data.referencePerson?.fullName ?: "You"}",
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

                // Tree Memberships (Zero-Duplicate Multi-Tree)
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
                                    text = "Family Trees & Branches (${memberTrees.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (unlinkedTrees.isNotEmpty()) {
                                    AssistChip(
                                        onClick = { showLinkTreeDialog = true },
                                        label = { Text("Link to Tree") },
                                        leadingIcon = { Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                    )
                                }
                            }
                            if (memberTrees.isEmpty()) {
                                Text("Not attached to a named branch yet.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    memberTrees.forEach { t ->
                                        AssistChip(onClick = {}, label = { Text(t.treeName) })
                                    }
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
                            Text(
                                text = "Direct Connections (${directEdges.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (directEdges.isEmpty()) {
                                Text("No direct stored links yet.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                directEdges.forEach { rel ->
                                    val otherId = if (rel.personAId == person.id) rel.personBId else rel.personAId
                                    val otherName = personMap[otherId]?.fullName ?: "Relative"
                                    val label = if (rel.typeEnum.name == "CUSTOM") {
                                        if (rel.personAId == person.id) rel.customForwardLabel else rel.customInverseLabel.ifBlank { rel.customForwardLabel }
                                    } else {
                                        "${rel.typeEnum.displayLabel} (${rel.bioEnum.displayLabel})"
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(otherName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            title = { Text("Link ${person.fullName} to Tree") },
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

    deletionPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = { deletionPreview = null },
            title = { Text("Remove ${preview.person.fullName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = preview.orphanedConnectionsWarning
                            ?: "This will remove ${preview.person.fullName} from your space.",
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
