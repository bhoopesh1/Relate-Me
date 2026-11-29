package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CallMerge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.LabelImportant
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.engine.FamilyBlockKind
import com.example.domain.engine.FamilyDisplayUnit
import com.example.domain.engine.PersonNameDisambiguator
import com.example.domain.i18n.ResolvedCallingName
import com.example.domain.model.Gender
import com.example.domain.model.KinshipKey
import com.example.domain.model.Person
import com.example.domain.model.ResolvedRelation
import com.example.domain.model.VerificationStatus
import com.example.ui.theme.DeceasedAccent
import com.example.ui.theme.DeceasedContainer
import com.example.ui.theme.DeceasedSurface
import com.example.ui.theme.HeritageNavy
import com.example.ui.theme.HeritageNavyContainer
import com.example.ui.theme.LivingAccent
import com.example.ui.theme.LivingContainer
import com.example.ui.theme.LivingSurface
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.SageTeal
import com.example.ui.theme.SageTealSoft
import com.example.ui.theme.VioletPlum
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarmGoldSoft

@Composable
fun AvatarBadge(
    person: Person,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    val bgColor = if (person.living) LivingContainer else DeceasedContainer
    val fgColor = if (person.living) LivingAccent else DeceasedAccent
    val initials = person.fullName
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        if (person.photoUri.isNotBlank()) {
            AsyncImage(
                model = person.photoUri,
                contentDescription = "Photo of ${person.fullName}",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}

@Composable
fun VerificationBadge(status: VerificationStatus, modifier: Modifier = Modifier) {
    val (bg, fg, icon) = when (status) {
        VerificationStatus.VERIFIED -> Triple(SageTealSoft, SageTeal, Icons.Filled.CheckCircle)
        VerificationStatus.COMMUNITY_REVIEW -> Triple(WarmGoldSoft, WarmGold, Icons.Filled.VerifiedUser)
        VerificationStatus.UNVERIFIED -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Filled.HelpOutline
        )
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = status.displayLabel, tint = fg, modifier = Modifier.size(14.dp))
            Text(
                text = status.displayLabel,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                maxLines = 1
            )
        }
    }
}

/**
 * Displays ALL active relationship names and multilingual calling names for one person
 * stacked sequentially DOWN BELOW their name/header, so dual/multiple relations (e.g.
 * Cross-Cousin + Brother-in-Law + Childhood Mentor) are never collapsed or hidden.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationNameStackBlock(
    relations: List<ResolvedRelation>,
    callingPairs: List<Pair<ResolvedRelation, List<ResolvedCallingName>>>,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val activeRelations = relations.filter { it.kinshipKey != KinshipKey.NO_VISIBLE_CONNECTION }
    if (activeRelations.isEmpty()) {
        val hint = relations.firstOrNull()?.missingLinkHint ?: "No visible connection yet"
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
    ) {
        if (activeRelations.size > 1) {
            Surface(
                color = WarmGoldSoft,
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Filled.Diversity3,
                        contentDescription = null,
                        tint = WarmGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${activeRelations.size} relationship names",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = WarmGold
                    )
                }
            }
        }

        val visibleList = activeRelations
        visibleList.forEachIndexed { idx, rel ->
            val accentColor = rel.customColorToken?.let { Color(it.hex) }
                ?: if (rel.kinshipKey == KinshipKey.CUSTOM) VioletPlum
                else if (idx == 0) HeritageNavy
                else SageTeal

            val matchingCalling = callingPairs.firstOrNull { it.first == rel }?.second.orEmpty()

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (rel.kinshipKey == KinshipKey.CUSTOM) Icons.Filled.LabelImportant else Icons.Filled.Link,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${idx + 1}. ${rel.displayTitle}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (rel.biologicalModifier.isNotBlank()) {
                            Surface(
                                color = HeritageNavyContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = rel.biologicalModifier,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HeritageNavy,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (!compact || activeRelations.size <= 3) {
                        Text(
                            text = rel.chainDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (compact) 2 else 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (matchingCalling.isNotEmpty()) {
                        val shownTerms = if (compact) matchingCalling.take(2) else matchingCalling
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            shownTerms.forEach { cn ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = "${cn.languageName}: ${cn.displayTerm}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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

@Composable
fun PersonSummaryCard(
    person: Person,
    relations: List<ResolvedRelation>,
    callingPairs: List<Pair<ResolvedRelation, List<ResolvedCallingName>>>,
    branchNames: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    displayNameByPersonId: Map<String, String> = emptyMap(),
) {
    val shownName = PersonNameDisambiguator.displayName(person, displayNameByPersonId)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("person_card_${person.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (person.living) LivingSurface else DeceasedSurface
        ),
        border = BorderStroke(1.5.dp, if (person.living) LivingAccent else DeceasedAccent)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarBadge(person = person, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = shownName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (person.birthOrderRank > 0L) {
                            Surface(
                                color = HeritageNavyContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "#${person.birthOrderRank}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = HeritageNavy,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (person.hiddenFromGuests) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = "Hidden from guests",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    val meta = listOfNotNull(
                        person.nickname.takeIf { it.isNotBlank() }?.let { "\"$it\"" },
                        person.city.takeIf { it.isNotBlank() },
                        person.birthDate.takeIf { it.isNotBlank() }?.take(4)
                    ).joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (branchNames.isNotEmpty()) {
                    AssistChip(
                        onClick = onClick,
                        label = {
                            Text(
                                text = if (branchNames.size == 1) branchNames.first() else "${branchNames.size} branches",
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            // All relation names and calling names stacked cleanly down below
            RelationNameStackBlock(
                relations = relations,
                callingPairs = callingPairs,
                compact = true
            )
        }
    }
}

/**
 * Renders a unified Family Block by default:
 * - Married couple + their unmarried dependents, OR
 * - Unmarried family household (unmarried parent + children or unmarried siblings).
 * Touching the single block smoothly expands a Split View showing every member inside the family block.
 */
