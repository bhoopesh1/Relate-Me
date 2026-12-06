package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.domain.engine.DateFormatHelper
import com.example.domain.engine.PersonMemoriesHelper
import com.example.domain.engine.PersonNameDisambiguator
import com.example.domain.model.FamilyMemory
import com.example.domain.model.MemoryType
import com.example.domain.model.Person
import com.example.ui.theme.LocalAppDateFormat
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Compact folder-tab silhouette pill embedded inside each individual person card in Block View.
 * Shows an unmistakable folder shape + saved count and opens the spacious Special Memories Folder.
 */
@Composable
fun PersonFolderMiniTabButton(
    personName: String,
    memoryCount: Int,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasMemories = memoryCount > 0
    val folderBodyColor = if (hasMemories) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        accentColor.copy(alpha = 0.09f)
    }
    val folderBorderColor = if (hasMemories) {
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
    } else {
        accentColor.copy(alpha = 0.35f)
    }
    val folderInk = if (hasMemories) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        accentColor
    }

    Column(
        horizontalAlignment = Alignment.Start,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        // Folder upper ear tab so it immediately reads as a physical folder at every zoom level
        Surface(
            color = folderBodyColor,
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 5.dp),
            border = BorderStroke(0.9.dp, folderBorderColor),
            modifier = Modifier.padding(start = 2.dp)
        ) {
            Box(modifier = Modifier.width(12.dp).height(3.dp))
        }
        Surface(
            color = folderBodyColor,
            shape = RoundedCornerShape(
                topStart = 2.dp,
                topEnd = 6.dp,
                bottomStart = 6.dp,
                bottomEnd = 6.dp
            ),
            border = BorderStroke(0.9.dp, folderBorderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderOpen,
                    contentDescription = "Open special memories folder for $personName ($memoryCount)",
                    tint = folderInk,
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = if (hasMemories) "$memoryCount" else "+",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = folderInk,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Full-space, smooth, folder-styled dialog opened for an individual person in Block View.
 * Adding a new special memory smoothly inserts it at the top (index 0) and pushes older memories below.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PersonMemoryFolderDialog(
    person: Person,
    displayName: String,
    primaryRelationTitle: String,
    personMemories: List<FamilyMemory>,
    allPersons: List<Person>,
    displayNameByPersonId: Map<String, String>,
    onSaveMemory: (
        title: String,
        description: String,
        memoryType: MemoryType,
        eventDate: String,
        mediaUri: String,
        linkedPersonIds: List<String>,
    ) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val dateFormat = LocalAppDateFormat.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val todayIso = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
    var title by remember(person.id) { mutableStateOf("") }
    var story by remember(person.id) { mutableStateOf("") }
    var memoryDate by remember(person.id, dateFormat) {
        mutableStateOf(DateFormatHelper.formatDate(todayIso, dateFormat))
    }
    var memoryType by remember(person.id) { mutableStateOf(MemoryType.STORY) }
    var mediaUri by remember(person.id) { mutableStateOf("") }
    var isComposerExpanded by remember(person.id) {
        mutableStateOf(personMemories.isEmpty())
    }
    var pendingDeleteMemory by remember { mutableStateOf<FamilyMemory?>(null) }

    val openProgress = remember(person.id) { Animatable(0f) }
    LaunchedEffect(person.id) {
        openProgress.snapTo(0f)
        openProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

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

    val personMap = remember(allPersons) { allPersons.associateBy { it.id } }

    val folderTabSurface = lerp(
        MaterialTheme.colorScheme.tertiaryContainer,
        MaterialTheme.colorScheme.surface,
        0.18f
    )
    val folderShellSurface = lerp(
        MaterialTheme.colorScheme.surface,
        MaterialTheme.colorScheme.tertiaryContainer,
        0.12f
    )
    val folderOutline = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
    val canSave = title.isNotBlank() || story.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.98f)
                    .widthIn(max = 840.dp)
                    .fillMaxHeight(0.93f)
                    .graphicsLayer {
                        val t = openProgress.value.coerceIn(0f, 1f)
                        val scale = 0.93f + 0.07f * t
                        scaleX = scale
                        scaleY = scale
                        alpha = t
                        translationY = (1f - t) * 28f
                    }
                    .testTag("person_memory_folder_dialog")
            ) {
                // Physical Folder Ear Tab along the top edge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Surface(
                        color = folderTabSurface,
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 22.dp),
                        border = BorderStroke(1.3.dp, folderOutline),
                        shadowElevation = 2.dp,
                        modifier = Modifier.padding(start = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Special Memories Folder",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "${personMemories.size} saved",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Spacious Main Folder Body
                Surface(
                    color = folderShellSurface,
                    shape = RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 24.dp,
                        bottomStart = 24.dp,
                        bottomEnd = 24.dp
                    ),
                    border = BorderStroke(1.4.dp, folderOutline),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Folder Identity Header Strip
                        Surface(
                            color = folderTabSurface.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarBadge(person = person, size = 44.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$primaryRelationTitle • Newest added stays at top",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { isComposerExpanded = !isComposerExpanded },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("folder_toggle_add_memory")
                                ) {
                                    Icon(
                                        imageVector = if (isComposerExpanded) Icons.Filled.ExpandLess else Icons.Filled.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isComposerExpanded) "Hide Form" else "New Memory",
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("folder_close_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Close folder"
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = folderOutline.copy(alpha = 0.35f))

                        // Spacious Composer (Smoothly Expandable / Collapsible)
                        AnimatedVisibility(
                            visible = isComposerExpanded,
                            enter = fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                expandVertically(
                                    animationSpec = spring(
                                        dampingRatio = 0.88f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                ),
                            exit = fadeOut(tween(130)) +
                                shrinkVertically(animationSpec = tween(160))
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Add Special Memory with $displayName",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = title,
                                            onValueChange = { title = it },
                                            label = { Text("Headline / Memory Title") },
                                            placeholder = { Text("e.g. Temple festival evening") },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                            modifier = Modifier
                                                .weight(1.45f)
                                                .testTag("folder_memory_title_input")
                                        )
                                        OutlinedTextField(
                                            value = memoryDate,
                                            onValueChange = { memoryDate = it },
                                            label = { Text("Date") },
                                            placeholder = { Text(dateFormat.example) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf(
                                            MemoryType.STORY,
                                            MemoryType.PHOTO,
                                            MemoryType.TRADITION,
                                            MemoryType.EVENT
                                        ).forEach { mt ->
                                            FilterChip(
                                                selected = memoryType == mt,
                                                onClick = { memoryType = mt },
                                                label = { Text(mt.displayLabel, maxLines = 1, softWrap = false) }
                                            )
                                        }
                                    }

                                    OutlinedTextField(
                                        value = story,
                                        onValueChange = { story = it },
                                        label = { Text("Special Memory Details & Story") },
                                        placeholder = {
                                            Text("Write as much as you want about this moment, trip, gift, advice, or cherished story...")
                                        },
                                        minLines = 3,
                                        maxLines = 7,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("folder_memory_story_input")
                                    )

                                    if (mediaUri.isNotBlank()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            AsyncImage(
                                                model = mediaUri,
                                                contentDescription = "Selected memory photo",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                            Text(
                                                text = "Photo attached to this memory",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(onClick = { mediaUri = "" }) {
                                                Text("Remove")
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AddPhotoAlternate,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (mediaUri.isBlank()) "Attach Photo" else "Change Photo",
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Button(
                                            enabled = canSave,
                                            onClick = {
                                                val resolvedTitle = PersonMemoriesHelper.resolveMemoryTitle(title, story)
                                                val normalizedDate = DateFormatHelper.normalizeForStorage(
                                                    memoryDate.ifBlank { DateFormatHelper.formatDate(todayIso, dateFormat) },
                                                    dateFormat
                                                )
                                                onSaveMemory(
                                                    resolvedTitle,
                                                    story.trim(),
                                                    memoryType,
                                                    normalizedDate,
                                                    mediaUri,
                                                    listOf(person.id)
                                                )
                                                title = ""
                                                story = ""
                                                mediaUri = ""
                                                memoryType = MemoryType.STORY
                                                isComposerExpanded = false
                                                coroutineScope.launch {
                                                    listState.animateScrollToItem(0)
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("folder_save_memory_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Save to Folder", maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }

                        // Spacious Scrollable List of Saved Special Memories (newest pushes older down)
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("folder_memories_list"),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = 28.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            if (personMemories.isEmpty()) {
                                item(key = "empty_folder_card") {
                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.FolderOpen,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(40.dp)
                                            )
                                            Text(
                                                text = "$displayName's Memory Folder is empty",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "Save cherished stories, trips, family traditions, and photos here. Every new special memory appears right at the top and gently shifts older memories below.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!isComposerExpanded) {
                                                Spacer(Modifier.height(4.dp))
                                                Button(
                                                    onClick = { isComposerExpanded = true },
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Icon(Icons.Filled.Add, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Add First Special Memory")
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                itemsIndexed(
                                    items = personMemories,
                                    key = { _, mem -> mem.id }
                                ) { index, mem ->
                                    val memTypeEnum = MemoryType.safeValueOf(mem.memoryType)
                                    val memTypeIcon = when (memTypeEnum) {
                                        MemoryType.PHOTO -> Icons.Filled.PhotoLibrary
                                        MemoryType.TRADITION -> Icons.Filled.Bookmark
                                        MemoryType.EVENT -> Icons.Filled.Celebration
                                        else -> Icons.Filled.MenuBook
                                    }
                                    val otherLinkedNames = mem.linkedPersonIds
                                        .filter { it != person.id }
                                        .mapNotNull { pid ->
                                            personMap[pid]?.let { other ->
                                                PersonNameDisambiguator.displayName(other, displayNameByPersonId)
                                            }
                                        }

                                    Card(
                                        shape = RoundedCornerShape(18.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        border = BorderStroke(
                                            width = if (index == 0) 1.4.dp else 1.dp,
                                            color = if (index == 0) {
                                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        elevation = CardDefaults.cardElevation(
                                            defaultElevation = if (index == 0) 3.dp else 1.dp
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(
                                                fadeInSpec = tween(220),
                                                fadeOutSpec = tween(160),
                                                placementSpec = spring(
                                                    dampingRatio = 0.85f,
                                                    stiffness = Spring.StiffnessMediumLow
                                                )
                                            )
                                            .testTag("folder_memory_card_${mem.id}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(18.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                        shape = RoundedCornerShape(8.dp)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = memTypeIcon,
                                                                contentDescription = null,
                                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = memTypeEnum.displayLabel,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.SemiBold,
                                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                                            )
                                                        }
                                                    }
                                                    if (index == 0 && personMemories.size > 1) {
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                                            shape = RoundedCornerShape(8.dp)
                                                        ) {
                                                            Text(
                                                                text = "Newest",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                    if (mem.eventDate.isNotBlank()) {
                                                        Text(
                                                            text = DateFormatHelper.formatDate(mem.eventDate, dateFormat),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                IconButton(
                                                    onClick = { pendingDeleteMemory = mem },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("folder_delete_memory_${mem.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.DeleteOutline,
                                                        contentDescription = "Delete memory ${mem.title}",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }

                                            if (mem.mediaUri.isNotBlank()) {
                                                AsyncImage(
                                                    model = mem.mediaUri,
                                                    contentDescription = mem.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .heightIn(min = 160.dp, max = 260.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                )
                                            }

                                            Text(
                                                text = mem.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )

                                            if (mem.description.isNotBlank()) {
                                                Text(
                                                    text = mem.description,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    lineHeight = 22.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }

                                            if (otherLinkedNames.isNotEmpty()) {
                                                FlowRow(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    otherLinkedNames.forEach { otherName ->
                                                        Surface(
                                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                                            shape = RoundedCornerShape(8.dp)
                                                        ) {
                                                            Text(
                                                                text = "With $otherName",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
                    }
                }
            }
        }
    }

    pendingDeleteMemory?.let { toDelete ->
        ConfirmDeleteDialog(
            title = "Remove \"${toDelete.title}\"?",
            message = "This removes this special memory from $displayName's folder and your family memories timeline.",
            confirmLabel = "Remove Memory",
            confirmTestTag = "confirm_delete_folder_memory",
            onConfirm = { onDeleteMemory(toDelete.id) },
            onDismiss = { pendingDeleteMemory = null }
        )
    }
}
