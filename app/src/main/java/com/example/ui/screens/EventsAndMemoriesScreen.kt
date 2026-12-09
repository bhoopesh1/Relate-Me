package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import com.example.core.SecuritySanitizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.domain.engine.DateFormatHelper
import com.example.domain.engine.LendingFilter
import com.example.domain.engine.LendingTrackerHelper
import com.example.domain.engine.MilestoneEventsHelper
import com.example.domain.engine.MilestoneFilter
import com.example.domain.engine.PersonNameDisambiguator
import com.example.domain.model.EventType
import com.example.domain.model.Gender
import com.example.domain.model.LendingDirection
import com.example.domain.model.LendingRecord
import com.example.domain.model.MemoryType
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.ui.components.ActiveSpaceSwitcherChip
import com.example.ui.theme.DeceasedAccent
import com.example.ui.theme.DeceasedContainer
import com.example.ui.theme.LocalAdaptiveScreenMetrics
import com.example.ui.theme.LocalAppDateFormat
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.RoseCoralSoft
import com.example.ui.theme.SageTeal
import com.example.ui.theme.SageTealSoft
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarmGoldSoft
import com.example.ui.theme.responsiveDialogModifier
import com.example.ui.viewmodel.WorkspaceData
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsAndMemoriesScreen(
    data: WorkspaceData,
    onSaveEvent: (String, String, EventType, String, String, String, Boolean) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onSaveMemory: (String, String, MemoryType, String, String, List<String>) -> Unit,
    onSaveLendingRecord: (LendingRecord) -> Unit = {},
    onToggleLendingReturned: (LendingRecord) -> Unit = {},
    onDeleteLendingRecord: (String) -> Unit = {},
    onQuickAddPersonForLending: (
        fullName: String,
        nickname: String,
        gender: Gender,
        city: String,
        relationTag: String,
        onCreated: (Person) -> Unit,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onOpenPerson: (String) -> Unit,
    onEditRelationship: (Relationship) -> Unit = {},
    onOpenSpacesManager: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Events, 1 = Memories
    var memoriesSubTab by remember { mutableIntStateOf(0) } // 0 = Stories & Photos, 1 = Lent & Borrowed
    var selectedMilestoneFilter by remember { mutableStateOf(MilestoneFilter.ALL) }
    var lendingFilter by remember { mutableStateOf(LendingFilter.ALL) }
    var lendingSearchQuery by remember { mutableStateOf("") }
    var showAddEventDialog by remember { mutableStateOf(false) }
    var showAddMemoryDialog by remember { mutableStateOf(false) }
    var showAddLendingDialog by remember { mutableStateOf(false) }
    var editingLendingRecord by remember { mutableStateOf<LendingRecord?>(null) }
    var lendingPrefillQuery by remember { mutableStateOf("") }
    var lendingStartInAddPerson by remember { mutableStateOf(false) }
    var pendingDeleteEvent by remember { mutableStateOf<com.example.domain.model.FamilyEvent?>(null) }
    var pendingDeleteLending by remember { mutableStateOf<LendingRecord?>(null) }

    val context = LocalContext.current
    val dateFormat = LocalAppDateFormat.current
    val personMap = remember(data.persons) { data.persons.associateBy { it.id } }
    val relationshipMap = remember(data.relationships) { data.relationships.associateBy { it.id } }

    val filteredLendingRecords = remember(
        data.lendingRecords,
        lendingFilter,
        lendingSearchQuery,
        personMap,
        data.displayNameByPersonId,
        dateFormat
    ) {
        LendingTrackerHelper.filterRecords(
            records = data.lendingRecords,
            filter = lendingFilter,
            query = lendingSearchQuery,
            personMap = personMap,
            displayNameByPersonId = data.displayNameByPersonId,
            dateFormat = dateFormat
        )
    }
    val lendingFilterCounts = remember(data.lendingRecords) {
        var active = 0
        var lent = 0
        var borrowed = 0
        var returned = 0
        data.lendingRecords.forEach { rec ->
            if (rec.returned) returned++ else active++
            if (rec.directionEnum == LendingDirection.LENT) lent++ else borrowed++
        }
        mapOf(
            LendingFilter.ALL to data.lendingRecords.size,
            LendingFilter.ACTIVE to active,
            LendingFilter.LENT to lent,
            LendingFilter.BORROWED to borrowed,
            LendingFilter.RETURNED to returned
        )
    }

    val allMilestones = remember(data.persons, data.relationships, data.events, data.displayNameByPersonId, dateFormat) {
        MilestoneEventsHelper.buildMilestones(
            persons = data.persons,
            relationships = data.relationships,
            events = data.events,
            displayNameByPersonId = data.displayNameByPersonId,
            dateFormat = dateFormat
        )
    }
    val filteredMilestones = remember(allMilestones, selectedMilestoneFilter) {
        MilestoneEventsHelper.filterMilestones(allMilestones, selectedMilestoneFilter)
    }
    val filterCounts = remember(allMilestones) {
        var birthdays = 0
        var anniversaries = 0
        var remembrance = 0
        var scheduled = 0
        allMilestones.forEach { m ->
            when (m.eventType) {
                EventType.BIRTHDAY -> birthdays++
                EventType.WEDDING_ANNIVERSARY -> anniversaries++
                EventType.DEATH_ANNIVERSARY -> remembrance++
                EventType.FAMILY_FUNCTION, EventType.CUSTOM -> Unit
            }
            if (!m.isAutoDerived) scheduled++
        }
        mapOf(
            MilestoneFilter.ALL to allMilestones.size,
            MilestoneFilter.BIRTHDAYS to birthdays,
            MilestoneFilter.ANNIVERSARIES to anniversaries,
            MilestoneFilter.REMEMBRANCE to remembrance,
            MilestoneFilter.SCHEDULED to scheduled
        )
    }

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
            item(key = "events_header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Milestones & Memories",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                when {
                                    selectedTab == 0 -> showAddEventDialog = true
                                    memoriesSubTab == 0 -> showAddMemoryDialog = true
                                    else -> {
                                        editingLendingRecord = null
                                        lendingPrefillQuery = ""
                                        lendingStartInAddPerson = false
                                        showAddLendingDialog = true
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("add_event_or_memory_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = when {
                                    selectedTab == 0 -> "Add Event"
                                    memoriesSubTab == 0 -> "Add Memory"
                                    else -> "Add Item"
                                },
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    ActiveSpaceSwitcherChip(
                        spaceName = data.space.spaceName,
                        spaceCount = data.spaces.size.coerceAtLeast(1),
                        onClick = onOpenSpacesManager,
                        modifier = Modifier.testTag("events_switch_space_button")
                    )
                }
            }

            item(key = "events_mode_tabs") {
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
                item(key = "events_filter_row") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MilestoneFilter.entries.forEach { filter ->
                            val count = filterCounts[filter] ?: 0
                            FilterChip(
                                selected = selectedMilestoneFilter == filter,
                                onClick = { selectedMilestoneFilter = filter },
                                label = { Text("${filter.displayLabel} ($count)") },
                                modifier = Modifier.testTag("events_filter_${filter.name}")
                            )
                        }
                    }
                }

                if (filteredMilestones.isEmpty()) {
                    item(key = "events_empty_state") {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (allMilestones.isEmpty()) {
                                        "No birthdays, anniversaries, or death days yet."
                                    } else {
                                        "No ${selectedMilestoneFilter.displayLabel.lowercase()} added yet."
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Birth dates, married dates, and death dates added on profiles or links appear here automatically.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredMilestones, key = { it.id }) { item ->
                        val primaryPerson = personMap[item.primaryPersonId]
                        val secondaryPerson = item.secondaryPersonId?.let { personMap[it] }
                        val rel = item.relationshipId?.let { relationshipMap[it] }
                        val manualEvt = item.manualEvent

                        val (badgeBg, iconTint, iconVector) = when (item.eventType) {
                            EventType.BIRTHDAY -> Triple(WarmGoldSoft, WarmGold, Icons.Filled.Cake)
                            EventType.WEDDING_ANNIVERSARY -> Triple(RoseCoralSoft, RoseCoral, Icons.Filled.Favorite)
                            EventType.DEATH_ANNIVERSARY -> Triple(DeceasedContainer, DeceasedAccent, Icons.Filled.AutoAwesome)
                            EventType.FAMILY_FUNCTION, EventType.CUSTOM -> Triple(SageTealSoft, SageTeal, Icons.Filled.Event)
                        }

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = primaryPerson != null) {
                                    primaryPerson?.let { onOpenPerson(it.id) }
                                }
                                .testTag("milestone_card_${item.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = badgeBg,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(iconVector, contentDescription = item.eventType.displayLabel, tint = iconTint)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            color = if (item.isAutoDerived) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            },
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (item.isAutoDerived) item.eventType.displayLabel else "Scheduled",
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = DateFormatHelper.formatDate(item.dateText, dateFormat),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        val daysUntil = item.daysUntilNext
                                        if (daysUntil != null && daysUntil in 0..30) {
                                            val upcomingLabel = when (daysUntil) {
                                                0 -> "Today"
                                                1 -> "Tomorrow"
                                                else -> "In ${daysUntil}d"
                                            }
                                            Surface(
                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = upcomingLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (primaryPerson != null || secondaryPerson != null) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (primaryPerson != null) {
                                                Text(
                                                    text = PersonNameDisambiguator.displayName(primaryPerson, data.displayNameByPersonId),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.clickable { onOpenPerson(primaryPerson.id) }
                                                )
                                            }
                                            if (secondaryPerson != null) {
                                                Text(
                                                    text = "& ${PersonNameDisambiguator.displayName(secondaryPerson, data.displayNameByPersonId)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.clickable { onOpenPerson(secondaryPerson.id) }
                                                )
                                            }
                                        }
                                    }
                                }
                                if (manualEvt != null) {
                                    if (manualEvt.reminderEnabled) {
                                        Icon(
                                            Icons.Filled.NotificationsActive,
                                            contentDescription = "Reminder enabled",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteEvent = manualEvt },
                                        modifier = Modifier.testTag("delete_event_${manualEvt.id}")
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error)
                                    }
                                } else if (rel != null) {
                                    IconButton(
                                        onClick = { onEditRelationship(rel) },
                                        modifier = Modifier.testTag("milestone_edit_relation_${rel.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit married date",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "memories_sub_tabs") {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = memoriesSubTab == 0,
                            onClick = { memoriesSubTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            modifier = Modifier.testTag("memories_subtab_stories")
                        ) {
                            Text("Stories & Photos (${data.memories.size})", maxLines = 1)
                        }
                        SegmentedButton(
                            selected = memoriesSubTab == 1,
                            onClick = { memoriesSubTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            modifier = Modifier.testTag("memories_subtab_lending")
                        ) {
                            Text("Lent & Borrowed (${data.lendingRecords.size})", maxLines = 1)
                        }
                    }
                }

                if (memoriesSubTab == 0) {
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
                                    val safeMediaUri = SecuritySanitizer.sanitizeMediaUri(mem.mediaUri)
                                    if (safeMediaUri.isNotBlank()) {
                                        AsyncImage(
                                            model = safeMediaUri,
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
                                        Text(
                                            text = DateFormatHelper.formatDate(mem.eventDate, dateFormat),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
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
                } else {
                    lendingMemoriesSectionItems(
                        data = data,
                        personMap = personMap,
                        dateFormat = dateFormat,
                        searchQuery = lendingSearchQuery,
                        onSearchQueryChange = { lendingSearchQuery = it },
                        selectedFilter = lendingFilter,
                        onFilterChange = { lendingFilter = it },
                        filteredRecords = filteredLendingRecords,
                        filterCounts = lendingFilterCounts,
                        onAddClick = { prefillQuery, startInAddPerson ->
                            editingLendingRecord = null
                            lendingPrefillQuery = prefillQuery.orEmpty()
                            lendingStartInAddPerson = startInAddPerson
                            showAddLendingDialog = true
                        },
                        onEditRecord = { rec ->
                            editingLendingRecord = rec
                            lendingPrefillQuery = ""
                            lendingStartInAddPerson = false
                            showAddLendingDialog = true
                        },
                        onToggleReturned = onToggleLendingReturned,
                        onRequestDeleteRecord = { rec -> pendingDeleteLending = rec },
                        onOpenPerson = onOpenPerson
                    )
                }
            }
        }
    }

    if (showAddEventDialog) {
        var title by remember { mutableStateOf("") }
        var eventDate by remember(dateFormat) { mutableStateOf(DateFormatHelper.formatDate("2026-06-15", dateFormat)) }
        var timezoneId by remember { mutableStateOf(TimeZone.getDefault().id) }
        var desc by remember { mutableStateOf("") }
        var reminder by remember { mutableStateOf(true) }
        var eventType by remember { mutableStateOf(EventType.BIRTHDAY) }
        var selectedPersonId by remember { mutableStateOf(data.persons.firstOrNull()?.id.orEmpty()) }
        var expPerson by remember { mutableStateOf(false) }

        val adaptiveMetrics = LocalAdaptiveScreenMetrics.current
        AlertDialog(
            onDismissRequest = { showAddEventDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = responsiveDialogModifier(),
            title = { Text("New Family Event") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = adaptiveMetrics.dialogMaxBodyHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Event Title") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            EventType.BIRTHDAY,
                            EventType.WEDDING_ANNIVERSARY,
                            EventType.DEATH_ANNIVERSARY,
                            EventType.FAMILY_FUNCTION,
                            EventType.CUSTOM
                        ).forEach { et ->
                            FilterChip(
                                selected = eventType == et,
                                onClick = { eventType = et },
                                label = {
                                    Text(
                                        when (et) {
                                            EventType.WEDDING_ANNIVERSARY -> "Anniversary"
                                            EventType.DEATH_ANNIVERSARY -> "Death Day"
                                            else -> et.displayLabel.substringBefore(" ")
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("add_event_type_${et.name}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = eventDate,
                        onValueChange = { eventDate = it },
                        label = { Text("Date (${dateFormat.patternLabel})") },
                        placeholder = { Text("e.g. ${dateFormat.example}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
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
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Notes") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.fillMaxWidth()
                    )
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
                        onSaveEvent(
                            selectedPersonId,
                            title,
                            eventType,
                            DateFormatHelper.normalizeForStorage(eventDate, dateFormat),
                            timezoneId,
                            desc,
                            reminder
                        )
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
        var eventDate by remember(dateFormat) { mutableStateOf(DateFormatHelper.formatDate("2026-05-01", dateFormat)) }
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

        val adaptiveMetrics = LocalAdaptiveScreenMetrics.current
        AlertDialog(
            onDismissRequest = { showAddMemoryDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = responsiveDialogModifier(),
            title = { Text("Add Family Memory") },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = adaptiveMetrics.dialogMaxBodyHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Memory Title") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                            modifier = Modifier.fillMaxWidth()
                        )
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
                        OutlinedTextField(
                            value = eventDate,
                            onValueChange = { eventDate = it },
                            label = { Text("Date (${dateFormat.patternLabel})") },
                            placeholder = { Text("e.g. ${dateFormat.example}") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        OutlinedTextField(
                            value = desc,
                            onValueChange = { desc = it },
                            label = { Text("Story / Tradition Description") },
                            minLines = 3,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                            modifier = Modifier.fillMaxWidth()
                        )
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
                        onSaveMemory(
                            title,
                            desc,
                            memoryType,
                            DateFormatHelper.normalizeForStorage(eventDate, dateFormat),
                            mediaUri,
                            linkedIds.toList()
                        )
                        showAddMemoryDialog = false
                    }
                ) { Text("Save Memory") }
            },
            dismissButton = { TextButton(onClick = { showAddMemoryDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddLendingDialog) {
        AddOrEditLendingDialog(
            data = data,
            editingRecord = editingLendingRecord,
            initialPersonQuery = lendingPrefillQuery,
            startWithAddPersonExpanded = lendingStartInAddPerson,
            onDismiss = {
                showAddLendingDialog = false
                editingLendingRecord = null
            },
            onSave = onSaveLendingRecord,
            onQuickAddPerson = onQuickAddPersonForLending
        )
    }

    pendingDeleteEvent?.let { evt ->
        com.example.ui.components.ConfirmDeleteDialog(
            title = "Delete Event?",
            message = "Delete \"${evt.title}\"? This event and its reminder will be permanently removed.",
            confirmLabel = "Delete Event",
            confirmTestTag = "confirm_delete_event_button",
            onConfirm = { onDeleteEvent(evt.id) },
            onDismiss = { pendingDeleteEvent = null }
        )
    }

    pendingDeleteLending?.let { rec ->
        com.example.ui.components.ConfirmDeleteDialog(
            title = "Delete Record?",
            message = "Remove \"${rec.itemName}\" (${rec.directionEnum.displayLabel}) from Lent & Borrowed?",
            confirmLabel = "Delete",
            confirmTestTag = "confirm_delete_lending_button",
            onConfirm = { onDeleteLendingRecord(rec.id) },
            onDismiss = { pendingDeleteLending = null }
        )
    }
}
