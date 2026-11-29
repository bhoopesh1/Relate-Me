package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.engine.PersonNameDisambiguator
import com.example.domain.engine.RelationshipGraphEngine
import com.example.domain.engine.TreeConnectivityHelper
import com.example.domain.i18n.CallingNameResolver
import com.example.domain.i18n.LanguageRegistry
import com.example.domain.model.CallingNameTargetType
import com.example.domain.model.KinshipKey
import com.example.ui.components.PersonSummaryCard
import com.example.ui.components.RelationNameStackBlock
import com.example.ui.components.VerificationBadge
import com.example.ui.viewmodel.WorkspaceData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(
    data: WorkspaceData,
    primaryLang: String,
    secondaryLang: String,
    comparisonLangs: List<String>,
    regionCode: String,
    includeHiddenForSelf: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onOpenPerson: (String) -> Unit,
    onAddRelationBetween: (String, String) -> Unit,
    onSaveCustomCallingName: (CallingNameTargetType, String, String, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var personAId by remember(data.referencePerson?.id, data.persons) {
        mutableStateOf(data.referencePerson?.id ?: data.persons.firstOrNull()?.id.orEmpty())
    }
    var personBId by remember(data.persons) {
        mutableStateOf(data.persons.lastOrNull { it.id != personAId }?.id ?: data.persons.firstOrNull()?.id.orEmpty())
    }
    var expA by remember { mutableStateOf(false) }
    var expB by remember { mutableStateOf(false) }

    var smartQueryType by remember { mutableStateOf<String?>(null) }
    var customCallingDialogTarget by remember { mutableStateOf<Pair<String, KinshipKey>?>(null) }

    val activeLanguages = remember(primaryLang, secondaryLang, comparisonLangs) {
        (listOf(primaryLang, secondaryLang) + comparisonLangs).distinct()
    }

    val personA = data.persons.firstOrNull { it.id == personAId }
    val personB = data.persons.firstOrNull { it.id == personBId }

    val resolvedRelationsAB = remember(personAId, personBId, data.persons, data.relationships, includeHiddenForSelf) {
        if (personAId.isBlank() || personBId.isBlank()) emptyList()
        else RelationshipGraphEngine.findAllRelationships(
            fromPersonId = personAId,
            toPersonId = personBId,
            allPersons = data.persons,
            allRelationships = data.relationships,
            includeHidden = includeHiddenForSelf
        )
    }

    val callingMatrixAB = remember(resolvedRelationsAB, personAId, personBId, data.persons, activeLanguages, regionCode, data.callingNames) {
        CallingNameResolver.resolveAllCallingNamesForPerson(
            relations = resolvedRelationsAB.filter { it.kinshipKey != KinshipKey.NO_VISIBLE_CONNECTION },
            personId = personBId,
            languages = activeLanguages,
            regionCode = regionCode,
            customNames = data.callingNames,
            fromPersonId = personAId,
            personById = data.persons.associateBy { it.id }
        )
    }

    var includeUnconnectedTreesInSearch by remember { mutableStateOf(false) }

    val connectivityScope = remember(data.activeTree, data.trees, data.relationships) {
        TreeConnectivityHelper.computeScope(
            activeTree = data.activeTree,
            allTrees = data.trees,
            allRelationships = data.relationships,
            includeArchived = false
        )
    }

    val connectedPersonsForSearch = remember(data.persons, data.trees, connectivityScope) {
        if (connectivityScope.connectedPersonIds.isEmpty()) data.persons
        else data.persons.filter { it.id in connectivityScope.connectedPersonIds }
    }

    val connectedSearchResults = remember(
        searchQuery,
        connectedPersonsForSearch,
        data.trees,
        data.callingNames,
        data.relationsByPersonId,
        activeLanguages,
        regionCode,
        data.displayNameByPersonId
    ) {
        CallingNameResolver.searchPersonsMultilingual(
            query = searchQuery,
            persons = connectedPersonsForSearch,
            trees = data.trees,
            customNames = data.callingNames,
            relationsByPersonId = data.relationsByPersonId,
            activeLanguages = activeLanguages,
            regionCode = regionCode,
            displayNameByPersonId = data.displayNameByPersonId
        )
    }

    val allSearchResults = remember(
        searchQuery,
        data.persons,
        data.trees,
        data.callingNames,
        data.relationsByPersonId,
        activeLanguages,
        regionCode,
        data.displayNameByPersonId
    ) {
        CallingNameResolver.searchPersonsMultilingual(
            query = searchQuery,
            persons = data.persons,
            trees = data.trees,
            customNames = data.callingNames,
            relationsByPersonId = data.relationsByPersonId,
            activeLanguages = activeLanguages,
            regionCode = regionCode,
            displayNameByPersonId = data.displayNameByPersonId
        )
    }

    val searchResults = if (includeUnconnectedTreesInSearch) allSearchResults else connectedSearchResults
    val excludedUnconnectedCount = (allSearchResults.size - connectedSearchResults.size).coerceAtLeast(0)

    val smartResults = remember(smartQueryType, personAId, data.persons, data.relationships, includeHiddenForSelf) {
        if (personAId.isBlank() || smartQueryType == null) emptyList()
        else when (smartQueryType) {
            "COUSINS" -> RelationshipGraphEngine.findCousins(personAId, data.persons, data.relationships, includeHiddenForSelf)
            "MOTHER_SIBLINGS" -> RelationshipGraphEngine.findMothersSiblings(personAId, data.persons, data.relationships, includeHiddenForSelf)
            else -> emptyList()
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
            item {
                Text(
                    text = "Discover Relationships & Calling Names",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Multilingual Connected-Trees Search Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        label = { Text("Search across connected trees (name, city, relation)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("multilingual_search_input")
                    )
                    if (connectivityScope.connectedTreeIds.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = !includeUnconnectedTreesInSearch,
                                onClick = { includeUnconnectedTreesInSearch = false },
                                label = {
                                    Text(
                                        if (connectivityScope.unconnectedTreeIds.isEmpty()) {
                                            "Connected Trees (${connectivityScope.connectedTreeIds.size})"
                                        } else {
                                            "Connected Trees (${connectivityScope.connectedTreeIds.size}) • ${connectivityScope.unconnectedTreeIds.size} unconnected hidden"
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("search_scope_connected_chip")
                            )
                            if (connectivityScope.unconnectedTreeIds.isNotEmpty()) {
                                FilterChip(
                                    selected = includeUnconnectedTreesInSearch,
                                    onClick = { includeUnconnectedTreesInSearch = !includeUnconnectedTreesInSearch },
                                    label = {
                                        Text(
                                            if (excludedUnconnectedCount > 0 && !includeUnconnectedTreesInSearch) {
                                                "Include Unconnected ($excludedUnconnectedCount)"
                                            } else {
                                                "All Trees"
                                            }
                                        )
                                    },
                                    modifier = Modifier.testTag("search_scope_all_chip")
                                )
                            }
                        }
                    }
                }
            }

            // Guided Smart Queries
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = smartQueryType == "COUSINS",
                        onClick = { smartQueryType = if (smartQueryType == "COUSINS") null else "COUSINS" },
                        label = { Text("Show My Cousins") }
                    )
                    FilterChip(
                        selected = smartQueryType == "MOTHER_SIBLINGS",
                        onClick = { smartQueryType = if (smartQueryType == "MOTHER_SIBLINGS") null else "MOTHER_SIBLINGS" },
                        label = { Text("Mother's Siblings") }
                    )
                }
            }

            if (smartQueryType != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Smart Query Result (${smartResults.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (smartResults.isEmpty()) {
                                val refDisplay = personA?.let { PersonNameDisambiguator.displayName(it, data.displayNameByPersonId) } ?: "reference person"
                                Text("No matches found for $refDisplay.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                smartResults.forEach { (p, rels) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenPerson(p.id) }
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(PersonNameDisambiguator.displayName(p, data.displayNameByPersonId), fontWeight = FontWeight.SemiBold)
                                        Text(rels.joinToString(" • ") { it.displayTitle }, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // "How Am I Related?" Comparison Card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "How Are Two People Related?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = {
                                val temp = personAId
                                personAId = personBId
                                personBId = temp
                            }) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap Person A and Person B")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExposedDropdownMenuBox(
                                expanded = expA,
                                onExpandedChange = { expA = it },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = personA?.let { PersonNameDisambiguator.displayName(it, data.displayNameByPersonId) } ?: "Select",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("From") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expA) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = expA, onDismissRequest = { expA = false }) {
                                    data.persons.forEach { p ->
                                        DropdownMenuItem(
                                            text = { Text(PersonNameDisambiguator.displayName(p, data.displayNameByPersonId)) },
                                            onClick = { personAId = p.id; expA = false }
                                        )
                                    }
                                }
                            }

                            ExposedDropdownMenuBox(
                                expanded = expB,
                                onExpandedChange = { expB = it },
                                modifier = Modifier.weight(1f)
                            ) {
                                OutlinedTextField(
                                    value = personB?.let { PersonNameDisambiguator.displayName(it, data.displayNameByPersonId) } ?: "Select",
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("To") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expB) },
                                    modifier = Modifier.menuAnchor().fillMaxWidth()
                                )
                                ExposedDropdownMenu(expanded = expB, onDismissRequest = { expB = false }) {
                                    data.persons.forEach { p ->
                                        DropdownMenuItem(
                                            text = { Text(PersonNameDisambiguator.displayName(p, data.displayNameByPersonId)) },
                                            onClick = { personBId = p.id; expB = false }
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

                        Text(
                            text = "All Valid Relationship Names (${resolvedRelationsAB.count { it.kinshipKey != KinshipKey.NO_VISIBLE_CONNECTION }})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        // Stack ALL relationship names & paths down below
                        RelationNameStackBlock(
                            relations = resolvedRelationsAB,
                            callingPairs = callingMatrixAB,
                            compact = false
                        )

                        if (personAId.isNotBlank() && personBId.isNotBlank() && personAId != personBId) {
                            OutlinedButton(
                                onClick = { onAddRelationBetween(personAId, personBId) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("discover_add_another_relation")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Another / Custom Relation Between Them")
                            }
                        }
                    }
                }
            }

            // "How Do I Call Them?" Multilingual Matrix Card
            if (callingMatrixAB.isNotEmpty() && personB != null) {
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "How Do I Call ${PersonNameDisambiguator.displayName(personB, data.displayNameByPersonId)}?",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            callingMatrixAB.forEachIndexed { relIdx, (rel, terms) ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "As ${relIdx + 1}. ${rel.displayTitle}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            AssistChip(
                                                onClick = { customCallingDialogTarget = personB.id to rel.kinshipKey },
                                                label = { Text("Customize") },
                                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                            )
                                        }

                                        terms.forEach { resolved ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${resolved.languageName}: ${resolved.displayTerm}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    val sub = listOfNotNull(
                                                        resolved.transliteration.takeIf { it.isNotBlank() && it != resolved.displayTerm },
                                                        resolved.pronunciation.takeIf { it.isNotBlank() }?.let { "/$it/" },
                                                        resolved.layer.label
                                                    ).joinToString(" • ")
                                                    if (sub.isNotBlank()) {
                                                        Text(
                                                            text = sub,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                                VerificationBadge(resolved.verificationStatus)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Multilingual Search Results
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (searchQuery.isBlank()) {
                            if (includeUnconnectedTreesInSearch) "All Profiles (${searchResults.size})"
                            else "Connected Tree Profiles (${searchResults.size})"
                        } else {
                            "Matches for \"$searchQuery\" (${searchResults.size})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!includeUnconnectedTreesInSearch && excludedUnconnectedCount > 0 && searchQuery.isNotBlank()) {
                        Text(
                            text = "$excludedUnconnectedCount match(es) in unconnected trees hidden (no connection to active tree).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(searchResults, key = { it.id }) { person ->
                PersonSummaryCard(
                    person = person,
                    relations = data.relationsByPersonId[person.id].orEmpty(),
                    callingPairs = data.callingNamesByPersonId[person.id].orEmpty(),
                    branchNames = data.trees.filter { !it.archived && person.id in it.personIds }.map { it.treeName },
                    displayNameByPersonId = data.displayNameByPersonId,
                    onClick = { onOpenPerson(person.id) }
                )
            }
        }
    }

    // Custom Calling Name Dialog
    customCallingDialogTarget?.let { (targetPersonId, _) ->
        var lang by remember { mutableStateOf(secondaryLang) }
        var term by remember { mutableStateOf("") }
        var translit by remember { mutableStateOf("") }
        var pron by remember { mutableStateOf("") }
        var tradition by remember { mutableStateOf("") }
        var expLang by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { customCallingDialogTarget = null },
            title = { Text("Set Custom Calling Name") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposedDropdownMenuBox(expanded = expLang, onExpandedChange = { expLang = it }) {
                        OutlinedTextField(
                            value = LanguageRegistry.byCode(lang).let { "${it.englishName} (${it.nativeName})" },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Language") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expLang) },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )
                        ExposedDropdownMenu(expanded = expLang, onDismissRequest = { expLang = false }) {
                            LanguageRegistry.allLanguages.forEach { l ->
                                DropdownMenuItem(
                                    text = { Text("${l.englishName} (${l.nativeName})") },
                                    onClick = { lang = l.code; expLang = false }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = term,
                        onValueChange = { term = it },
                        label = { Text("Preferred Calling Term (e.g. பெரியப்பா / Tauji)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = translit,
                        onValueChange = { translit = it },
                        label = { Text("Transliteration (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pron,
                        onValueChange = { pron = it },
                        label = { Text("Pronunciation Guide (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tradition,
                        onValueChange = { tradition = it },
                        label = { Text("Family Tradition Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = term.isNotBlank(),
                    onClick = {
                        onSaveCustomCallingName(
                            CallingNameTargetType.PERSON,
                            targetPersonId,
                            lang,
                            term,
                            translit,
                            pron,
                            tradition
                        )
                        customCallingDialogTarget = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { customCallingDialogTarget = null }) { Text("Cancel") }
            }
        )
    }
}
