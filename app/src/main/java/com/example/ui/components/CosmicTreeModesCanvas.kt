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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.domain.model.VisualMode
import com.example.ui.theme.DeceasedAccent
import com.example.ui.theme.LivingAccent
import com.example.ui.theme.VioletPlum
import com.example.ui.theme.WarmGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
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

    // Precompute wedding anniversary dates O(1) by personId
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

    val focusRelationsByPersonId = remember(
        focusPerson?.id,
        visibleIdSet,
        allPersons,
        allRelationships,
        callingNames
    ) {
        val fid = focusPerson?.id ?: return@remember emptyMap<String, List<ResolvedRelation>>()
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

    val directNeighborCountById = remember(persons, relationships) {
        val map = mutableMapOf<String, MutableSet<String>>()
        relationships.forEach { rel ->
            map.getOrPut(rel.personAId) { mutableSetOf() }.add(rel.personBId)
            map.getOrPut(rel.personBId) { mutableSetOf() }.add(rel.personAId)
        }
        map.mapValues { it.value.size }
    }

    val focusTransitionAnim = remember { Animatable(1f) }
    LaunchedEffect(focusPerson?.id, visualMode) {
        focusTransitionAnim.snapTo(0.84f)
        focusTransitionAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    // Animated state objects — NEVER read directly in composable body! Read only in Canvas & graphicsLayer for smooth 60/120fps.
    val infiniteTransition = rememberInfiniteTransition(label = "cosmic_orbit_transition")
    val continuousOrbitState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 52_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_angle_rad"
    )
    val pulsePhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_pulse_phase"
    )

    var pausedPhaseRad by remember { mutableFloatStateOf(0f) }
    val orbitPhaseProvider: () -> Double = {
        if (visualMode == VisualMode.STAR_ORBIT && isOrbitAnimating) {
            continuousOrbitState.value.toDouble()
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

        val placements = remember(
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
                VisualMode.REAL_TREE -> buildRealTreePlacements(
                    centerPerson = centerFocus,
                    visiblePersons = persons,
                    visibleRels = relationships,
                    nearRadiusPx = ring1RadiusPx * 0.96f,
                    canopyInnerPx = ring1RadiusPx * 1.15f,
                    canopyOuterPx = ring2RadiusPx * 1.04f,
                    canopyFarPx = ring3RadiusPx * 0.92f,
                    neighborCounts = directNeighborCountById
                )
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

        val placementById = remember(placements) { placements.associateBy { it.person.id } }

        val maxWorldRadius = remember(placements, ring1RadiusPx) {
            (placements.maxOfOrNull { it.radiusPx } ?: ring1RadiusPx) + with(density) { 120.dp.toPx() }
        }

        fun resetFit() {
            val availW = (widthPx - with(density) { 40.dp.toPx() }).coerceAtLeast(120f)
            val availH = (heightPx - with(density) { 180.dp.toPx() }).coerceAtLeast(120f)
            val neededDiameter = (maxWorldRadius * 2f).coerceAtLeast(1f)
            val fitZoom = minOf(availW / neededDiameter, availH / neededDiameter, 1.0f).coerceIn(minZoom, maxZoom)
            zoom = fitZoom
            panOffset = Offset(widthPx / 2f, heightPx / 2f + with(density) { 18.dp.toPx() })
        }

        LaunchedEffect(centerFocus.id, visualMode, showAllInBranch, widthPx, heightPx) {
            resetFit()
        }

        fun zoomAt(targetZoom: Float, pivot: Offset, panDelta: Offset = Offset.Zero) {
            val oldZoom = zoom.coerceAtLeast(0.05f)
            val newZoom = targetZoom.coerceIn(minZoom, maxZoom)
            val ratio = newZoom / oldZoom
            panOffset = pivot + panDelta - (pivot - panOffset) * ratio
            zoom = newZoom
        }

        fun computeWorldOffset(node: RadialNodePlacement): Offset {
            val angle = node.baseAngleRad + (orbitPhaseProvider() * node.orbitSpeedMultiplier)
            val rx = node.radiusPx
            val ry = if (visualMode == VisualMode.STAR_ORBIT) node.radiusPx * 0.84f else node.radiusPx
            val burst = focusTransitionAnim.value
            return Offset(
                x = (rx * cos(angle)).toFloat() * burst,
                y = (ry * sin(angle)).toFloat() * burst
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

        val activeRings = remember(placements) {
            placements.map { it.ringIndex to it.radiusPx }.distinctBy { it.first }
        }
        val drawnConstellationEdges = remember(relationships, placementById, centerFocus.id) {
            val seen = mutableSetOf<String>()
            relationships.filter { rel ->
                val hasA = rel.personAId == centerFocus.id || rel.personAId in placementById
                val hasB = rel.personBId == centerFocus.id || rel.personBId in placementById
                if (!hasA || !hasB) return@filter false
                val pairKey = if (rel.typeEnum == RelationshipType.CUSTOM) rel.id
                else "${rel.typeEnum.name}_${minOf(rel.personAId, rel.personBId)}_${maxOf(rel.personAId, rel.personBId)}"
                seen.add(pairKey)
            }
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
                val curPulse = pulsePhaseState.value

                if (isDarkCosmos) {
                    backgroundStars.forEach { star ->
                        val twinkle = (0.55f + 0.45f * sin(curPulse + star.phaseOffset)).coerceIn(0.15f, 1f)
                        drawCircle(
                            color = Color.White.copy(alpha = star.baseAlpha * twinkle),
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

                // Compute live world coordinates inside draw phase (zero allocation in composition!)
                fun screenPosFor(personId: String): Offset? {
                    if (personId == centerFocus.id) return centerScreen
                    val placement = placementById[personId] ?: return null
                    val w = computeWorldOffset(placement)
                    return Offset(w.x * curZoom + curPan.x, w.y * curZoom + curPan.y)
                }

                if (visualMode == VisualMode.REAL_TREE) {
                    // Earthy root mound & canopy halo for the Real Tree
                    val soilTopY = centerScreen.y + 42.dp.toPx() * curZoom
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF8D6E63).copy(alpha = 0.22f),
                                Color(0xFFA1887F).copy(alpha = 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(centerScreen.x, soilTopY + 70.dp.toPx() * curZoom),
                            radius = (260.dp.toPx() * curZoom).coerceAtLeast(80f)
                        ),
                        topLeft = Offset(centerScreen.x - 240.dp.toPx() * curZoom, soilTopY),
                        size = Size(480.dp.toPx() * curZoom, 210.dp.toPx() * curZoom)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF22C55E).copy(alpha = 0.14f),
                                Color(0xFF15803D).copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(centerScreen.x, centerScreen.y - 110.dp.toPx() * curZoom),
                            radius = (340.dp.toPx() * curZoom).coerceAtLeast(90f)
                        ),
                        radius = (340.dp.toPx() * curZoom).coerceAtLeast(90f),
                        center = Offset(centerScreen.x, centerScreen.y - 110.dp.toPx() * curZoom)
                    )
                    // Tapered central tree trunk base silhouette
                    val trunkHalfTop = 15.dp.toPx() * curZoom
                    val trunkHalfBottom = 26.dp.toPx() * curZoom
                    val trunkBottomY = centerScreen.y + 72.dp.toPx() * curZoom
                    val trunkTopY = centerScreen.y - 48.dp.toPx() * curZoom
                    val trunkPath = Path().apply {
                        moveTo(centerScreen.x - trunkHalfBottom, trunkBottomY)
                        quadraticTo(
                            centerScreen.x - trunkHalfTop * 1.05f,
                            centerScreen.y,
                            centerScreen.x - trunkHalfTop,
                            trunkTopY
                        )
                        lineTo(centerScreen.x + trunkHalfTop, trunkTopY)
                        quadraticTo(
                            centerScreen.x + trunkHalfTop * 1.05f,
                            centerScreen.y,
                            centerScreen.x + trunkHalfBottom,
                            trunkBottomY
                        )
                        close()
                    }
                    drawPath(path = trunkPath, color = Color(0xFF6D4C41).copy(alpha = 0.85f))
                }

                // Connection lines
                if (visualMode == VisualMode.CONSTELLATION) {
                    drawnConstellationEdges.forEach { rel ->
                        val sA = screenPosFor(rel.personAId) ?: return@forEach
                        val sB = screenPosFor(rel.personBId) ?: return@forEach
                        val touchesFocal = rel.personAId == centerFocus.id || rel.personBId == centerFocus.id
                        val bothCloseKin = (rel.personAId == centerFocus.id || placementById[rel.personAId]?.isCloseFamily == true) &&
                            (rel.personBId == centerFocus.id || placementById[rel.personBId]?.isCloseFamily == true)
                        val spec = resolveEdgeVisualSpec(rel, connectionStyleConfig)
                        val edgeColor = when {
                            touchesFocal || bothCloseKin -> spec.first
                            else -> spec.first.copy(alpha = 0.32f)
                        }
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
                } else {
                    placements.forEach { placement ->
                        val sTarget = screenPosFor(placement.person.id) ?: return@forEach
                        val rel = placement.directEdge
                        val (baseColor, lineStyle) = if (rel != null) {
                            resolveEdgeVisualSpec(rel, connectionStyleConfig)
                        } else {
                            Color(0xFF94A3B8) to EdgeLineStyle.DOTTED
                        }
                        if (visualMode == VisualMode.REAL_TREE) {
                            val isRoot = sin(placement.baseAngleRad) > 0.22
                            val barkOrigin = Offset(
                                centerScreen.x,
                                centerScreen.y + (if (isRoot) 36.dp.toPx() else -24.dp.toPx()) * curZoom
                            )
                            val ctrlX = (barkOrigin.x + sTarget.x) * 0.5f +
                                (sTarget.x - barkOrigin.x) * (if (isRoot) -0.14f else 0.08f)
                            val ctrlY = if (isRoot) {
                                barkOrigin.y + (sTarget.y - barkOrigin.y) * 0.48f
                            } else {
                                barkOrigin.y + (sTarget.y - barkOrigin.y) * 0.35f
                            }
                            val branchPath = Path().apply {
                                moveTo(barkOrigin.x, barkOrigin.y)
                                quadraticTo(ctrlX, ctrlY, sTarget.x, sTarget.y)
                            }
                            // Outer woody bark & inner sapwood highlight
                            drawPath(
                                path = branchPath,
                                color = if (isRoot) Color(0xFF6D4C41).copy(alpha = 0.85f) else Color(0xFF5D4037).copy(alpha = 0.88f),
                                style = Stroke(width = ((if (isRoot) 7.5f else 9.0f) * curZoom).coerceAtLeast(3f))
                            )
                            drawPath(
                                path = branchPath,
                                color = Color(0xFFA1887F).copy(alpha = 0.45f),
                                style = Stroke(width = (3.6f * curZoom).coerceAtLeast(1.5f))
                            )
                            drawStyledConnectionPath(
                                start = barkOrigin,
                                end = sTarget,
                                curvePath = branchPath,
                                color = baseColor.copy(alpha = if (rel != null) 0.72f else 0.40f),
                                strokeWidth = (2.1f * curZoom).coerceAtLeast(1.1f),
                                lineStyle = lineStyle,
                                zoom = curZoom
                            )
                        } else {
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

                // Soft radiant corona flare behind center sun/star
                val sunPulse = 1f + 0.08f * sin(curPulse)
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
            placements.forEachIndexed { idx, placement ->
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
                            val worldPos = computeWorldOffset(placement)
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
                        VisualMode.REAL_TREE -> RealTreeLeafNode(
                            person = person,
                            displayName = displayName,
                            relationLabel = relationLabel,
                            anniversaryDate = anniversaryDate,
                            neighborCount = placement.neighborCount,
                            accentColor = starColor,
                            isRootAncestor = sin(placement.baseAngleRad) > 0.22,
                            isLinkCandidate = isLinkCandidate,
                            onClick = { navigateToStar(person) },
                            modifier = nodeModifier
                        )
                        else -> Unit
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
                        orbitCount = placements.size,
                        isLinkSource = isLinkSource,
                        onClick = { navigateToStar(centerFocus) },
                        modifier = centerModifier
                    )
                    VisualMode.CONSTELLATION -> PolarisCenterStarNode(
                        person = centerFocus,
                        displayName = centerDisplay,
                        anniversaryDate = centerAnniversary,
                        clusterCount = placements.size,
                        isLinkSource = isLinkSource,
                        onClick = { navigateToStar(centerFocus) },
                        modifier = centerModifier
                    )
                    VisualMode.REAL_TREE -> RealTreeTrunkFocalNode(
                        person = centerFocus,
                        displayName = centerDisplay,
                        anniversaryDate = centerAnniversary,
                        branchCount = placements.size,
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
                                    VisualMode.REAL_TREE -> "${visualMode.displayLabel} • ${placements.size} branches"
                                    VisualMode.CONSTELLATION -> "${visualMode.displayLabel} • ${placements.size} close kin"
                                    else -> "${visualMode.displayLabel} • ${placements.size} planets"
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

                        if (visualMode == VisualMode.STAR_ORBIT) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clickable {
                                        if (isOrbitAnimating) {
                                            pausedPhaseRad = continuousOrbitState.value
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
                            "Tap a leaf or root branch to focus • Tap trunk for Profile"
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
    val curZoom = zoomProvider()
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
                enabled = curZoom > minZoom + 0.01f,
                onClick = onZoomOut,
                modifier = Modifier.testTag("cosmic_zoom_out")
            ) {
                Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom out")
            }
            Text(
                text = "${(curZoom * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            IconButton(
                enabled = curZoom < maxZoom - 0.01f,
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

    val placements = mutableListOf<RadialNodePlacement>()

    fun addArcGroup(
        items: List<Pair<Person, Relationship>>,
        centerAngleRad: Double,
        arcSpanRad: Double,
        baseRadius: Float,
    ) {
        val count = items.size
        if (count == 0) return
        items.forEachIndexed { i, (p, rel) ->
            val offsetT = if (count == 1) 0.0 else (i.toDouble() / (count - 1)) - 0.5
            val angle = centerAngleRad + offsetT * arcSpanRad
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

    // Parents cluster close above Polaris (-PI/2), Children close below (+PI/2)
    addArcGroup(parents, centerAngleRad = -PI / 2.0, arcSpanRad = PI * 0.42, baseRadius = nearRadiusPx * 1.08f)
    addArcGroup(children, centerAngleRad = PI / 2.0, arcSpanRad = PI * 0.56, baseRadius = nearRadiusPx * 1.12f)
    // Spouse closest at right (0.0 rad), Siblings/closest ties flanked left & right-lower
    addArcGroup(spouses, centerAngleRad = 0.0, arcSpanRad = PI * 0.25, baseRadius = nearRadiusPx * 0.88f)
    addArcGroup(sideKin, centerAngleRad = PI, arcSpanRad = PI * 0.62, baseRadius = flankRadiusPx)

    // Optionally add remaining branch members in outer sky if showAllInSky or no close kin exist
    val remaining = visiblePersons.filter { it.id !in placedIds }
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
        .sortedWith(
            compareBy<Person> { p ->
                when (directEdgeByOtherId[p.id]?.typeEnum) {
                    RelationshipType.PARTNERSHIP -> 0
                    RelationshipType.PARENT_CHILD -> 1
                    RelationshipType.GUARDIANSHIP -> 2
                    RelationshipType.SIBLING_FALLBACK -> 3
                    RelationshipType.CUSTOM -> 4
                    null -> 5
                }
            }.thenBy { it.fullName.lowercase() }
        )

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
            others.sortedWith(
                compareBy<Person> { depth[it.id] ?: 99 }
                    .thenBy { if (it.id in directEdgeByOtherId) 0 else 1 }
                    .thenBy { it.fullName.lowercase() }
            )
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
 * Arranges visible family members as an organic botanical tree around [centerPerson]:
 * Parents/ancestors anchor downward as roots, spouses & siblings sit on mid-trunk boughs,
 * and children/descendants/extended branches spread across the leafy upper canopy.
 */
private fun buildRealTreePlacements(
    centerPerson: Person,
    visiblePersons: List<Person>,
    visibleRels: List<Relationship>,
    nearRadiusPx: Float,
    canopyInnerPx: Float,
    canopyOuterPx: Float,
    canopyFarPx: Float,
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

    val roots = mutableListOf<Person>()
    val midBoughs = mutableListOf<Person>()
    val canopy = mutableListOf<Person>()
    val placed = mutableSetOf(centerPerson.id)

    others.forEach { p ->
        val rel = directEdgeByOtherId[p.id]
        when {
            rel?.typeEnum == RelationshipType.PARENT_CHILD && rel.personBId == centerPerson.id -> {
                roots.add(p)
                placed.add(p.id)
            }
            rel?.typeEnum == RelationshipType.GUARDIANSHIP && rel.personBId == centerPerson.id -> {
                roots.add(p)
                placed.add(p.id)
            }
            rel?.typeEnum == RelationshipType.PARTNERSHIP -> {
                midBoughs.add(p)
                placed.add(p.id)
            }
            rel?.typeEnum == RelationshipType.SIBLING_FALLBACK -> {
                midBoughs.add(p)
                placed.add(p.id)
            }
            rel?.typeEnum == RelationshipType.PARENT_CHILD && rel.personAId == centerPerson.id -> {
                canopy.add(p)
                placed.add(p.id)
            }
        }
    }

    // Siblings via shared parents belong on the trunk boughs; remaining members go into the upper canopy
    val parentIds = roots.map { it.id }.toSet()
    if (parentIds.isNotEmpty()) {
        visibleRels.forEach { rel ->
            if (rel.typeEnum == RelationshipType.PARENT_CHILD && rel.personAId in parentIds) {
                val sib = personById[rel.personBId]
                if (sib != null && placed.add(sib.id)) {
                    midBoughs.add(sib)
                }
            }
        }
    }
    others.filter { it.id !in placed }.sortedBy { it.fullName.lowercase() }.forEach { p ->
        if (directEdgeByOtherId[p.id]?.typeEnum == RelationshipType.CUSTOM) {
            midBoughs.add(p)
        } else {
            canopy.add(p)
        }
        placed.add(p.id)
    }

    val placements = mutableListOf<RadialNodePlacement>()

    fun spreadArc(
        items: List<Person>,
        centerAngle: Double,
        arcSpan: Double,
        baseRadius: Float,
        ringIdx: Int,
        closeFlag: Boolean,
    ) {
        val count = items.size
        if (count == 0) return
        items.forEachIndexed { i, p ->
            val t = if (count == 1) 0.0 else (i.toDouble() / (count - 1)) - 0.5
            val angle = centerAngle + t * arcSpan
            val rJitter = if (i % 2 == 0) 1.0f else 1.12f
            placements.add(
                RadialNodePlacement(
                    person = p,
                    ringIndex = ringIdx,
                    radiusPx = baseRadius * rJitter,
                    baseAngleRad = angle,
                    orbitSpeedMultiplier = 0.0,
                    directEdge = directEdgeByOtherId[p.id],
                    neighborCount = neighborCounts[p.id] ?: 0,
                    isCloseFamily = closeFlag || p.id in directEdgeByOtherId
                )
            )
        }
    }

    // Roots downward (+PI/2)
    spreadArc(
        items = roots,
        centerAngle = PI / 2.0,
        arcSpan = PI * 0.56,
        baseRadius = nearRadiusPx * 1.05f,
        ringIdx = 1,
        closeFlag = true
    )

    // Mid-trunk boughs on left and right
    if (midBoughs.isNotEmpty()) {
        val rightBoughs = mutableListOf<Person>()
        val leftBoughs = mutableListOf<Person>()
        midBoughs.forEachIndexed { idx, p ->
            val isSpouse = directEdgeByOtherId[p.id]?.typeEnum == RelationshipType.PARTNERSHIP
            if (isSpouse || idx % 2 == 0) rightBoughs.add(p) else leftBoughs.add(p)
        }
        spreadArc(
            items = rightBoughs,
            centerAngle = -0.10,
            arcSpan = PI * 0.28,
            baseRadius = nearRadiusPx * 0.96f,
            ringIdx = 1,
            closeFlag = true
        )
        spreadArc(
            items = leftBoughs,
            centerAngle = PI + 0.10,
            arcSpan = PI * 0.28,
            baseRadius = nearRadiusPx * 1.02f,
            ringIdx = 1,
            closeFlag = true
        )
    }

    // Upper leafy canopy arches (-PI/2)
    val canopyRing1 = canopy.take(5)
    val canopyRing2 = canopy.drop(5).take(9)
    val canopyRing3 = canopy.drop(14)
    spreadArc(
        items = canopyRing1,
        centerAngle = -PI / 2.0,
        arcSpan = PI * 0.72,
        baseRadius = canopyInnerPx,
        ringIdx = 1,
        closeFlag = true
    )
    spreadArc(
        items = canopyRing2,
        centerAngle = -PI / 2.0,
        arcSpan = PI * 0.84,
        baseRadius = canopyOuterPx,
        ringIdx = 2,
        closeFlag = false
    )
    spreadArc(
        items = canopyRing3,
        centerAngle = -PI / 2.0,
        arcSpan = PI * 0.92,
        baseRadius = canopyFarPx,
        ringIdx = 3,
        closeFlag = false
    )

    return placements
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
