package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.CoupleGroupingHelper
import com.example.domain.engine.FamilyDisplayUnit
import com.example.domain.engine.FamilyGraphLayoutHelper
import com.example.domain.engine.PersonNameDisambiguator
import com.example.domain.engine.RelationshipGraphEngine
import com.example.domain.i18n.CallingNameResolver
import com.example.domain.model.BiologicalStatus
import com.example.domain.model.ConnectionStyleConfig
import com.example.domain.model.CustomCallingName
import com.example.domain.model.EdgeColorToken
import com.example.domain.model.EdgeLineStyle
import com.example.domain.model.KinshipKey
import com.example.domain.model.PartnershipStatus
import com.example.domain.model.Person
import com.example.domain.model.Relationship
import com.example.domain.model.RelationshipType
import com.example.domain.model.ResolvedRelation
import com.example.domain.model.TreeViewMode
import com.example.domain.model.VisualMode
import com.example.ui.theme.DeceasedAccent
import com.example.ui.theme.LivingAccent
import com.example.ui.theme.VioletPlum
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class RadialNodePlacement(
    val person: Person,
    val ringIndex: Int,
    val radiusPx: Float,
    val baseAngleRad: Double,
    val orbitSpeedMultiplier: Double,
    val directEdge: Relationship? = null,
    val neighborCount: Int = 0,
    val isCloseFamily: Boolean = false,
)

private data class StarDustPoint(
    val normX: Float,
    val normY: Float,
    val radiusDp: Float,
    val baseAlpha: Float,
    val phaseOffset: Float,
)

private sealed interface RealTreeNodeTarget {
    data class Individual(val person: Person) : RealTreeNodeTarget
    data class FamilyBranch(val block: FamilyDisplayUnit.FamilyBlock) : RealTreeNodeTarget
}

private data class RealTreePlacement(
    val id: String,
    val target: RealTreeNodeTarget,
    val worldOffset: Offset,
    val tier: Int, // < 0: roots (below), 0: mid-trunk boughs, > 0: canopy (above)
    val directEdge: Relationship? = null,
    val parentAttachmentId: String? = null,
    val leadPersonId: String,
    val neighborCount: Int = 0,
    val isRootAncestor: Boolean = false,
)