@Composable
fun FamilyBlockSummaryCard(
    block: FamilyDisplayUnit.FamilyBlock,
    isSplit: Boolean,
    referencePersonId: String?,
    relationsByPersonId: Map<String, List<ResolvedRelation>>,
    callingNamesByPersonId: Map<String, List<Pair<ResolvedRelation, List<ResolvedCallingName>>>>,
    branchNamesForPerson: (String) -> List<String>,
    onToggleSplit: () -> Unit,
    onOpenPerson: (String) -> Unit,
    modifier: Modifier = Modifier,
    displayNameByPersonId: Map<String, String> = emptyMap(),
) {
    val headA = block.headPartnerA
    val headB = block.headPartnerB
    val dependents = block.unmarriedDependents
    val accentColor = if (block.isMarriedUnit) RoseCoral else HeritageNavy
    val headerAvatars = block.members.take(3)
    val extraAvatarCount = (block.members.size - headerAvatars.size).coerceAtLeast(0)

    val titleText = if (headB != null) {
        val base = PersonNameDisambiguator.formatCoupleTitle(headA, headB, displayNameByPersonId)
        if (dependents.isNotEmpty()) "$base (+${dependents.size})" else base
    } else {
        "${PersonNameDisambiguator.displayName(headA, displayNameByPersonId)}'s Family"
    }

    val subtitleText = buildString {
        if (headB != null) {
            val relA = if (headA.id == referencePersonId) "Self"
            else relationsByPersonId[headA.id]?.firstOrNull()?.displayTitle ?: "Partner"
            val relB = if (headB.id == referencePersonId) "Self"
            else relationsByPersonId[headB.id]?.firstOrNull()?.displayTitle ?: "Spouse"
            append("$relA & $relB")
            if (dependents.isNotEmpty()) {
                append(" • ${dependents.size} unmarried")
            }
            block.marriageRelationship?.startDate?.takeIf { it.isNotBlank() }?.let {
                append(" • Since $it")
            }
        } else if (block.blockKind == FamilyBlockKind.SINGLE_PARENT_FAMILY) {
            append("Children (${dependents.size}): ")
            append(dependents.joinToString(", ") { PersonNameDisambiguator.displayName(it, displayNameByPersonId) })
        } else {
            append("Siblings (${block.members.size}): ")
            append(dependents.joinToString(", ") { PersonNameDisambiguator.displayName(it, displayNameByPersonId) })
        }
    }

    AnimatedContent(
        targetState = isSplit,
        transitionSpec = {
            fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
        },
        label = "family_block_split_transition",
        modifier = modifier.fillMaxWidth()
    ) { split ->
        if (!split) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("family_block_card_${block.unitId}")
                    .clickable(onClick = onToggleSplit),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val avatarBoxW = when (headerAvatars.size) {
                            1 -> 46.dp
                            2 -> 74.dp
                            else -> if (extraAvatarCount > 0) 104.dp else 94.dp
                        }
                        Box(modifier = Modifier.width(avatarBoxW), contentAlignment = Alignment.CenterStart) {
                            headerAvatars.forEachIndexed { idx, member ->
                                AvatarBadge(
                                    person = member,
                                    size = 40.dp,
                                    modifier = Modifier
                                        .offset(x = (idx * 22).dp)
                                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                )
                            }
                            if (extraAvatarCount > 0) {
                                Surface(
                                    color = accentColor,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .offset(x = (headerAvatars.size * 22).dp)
                                        .size(28.dp)
                                        .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "+$extraAvatarCount",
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
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            color = accentColor.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.OpenInFull,
                                    contentDescription = "Split family block to view details",
                                    tint = accentColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Split",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val memberPreview = block.members.joinToString(" • ") {
                        PersonNameDisambiguator.displayName(it, displayNameByPersonId)
                    }
                    Text(
                        text = "$memberPreview — Tap block to open split view",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("family_split_container_${block.unitId}"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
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
                                if (block.isMarriedUnit) Icons.Filled.Favorite else Icons.Filled.Diversity3,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (block.isMarriedUnit) {
                                    "Family Block (${block.members.size}) • Split View"
                                } else {
                                    "Unmarried Family (${block.members.size}) • Split View"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                        AssistChip(
                            onClick = onToggleSplit,
                            modifier = Modifier.testTag("merge_family_button_${block.unitId}"),
                            leadingIcon = {
                                Icon(Icons.Filled.CallMerge, contentDescription = "Merge family block", modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Merge") }
                        )
                    }

                    if (headB != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min)
                                .drawBehind {
                                    val midX = size.width / 2f
                                    val midY = size.height / 2f
                                    // Horizontal marriage bridge between Husband and Wife
                                    drawLine(
                                        color = RoseCoral.copy(alpha = 0.7f),
                                        start = Offset(midX - 20.dp.toPx(), midY),
                                        end = Offset(midX + 20.dp.toPx(), midY),
                                        strokeWidth = 2.5.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                    // Vertical stem descending from between Husband & Wife to children
                                    if (dependents.isNotEmpty()) {
                                        drawLine(
                                            color = HeritageNavy.copy(alpha = 0.65f),
                                            start = Offset(midX, midY),
                                            end = Offset(midX, size.height + 12.dp.toPx()),
                                            strokeWidth = 2.5.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SplitPersonDetailBlock(
                                person = headA,
                                isReference = headA.id == referencePersonId,
                                relations = relationsByPersonId[headA.id].orEmpty(),
                                callingPairs = callingNamesByPersonId[headA.id].orEmpty(),
                                branchNames = branchNamesForPerson(headA.id),
                                displayNameByPersonId = displayNameByPersonId,
                                onClick = { onOpenPerson(headA.id) },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )

                            Box(
                                modifier = Modifier.width(34.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = CircleShape,
                                    border = BorderStroke(1.5.dp, RoseCoral),
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.Favorite,
                                            contentDescription = "Married link",
                                            tint = RoseCoral,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            SplitPersonDetailBlock(
                                person = headB,
                                isReference = headB.id == referencePersonId,
                                relations = relationsByPersonId[headB.id].orEmpty(),
                                callingPairs = callingNamesByPersonId[headB.id].orEmpty(),
                                branchNames = branchNamesForPerson(headB.id),
                                displayNameByPersonId = displayNameByPersonId,
                                onClick = { onOpenPerson(headB.id) },
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    } else {
                        SplitPersonDetailBlock(
                            person = headA,
                            isReference = headA.id == referencePersonId,
                            relations = relationsByPersonId[headA.id].orEmpty(),
                            callingPairs = callingNamesByPersonId[headA.id].orEmpty(),
                            branchNames = branchNamesForPerson(headA.id),
                            displayNameByPersonId = displayNameByPersonId,
                            onClick = { onOpenPerson(headA.id) }
                        )
                    }

                    if (dependents.isNotEmpty()) {
                        val sectionLabel = when (block.blockKind) {
                            FamilyBlockKind.SIBLING_HOUSEHOLD -> "Unmarried Siblings (${dependents.size})"
                            else -> "Children in This Family (${dependents.size})"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = accentColor.copy(alpha = 0.3f))
                            Surface(
                                color = accentColor.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = sectionLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            HorizontalDivider(modifier = Modifier.weight(1f), color = accentColor.copy(alpha = 0.3f))
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            dependents.forEachIndexed { idx, member ->
                                val isLast = idx == dependents.lastIndex
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .drawBehind {
                                            val stemX = 10.dp.toPx()
                                            val midY = size.height / 2f
                                            val branchEnd = 22.dp.toPx()
                                            val lineColor = accentColor.copy(alpha = 0.55f)
                                            // Vertical trunk down to midY (and continuing if more children follow)
                                            drawLine(
                                                color = lineColor,
                                                start = Offset(stemX, 0f),
                                                end = Offset(stemX, if (isLast) midY else size.height + 10.dp.toPx()),
                                                strokeWidth = 2.5.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                            // Horizontal branch tick into child card
                                            drawLine(
                                                color = lineColor,
                                                start = Offset(stemX, midY),
                                                end = Offset(branchEnd, midY),
                                                strokeWidth = 2.5.dp.toPx(),
                                                cap = StrokeCap.Round
                                            )
                                            drawCircle(
                                                color = accentColor,
                                                radius = 3.5.dp.toPx(),
                                                center = Offset(stemX, midY)
                                            )
                                        }
                                        .padding(start = 24.dp)
                                ) {
                                    SplitPersonDetailBlock(
                                        person = member,
                                        isReference = member.id == referencePersonId,
                                        relations = relationsByPersonId[member.id].orEmpty(),
                                        callingPairs = callingNamesByPersonId[member.id].orEmpty(),
                                        branchNames = branchNamesForPerson(member.id),
                                        displayNameByPersonId = displayNameByPersonId,
                                        onClick = { onOpenPerson(member.id) }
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

@Composable
private fun SplitPersonDetailBlock(
    person: Person,
    isReference: Boolean,
    relations: List<ResolvedRelation>,
    callingPairs: List<Pair<ResolvedRelation, List<ResolvedCallingName>>>,
    branchNames: List<String>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    displayNameByPersonId: Map<String, String> = emptyMap(),
) {
    val shownName = PersonNameDisambiguator.displayName(person, displayNameByPersonId)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("split_person_detail_${person.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (person.living) LivingSurface else DeceasedSurface
        ),
        border = BorderStroke(1.5.dp, if (person.living) LivingAccent else DeceasedAccent)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AvatarBadge(person = person, size = 44.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = shownName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (person.birthOrderRank > 0L) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.testTag("person_order_badge_${person.id}")
                            ) {
                                Text(
                                    text = "#${person.birthOrderRank}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (isReference) {
                            Surface(color = HeritageNavyContainer, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "Self",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = HeritageNavy,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    val detailLine = listOfNotNull(
                        person.nickname.takeIf { it.isNotBlank() }?.let { "\"$it\"" },
                        person.genderEnum.displayLabel.takeIf { person.genderEnum != Gender.UNKNOWN },
                        person.birthDate.takeIf { it.isNotBlank() }?.let { "Born $it" },
                        if (!person.living) "Remembered" else null
                    ).joinToString(" • ")
                    if (detailLine.isNotBlank()) {
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val locationOccupation = listOfNotNull(
                        listOfNotNull(person.city.takeIf { it.isNotBlank() }, person.country.takeIf { it.isNotBlank() })
                            .joinToString(", ")
                            .takeIf { it.isNotBlank() },
                        person.occupation.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (locationOccupation.isNotBlank()) {
                        Text(
                            text = locationOccupation,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open full profile",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (person.notes.isNotBlank()) {
                Text(
                    text = person.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (branchNames.isNotEmpty()) {
                Text(
                    text = "Trees: ${branchNames.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            RelationNameStackBlock(
                relations = relations,
                callingPairs = callingPairs,
                compact = true
            )
        }
    }
}
