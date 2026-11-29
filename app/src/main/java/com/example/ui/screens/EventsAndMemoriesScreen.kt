package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.engine.PersonNameDisambiguator
import com.example.domain.model.EventType
import com.example.domain.model.MemoryType
import com.example.ui.viewmodel.WorkspaceData
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsAndMemoriesScreen(
    data: WorkspaceData,
    onSaveEvent: (String, String, EventType, String, String, String, Boolean) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onSaveMemory: (String, String, MemoryType, String, String, List<String>) -> Unit,
    onOpenPerson: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Events, 1 = Memories
    var showAddEventDialog by remember { mutableStateOf(false) }
    var showAddMemoryDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val personMap = remember(data.persons) { data.persons.associateBy { it.id } }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Milestones & Memories",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = {
                            if (selectedTab == 0) showAddEventDialog = true else showAddMemoryDialog = true
                        },
                        modifier = Modifier.testTag("add_event_or_memory_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (selectedTab == 0) "Add Event" else "Add Memory")
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Events & Calendar", "Family Memories").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2)
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                if (data.events.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("No family events scheduled yet.", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Track birthdays, anniversaries, and cultural ceremonies across timezones.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                } else {
                    items(data.events, key = { it.id }) { evt ->
                        val person = personMap[evt.personId]
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Cake, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(evt.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${evt.eventDate} • ${evt.timezoneId}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (person != null) {
                                        Text(
                                            text = "Person: ${PersonNameDisambiguator.displayName(person, data.displayNameByPersonId)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.clickable { onOpenPerson(person.id) }
                                        )
                                    }
                                    if (evt.description.isNotBlank()) {
                                        Text(evt.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (evt.reminderEnabled) {
                                    Icon(Icons.Filled.NotificationsActive, contentDescription = "Reminder enabled", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteEvent(evt.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            } else {
                if (data.memories.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("No family memories yet.", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("Preserve family stories, traditions, and photos with the Android Photo Picker.", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                } else {
                    items(data.memories, key = { it.id }) { mem ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (mem.mediaUri.isNotBlank()) {
                                    AsyncImage(
                                        model = mem.mediaUri,
                                        contentDescription = mem.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(mem.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = mem.memoryType,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (mem.eventDate.isNotBlank()) {
                                    Text(mem.eventDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                if (mem.description.isNotBlank()) {
                                    Text(mem.description, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (mem.linkedPersonIds.isNotEmpty()) {
                                    val names = mem.linkedPersonIds.mapNotNull { id ->
                                        personMap[id]?.let { PersonNameDisambiguator.displayName(it, data.displayNameByPersonId) }
                                    }
                                    if (names.isNotEmpty()) {
                                        Text(
                                            text = "Featuring: ${names.joinToString(", ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEventDialog) {
        var title by remember { mutableStateOf("") }
        var eventDate by remember { mutableStateOf("2026-06-15") }
        var timezoneId by remember { mutableStateOf(TimeZone.getDefault().id) }
        var desc by remember { mutableStateOf("") }
        var reminder by remember { mutableStateOf(true) }
        var eventType by remember { mutableStateOf(EventType.BIRTHDAY) }
        var selectedPersonId by remember { mutableStateOf(data.persons.firstOrNull()?.id.orEmpty()) }
        var expPerson by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showAddEventDialog = false },
            title = { Text("New Family Event") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(EventType.BIRTHDAY, EventType.WEDDING_ANNIVERSARY, EventType.FAMILY_FUNCTION).forEach { et ->
                            FilterChip(selected = eventType == et, onClick = { eventType = et }, label = { Text(et.displayLabel.substringBefore(" ")) })
                        }
                    }
                    OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = timezoneId, onValueChange = { timezoneId = it }, label = { Text("Timezone ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    ExposedDropdownMenuBox(expanded = expPerson, onExpandedChange = { expPerson = it }) {
                        OutlinedTextField(
                            value = personMap[selectedPersonId]?.let { PersonNameDisambiguator.displayName(it, data.displayNameByPersonId) } ?: "General Family",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Person") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expPerson) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expPerson, onDismissRequest = { expPerson = false }) {
                            data.persons.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(PersonNameDisambiguator.displayName(p, data.displayNameByPersonId)) },
                                    onClick = { selectedPersonId = p.id; expPerson = false }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable Reminder")
                        Switch(
                            checked = reminder,
                            onCheckedChange = { enabled ->
                                reminder = enabled
                                if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank() && eventDate.isNotBlank(),
                    onClick = {
                        onSaveEvent(selectedPersonId, title, eventType, eventDate, timezoneId, desc, reminder)
                        showAddEventDialog = false
                    }
                ) { Text("Save Event") }
            },
            dismissButton = { TextButton(onClick = { showAddEventDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddMemoryDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var eventDate by remember { mutableStateOf("2026-05-01") }
        var memoryType by remember { mutableStateOf(MemoryType.PHOTO) }
        var mediaUri by remember { mutableStateOf("") }
        val linkedIds = remember { mutableStateListOf<String>() }

        val photoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) { }
                mediaUri = uri.toString()
            }
        }

        AlertDialog(
            onDismissRequest = { showAddMemoryDialog = false },
            title = { Text("Add Family Memory") },
            text = {
                LazyColumn(modifier = Modifier.height(360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Memory Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(MemoryType.PHOTO, MemoryType.STORY, MemoryType.TRADITION).forEach { mt ->
                                FilterChip(selected = memoryType == mt, onClick = { memoryType = mt }, label = { Text(mt.displayLabel) })
                            }
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (mediaUri.isBlank()) "Pick Photo (Android Photo Picker)" else "Photo Selected ✓")
                        }
                    }
                    item {
                        OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Story / Tradition Description") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Text("Tag Relatives:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                    items(data.persons, key = { it.id }) { p ->
                        val checked = p.id in linkedIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (checked) linkedIds.remove(p.id) else linkedIds.add(p.id) }
                        ) {
                            Checkbox(checked = checked, onCheckedChange = { if (it) linkedIds.add(p.id) else linkedIds.remove(p.id) })
                            Text(PersonNameDisambiguator.displayName(p, data.displayNameByPersonId))
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onSaveMemory(title, desc, memoryType, eventDate, mediaUri, linkedIds.toList())
                        showAddMemoryDialog = false
                    }
                ) { Text("Save Memory") }
            },
            dismissButton = { TextButton(onClick = { showAddMemoryDialog = false }) { Text("Cancel") } }
        )
    }
}