@Composable
fun CosmicTreeModesCanvas(
    persons: List<Person>,
    relationships: List<Relationship>,
    allPersons: List<Person>,
    allRelationships: List<Relationship>,
    callingNames: List<CustomCallingName>,
    referencePersonId: String?,
    displayNameByPersonId: Map<String, String>,
    visualMode: VisualMode,
    connectionStyleConfig: ConnectionStyleConfig,
    onOpenPerson: (String) -> Unit,
    onRequestLink: (sourcePerson: Person, targetPerson: Person?) -> Unit,
    modifier: Modifier = Modifier,
    treeViewMode: TreeViewMode = TreeViewMode.SINGLE_BRANCH,
    onTreeViewModeChange: (TreeViewMode) -> Unit = {},
    initialRelationsByPersonId: Map<String, List<ResolvedRelation>> = emptyMap(),
) {
    val visibleIdSet = remember(persons) { persons.map { it.id }.toSet() }
    val defaultRootId = remember(referencePersonId, persons) {
        referencePersonId?.takeIf { id -> persons.any { it.id == id } } ?: persons.firstOrNull()?.id
    }

    var focusPersonId by remember(defaultRootId, visualMode) { mutableStateOf(defaultRootId) }
    val focusBackStack = remember(defaultRootId, visualMode) { mutableStateListOf<String>() }
    var isOrbitAnimating by remember { mutableStateOf(true) }
    var showAllInBranch by remember { mutableStateOf(false) }
    var linkSourcePerson by remember { mutableStateOf<Person?>(null) }

    LaunchedEffect(visibleIdSet, defaultRootId) {
        if (focusPersonId == null || focusPersonId !in visibleIdSet) {
            focusPersonId = defaultRootId
            focusBackStack.clear()
        }
    }

    val focusPerson = remember(focusPersonId, persons) {
        persons.firstOrNull { it.id == focusPersonId } ?: persons.firstOrNull()
    }

    // Precompute wedding anniversary dates O(1) by personId and pair
    val anniversaryByPersonId = remember(allRelationships) {
        buildMap {
            allRelationships.forEach { rel ->
                if (rel.typeEnum == RelationshipType.PARTNERSHIP &&
                    rel.partnershipEnum == PartnershipStatus.MARRIED &&
                    rel.startDate.isNotBlank()
                ) {
                    val dateStr = rel.startDate.trim()
                    putIfAbsent(rel.personAId, dateStr)
                    putIfAbsent(rel.personBId, dateStr)
                }
            }
        }
    }
    val coupleAnniversaryByPair = remember(allRelationships) {
        buildMap {
            allRelationships.forEach { rel ->
                if (rel.typeEnum == RelationshipType.PARTNERSHIP &&
                    rel.partnershipEnum == PartnershipStatus.MARRIED &&
                    rel.startDate.isNotBlank()
                ) {
                    val key = minOf(rel.personAId, rel.personBId) to maxOf(rel.personAId, rel.personBId)
                    putIfAbsent(key, rel.startDate.trim())
                }
            }
        }
    }

    val focusIdForRelations = focusPerson?.id
    val focusRelationsByPersonId by produceState(
        initialValue = if (focusIdForRelations != null &&
            focusIdForRelations == referencePersonId &&
            initialRelationsByPersonId.isNotEmpty()
        ) {
            initialRelationsByPersonId
        } else {
            emptyMap()
        },
        focusIdForRelations,
        visibleIdSet,
        allPersons,
        allRelationships,
        callingNames,
        referencePersonId,
        initialRelationsByPersonId
    ) {
        val fid = focusIdForRelations
        if (fid == null) {
            value = emptyMap()
            return@produceState
        }
        if (fid == referencePersonId && initialRelationsByPersonId.isNotEmpty()) {
            value = initialRelationsByPersonId
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            RelationshipGraphEngine.findAllRelationshipsBatch(
                fromPersonId = fid,
                targetPersonIds = visibleIdSet,
                allPersons = allPersons,
                allRelationships = allRelationships
            ).mapValues { (targetId, rels) ->
                CallingNameResolver.applyCustomRelationshipTitles(
                    fromPersonId = fid,
                    targetPersonId = targetId,
                    relations = rels,
                    customNames = callingNames
                )
            }
        }
    }

    val directNeighborCountById = remember(persons, relationships) {
        val map = mutableMapOf<String, MutableSet<String>>()
        relationships.forEach { rel ->
            map.getOrPut(rel.personAId) { mutableSetOf() }.add(rel.personBId)
            map.getOrPut(rel.personBId) { mutableSetOf() }.add(rel.personAId)
        }
        map.mapValues { it.value.size }
    }

    val focusTransitionAnim = remember { Animatable(1f) }
    LaunchedEffect(focusPerson?.id, visualMode, treeViewMode) {
        focusTransitionAnim.snapTo(0.86f)
        focusTransitionAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    // Run infinite frame animations ONLY when actively orbiting in STAR_ORBIT; eliminates 60/120fps idle canvas redraws!
    val runOrbitLoop = visualMode == VisualMode.STAR_ORBIT && isOrbitAnimating
    var pausedPhaseRad by remember { mutableFloatStateOf(0f) }
    val activeOrbitPhaseState: State<Float>
    val activePulsePhaseState: State<Float>
    if (runOrbitLoop) {
        val infiniteTransition = rememberInfiniteTransition(label = "cosmic_orbit_transition")
        activeOrbitPhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 52_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "orbit_angle_rad"
        )
        activePulsePhaseState = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4_800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "star_pulse_phase"
        )
    } else {
        activeOrbitPhaseState = remember { mutableFloatStateOf(0f) }
        activePulsePhaseState = remember { mutableFloatStateOf(0f) }
    }
    val orbitPhaseProvider: () -> Double = {
        if (runOrbitLoop) {
            activeOrbitPhaseState.value.toDouble()
        } else {
            pausedPhaseRad.toDouble()
        }
    }

    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val backgroundStars = remember {
        List(75) { idx ->
            val seedA = ((idx * 73 + 19) % 100) / 100f
            val seedB = ((idx * 41 + 57) % 100) / 100f
            StarDustPoint(
                normX = seedA,
                normY = seedB,
                radiusDp = if (idx % 7 == 0) 2.2f else if (idx % 3 == 0) 1.5f else 1.0f,
                baseAlpha = 0.24f + ((idx * 17) % 55) / 100f,
                phaseOffset = (idx * 0.7f)
            )
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        val minZoom = 0.35f
        val maxZoom = 2.4f

        val ring1RadiusPx = with(density) { 215.dp.toPx() }
        val ring2RadiusPx = with(density) { 385.dp.toPx() }
        val ring3RadiusPx = with(density) { 555.dp.toPx() }
        val closeKinNearRadiusPx = with(density) { 155.dp.toPx() }
        val closeKinFlankRadiusPx = with(density) { 205.dp.toPx() }

        val centerFocus = focusPerson ?: return@BoxWithConstraints
        val isWholeRealTreeView = visualMode == VisualMode.REAL_TREE && treeViewMode == TreeViewMode.FULL_NETWORK

        val radialPlacements = remember(
            centerFocus.id,
            persons,
            relationships,
            visualMode,
            showAllInBranch,
            ring1RadiusPx,
            ring2RadiusPx,
            ring3RadiusPx,
            closeKinNearRadiusPx,
            closeKinFlankRadiusPx,
            directNeighborCountById
        ) {
            when (visualMode) {
                VisualMode.CONSTELLATION -> buildCloseFamilyConstellationPlacements(
                    centerPerson = centerFocus,
                    visiblePersons = persons,
                    visibleRels = relationships,
                    showAllInSky = showAllInBranch,
                    nearRadiusPx = closeKinNearRadiusPx,
                    flankRadiusPx = closeKinFlankRadiusPx,
                    outerRingPx = ring2RadiusPx,
                    neighborCounts = directNeighborCountById
                )
                VisualMode.REAL_TREE -> emptyList()
                else -> buildRadialPlacements(
                    centerPerson = centerFocus,
                    visiblePersons = persons,
                    visibleRels = relationships,
                    visualMode = visualMode,
                    showAllInBranch = showAllInBranch,
                    ring1Px = ring1RadiusPx,
                    ring2Px = ring2RadiusPx,
                    ring3Px = ring3RadiusPx,
                    neighborCounts = directNeighborCountById
                )
            }
        }

        val realTreePlacements = remember(
            visualMode,
            isWholeRealTreeView,
            centerFocus.id,
            persons,
            relationships,
            directNeighborCountById,
            density
        ) {
            if (visualMode != VisualMode.REAL_TREE) {
                emptyList()
            } else if (isWholeRealTreeView) {
                buildWholeRealTreePlacements(
                    centerPerson = centerFocus,
                    visiblePersons = persons,
                    visibleRels = relationships,
                    neighborCounts = directNeighborCountById,
                    density = density
                )
            } else {
                buildFamilyBranchRealTreePlacements(
                    centerPerson = centerFocus,
                    visiblePersons = persons,
                    visibleRels = relationships,
                    neighborCounts = directNeighborCountById,
                    density = density
                )
            }
        }

        val radialPlacementById = remember(radialPlacements) { radialPlacements.associateBy { it.person.id } }
        val realTreePlacementById = remember(realTreePlacements) { realTreePlacements.associateBy { it.id } }
        val realTreePlacementByPersonId = remember(realTreePlacements) {
            buildMap {
                realTreePlacements.forEach { p ->
                    when (val t = p.target) {
                        is RealTreeNodeTarget.Individual -> put(t.person.id, p)
                        is RealTreeNodeTarget.FamilyBranch -> {
                            t.block.members.forEach { m -> putIfAbsent(m.id, p) }
                        }
                    }
                }
            }
        }

        val maxWorldRadius = remember(radialPlacements, ring1RadiusPx) {
            (radialPlacements.maxOfOrNull { it.radiusPx } ?: ring1RadiusPx) + with(density) { 120.dp.toPx() }
        }

        fun resetFit() {
            val availW = (widthPx - with(density) { 40.dp.toPx() }).coerceAtLeast(120f)
            val availH = (heightPx - with(density) { 180.dp.toPx() }).coerceAtLeast(120f)
            if (visualMode == VisualMode.REAL_TREE) {
                val padX = with(density) { 125.dp.toPx() }
                val padY = with(density) { 115.dp.toPx() }
                var minX = -padX
                var maxX = padX
                var minY = -padY
                var maxY = padY
                realTreePlacements.forEach { p ->
                    minX = minOf(minX, p.worldOffset.x - padX)
                    maxX = maxOf(maxX, p.worldOffset.x + padX)
                    minY = minOf(minY, p.worldOffset.y - padY)
                    maxY = maxOf(maxY, p.worldOffset.y + padY)
                }
                val worldW = (maxX - minX).coerceAtLeast(1f)
                val worldH = (maxY - minY).coerceAtLeast(1f)
                val fitZoom = minOf(availW / worldW, availH / worldH, 1.0f).coerceIn(minZoom, maxZoom)
                val midX = (minX + maxX) / 2f
                val midY = (minY + maxY) / 2f
                zoom = fitZoom
                panOffset = Offset(
                    x = widthPx / 2f - midX * fitZoom,
                    y = (heightPx / 2f + with(density) { 18.dp.toPx() }) - midY * fitZoom
                )
            } else {
                val neededDiameter = (maxWorldRadius * 2f).coerceAtLeast(1f)
                val fitZoom = minOf(availW / neededDiameter, availH / neededDiameter, 1.0f).coerceIn(minZoom, maxZoom)
                zoom = fitZoom
                panOffset = Offset(widthPx / 2f, heightPx / 2f + with(density) { 18.dp.toPx() })
            }
        }

        LaunchedEffect(centerFocus.id, visualMode, treeViewMode, showAllInBranch, widthPx, heightPx) {
            resetFit()
        }

        fun zoomAt(targetZoom: Float, pivot: Offset, panDelta: Offset = Offset.Zero) {
            val oldZoom = zoom.coerceAtLeast(0.05f)
            val newZoom = targetZoom.coerceIn(minZoom, maxZoom)
            val ratio = newZoom / oldZoom
            panOffset = pivot + panDelta - (pivot - panOffset) * ratio
            zoom = newZoom
        }

        fun computeRadialWorldOffset(node: RadialNodePlacement): Offset {
            val angle = node.baseAngleRad + (orbitPhaseProvider() * node.orbitSpeedMultiplier)
            val rx = node.radiusPx
            val ry = if (visualMode == VisualMode.STAR_ORBIT) node.radiusPx * 0.84f else node.radiusPx
            val burst = focusTransitionAnim.value
            return Offset(
                x = (rx * cos(angle)).toFloat() * burst,
                y = (ry * sin(angle)).toFloat() * burst
            )
        }

        fun computeRealTreeWorldOffset(node: RealTreePlacement): Offset {
            val burst = focusTransitionAnim.value
            return Offset(
                x = node.worldOffset.x * burst,
                y = node.worldOffset.y * burst
            )
        }

        val isDarkCosmos = visualMode == VisualMode.STAR_ORBIT || visualMode == VisualMode.CONSTELLATION
        val primaryAccent = MaterialTheme.colorScheme.primary

        fun navigateToStar(targetPerson: Person) {
            val currentSource = linkSourcePerson
            if (currentSource != null) {
                if (currentSource.id == targetPerson.id) {
                    linkSourcePerson = null
                } else {
                    onRequestLink(currentSource, targetPerson)
                    linkSourcePerson = null
                }
                return
            }
            if (targetPerson.id == centerFocus.id) {
                onOpenPerson(targetPerson.id)
            } else {
                if (focusBackStack.lastOrNull() != centerFocus.id) {
                    focusBackStack.add(centerFocus.id)
                }
                focusPersonId = targetPerson.id
            }
        }

        val backdropModifier = if (isDarkCosmos) {
            Modifier.background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF142146),
                        Color(0xFF090F24),
                        Color(0xFF040712)
                    )
                )
            )
        } else {
            Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFE7F6EC),
                        Color(0xFFF6FBF6),
                        Color(0xFFF4EDE2)
                    )
                )
            )
        }

        val activeRings = remember(radialPlacements) {
            radialPlacements.map { it.ringIndex to it.radiusPx }.distinctBy { it.first }
        }
        val drawnConstellationEdges = remember(relationships, radialPlacementById, centerFocus.id) {
            val seen = mutableSetOf<String>()
            relationships.filter { rel ->
                val hasA = rel.personAId == centerFocus.id || rel.personAId in radialPlacementById
                val hasB = rel.personBId == centerFocus.id || rel.personBId in radialPlacementById
                if (!hasA || !hasB) return@filter false
                val pairKey = if (rel.typeEnum == RelationshipType.CUSTOM) rel.id
                else "${rel.typeEnum.name}_${minOf(rel.personAId, rel.personBId)}_${maxOf(rel.personAId, rel.personBId)}"
                seen.add(pairKey)
            }
        }

        val realTreeYRange = remember(realTreePlacements) {
            var deepestRoot = 120f
            var highestCanopy = -160f
            realTreePlacements.forEach { p ->
                if (p.tier < 0 && p.worldOffset.y > deepestRoot) deepestRoot = p.worldOffset.y
                if (p.tier > 0 && p.worldOffset.y < highestCanopy) highestCanopy = p.worldOffset.y
            }
            deepestRoot to highestCanopy
        }
        val edgeSpecByRelId = remember(relationships, connectionStyleConfig) {
            relationships.associate { rel -> rel.id to resolveEdgeVisualSpec(rel, connectionStyleConfig) }
        }

        Box(
            contentAlignment = androidx.compose.ui.AbsoluteAlignment.TopLeft,
            modifier = Modifier
                .fillMaxSize()
                .then(backdropModifier)
                .clipToBounds()
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, gestureZoom, _ ->
                        zoomAt(
                            targetZoom = zoom * gestureZoom,
                            pivot = centroid,
                            panDelta = pan
                        )
                    }
                }
        ) {
            // Layer 1: Cosmic Sky, Orbital Tracks / Petals, & Styled Connection Beams (reads animated states ONLY in DrawScope!)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val curZoom = zoom
                val curPan = panOffset
                val centerScreen = curPan
                val curPulse = activePulsePhaseState.value

                if (isDarkCosmos) {
                    backgroundStars.forEach { star ->
                        val alpha = if (runOrbitLoop) {
                            (star.baseAlpha * (0.55f + 0.45f * sin(curPulse + star.phaseOffset))).coerceIn(0.15f, 1f)
                        } else {
                            star.baseAlpha
                        }
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = star.radiusDp * density.density,
                            center = Offset(star.normX * size.width, star.normY * size.height)
                        )
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                WarmGold.copy(alpha = 0.22f),
                                primaryAccent.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = centerScreen,
                            radius = (195.dp.toPx() * curZoom).coerceAtLeast(60f)
                        ),
                        radius = (195.dp.toPx() * curZoom).coerceAtLeast(60f),
                        center = centerScreen
                    )
                }

                // Concentric orbit / close-kin constellation guide rings
                activeRings.forEach { (_, radPx) ->
                    val rx = radPx * curZoom
                    val ry = if (visualMode == VisualMode.STAR_ORBIT) rx * 0.84f else rx
                    when (visualMode) {
                        VisualMode.STAR_ORBIT -> {
                            drawOval(
                                color = Color.White.copy(alpha = 0.18f),
                                topLeft = Offset(centerScreen.x - rx, centerScreen.y - ry),
                                size = Size(rx * 2f, ry * 2f),
                                style = Stroke(
                                    width = (1.3f * curZoom).coerceAtLeast(1f),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f * curZoom, 10f * curZoom), 0f)
                                )
                            )
                        }
                        VisualMode.CONSTELLATION -> {
                            drawCircle(
                                color = Color(0xFF93C5FD).copy(alpha = 0.12f),
                                radius = rx,
                                center = centerScreen,
                                style = Stroke(width = 1f)
                            )
                        }
                        VisualMode.REAL_TREE -> Unit
                        else -> Unit
                    }
                }

                fun screenPosForRadial(personId: String): Offset? {
                    if (personId == centerFocus.id) return centerScreen
                    val placement = radialPlacementById[personId] ?: return null
                    val w = computeRadialWorldOffset(placement)
                    return Offset(w.x * curZoom + curPan.x, w.y * curZoom + curPan.y)
                }

                fun screenPosForRealTreeNode(nodeId: String): Offset? {
                    if (nodeId == centerFocus.id) return centerScreen
                    val placement = realTreePlacementById[nodeId] ?: realTreePlacementByPersonId[nodeId] ?: return null
                    val w = computeRealTreeWorldOffset(placement)
                    return Offset(w.x * curZoom + curPan.x, w.y * curZoom + curPan.y)
                }

                if (visualMode == VisualMode.REAL_TREE) {
                    val deepestRootWorldY = realTreeYRange.first
                    val highestCanopyWorldY = realTreeYRange.second

                    // Earthy root mound beneath roots
                    val soilTopY = centerScreen.y + 42.dp.toPx() * curZoom
                    val moundH = (deepestRootWorldY * curZoom + 120.dp.toPx() * curZoom).coerceAtLeast(190.dp.toPx() * curZoom)
                    val moundW = if (isWholeRealTreeView) 620.dp.toPx() * curZoom else 480.dp.toPx() * curZoom
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF8D6E63).copy(alpha = 0.24f),
                                Color(0xFFA1887F).copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(centerScreen.x, soilTopY + moundH * 0.40f),
                            radius = (moundW * 0.55f).coerceAtLeast(80f)
                        ),
                        topLeft = Offset(centerScreen.x - moundW / 2f, soilTopY),
                        size = Size(moundW, moundH)
                    )

                    // Leafy botanical canopy halo covering all upper tiers
                    val canopyRadius = (abs(highestCanopyWorldY) * curZoom + 140.dp.toPx() * curZoom)
                        .coerceAtLeast(280.dp.toPx() * curZoom)
                    val canopyCenterY = centerScreen.y - canopyRadius * 0.38f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF22C55E).copy(alpha = 0.14f),
                                Color(0xFF15803D).copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(centerScreen.x, canopyCenterY),
                            radius = canopyRadius
                        ),
                        radius = canopyRadius,
                        center = Offset(centerScreen.x, canopyCenterY)
                    )

                    // Tapered central tree trunk silhouette spanning root collar to upper crown
                    val trunkHalfTop = 14.dp.toPx() * curZoom
                    val trunkHalfBottom = 28.dp.toPx() * curZoom
                    val trunkBottomY = centerScreen.y + 78.dp.toPx() * curZoom
                    val trunkTopY = centerScreen.y - 68.dp.toPx() * curZoom
                    val trunkPath = Path().apply {
                        moveTo(centerScreen.x - trunkHalfBottom, trunkBottomY)
                        quadraticTo(
                            centerScreen.x - trunkHalfTop * 1.08f,
                            centerScreen.y,
                            centerScreen.x - trunkHalfTop,
                            trunkTopY
                        )
                        lineTo(centerScreen.x + trunkHalfTop, trunkTopY)
                        quadraticTo(
                            centerScreen.x + trunkHalfTop * 1.08f,
                            centerScreen.y,
                            centerScreen.x + trunkHalfBottom,
                            trunkBottomY
                        )
                        close()
                    }
                    drawPath(path = trunkPath, color = Color(0xFF6D4C41).copy(alpha = 0.88f))
                }

                // Connection lines
                when (visualMode) {
                    VisualMode.CONSTELLATION -> {
                        drawnConstellationEdges.forEach { rel ->
                            val sA = screenPosForRadial(rel.personAId) ?: return@forEach
                            val sB = screenPosForRadial(rel.personBId) ?: return@forEach
                            val touchesFocal = rel.personAId == centerFocus.id || rel.personBId == centerFocus.id
                            val bothCloseKin = (rel.personAId == centerFocus.id || radialPlacementById[rel.personAId]?.isCloseFamily == true) &&
                                (rel.personBId == centerFocus.id || radialPlacementById[rel.personBId]?.isCloseFamily == true)
                            val spec = edgeSpecByRelId[rel.id] ?: resolveEdgeVisualSpec(rel, connectionStyleConfig)
                            val edgeColor = if (touchesFocal || bothCloseKin) spec.first else spec.first.copy(alpha = 0.32f)
                            val path = Path().apply {
                                moveTo(sA.x, sA.y)
                                lineTo(sB.x, sB.y)
                            }
                            if (touchesFocal || bothCloseKin) {
                                drawLine(
                                    color = spec.first.copy(alpha = if (touchesFocal) 0.28f else 0.16f),
                                    start = sA,
                                    end = sB,
                                    strokeWidth = (8.5f * curZoom).coerceAtLeast(3f)
                                )
                            }
                            drawStyledConnectionPath(
                                start = sA,
                                end = sB,
                                curvePath = path,
                                color = edgeColor,
                                strokeWidth = ((if (touchesFocal) 3.4f else if (bothCloseKin) 2.6f else 1.8f) * curZoom).coerceAtLeast(1.3f),
                                lineStyle = spec.second,
                                zoom = curZoom
                            )
                        }
                    }

                    VisualMode.REAL_TREE -> {
                        realTreePlacements.forEach { placement ->
                            val sTarget = screenPosForRealTreeNode(placement.id) ?: return@forEach
                            val parentCenter = placement.parentAttachmentId
                                ?.let { screenPosForRealTreeNode(it) }
                            val isRoot = placement.tier < 0
                            val barkOrigin = parentCenter ?: Offset(
                                centerScreen.x,
                                centerScreen.y + (if (isRoot) 36.dp.toPx() else -24.dp.toPx()) * curZoom
                            )
                            val rel = placement.directEdge
                            val (baseColor, lineStyle) = if (rel != null) {
                                edgeSpecByRelId[rel.id] ?: resolveEdgeVisualSpec(rel, connectionStyleConfig)
                            } else {
                                Color(0xFF15803D) to EdgeLineStyle.SOLID
                            }
                            val ctrlX = (barkOrigin.x + sTarget.x) * 0.5f +
                                (sTarget.x - barkOrigin.x) * (if (isRoot) -0.14f else 0.08f)
                            val ctrlY = if (isRoot) {
                                barkOrigin.y + (sTarget.y - barkOrigin.y) * 0.48f
                            } else {
                                barkOrigin.y + (sTarget.y - barkOrigin.y) * 0.34f
                            }
                            val branchPath = Path().apply {
                                moveTo(barkOrigin.x, barkOrigin.y)
                                quadraticTo(ctrlX, ctrlY, sTarget.x, sTarget.y)
                            }
                            val barkWidth = when {
                                abs(placement.tier) >= 2 -> 6.5f
                                isRoot -> 8.0f
                                else -> 9.2f
                            }
                            drawPath(
                                path = branchPath,
                                color = if (isRoot) Color(0xFF6D4C41).copy(alpha = 0.85f) else Color(0xFF5D4037).copy(alpha = 0.88f),
                                style = Stroke(width = (barkWidth * curZoom).coerceAtLeast(2.8f))
                            )
                            drawPath(
                                path = branchPath,
                                color = Color(0xFFA1887F).copy(alpha = 0.45f),
                                style = Stroke(width = (3.4f * curZoom).coerceAtLeast(1.4f))
                            )
                            drawStyledConnectionPath(
                                start = barkOrigin,
                                end = sTarget,
                                curvePath = branchPath,
                                color = baseColor.copy(alpha = if (rel != null) 0.72f else 0.38f),
                                strokeWidth = (2.0f * curZoom).coerceAtLeast(1.1f),
                                lineStyle = lineStyle,
                                zoom = curZoom
                            )
                        }
                    }

                    else -> {
                        radialPlacements.forEach { placement ->
                            val sTarget = screenPosForRadial(placement.person.id) ?: return@forEach
                            val rel = placement.directEdge
                            val (baseColor, lineStyle) = if (rel != null) {
                                edgeSpecByRelId[rel.id] ?: resolveEdgeVisualSpec(rel, connectionStyleConfig)
                            } else {
                                Color(0xFF94A3B8) to EdgeLineStyle.DOTTED
                            }
                            val dx = sTarget.x - centerScreen.x
                            val dy = sTarget.y - centerScreen.y
                            val ctrlX = (centerScreen.x + sTarget.x) / 2f - dy * 0.14f
                            val ctrlY = (centerScreen.y + sTarget.y) / 2f + dx * 0.14f
                            val beamPath = Path().apply {
                                moveTo(centerScreen.x, centerScreen.y)
                                quadraticTo(ctrlX, ctrlY, sTarget.x, sTarget.y)
                            }
                            if (visualMode == VisualMode.STAR_ORBIT && rel != null) {
                                drawPath(
                                    path = beamPath,
                                    color = baseColor.copy(alpha = 0.22f),
                                    style = Stroke(width = (8.0f * curZoom).coerceAtLeast(2.6f))
                                )
                            }
                            drawStyledConnectionPath(
                                start = centerScreen,
                                end = sTarget,
                                curvePath = beamPath,
                                color = baseColor.copy(alpha = if (rel != null) 0.90f else 0.45f),
                                strokeWidth = ((if (rel != null) 3.4f else 2.2f) * curZoom).coerceAtLeast(1.5f),
                                lineStyle = lineStyle,
                                zoom = curZoom
                            )
                        }
                    }
                }

                // Soft radiant corona flare behind center sun/star/trunk
                val sunPulse = if (runOrbitLoop) 1f + 0.08f * sin(curPulse) else 1f
                val sunGlowRadius = with(density) { 74.dp.toPx() } * curZoom * sunPulse
                val centerGlowColor = if (isDarkCosmos) WarmGold else primaryAccent
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            centerGlowColor.copy(alpha = 0.42f),
                            centerGlowColor.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = centerScreen,
                        radius = sunGlowRadius
                    ),
                    radius = sunGlowRadius,
                    center = centerScreen
                )
            }

            // Layer 2A: Satellite Relation Blocks positioned strictly inside graphicsLayer (zero frame recomposition!)
            if (visualMode == VisualMode.REAL_TREE) {
                realTreePlacements.forEach { placement ->
                    key("realtree_${placement.id}") {
                        val isLinkCandidate = linkSourcePerson != null && linkSourcePerson?.id != placement.leadPersonId
                        val rels = focusRelationsByPersonId[placement.leadPersonId].orEmpty()
                            .filter { it.kinshipKey != KinshipKey.NO_VISIBLE_CONNECTION }
                        val relationLabel = when {
                            rels.isNotEmpty() -> rels.first().displayTitle
                            placement.directEdge != null ->
                                placement.directEdge.typeEnum.name.lowercase().replace('_', ' ')
                            else -> "Branch Member"
                        }
                        val leafColor = placement.directEdge?.let { resolveEdgeVisualSpec(it, connectionStyleConfig).first }
                            ?: if (placement.isRootAncestor) Color(0xFF8D4E2A) else Color(0xFF15803D)

                        val nodeW = when (placement.target) {
                            is RealTreeNodeTarget.FamilyBranch -> 168.dp
                            is RealTreeNodeTarget.Individual -> 150.dp
                        }
                        val nodeModifier = Modifier
                            .unboundedNodeWidth(nodeW)
                            .graphicsLayer {
                                val curZoom = zoom
                                val curPan = panOffset
                                val worldPos = computeRealTreeWorldOffset(placement)
                                val sx = worldPos.x * curZoom + curPan.x
                                val sy = worldPos.y * curZoom + curPan.y
                                transformOrigin = TransformOrigin(0f, 0f)
                                scaleX = curZoom
                                scaleY = curZoom
                                translationX = sx - (size.width * curZoom) / 2f
                                translationY = sy - (size.height * curZoom) / 2f
                            }
                            .testTag("cosmic_star_node_${placement.id}")

                        when (val t = placement.target) {
                            is RealTreeNodeTarget.FamilyBranch -> {
                                val block = t.block
                                val headA = block.headPartnerA
                                val headB = block.headPartnerB
                                val blockAnniv = if (headB != null) {
                                    coupleAnniversaryByPair[minOf(headA.id, headB.id) to maxOf(headA.id, headB.id)].orEmpty()
                                } else {
                                    anniversaryByPersonId[headA.id].orEmpty()
                                }
                                RealTreeFamilyBranchNode(
                                    familyUnit = block,
                                    displayNameByPersonId = displayNameByPersonId,
                                    relationLabel = relationLabel,
                                    anniversaryDate = blockAnniv,
                                    accentColor = leafColor,
                                    isRootAncestor = placement.isRootAncestor,
                                    isLinkCandidate = isLinkCandidate,
                                    onClick = { navigateToStar(headA) },
                                    modifier = nodeModifier
                                )
                            }
                            is RealTreeNodeTarget.Individual -> {
                                val person = t.person
                                val displayName = PersonNameDisambiguator.displayName(person, displayNameByPersonId)
                                val anniversaryDate = anniversaryByPersonId[person.id].orEmpty()
                                RealTreeLeafNode(
                                    person = person,
                                    displayName = displayName,
                                    relationLabel = relationLabel,
                                    anniversaryDate = anniversaryDate,
                                    neighborCount = placement.neighborCount,
                                    accentColor = leafColor,
                                    isRootAncestor = placement.isRootAncestor,
                                    isLinkCandidate = isLinkCandidate,
                                    onClick = { navigateToStar(person) },
                                    modifier = nodeModifier
                                )
                            }
                        }
                    }
                }
            } else {
                radialPlacements.forEachIndexed { idx, placement ->
                    key("radial_${placement.person.id}") {
                        val person = placement.person
                        val rels = focusRelationsByPersonId[person.id].orEmpty()
                            .filter { it.kinshipKey != KinshipKey.NO_VISIBLE_CONNECTION }
                        val relationLabel = when {
                            placement.directEdge == null -> "Branch Member"
                            rels.isNotEmpty() -> rels.first().displayTitle
                            else -> placement.directEdge.typeEnum.name.lowercase().replace('_', ' ')
                        }
                        val displayName = PersonNameDisambiguator.displayName(person, displayNameByPersonId)
                        val anniversaryDate = anniversaryByPersonId[person.id].orEmpty()
                        val isLinkCandidate = linkSourcePerson != null && linkSourcePerson?.id != person.id
                        val starColor = placement.directEdge?.let { resolveEdgeVisualSpec(it, connectionStyleConfig).first }
                            ?: if (person.living) LivingAccent else DeceasedAccent

                        val nodeModifier = Modifier
                            .unboundedNodeWidth(154.dp)
                            .graphicsLayer {
                                val curZoom = zoom
                                val curPan = panOffset
                                val worldPos = computeRadialWorldOffset(placement)
                                val sx = worldPos.x * curZoom + curPan.x
                                val sy = worldPos.y * curZoom + curPan.y
                                transformOrigin = TransformOrigin(0f, 0f)
                                scaleX = curZoom
                                scaleY = curZoom
                                translationX = sx - (size.width * curZoom) / 2f
                                translationY = sy - (size.height * curZoom) / 2f
                            }
                            .testTag("cosmic_star_node_${person.id}")

                        when (visualMode) {
                            VisualMode.STAR_ORBIT -> PlanetOrbitNode(
                                person = person,
                                displayName = displayName,
                                relationLabel = relationLabel,
                                anniversaryDate = anniversaryDate,
                                relationType = placement.directEdge?.typeEnum,
                                neighborCount = placement.neighborCount,
                                accentColor = starColor,
                                isLinkCandidate = isLinkCandidate,
                                onClick = { navigateToStar(person) },
                                modifier = nodeModifier
                            )
                            VisualMode.CONSTELLATION -> ConstellationStarNode(
                                person = person,
                                displayName = displayName,
                                relationLabel = relationLabel,
                                anniversaryDate = anniversaryDate,
                                indexInChart = idx,
                                neighborCount = placement.neighborCount,
                                accentColor = starColor,
                                isLinkCandidate = isLinkCandidate,
                                onClick = { navigateToStar(person) },
                                modifier = nodeModifier
                            )
                            else -> Unit
                        }
                    }
                }
            }

            // Layer 2B: Central Focal Block
            key("center_${centerFocus.id}") {
                val centerDisplay = PersonNameDisambiguator.displayName(centerFocus, displayNameByPersonId)
                val centerAnniversary = anniversaryByPersonId[centerFocus.id].orEmpty()
                val isLinkSource = linkSourcePerson?.id == centerFocus.id
                val centerModifier = Modifier
                    .unboundedNodeWidth(196.dp)
                    .graphicsLayer {
                        val curZoom = zoom
                        val curPan = panOffset
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = curZoom
                        scaleY = curZoom
                        translationX = curPan.x - (size.width * curZoom) / 2f
                        translationY = curPan.y - (size.height * curZoom) / 2f
                    }
                    .testTag("cosmic_center_star_${centerFocus.id}")

                when (visualMode) {
                    VisualMode.STAR_ORBIT -> SolarSunFocalNode(
                        person = centerFocus,
                        displayName = centerDisplay,
                        anniversaryDate = centerAnniversary,
                        orbitCount = radialPlacements.size,
                        isLinkSource = isLinkSource,
                        onClick = { navigateToStar(centerFocus) },
                        modifier = centerModifier
                    )
                    VisualMode.CONSTELLATION -> PolarisCenterStarNode(
                        person = centerFocus,
                        displayName = centerDisplay,
                        anniversaryDate = centerAnniversary,
                        clusterCount = radialPlacements.size,
                        isLinkSource = isLinkSource,
                        onClick = { navigateToStar(centerFocus) },
                        modifier = centerModifier
                    )
                    VisualMode.REAL_TREE -> RealTreeTrunkFocalNode(
                        person = centerFocus,
                        displayName = centerDisplay,
                        anniversaryDate = centerAnniversary,
                        branchCount = realTreePlacements.size,
                        isLinkSource = isLinkSource,
                        onClick = { navigateToStar(centerFocus) },
                        modifier = centerModifier
                    )
                    else -> Unit
                }
            }

            // Top-Left Interactive Orbit / Constellation HUD
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .widthIn(max = 265.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (focusBackStack.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable {
                                        focusPersonId = focusBackStack.removeAt(focusBackStack.lastIndex)
                                    }
                                    .testTag("cosmic_orbit_back_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to previous star",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = if (visualMode == VisualMode.REAL_TREE) {
                                    Icons.Filled.Park
                                } else {
                                    Icons.Filled.AutoAwesome
                                },
                                contentDescription = null,
                                tint = if (visualMode == VisualMode.REAL_TREE) Color(0xFF15803D) else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = PersonNameDisambiguator.displayName(centerFocus, displayNameByPersonId),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when (visualMode) {
                                    VisualMode.REAL_TREE -> if (isWholeRealTreeView) {
                                        "Real Tree • Whole View (${realTreePlacements.size})"
                                    } else {
                                        "Real Tree • Family View (${realTreePlacements.size})"
                                    }
                                    VisualMode.CONSTELLATION -> "${visualMode.displayLabel} • ${radialPlacements.size} close kin"
                                    else -> "${visualMode.displayLabel} • ${radialPlacements.size} planets"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clickable { onOpenPerson(centerFocus.id) }
                                .testTag("cosmic_open_profile_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                                Text("Profile", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        val isLinking = linkSourcePerson != null
                        Surface(
                            color = if (isLinking) VioletPlum else MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .clickable {
                                    linkSourcePerson = if (isLinking) null else centerFocus
                                }
                                .testTag("cosmic_link_star_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isLinking) Icons.Filled.Close else Icons.Filled.Link,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = if (isLinking) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = if (isLinking) "Cancel Link" else "Link",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isLinking) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }

                        if (visualMode == VisualMode.REAL_TREE) {
                            Surface(
                                color = if (!isWholeRealTreeView) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clickable { onTreeViewModeChange(TreeViewMode.SINGLE_BRANCH) }
                                    .testTag("real_tree_family_view_chip")
                            ) {
                                Text(
                                    text = "Family View",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (!isWholeRealTreeView) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                color = if (isWholeRealTreeView) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clickable { onTreeViewModeChange(TreeViewMode.FULL_NETWORK) }
                                    .testTag("real_tree_whole_view_chip")
                            ) {
                                Text(
                                    text = "Tree View (Whole)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isWholeRealTreeView) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else if (visualMode == VisualMode.STAR_ORBIT) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clickable {
                                        if (isOrbitAnimating) {
                                            pausedPhaseRad = activeOrbitPhaseState.value
                                            isOrbitAnimating = false
                                        } else {
                                            isOrbitAnimating = true
                                        }
                                    }
                                    .testTag("cosmic_toggle_orbit_play")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isOrbitAnimating) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isOrbitAnimating) "Pause orbit" else "Resume orbit",
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(if (isOrbitAnimating) "Orbiting" else "Paused", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Surface(
                                color = if (showAllInBranch) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { showAllInBranch = !showAllInBranch }
                            ) {
                                Text(
                                    text = if (showAllInBranch) "All Branch" else "Direct Only",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else if (visualMode == VisualMode.CONSTELLATION) {
                            Surface(
                                color = if (showAllInBranch) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { showAllInBranch = !showAllInBranch }
                            ) {
                                Text(
                                    text = if (showAllInBranch) "Full Sky" else "Close Family",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (linkSourcePerson != null) {
                            "Tap another node to link with ${PersonNameDisambiguator.displayName(centerFocus, displayNameByPersonId)}"
                        } else if (visualMode == VisualMode.REAL_TREE) {
                            if (isWholeRealTreeView) {
                                "Roots = Ancestors • Leaves = Descendants across whole tree • Tap leaf to focus"
                            } else {
                                "Branch grouped into family clusters • Tap a family cluster to focus"
                            }
                        } else {
                            "Tap an outer ${if (visualMode == VisualMode.STAR_ORBIT) "planet" else "star"} to focus • Tap center for Profile"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 13.sp
                    )
                }
            }

            // Isolated Top-Right Zoom & Fit Controls so zoom slider changes never recompose the canvas nodes
            CosmicZoomControlsBar(
                zoomProvider = { zoom },
                minZoom = minZoom,
                maxZoom = maxZoom,
                onZoomOut = { zoomAt(zoom / 1.25f, Offset(widthPx / 2f, heightPx / 2f)) },
                onZoomIn = { zoomAt(zoom * 1.25f, Offset(widthPx / 2f, heightPx / 2f)) },
                onResetFit = { resetFit() },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            )
        }
    }
}

@Composable
private fun CosmicZoomControlsBar(
    zoomProvider: () -> Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onResetFit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val zoomPercent by remember(zoomProvider) { derivedStateOf { (zoomProvider() * 100f).roundToInt() } }
    val canZoomOut by remember(zoomProvider, minZoom) { derivedStateOf { zoomProvider() > minZoom + 0.01f } }
    val canZoomIn by remember(zoomProvider, maxZoom) { derivedStateOf { zoomProvider() < maxZoom - 0.01f } }
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                enabled = canZoomOut,
                onClick = onZoomOut,
                modifier = Modifier.testTag("cosmic_zoom_out")
            ) {
                Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out")
            }
            Text(
                text = "$zoomPercent%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            IconButton(
                enabled = canZoomIn,
                onClick = onZoomIn,
                modifier = Modifier.testTag("cosmic_zoom_in")
            ) {
                Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom in")
            }
            IconButton(
                onClick = onResetFit,
                modifier = Modifier.testTag("cosmic_zoom_reset")
            ) {
                Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Fit cosmic tree")
            }
        }
    }
}

/**
 * Anchors the Constellation tightly around very close relatives of [centerPerson]:
 * Spouse beside center, Parents clustered directly above, Children clustered below,
 * and Siblings/Guardians flanked closely at left & right.
 */
private fun buildCloseFamilyConstellationPlacements(
    centerPerson: Person,
    visiblePersons: List<Person>,
    visibleRels: List<Relationship>,
    showAllInSky: Boolean,
    nearRadiusPx: Float,
    flankRadiusPx: Float,
    outerRingPx: Float,
    neighborCounts: Map<String, Int>,
): List<RadialNodePlacement> {
    val personById = visiblePersons.associateBy { it.id }
    val spouses = mutableListOf<Pair<Person, Relationship>>()
    val parents = mutableListOf<Pair<Person, Relationship>>()
    val children = mutableListOf<Pair<Person, Relationship>>()
    val sideKin = mutableListOf<Pair<Person, Relationship>>()
    val placedIds = mutableSetOf(centerPerson.id)

    val parentIdsOfCenter = mutableSetOf<String>()
    visibleRels.forEach { rel ->
        if (rel.typeEnum == RelationshipType.PARENT_CHILD && rel.personBId == centerPerson.id) {
            parentIdsOfCenter.add(rel.personAId)
        }
    }

    visibleRels.forEach { rel ->
        val otherId = when {
            rel.personAId == centerPerson.id -> rel.personBId
            rel.personBId == centerPerson.id -> rel.personAId
            else -> return@forEach
        }
        val other = personById[otherId] ?: return@forEach
        if (!placedIds.add(otherId)) return@forEach
        when (rel.typeEnum) {
            RelationshipType.PARTNERSHIP -> spouses.add(other to rel)
            RelationshipType.PARENT_CHILD -> {
                if (rel.personBId == centerPerson.id) parents.add(other to rel)
                else children.add(other to rel)
            }
            RelationshipType.SIBLING_FALLBACK,
            RelationshipType.GUARDIANSHIP,
            RelationshipType.CUSTOM -> sideKin.add(other to rel)
        }
    }

    // Also include biological/full/half siblings connected via shared parents as close kin!
    if (parentIdsOfCenter.isNotEmpty()) {
        visibleRels.forEach { rel ->
            if (rel.typeEnum == RelationshipType.PARENT_CHILD && rel.personAId in parentIdsOfCenter) {
                val siblingId = rel.personBId
                val sibling = personById[siblingId] ?: return@forEach
                if (placedIds.add(siblingId)) {
                    sideKin.add(sibling to rel)
                }
            }
        }
    }

    val sortedParents = CoupleGroupingHelper.sortByPersonBirthOrder(parents, { it.first })
    val sortedChildren = CoupleGroupingHelper.sortByPersonBirthOrder(children, { it.first })
    val sortedSpouses = CoupleGroupingHelper.sortByPersonBirthOrder(spouses, { it.first })
    val sortedSideKin = CoupleGroupingHelper.sortByPersonBirthOrder(sideKin, { it.first })

    val placements = mutableListOf<RadialNodePlacement>()

    fun addArcGroup(
        items: List<Pair<Person, Relationship>>,
        centerAngleRad: Double,
        arcSpanRad: Double,
        baseRadius: Float,
        sweepDir: Double = 1.0,
    ) {
        val count = items.size
        if (count == 0) return
        items.forEachIndexed { i, (p, rel) ->
            val offsetT = if (count == 1) 0.0 else (i.toDouble() / (count - 1)) - 0.5
            val angle = centerAngleRad + sweepDir * offsetT * arcSpanRad
            val rJitter = if (i % 2 == 0) 1.0f else 1.14f
            placements.add(
                RadialNodePlacement(
                    person = p,
                    ringIndex = 1,
                    radiusPx = baseRadius * rJitter,
                    baseAngleRad = angle,
                    orbitSpeedMultiplier = 0.0,
                    directEdge = rel,
                    neighborCount = neighborCounts[p.id] ?: 0,
                    isCloseFamily = true
                )
            )
        }
    }

    // Parents cluster close above Polaris (-PI/2) left-to-right, Children below (+PI/2) 1st-born left -> last-born right
    addArcGroup(sortedParents, centerAngleRad = -PI / 2.0, arcSpanRad = PI * 0.42, baseRadius = nearRadiusPx * 1.08f, sweepDir = 1.0)
    addArcGroup(sortedChildren, centerAngleRad = PI / 2.0, arcSpanRad = PI * 0.56, baseRadius = nearRadiusPx * 1.12f, sweepDir = -1.0)
    // Spouse closest at right (0.0 rad), Siblings/closest ties flanked left top-to-bottom in birth order
    addArcGroup(sortedSpouses, centerAngleRad = 0.0, arcSpanRad = PI * 0.25, baseRadius = nearRadiusPx * 0.88f, sweepDir = 1.0)
    addArcGroup(sortedSideKin, centerAngleRad = PI, arcSpanRad = PI * 0.62, baseRadius = flankRadiusPx, sweepDir = -1.0)

    // Optionally add remaining branch members in outer sky if showAllInSky or no close kin exist
    val remaining = CoupleGroupingHelper.sortSiblingsByBirthOrder(visiblePersons.filter { it.id !in placedIds })
    if ((showAllInSky || placements.isEmpty()) && remaining.isNotEmpty()) {
        val count = remaining.size.coerceAtLeast(1)
        remaining.forEachIndexed { idx, p ->
            val angle = -PI / 2.0 + (2.0 * PI * idx / count) + (if (idx % 2 == 0) 0.1 else -0.1)
            val rad = outerRingPx * (if (idx % 2 == 0) 1.0f else 1.18f)
            placements.add(
                RadialNodePlacement(
                    person = p,
                    ringIndex = 2,
                    radiusPx = rad,
                    baseAngleRad = angle,
                    orbitSpeedMultiplier = 0.0,
                    directEdge = null,
                    neighborCount = neighborCounts[p.id] ?: 0,
                    isCloseFamily = false
                )
            )
        }
    }

    return placements
}

private fun buildRadialPlacements(
    centerPerson: Person,
    visiblePersons: List<Person>,
    visibleRels: List<Relationship>,
    visualMode: VisualMode,
    showAllInBranch: Boolean,
    ring1Px: Float,
    ring2Px: Float,
    ring3Px: Float,
    neighborCounts: Map<String, Int>,
): List<RadialNodePlacement> {
    val others = visiblePersons.filter { it.id != centerPerson.id }
    if (others.isEmpty()) return emptyList()
    val personById = visiblePersons.associateBy { it.id }

    val directEdgeByOtherId = mutableMapOf<String, Relationship>()
    visibleRels.forEach { rel ->
        when {
            rel.personAId == centerPerson.id && rel.personBId != centerPerson.id ->
                directEdgeByOtherId.putIfAbsent(rel.personBId, rel)
            rel.personBId == centerPerson.id && rel.personAId != centerPerson.id ->
                directEdgeByOtherId.putIfAbsent(rel.personAId, rel)
        }
    }

    val directNeighbors = directEdgeByOtherId.keys.mapNotNull { personById[it] }
        .groupBy { p ->
            when (directEdgeByOtherId[p.id]?.typeEnum) {
                RelationshipType.PARTNERSHIP -> 0
                RelationshipType.PARENT_CHILD -> 1
                RelationshipType.GUARDIANSHIP -> 2
                RelationshipType.SIBLING_FALLBACK -> 3
                RelationshipType.CUSTOM -> 4
                null -> 5
            }
        }
        .toSortedMap()
        .values
        .flatMap { CoupleGroupingHelper.sortSiblingsByBirthOrder(it) }

    val selectedList: List<Person> = when {
        visualMode == VisualMode.STAR_ORBIT && !showAllInBranch && directNeighbors.isNotEmpty() -> directNeighbors
        else -> {
            val adj = mutableMapOf<String, MutableList<String>>()
            visibleRels.forEach { r ->
                adj.getOrPut(r.personAId) { mutableListOf() }.add(r.personBId)
                adj.getOrPut(r.personBId) { mutableListOf() }.add(r.personAId)
            }
            val depth = mutableMapOf(centerPerson.id to 0)
            val queue = ArrayDeque<String>()
            queue.add(centerPerson.id)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                val d = depth[cur] ?: 0
                adj[cur].orEmpty().forEach { nxt ->
                    if (nxt !in depth) {
                        depth[nxt] = d + 1
                        queue.addLast(nxt)
                    }
                }
            }
            others
                .groupBy { (depth[it.id] ?: 99) * 2 + (if (it.id in directEdgeByOtherId) 0 else 1) }
                .toSortedMap()
                .values
                .flatMap { CoupleGroupingHelper.sortSiblingsByBirthOrder(it) }
        }
    }

    val ring1List = mutableListOf<Person>()
    val ring2List = mutableListOf<Person>()
    val ring3List = mutableListOf<Person>()

    selectedList.forEachIndexed { index, person ->
        when {
            index < 6 -> ring1List.add(person)
            index < 16 -> ring2List.add(person)
            else -> ring3List.add(person)
        }
    }

    val placements = mutableListOf<RadialNodePlacement>()

    fun appendRing(list: List<Person>, ringIdx: Int, radius: Float, angleOffsetRad: Double, speedMult: Double) {
        val count = list.size.coerceAtLeast(1)
        list.forEachIndexed { idx, p ->
            val angle = angleOffsetRad + (2.0 * PI * idx / count)
            placements.add(
                RadialNodePlacement(
                    person = p,
                    ringIndex = ringIdx,
                    radiusPx = radius,
                    baseAngleRad = angle,
                    orbitSpeedMultiplier = speedMult,
                    directEdge = directEdgeByOtherId[p.id],
                    neighborCount = neighborCounts[p.id] ?: 0,
                    isCloseFamily = p.id in directEdgeByOtherId
                )
            )
        }
    }

    appendRing(
        list = ring1List,
        ringIdx = 1,
        radius = ring1Px,
        angleOffsetRad = -PI / 2.0,
        speedMult = if (visualMode == VisualMode.STAR_ORBIT) 1.0 else 0.0
    )
    if (ring2List.isNotEmpty()) {
        appendRing(
            list = ring2List,
            ringIdx = 2,
            radius = ring2Px,
            angleOffsetRad = -PI / 2.0 + 0.3,
            speedMult = if (visualMode == VisualMode.STAR_ORBIT) -0.68 else 0.0
        )
    }
    if (ring3List.isNotEmpty()) {
        appendRing(
            list = ring3List,
            ringIdx = 3,
            radius = ring3Px,
            angleOffsetRad = -PI / 2.0 + 0.15,
            speedMult = if (visualMode == VisualMode.STAR_ORBIT) 0.45 else 0.0
        )
    }
    return placements
}

/**
 * Branch as Family View for Real Tree:
 * Groups households/couples into RealTreeFamilyBranchNode leaf clusters around [centerPerson]'s focal trunk.
 * Immediate household members (spouse / unmarried children) of [centerPerson] remain accessible as individual leaves,
 * while parent, sibling, child, and extended households render as grouped family branch clusters.
 */
private fun buildFamilyBranchRealTreePlacements(
    centerPerson: Person,
    visiblePersons: List<Person>,
    visibleRels: List<Relationship>,
    neighborCounts: Map<String, Int>,
    density: Density,
): List<RealTreePlacement> {
    if (visiblePersons.size <= 1) return emptyList()

    val units = CoupleGroupingHelper.buildDisplayUnits(
        persons = visiblePersons,
        relationships = visibleRels,
        referencePersonId = centerPerson.id
    )
    val levels = FamilyGraphLayoutHelper.computeGenerationLevels(
        persons = visiblePersons,
        relationships = visibleRels,
        referencePersonId = centerPerson.id
    )
    val centerLevel = levels[centerPerson.id] ?: 0

    val directEdgeByOtherId = mutableMapOf<String, Relationship>()
    val parentsByChild = mutableMapOf<String, MutableList<String>>()
    val childrenByParent = mutableMapOf<String, MutableList<String>>()
    val directSiblingIds = mutableSetOf<String>()
    visibleRels.forEach { rel ->
        when {
            rel.personAId == centerPerson.id && rel.personBId != centerPerson.id ->
                directEdgeByOtherId.putIfAbsent(rel.personBId, rel)
            rel.personBId == centerPerson.id && rel.personAId != centerPerson.id ->
                directEdgeByOtherId.putIfAbsent(rel.personAId, rel)
        }
        if (rel.typeEnum == RelationshipType.PARENT_CHILD) {
            parentsByChild.getOrPut(rel.personBId) { mutableListOf() }.add(rel.personAId)
            childrenByParent.getOrPut(rel.personAId) { mutableListOf() }.add(rel.personBId)
        } else if (rel.typeEnum == RelationshipType.SIBLING_FALLBACK) {
            if (rel.personAId == centerPerson.id) directSiblingIds.add(rel.personBId)
            if (rel.personBId == centerPerson.id) directSiblingIds.add(rel.personAId)
        }
    }
    val centerParentIds = parentsByChild[centerPerson.id].orEmpty().toSet()
    centerParentIds.forEach { pid ->
        childrenByParent[pid].orEmpty().forEach { cid ->
            if (cid != centerPerson.id) directSiblingIds.add(cid)
        }
    }

    val targets = mutableListOf<Triple<String, RealTreeNodeTarget, Int>>() // (id, target, tier)
    units.forEach { unit ->
        when (unit) {
            is FamilyDisplayUnit.Single -> {
                if (unit.person.id != centerPerson.id) {
                    val lvl = (levels[unit.person.id] ?: centerLevel) - centerLevel
                    val tier = when {
                        lvl < 0 -> lvl
                        lvl > 0 -> lvl
                        directEdgeByOtherId[unit.person.id]?.typeEnum == RelationshipType.PARENT_CHILD &&
                            directEdgeByOtherId[unit.person.id]?.personBId == centerPerson.id -> -1
                        directEdgeByOtherId[unit.person.id]?.typeEnum == RelationshipType.PARENT_CHILD &&
                            directEdgeByOtherId[unit.person.id]?.personAId == centerPerson.id -> 1
                        else -> 0
                    }
                    targets.add(Triple(unit.person.id, RealTreeNodeTarget.Individual(unit.person), tier))
                }
            }
            is FamilyDisplayUnit.FamilyBlock -> {
                if (unit.contains(centerPerson.id)) {
                    // Expand center's own nuclear unit into immediate leaves so the trunk stays single-rooted
                    unit.members.filter { it.id != centerPerson.id }.forEach { member ->
                        val edge = directEdgeByOtherId[member.id]
                        val tier = when {
                            edge?.typeEnum == RelationshipType.PARENT_CHILD && edge.personAId == centerPerson.id -> 1
                            edge?.typeEnum == RelationshipType.PARENT_CHILD && edge.personBId == centerPerson.id -> -1
                            else -> 0
                        }
                        targets.add(Triple(member.id, RealTreeNodeTarget.Individual(member), tier))
                    }
                } else {
                    val unitMinLvl = unit.members.minOfOrNull { (levels[it.id] ?: centerLevel) - centerLevel } ?: 0
                    val unitMaxLvl = unit.members.maxOfOrNull { (levels[it.id] ?: centerLevel) - centerLevel } ?: 0
                    val tier = when {
                        unitMinLvl < 0 -> unitMinLvl
                        unitMaxLvl > 0 -> unitMaxLvl
                        else -> 0
                    }
                    targets.add(Triple(unit.unitId, RealTreeNodeTarget.FamilyBranch(unit), tier))
                }
            }
        }
    }

    if (targets.isEmpty()) return emptyList()

    val rootItems = targets.filter { it.third < 0 }.sortedByDescending { it.third }
    val boughItems = targets.filter { it.third == 0 }
    val canopyItems = targets.filter { it.third > 0 }.sortedBy { it.third }

    val hGapPx = with(density) { 184.dp.toPx() }
    val tierYPx = with(density) { 185.dp.toPx() }
    val boughStartXPx = with(density) { 215.dp.toPx() }
    val result = mutableListOf<RealTreePlacement>()
    val placedX = mutableMapOf(centerPerson.id to 0f)

    fun findDirectEdgeForTarget(target: RealTreeNodeTarget): Relationship? {
        return when (target) {
            is RealTreeNodeTarget.Individual -> directEdgeByOtherId[target.person.id]
            is RealTreeNodeTarget.FamilyBranch -> target.block.members.firstNotNullOfOrNull { directEdgeByOtherId[it.id] }
        }
    }

    fun representativePersonOf(target: RealTreeNodeTarget): Person = when (target) {
        is RealTreeNodeTarget.Individual -> target.person
        is RealTreeNodeTarget.FamilyBranch -> {
            target.block.members.firstOrNull { member ->
                val pIds = parentsByChild[member.id].orEmpty()
                pIds.any { it == centerPerson.id || it in centerParentIds } || member.id in directSiblingIds
            } ?: if (target.block.blockKind == com.example.domain.engine.FamilyBlockKind.SIBLING_HOUSEHOLD) {
                CoupleGroupingHelper.sortSiblingsByBirthOrder(target.block.members).firstOrNull() ?: target.block.headPartnerA
            } else {
                target.block.headPartnerA
            }
        }
    }

    fun recordTargetX(target: RealTreeNodeTarget, x: Float) {
        when (target) {
            is RealTreeNodeTarget.Individual -> placedX[target.person.id] = x
            is RealTreeNodeTarget.FamilyBranch -> target.block.members.forEach { placedX[it.id] = x }
        }
    }

    fun leadPersonIdOf(target: RealTreeNodeTarget): String = when (target) {
        is RealTreeNodeTarget.Individual -> target.person.id
        is RealTreeNodeTarget.FamilyBranch -> target.block.headPartnerA.id
    }

    fun neighborCountOf(target: RealTreeNodeTarget): Int = when (target) {
        is RealTreeNodeTarget.Individual -> neighborCounts[target.person.id] ?: 0
        is RealTreeNodeTarget.FamilyBranch -> target.block.members.sumOf { neighborCounts[it.id] ?: 0 }
    }

    // Place Mid-Trunk Boughs first so Roots/Canopy can align with them: 1st-born -> last-born left-to-right
    val spouseBoughs = mutableListOf<Triple<String, RealTreeNodeTarget, Int>>()
    val siblingBoughs = mutableListOf<Triple<String, RealTreeNodeTarget, Int>>()
    val otherPeerBoughs = mutableListOf<Triple<String, RealTreeNodeTarget, Int>>()
    boughItems.forEach { item ->
        val isSpouse = findDirectEdgeForTarget(item.second)?.typeEnum == RelationshipType.PARTNERSHIP
        val rep = representativePersonOf(item.second)
        when {
            isSpouse -> spouseBoughs.add(item)
            rep.id in directSiblingIds -> siblingBoughs.add(item)
            else -> otherPeerBoughs.add(item)
        }
    }
    val orderedSpouseBoughs = CoupleGroupingHelper.sortByPersonBirthOrder(
        spouseBoughs,
        { representativePersonOf(it.second) }
    )
    val orderedOtherPeers = CoupleGroupingHelper.sortByPersonBirthOrder(
        otherPeerBoughs,
        { representativePersonOf(it.second) }
    )
    // Determine which siblings precede centerPerson (elder -> left) vs follow centerPerson (younger -> right)
    val siblingRepIds = siblingBoughs.associateBy { representativePersonOf(it.second).id }
    val siblingsWithCenter = CoupleGroupingHelper.sortSiblingsByBirthOrder(
        siblingBoughs.map { representativePersonOf(it.second) } + centerPerson
    )
    val centerSibIdx = siblingsWithCenter.indexOfFirst { it.id == centerPerson.id }
    val leftSiblings = mutableListOf<Triple<String, RealTreeNodeTarget, Int>>()
    val rightSiblings = mutableListOf<Triple<String, RealTreeNodeTarget, Int>>()
    siblingsWithCenter.forEachIndexed { idx, p ->
        val item = siblingRepIds[p.id] ?: return@forEachIndexed
        if (idx < centerSibIdx) leftSiblings.add(item) else rightSiblings.add(item)
    }
    val leftOtherHalf = orderedOtherPeers.size / 2
    val leftBoughs = leftSiblings + orderedOtherPeers.take(leftOtherHalf)
    val rightBoughs = orderedSpouseBoughs + rightSiblings + orderedOtherPeers.drop(leftOtherHalf)

    rightBoughs.forEachIndexed { idx, (id, target, _) ->
        val ring = idx / 2
        val x = boughStartXPx + ring * hGapPx
        val yStagger = ((idx % 2) * 140f - 50f) * density.density
        recordTargetX(target, x)
        result.add(
            RealTreePlacement(
                id = id,
                target = target,
                worldOffset = Offset(x, yStagger),
                tier = 0,
                directEdge = findDirectEdgeForTarget(target),
                leadPersonId = leadPersonIdOf(target),
                neighborCount = neighborCountOf(target),
                isRootAncestor = false
            )
        )
    }
    leftBoughs.forEachIndexed { idx, (id, target, _) ->
        // Reverse slot assignment so index 0 (1st-born) sits farthest left and younger siblings sit inward toward trunk
        val revIdx = leftBoughs.lastIndex - idx
        val ring = revIdx / 2
        val x = -(boughStartXPx + ring * hGapPx)
        val yStagger = ((revIdx % 2) * 140f - 50f) * density.density
        recordTargetX(target, x)
        result.add(
            RealTreePlacement(
                id = id,
                target = target,
                worldOffset = Offset(x, yStagger),
                tier = 0,
                directEdge = findDirectEdgeForTarget(target),
                leadPersonId = leadPersonIdOf(target),
                neighborCount = neighborCountOf(target),
                isRootAncestor = false
            )
        )
    }

    // Place Roots below trunk (sorted by birth order 1st-born -> last-born left-to-right within each tier)
    rootItems.groupBy { it.third }.toSortedMap(reverseOrder()).entries.forEachIndexed { rowIdx, (tier, rowItems) ->
        val orderedRow = CoupleGroupingHelper.sortByPersonBirthOrder(
            items = rowItems,
            personSelector = { representativePersonOf(it.second) }
        )
        val rowCount = orderedRow.size
        val yBase = (rowIdx + 1) * tierYPx
        orderedRow.forEachIndexed { colIdx, (id, target, _) ->
            val offsetT = colIdx - (rowCount - 1) / 2f
            val x = offsetT * hGapPx
            recordTargetX(target, x)
            val archDip = if (rowCount > 2) abs(offsetT) * with(density) { 14.dp.toPx() } else 0f
            result.add(
                RealTreePlacement(
                    id = id,
                    target = target,
                    worldOffset = Offset(x, yBase + archDip),
                    tier = tier,
                    directEdge = findDirectEdgeForTarget(target),
                    leadPersonId = leadPersonIdOf(target),
                    neighborCount = neighborCountOf(target),
                    isRootAncestor = true
                )
            )
        }
    }

    // Place Canopy Tiers above trunk (grouped by parent X left-to-right, and 1st-born -> last-born within same parent)
    val maxPerCanopyRow = 4
    var canopyVisualRow = 0
    canopyItems.groupBy { it.third }.toSortedMap().forEach { (tier, tierItems) ->
        val buckets = sortedMapOf<Double, MutableList<Triple<String, RealTreeNodeTarget, Int>>>()
        tierItems.forEach { item ->
            val members = when (val t = item.second) {
                is RealTreeNodeTarget.Individual -> listOf(t.person)
                is RealTreeNodeTarget.FamilyBranch -> t.block.members
            }
            val parentXs = members.flatMap { m -> parentsByChild[m.id].orEmpty() }.mapNotNull { placedX[it] }
            val avgKey = if (parentXs.isNotEmpty()) (parentXs.average() * 10_000.0).toLong() / 10_000.0 else 0.0
            buckets.getOrPut(avgKey) { mutableListOf() }.add(item)
        }
        val orderedTier = buckets.values.flatMap { bucket ->
            CoupleGroupingHelper.sortByPersonBirthOrder(
                items = bucket,
                personSelector = { representativePersonOf(it.second) }
            )
        }
        orderedTier.chunked(maxPerCanopyRow).forEach { chunk ->
            canopyVisualRow++
            val count = chunk.size
            val yBase = -canopyVisualRow * tierYPx
            chunk.forEachIndexed { colIdx, (id, target, _) ->
                val offsetT = colIdx - (count - 1) / 2f
                val x = offsetT * hGapPx
                recordTargetX(target, x)
                val crownArch = if (count > 2) abs(offsetT) * with(density) { 18.dp.toPx() } else 0f
                result.add(
                    RealTreePlacement(
                        id = id,
                        target = target,
                        worldOffset = Offset(x, yBase + crownArch),
                        tier = tier,
                        directEdge = findDirectEdgeForTarget(target),
                        leadPersonId = leadPersonIdOf(target),
                        neighborCount = neighborCountOf(target),
                        isRootAncestor = false
                    )
                )
            }
        }
    }

    return result
}

/**
 * Whole Tree View for Real Tree:
 * Renders every person across the whole network in a bottom-up botanical hierarchy centered on [centerPerson].
 * Ancestors root downwards, peers/spouses branch sideways on boughs, and descendants rise into arched canopy tiers
 * strictly ordered first-born to last-born from left to right.
 */
private fun buildWholeRealTreePlacements(
    centerPerson: Person,
    visiblePersons: List<Person>,
    visibleRels: List<Relationship>,
    neighborCounts: Map<String, Int>,
    density: Density,
): List<RealTreePlacement> {
    val others = visiblePersons.filter { it.id != centerPerson.id }
    if (others.isEmpty()) return emptyList()

    val levels = FamilyGraphLayoutHelper.computeGenerationLevels(
        persons = visiblePersons,
        relationships = visibleRels,
        referencePersonId = centerPerson.id
    )
    val centerLevel = levels[centerPerson.id] ?: 0

    val directEdgeByOtherId = mutableMapOf<String, Relationship>()
    val parentsByChild = mutableMapOf<String, MutableList<String>>()
    val childrenByParent = mutableMapOf<String, MutableList<String>>()
    val directSiblingIds = mutableSetOf<String>()
    visibleRels.forEach { rel ->
        when {
            rel.personAId == centerPerson.id && rel.personBId != centerPerson.id ->
                directEdgeByOtherId.putIfAbsent(rel.personBId, rel)
            rel.personBId == centerPerson.id && rel.personAId != centerPerson.id ->
                directEdgeByOtherId.putIfAbsent(rel.personAId, rel)
        }
        if (rel.typeEnum == RelationshipType.PARENT_CHILD) {
            parentsByChild.getOrPut(rel.personBId) { mutableListOf() }.add(rel.personAId)
            childrenByParent.getOrPut(rel.personAId) { mutableListOf() }.add(rel.personBId)
        } else if (rel.typeEnum == RelationshipType.SIBLING_FALLBACK) {
            if (rel.personAId == centerPerson.id) directSiblingIds.add(rel.personBId)
            if (rel.personBId == centerPerson.id) directSiblingIds.add(rel.personAId)
        }
    }
    parentsByChild[centerPerson.id].orEmpty().forEach { pid ->
        childrenByParent[pid].orEmpty().forEach { cid ->
            if (cid != centerPerson.id) directSiblingIds.add(cid)
        }
    }

    val relLevelByPerson = others.associate { it.id to ((levels[it.id] ?: centerLevel) - centerLevel) }
    val rootPeople = others.filter { (relLevelByPerson[it.id] ?: 0) < 0 }
    val boughPeople = others.filter { (relLevelByPerson[it.id] ?: 0) == 0 }
    val canopyPeople = others.filter { (relLevelByPerson[it.id] ?: 0) > 0 }

    val hGapPx = with(density) { 166.dp.toPx() }
    val tierYPx = with(density) { 176.dp.toPx() }
    val boughStartXPx = with(density) { 210.dp.toPx() }
    val result = mutableListOf<RealTreePlacement>()
    val placedX = mutableMapOf(centerPerson.id to 0f)

    // 1. Mid-boughs (center's generation: spouses, siblings, same-gen extended kin, 1st-born -> last-born left-to-right)
    val spouseBoughs = CoupleGroupingHelper.sortSiblingsByBirthOrder(
        boughPeople.filter { directEdgeByOtherId[it.id]?.typeEnum == RelationshipType.PARTNERSHIP }
    )
    val directSibs = boughPeople.filter {
        directEdgeByOtherId[it.id]?.typeEnum != RelationshipType.PARTNERSHIP && it.id in directSiblingIds
    }
    val otherBoughs = CoupleGroupingHelper.sortSiblingsByBirthOrder(
        boughPeople.filter {
            directEdgeByOtherId[it.id]?.typeEnum != RelationshipType.PARTNERSHIP && it.id !in directSiblingIds
        }
    )
    val sibsWithCenter = CoupleGroupingHelper.sortSiblingsByBirthOrder(directSibs + centerPerson)
    val centerSibIdx = sibsWithCenter.indexOfFirst { it.id == centerPerson.id }
    val leftSibs = mutableListOf<Person>()
    val rightSibs = mutableListOf<Person>()
    sibsWithCenter.forEachIndexed { idx, p ->
        if (p.id != centerPerson.id) {
            if (idx < centerSibIdx) leftSibs.add(p) else rightSibs.add(p)
        }
    }
    val leftOtherHalf = otherBoughs.size / 2
    val leftBoughs = leftSibs + otherBoughs.take(leftOtherHalf)
    val rightBoughs = spouseBoughs + rightSibs + otherBoughs.drop(leftOtherHalf)

    rightBoughs.forEachIndexed { idx, p ->
        val row = idx / 2
        val x = boughStartXPx + row * hGapPx
        val y = ((idx % 2) * 134f - 45f) * density.density
        placedX[p.id] = x
        result.add(
            RealTreePlacement(
                id = p.id,
                target = RealTreeNodeTarget.Individual(p),
                worldOffset = Offset(x, y),
                tier = 0,
                directEdge = directEdgeByOtherId[p.id],
                parentAttachmentId = centerPerson.id,
                leadPersonId = p.id,
                neighborCount = neighborCounts[p.id] ?: 0,
                isRootAncestor = false
            )
        )
    }
    leftBoughs.forEachIndexed { idx, p ->
        val revIdx = leftBoughs.lastIndex - idx
        val row = revIdx / 2
        val x = -(boughStartXPx + row * hGapPx)
        val y = ((revIdx % 2) * 134f - 45f) * density.density
        placedX[p.id] = x
        result.add(
            RealTreePlacement(
                id = p.id,
                target = RealTreeNodeTarget.Individual(p),
                worldOffset = Offset(x, y),
                tier = 0,
                directEdge = directEdgeByOtherId[p.id],
                parentAttachmentId = centerPerson.id,
                leadPersonId = p.id,
                neighborCount = neighborCounts[p.id] ?: 0,
                isRootAncestor = false
            )
        )
    }

    // 2. Roots (ancestors: -1 closest below trunk, -2 grandparents deeper, sorted by children X then birth order)
    var rootVisualRow = 0
    rootPeople.groupBy { relLevelByPerson[it.id] ?: -1 }.toSortedMap(reverseOrder()).forEach { (lvl, tierPeople) ->
        val buckets = sortedMapOf<Double, MutableList<Person>>()
        tierPeople.forEach { p ->
            val childrenX = childrenByParent[p.id].orEmpty().mapNotNull { placedX[it] }
            val avgKey = if (childrenX.isNotEmpty()) (childrenX.average() * 10_000.0).toLong() / 10_000.0 else 0.0
            buckets.getOrPut(avgKey) { mutableListOf() }.add(p)
        }
        val sortedTier = buckets.values.flatMap { CoupleGroupingHelper.sortSiblingsByBirthOrder(it) }
        sortedTier.chunked(5).forEach { chunk ->
            rootVisualRow++
            val count = chunk.size
            val yBase = rootVisualRow * tierYPx
            chunk.forEachIndexed { idx, p ->
                val t = idx - (count - 1) / 2f
                val x = t * hGapPx
                placedX[p.id] = x
                val attachChildId = childrenByParent[p.id].orEmpty()
                    .firstOrNull { it == centerPerson.id || (relLevelByPerson[it] ?: 0) > lvl }
                    ?: centerPerson.id
                result.add(
                    RealTreePlacement(
                        id = p.id,
                        target = RealTreeNodeTarget.Individual(p),
                        worldOffset = Offset(x, yBase + (if (count > 2) abs(t) * 12f * density.density else 0f)),
                        tier = lvl,
                        directEdge = directEdgeByOtherId[p.id],
                        parentAttachmentId = attachChildId,
                        leadPersonId = p.id,
                        neighborCount = neighborCounts[p.id] ?: 0,
                        isRootAncestor = true
                    )
                )
            }
        }
    }

    // 3. Canopy (descendants: +1 inner canopy, +2 middle crown, sorted by parent X and 1st-born -> last-born left-to-right!)
    var canopyVisualRow = 0
    canopyPeople.groupBy { relLevelByPerson[it.id] ?: 1 }.toSortedMap().forEach { (lvl, tierPeople) ->
        val buckets = sortedMapOf<Double, MutableList<Person>>()
        tierPeople.forEach { p ->
            val parentXs = parentsByChild[p.id].orEmpty().mapNotNull { placedX[it] }
            val avgKey = if (parentXs.isNotEmpty()) (parentXs.average() * 10_000.0).toLong() / 10_000.0 else 0.0
            buckets.getOrPut(avgKey) { mutableListOf() }.add(p)
        }
        val sortedTier = buckets.values.flatMap { CoupleGroupingHelper.sortSiblingsByBirthOrder(it) }
        sortedTier.chunked(5).forEach { chunk ->
            canopyVisualRow++
            val count = chunk.size
            val yBase = -canopyVisualRow * tierYPx
            chunk.forEachIndexed { idx, p ->
                val t = idx - (count - 1) / 2f
                val x = t * hGapPx
                placedX[p.id] = x
                val attachParentId = parentsByChild[p.id].orEmpty()
                    .firstOrNull { it == centerPerson.id || (relLevelByPerson[it] ?: 0) < lvl }
                    ?: centerPerson.id
                result.add(
                    RealTreePlacement(
                        id = p.id,
                        target = RealTreeNodeTarget.Individual(p),
                        worldOffset = Offset(x, yBase + (if (count > 2) abs(t) * 16f * density.density else 0f)),
                        tier = lvl,
                        directEdge = directEdgeByOtherId[p.id],
                        parentAttachmentId = attachParentId,
                        leadPersonId = p.id,
                        neighborCount = neighborCounts[p.id] ?: 0,
                        isRootAncestor = false
                    )
                )
            }
        }
    }

    return result
}

private fun resolveEdgeVisualSpec(
    rel: Relationship,
    config: ConnectionStyleConfig,
): Pair<Color, EdgeLineStyle> {
    val configSpec = config.specFor(rel.typeEnum)
    val color = when (rel.typeEnum) {
        RelationshipType.CUSTOM -> Color(
            EdgeColorToken.entries.firstOrNull { it.name == rel.customColorToken }?.hex
                ?: configSpec.colorToken.hex
        )
        else -> Color(configSpec.colorToken.hex)
    }
    val lineStyle = when {
        rel.typeEnum == RelationshipType.CUSTOM ->
            EdgeLineStyle.entries.firstOrNull { it.name == rel.customLineStyle }
                ?: configSpec.lineStyle
        rel.bioEnum != BiologicalStatus.BIOLOGICAL || rel.partnershipEnum == PartnershipStatus.DIVORCED ->
            config.nonBioOverrideStyle
        else -> configSpec.lineStyle
    }
    return color to lineStyle
}

private fun Modifier.unboundedNodeWidth(width: Dp): Modifier = layout { measurable, constraints ->
    val w = width.roundToPx().coerceAtLeast(1)
    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w))
    val reportedW = w.coerceIn(constraints.minWidth, constraints.maxWidth)
    val reportedH = placeable.height.coerceIn(constraints.minHeight, constraints.maxHeight)
    layout(reportedW, reportedH) {
        placeable.place(0, 0)
    }
}
