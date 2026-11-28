package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.example.domain.engine.RelationshipGraphEngine
import com.example.domain.i18n.LanguageRegistry
import com.example.domain.model.BiologicalStatus
import com.example.domain.model.BirthOrder
import com.example.domain.model.EdgeColorToken
import com.example.domain.model.EdgeLineStyle
import com.example.domain.model.Gender
import com.example.domain.model.PartnershipStatus
import com.example.domain.model.Person
import com.example.domain.model.PersonPrivateContact
import com.example.domain.model.ProposedGraphChanges
import com.example.domain.model.RelationshipType
import com.example.ui.viewmodel.WorkspaceData

@Composable
fun CreateFamilyTreeDialog(
    data: WorkspaceData,
    onDismiss: () -> Unit,
    onCreate: (name: String, desc: String, category: String, refId: String, initialIds: List<String>, approvalRequired: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("CUSTOM") }
    var approvalReq by remember { mutableStateOf(false) }
    val selectedIds = remember {
        mutableStateListOf<String>().apply {
            data.referencePerson?.id?.let { add(it) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Family Tree") },
        text = {
            LazyColumn(modifier = Modifier.height(360.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Tree Name (e.g. Father's Family, In-Laws)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("create_tree_name_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("PATERNAL", "MATERNAL", "IN_LAWS", "GRANDPARENTS", "CUSTOM").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Require edit approval", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = approvalReq, onCheckedChange = { approvalReq = it })
                    }
                }
                item {
                    Text("Include Existing Relatives (No Duplicate Profiles):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                items(data.persons.size) { idx ->
                    val p = data.persons[idx]
                    val checked = p.id in selectedIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (checked) selectedIds.remove(p.id) else selectedIds.add(p.id) }
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { if (it) selectedIds.add(p.id) else selectedIds.remove(p.id) })
                        Text(p.fullName)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onCreate(
                        name,
                        desc,
                        category,
                        data.referencePerson?.id ?: selectedIds.firstOrNull().orEmpty(),
                        selectedIds.toList(),
                        approvalReq
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_create_tree_button")
            ) { Text("Create Tree") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddOrEditPersonDialog(
    data: WorkspaceData,
    editingPerson: Person?,
    onDismiss: () -> Unit,
    onSave: (
        person: Person,
        treeIdToAttach: String?,
        privateContact: PersonPrivateContact?,
        connectToPersonId: String?,
        connectAsType: RelationshipType?,
        connectAsAIsParentOrSource: Boolean,
        bioStatus: BiologicalStatus,
    ) -> Unit,
) {
    val context = LocalContext.current
    val existingContact = editingPerson?.let { ep -> data.privateContacts.firstOrNull { it.personId == ep.id } }

    var fullName by remember { mutableStateOf(editingPerson?.fullName.orEmpty()) }
    var nickname by remember { mutableStateOf(editingPerson?.nickname.orEmpty()) }
    var gender by remember { mutableStateOf(editingPerson?.genderEnum ?: Gender.UNKNOWN) }
    var birthDate by remember { mutableStateOf(editingPerson?.birthDate.orEmpty()) }
    var birthOrder by remember { mutableStateOf(editingPerson?.birthOrderEnum ?: BirthOrder.UNKNOWN) }
    var living by remember { mutableStateOf(editingPerson?.living ?: true) }
    var photoUri by remember { mutableStateOf(editingPerson?.photoUri.orEmpty()) }
    var city by remember { mutableStateOf(editingPerson?.city.orEmpty()) }
    var country by remember { mutableStateOf(editingPerson?.country.orEmpty()) }
    var occupation by remember { mutableStateOf(editingPerson?.occupation.orEmpty()) }
    var notes by remember { mutableStateOf(editingPerson?.notes.orEmpty()) }
    var hiddenFromGuests by remember { mutableStateOf(editingPerson?.hiddenFromGuests ?: false) }

    var phone by remember { mutableStateOf(existingContact?.phone.orEmpty()) }
    var email by remember { mutableStateOf(existingContact?.email.orEmpty()) }
    var privateNotes by remember { mutableStateOf(existingContact?.privateNotes.orEmpty()) }

    // Initial connection when adding new person
    var connectEnabled by remember { mutableStateOf(editingPerson == null && data.persons.isNotEmpty()) }
    var connectPersonId by remember { mutableStateOf(data.referencePerson?.id ?: data.persons.firstOrNull()?.id.orEmpty()) }
    var connectRole by remember { mutableStateOf("CHILD_OF") } // PARENT_OF, CHILD_OF, SPOUSE_OF, SIBLING_OF
    var bioStatus by remember { mutableStateOf(BiologicalStatus.BIOLOGICAL) }
    var expConnect by remember { mutableStateOf(false) }

    val duplicates = remember(fullName, birthDate, data.persons, editingPerson) {
        if (editingPerson != null || fullName.isBlank()) emptyList()
        else RelationshipGraphEngine.findPotentialDuplicates(data.persons, fullName, birthDate)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) { }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editingPerson == null) "Add Relative" else "Edit ${editingPerson.fullName}") },
        text = {
            LazyColumn(modifier = Modifier.height(420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("person_full_name_input")
                    )
                }
                if (duplicates.isNotEmpty()) {
                    item {
                        Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(10.dp)) {
                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Text(
                                    text = "Possible duplicate match: ${duplicates.joinToString { it.fullName }}. Consider linking the existing profile instead.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("Nickname / Pet Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Gender.entries.forEach { g ->
                            FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g.displayLabel) })
                        }
                    }
                }
                item {
                    OutlinedTextField(value = birthDate, onValueChange = { birthDate = it }, label = { Text("Birth Date (YYYY or YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Text("Birth Order (for Elder/Younger terms):", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BirthOrder.entries.forEach { bo ->
                            FilterChip(selected = birthOrder == bo, onClick = { birthOrder = bo }, label = { Text(bo.displayLabel) })
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (photoUri.isBlank()) "Pick Profile Photo" else "Profile Photo Attached ✓")
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    OutlinedTextField(value = occupation, onValueChange = { occupation = it }, label = { Text("Occupation / Role") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                item {
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Shared Family Bio / Notes") }, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Living Relative")
                        Switch(checked = living, onCheckedChange = { living = it })
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Hide from Guests / Viewers")
                        Switch(checked = hiddenFromGuests, onCheckedChange = { hiddenFromGuests = it })
                    }
                }

                // Private contact
                item {
                    Text("Private Contact (Owner-Only):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (private)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (private)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }

                // Quick initial connection for new person
                if (editingPerson == null && data.persons.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = connectEnabled, onCheckedChange = { connectEnabled = it })
                            Text("Link to existing relative immediately", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (connectEnabled) {
                        item {
                            ExposedDropdownMenuBox(expanded = expConnect, onExpandedChange = { expConnect = it }) {
                                OutlinedTextField(
                                    value = data.persons.firstOrNull { it.id == connectPersonId }?.fullName ?: "Select",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Connected To") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expConnect) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = expConnect, onDismissRequest = { expConnect = false }) {
                                    data.persons.forEach { p ->
                                        DropdownMenuItem(text = { Text(p.fullName) }, onClick = { connectPersonId = p.id; expConnect = false })
                                    }
                                }
                            }
                        }
                        item {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    "CHILD_OF" to "Child of selected",
                                    "PARENT_OF" to "Parent of selected",
                                    "SPOUSE_OF" to "Spouse of selected",
                                    "SIBLING_OF" to "Sibling of selected"
                                ).forEach { (code, label) ->
                                    FilterChip(selected = connectRole == code, onClick = { connectRole = code }, label = { Text(label) })
                                }
                            }
                        }
                        item {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(BiologicalStatus.BIOLOGICAL, BiologicalStatus.ADOPTIVE, BiologicalStatus.STEP, BiologicalStatus.FOSTER).forEach { b ->
                                    FilterChip(selected = bioStatus == b, onClick = { bioStatus = b }, label = { Text(b.displayLabel) })
                                }
                            }
                        }
                        if (connectRole == "SIBLING_OF") {
                            item {
                                val parentNames = remember(connectPersonId, data.relationships, data.persons) {
                                    val pIds = data.relationships
                                        .filter { it.typeEnum == RelationshipType.PARENT_CHILD && it.personBId == connectPersonId }
                                        .map { it.personAId }
                                        .toSet()
                                    data.persons.filter { it.id in pIds }.map { it.fullName }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (parentNames.isNotEmpty() && bioStatus != BiologicalStatus.STEP) {
                                            "Auto-link: Will automatically link as child of ${parentNames.joinToString(" & ")} and connect to all siblings, grandparents, aunts/uncles, and cousins."
                                        } else {
                                            "Auto-link: Will connect to existing siblings and automatically link to parents when they are added."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = fullName.isNotBlank(),
                onClick = {
                    val personObj = (editingPerson ?: Person()).copy(
                        fullName = fullName.trim(),
                        nickname = nickname.trim(),
                        gender = gender.name,
                        birthDate = birthDate.trim(),
                        birthOrder = birthOrder.name,
                        living = living,
                        photoUri = photoUri,
                        city = city.trim(),
                        country = country.trim(),
                        occupation = occupation.trim(),
                        notes = notes.trim(),
                        hiddenFromGuests = hiddenFromGuests
                    )
                    val contact = if (phone.isNotBlank() || email.isNotBlank() || privateNotes.isNotBlank()) {
                        PersonPrivateContact(phone = phone.trim(), email = email.trim(), privateNotes = privateNotes.trim())
                    } else null

                    val (type, aIsExisting) = when {
                        !connectEnabled -> null to true
                        connectRole == "CHILD_OF" -> RelationshipType.PARENT_CHILD to true
                        connectRole == "PARENT_OF" -> RelationshipType.PARENT_CHILD to false
                        connectRole == "SPOUSE_OF" -> RelationshipType.PARTNERSHIP to true
                        else -> RelationshipType.SIBLING_FALLBACK to true
                    }

                    onSave(
                        personObj,
                        data.activeTree?.id,
                        contact,
                        if (connectEnabled) connectPersonId else null,
                        type,
                        aIsExisting,
                        bioStatus
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("save_person_confirm_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DescribeRelativeDialog(
    isLoading: Boolean,
    proposal: ProposedGraphChanges?,
    onDismiss: () -> Unit,
    onParse: (sentence: String, preferAi: Boolean) -> Unit,
    onConfirmCommit: () -> Unit,
    onDiscardProposal: () -> Unit,
) {
    var sentence by remember { mutableStateOf("") }
    var useAi by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Relative Using Description") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Describe how someone is related in plain English or Tamil (e.g. \"He is my father's elder brother's son\" or \"My mother's younger sister is Lakshmi\"). Nothing is saved until you confirm.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = sentence,
                    onValueChange = { sentence = it },
                    label = { Text("Describe Relative...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("nl_description_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Use Gemini AI Assistant", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = useAi, onCheckedChange = { useAi = it })
                }

                Button(
                    enabled = sentence.isNotBlank() && !isLoading,
                    onClick = { onParse(sentence, useAi) },
                    modifier = Modifier.fillMaxWidth().testTag("nl_interpret_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Interpreting...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Interpret Description")
                    }
                }

                if (proposal != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Preview (${if (proposal.usedAi) "Gemini AI" else "Offline Parser"})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(proposal.summary, style = MaterialTheme.typography.bodySmall)
                            Text("New Profiles: ${proposal.newPersons.joinToString { it.fullName }.ifBlank { "Matched existing profiles" }}", style = MaterialTheme.typography.labelSmall)
                            Text("Proposed Edges: ${proposal.proposedEdges.size}", style = MaterialTheme.typography.labelSmall)
                            proposal.duplicateWarnings.forEach { warn ->
                                Text("⚠ $warn", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                            }
                            proposal.contradictionWarnings.forEach { warn ->
                                Text("⚠ $warn", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (proposal != null) {
                Button(
                    onClick = {
                        onConfirmCommit()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("nl_confirm_commit_button")
                ) { Text("Confirm & Add") }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onDiscardProposal()
                onDismiss()
            }) { Text("Close") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomRelationBuilderDialog(
    data: WorkspaceData,
    initialPersonAId: String?,
    initialPersonBId: String?,
    onDismiss: () -> Unit,
    onCreateRelation: (
        personAId: String,
        personBId: String,
        type: RelationshipType,
        bioStatus: BiologicalStatus,
        partnershipStatus: PartnershipStatus,
        startDate: String,
        endDate: String,
        customForwardLabel: String,
        customInverseLabel: String,
        symmetric: Boolean,
        customCategory: String,
        customColorToken: EdgeColorToken,
        customLineStyle: EdgeLineStyle,
        notes: String,
        saveAsTemplateName: String,
        extraCallingLang: String,
        extraCallingTerm: String,
        extraCallingTranslit: String,
    ) -> Unit,
) {
    var personAId by remember { mutableStateOf(initialPersonAId ?: data.referencePerson?.id ?: data.persons.firstOrNull()?.id.orEmpty()) }
    var personBId by remember { mutableStateOf(initialPersonBId ?: data.persons.firstOrNull { it.id != personAId }?.id.orEmpty()) }
    var expA by remember { mutableStateOf(false) }
    var expB by remember { mutableStateOf(false) }

    var relType by remember { mutableStateOf(RelationshipType.CUSTOM) }
    var bioStatus by remember { mutableStateOf(BiologicalStatus.SOCIAL) }
    var partnershipStatus by remember { mutableStateOf(PartnershipStatus.MARRIED) }

    var forwardLabel by remember { mutableStateOf("") }
    var inverseLabel by remember { mutableStateOf("") }
    var symmetric by remember { mutableStateOf(false) }
    var category by remember { mutableStateOf("Custom") }
    var colorToken by remember { mutableStateOf(EdgeColorToken.PURPLE) }
    var lineStyle by remember { mutableStateOf(EdgeLineStyle.DASHED) }
    var notes by remember { mutableStateOf("") }

    var saveTemplate by remember { mutableStateOf(false) }
    var templateName by remember { mutableStateOf("") }

    var callingTerm by remember { mutableStateOf("") }
    var callingLang by remember { mutableStateOf("ta") }
    var callingTranslit by remember { mutableStateOf("") }

    val personMap = remember(data.persons) { data.persons.associateBy { it.id } }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Relationship Builder") },
        text = {
            LazyColumn(modifier = Modifier.height(440.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text(
                        text = "Connect any two people with a fully customizable relation (or add a second role to an existing relative).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (data.customTemplates.isNotEmpty()) {
                    item {
                        Text("Quick Templates:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            data.customTemplates.forEach { tpl ->
                                AssistChip(
                                    onClick = {
                                        relType = RelationshipType.CUSTOM
                                        forwardLabel = tpl.forwardLabel
                                        inverseLabel = tpl.inverseLabel
                                        symmetric = tpl.symmetric
                                        category = tpl.categoryTag
                                        colorToken = EdgeColorToken.safeValueOf(tpl.colorToken)
                                        lineStyle = EdgeLineStyle.safeValueOf(tpl.lineStyle)
                                    },
                                    label = { Text(tpl.templateName) }
                                )
                            }
                        }
                    }
                }

                item {
                    ExposedDropdownMenuBox(expanded = expA, onExpandedChange = { expA = it }) {
                        OutlinedTextField(
                            value = personMap[personAId]?.fullName ?: "Select Person A",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Person A (Source)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expA) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expA, onDismissRequest = { expA = false }) {
                            data.persons.forEach { p ->
                                DropdownMenuItem(text = { Text(p.fullName) }, onClick = { personAId = p.id; expA = false })
                            }
                        }
                    }
                }

                item {
                    ExposedDropdownMenuBox(expanded = expB, onExpandedChange = { expB = it }) {
                        OutlinedTextField(
                            value = personMap[personBId]?.fullName ?: "Select Person B",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Person B (Target)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expB) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expB, onDismissRequest = { expB = false }) {
                            data.persons.forEach { p ->
                                DropdownMenuItem(text = { Text(p.fullName) }, onClick = { personBId = p.id; expB = false })
                            }
                        }
                    }
                }

                item {
                    Text("Relationship Type:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RelationshipType.entries.forEach { rt ->
                            FilterChip(selected = relType == rt, onClick = { relType = rt }, label = { Text(rt.displayLabel) })
                        }
                    }
                }

                if (relType == RelationshipType.CUSTOM) {
                    item {
                        OutlinedTextField(
                            value = forwardLabel,
                            onValueChange = { forwardLabel = it },
                            label = { Text("A → B Label (e.g. Godfather, Family Mentor) *") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("custom_forward_label_input")
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Symmetric (same label both ways)")
                            Switch(checked = symmetric, onCheckedChange = { symmetric = it })
                        }
                    }
                    if (!symmetric) {
                        item {
                            OutlinedTextField(
                                value = inverseLabel,
                                onValueChange = { inverseLabel = it },
                                label = { Text("B → A Inverse Label (e.g. Godchild, Mentee)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("custom_inverse_label_input")
                            )
                        }
                    }
                    item {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text("Category (e.g. Cultural, Ceremonial, Chosen Family)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        Text("Graph Line Color & Style:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            EdgeColorToken.entries.forEach { ct ->
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(ct.hex))
                                        .border(
                                            width = if (colorToken == ct) 3.dp else 1.dp,
                                            color = if (colorToken == ct) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { colorToken = ct }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EdgeLineStyle.entries.forEach { ls ->
                                FilterChip(selected = lineStyle == ls, onClick = { lineStyle = ls }, label = { Text(ls.displayLabel) })
                            }
                        }
                    }
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = saveTemplate, onCheckedChange = { saveTemplate = it })
                            Text("Save as reusable custom template")
                        }
                        if (saveTemplate) {
                            OutlinedTextField(
                                value = templateName,
                                onValueChange = { templateName = it },
                                label = { Text("Template Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else {
                    item {
                        Text("Biological / Legal Status:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BiologicalStatus.entries.forEach { b ->
                                FilterChip(selected = bioStatus == b, onClick = { bioStatus = b }, label = { Text(b.displayLabel) })
                            }
                        }
                    }
                    if (relType == RelationshipType.PARTNERSHIP) {
                        item {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PartnershipStatus.entries.filter { it != PartnershipStatus.NONE }.forEach { ps ->
                                    FilterChip(selected = partnershipStatus == ps, onClick = { partnershipStatus = ps }, label = { Text(ps.displayLabel) })
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Optional Calling Name for This Relation:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("en", "ta", "hi", "te", "ml", "kn", "ar").forEach { code ->
                            FilterChip(
                                selected = callingLang == code,
                                onClick = { callingLang = code },
                                label = { Text(LanguageRegistry.byCode(code).nativeName) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = callingTerm,
                        onValueChange = { callingTerm = it },
                        label = { Text("Calling Name in ${LanguageRegistry.byCode(callingLang).englishName}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (callingTerm.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = callingTranslit,
                            onValueChange = { callingTranslit = it },
                            label = { Text("Transliteration (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Relationship Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            val valid = personAId.isNotBlank() && personBId.isNotBlank() && personAId != personBId &&
                (relType != RelationshipType.CUSTOM || forwardLabel.isNotBlank())
            Button(
                enabled = valid,
                onClick = {
                    onCreateRelation(
                        personAId,
                        personBId,
                        relType,
                        bioStatus,
                        if (relType == RelationshipType.PARTNERSHIP) partnershipStatus else PartnershipStatus.NONE,
                        "",
                        "",
                        forwardLabel,
                        inverseLabel,
                        symmetric,
                        category,
                        colorToken,
                        lineStyle,
                        notes,
                        if (saveTemplate) templateName.ifBlank { forwardLabel } else "",
                        callingLang,
                        callingTerm,
                        callingTranslit
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("confirm_custom_relation_button")
            ) { Text("Save Link") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
