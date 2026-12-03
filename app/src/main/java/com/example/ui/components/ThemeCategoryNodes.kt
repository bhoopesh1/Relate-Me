package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.DateFormatHelper
import com.example.domain.engine.FamilyDisplayUnit
import com.example.domain.engine.PersonNameDisambiguator
import com.example.domain.model.Gender
import com.example.domain.model.Person
import com.example.domain.model.RelationshipType
import com.example.ui.theme.DeceasedAccent
import com.example.ui.theme.LivingAccent
import com.example.ui.theme.LocalAppDateFormat
import com.example.ui.theme.RoseCoral
import com.example.ui.theme.VioletPlum
import com.example.ui.theme.WarmGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val RealTreeLeafCardShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w * 0.5f, 0f)
    cubicTo(w * 0.94f, h * 0.14f, w * 1.04f, h * 0.58f, w * 0.78f, h * 0.90f)
    quadraticTo(w * 0.5f, h * 1.02f, w * 0.22f, h * 0.90f)
    cubicTo(-w * 0.04f, h * 0.58f, w * 0.06f, h * 0.14f, w * 0.5f, 0f)
    close()
}

private val ConstellationGreekLetters = listOf("α", "β", "γ", "δ", "ε", "ζ", "η", "θ", "ι", "κ", "λ", "μ")

@Composable
private fun MilestoneDatesBadgeRow(
    birthDate: String,
    anniversaryDate: String,
    darkSurface: Boolean,
) {
    val dateFormat = LocalAppDateFormat.current
    val b = DateFormatHelper.formatDate(birthDate, dateFormat)
    val a = DateFormatHelper.formatDate(anniversaryDate, dateFormat)
    if (b.isBlank() && a.isBlank()) return
    val textColor = if (darkSurface) Color(0xFFFDE68A) else MaterialTheme.colorScheme.primary
    val text = buildString {
        if (b.isNotBlank()) append("🎂 $b")
        if (a.isNotBlank()) {
            if (isNotEmpty()) append("  •  ")
            append("💍 $a")
        }
    }
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Medium,
        color = textColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center
    )
}

@Composable
fun SolarSunFocalNode(
    person: Person,
    displayName: String,
    anniversaryDate: String,
    orbitCount: Int,
    isLinkSource: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sunCoreColor = if (isLinkSource) VioletPlum else WarmGold
    val sunRimColor = if (isLinkSource) RoseCoral else Color(0xFFF59E0B)
    val genderBadge = when (person.genderEnum) {
        Gender.MALE -> "♂"
        Gender.FEMALE -> "♀"
        Gender.NON_BINARY -> "⚧"
        else -> ""
    }

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(92.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.49f
                val midR = size.minDimension * 0.36f
                val innerR = size.minDimension * 0.31f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFEF08A).copy(alpha = 0.55f),
                            sunCoreColor.copy(alpha = 0.30f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = outerR
                    ),
                    radius = outerR,
                    center = center
                )

                val rayPath = buildStarPolygonPath(
                    center = center,
                    points = 12,
                    outerRadius = outerR,
                    innerRadius = midR
                )
                drawPath(
                    path = rayPath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFEF9C3), sunCoreColor, sunRimColor),
                        center = center,
                        radius = outerR
                    )
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFBEB), sunCoreColor, sunRimColor),
                        center = Offset(center.x - innerR * 0.25f, center.y - innerR * 0.25f),
                        radius = innerR * 1.4f
                    ),
                    radius = innerR,
                    center = center
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .border(2.dp, Color(0xFFFFFBEB), CircleShape)
            ) {
                AvatarBadge(person = person, size = 48.dp)
            }
        }

        Surface(
            color = Color(0xEE0F172A),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.3.dp, sunCoreColor),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (genderBadge.isNotEmpty()) "☀ $displayName $genderBadge" else "☀ $displayName",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Central Star • $orbitCount orbiting • Profile",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Color(0xFFFDE68A),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                MilestoneDatesBadgeRow(
                    birthDate = person.birthDate,
                    anniversaryDate = anniversaryDate,
                    darkSurface = true
                )
            }
        }
    }
}

@Composable
fun PlanetOrbitNode(
    person: Person,
    displayName: String,
    relationLabel: String,
    anniversaryDate: String,
    relationType: RelationshipType?,
    neighborCount: Int,
    accentColor: Color,
    isLinkCandidate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gender = person.genderEnum
    val hasPlanetaryRing = gender == Gender.FEMALE ||
        relationType == RelationshipType.PARTNERSHIP ||
        relationType == RelationshipType.GUARDIANSHIP

    // Real astronomical planet palettes tuned clearly by Gender
    val (litColor, midColor, darkColor, atmoRim, bandColor, genderGlyph) = when (gender) {
        Gender.MALE -> PlanetPaletteSpec(
            lit = Color(0xFFBAE6FD),
            mid = Color(0xFF0284C7),
            dark = Color(0xFF0F172A),
            atmoRim = Color(0xFF38BDF8),
            band = Color(0xFF7DD3FC),
            glyph = "♂"
        )
        Gender.FEMALE -> PlanetPaletteSpec(
            lit = Color(0xFFFFE4E6),
            mid = Color(0xFFE11D48),
            dark = Color(0xFF4C0519),
            atmoRim = Color(0xFFFB7185),
            band = Color(0xFFFDE047),
            glyph = "♀"
        )
        Gender.NON_BINARY, Gender.OTHER -> PlanetPaletteSpec(
            lit = Color(0xFFD1FAE5),
            mid = Color(0xFF0D9488),
            dark = Color(0xFF1E1B4B),
            atmoRim = Color(0xFFA78BFA),
            band = Color(0xFF5EEAD4),
            glyph = "⚧"
        )
        Gender.UNKNOWN -> PlanetPaletteSpec(
            lit = Color(0xFFE2E8F0),
            mid = accentColor,
            dark = Color(0xFF0F172A),
            atmoRim = accentColor,
            band = Color(0xFFCBD5E1),
            glyph = "★"
        )
    }

    val ringGlowColor = if (isLinkCandidate) VioletPlum else atmoRim
    val vitalDot = if (person.living) LivingAccent else DeceasedAccent

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(width = 90.dp, height = 70.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.height * 0.37f

                // Atmospheric glow around planet
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringGlowColor.copy(alpha = 0.42f), Color.Transparent),
                        center = c,
                        radius = r * 1.55f
                    ),
                    radius = r * 1.55f,
                    center = c
                )

                // Back half of planetary rings (Saturn / Venusian halo)
                if (hasPlanetaryRing) {
                    rotate(degrees = -18f, pivot = c) {
                        drawOval(
                            color = ringGlowColor.copy(alpha = 0.65f),
                            topLeft = Offset(c.x - r * 1.66f, c.y - r * 0.42f),
                            size = Size(r * 3.32f, r * 0.84f),
                            style = Stroke(width = 3.2f * density)
                        )
                    }
                }

                // Realistic 3D planet sphere clipped with surface cloud/ocean bands & polar ice cap
                val sphereClip = Path().apply {
                    addOval(
                        androidx.compose.ui.geometry.Rect(
                            left = c.x - r,
                            top = c.y - r,
                            right = c.x + r,
                            bottom = c.y + r
                        )
                    )
                }
                clipPath(sphereClip) {
                    // Base directional sunlit gradient (daylight upper-left -> deep night shadow lower-right)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(litColor, midColor, darkColor),
                            center = Offset(c.x - r * 0.38f, c.y - r * 0.38f),
                            radius = r * 1.72f
                        ),
                        radius = r,
                        center = c
                    )

                    // Atmospheric weather/continent bands across planet surface
                    drawArc(
                        color = bandColor.copy(alpha = 0.36f),
                        startAngle = 165f,
                        sweepAngle = 210f,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 1.05f, c.y - r * 0.56f),
                        size = Size(r * 2.1f, r * 0.42f),
                        style = Stroke(width = 4.2f * density, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = litColor.copy(alpha = 0.30f),
                        startAngle = 10f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = Offset(c.x - r * 0.96f, c.y + r * 0.04f),
                        size = Size(r * 1.92f, r * 0.44f),
                        style = Stroke(width = 3.4f * density, cap = StrokeCap.Round)
                    )
                    // Polar ice cap highlight
                    drawOval(
                        color = Color.White.copy(alpha = 0.42f),
                        topLeft = Offset(c.x - r * 0.44f, c.y - r * 1.02f),
                        size = Size(r * 0.88f, r * 0.34f)
                    )
                    // Subtle storm oval (Great Spot)
                    drawOval(
                        color = atmoRim.copy(alpha = 0.45f),
                        topLeft = Offset(c.x + r * 0.14f, c.y + r * 0.18f),
                        size = Size(r * 0.36f, r * 0.22f)
                    )
                }

                // Crisp atmospheric Fresnel rim
                drawCircle(
                    color = ringGlowColor.copy(alpha = 0.78f),
                    radius = r,
                    center = c,
                    style = Stroke(width = 1.4f * density)
                )

                // Orbiting natural moon
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFF94A3B8)),
                        center = Offset(c.x - r * 1.24f, c.y - r * 0.72f),
                        radius = 5.5f * density
                    ),
                    radius = 4.4f * density,
                    center = Offset(c.x - r * 1.20f, c.y - r * 0.68f)
                )

                // Front bright planetary ring arc
                if (hasPlanetaryRing) {
                    rotate(degrees = -18f, pivot = c) {
                        drawArc(
                            color = Color(0xFFFEF9C3).copy(alpha = 0.88f),
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(c.x - r * 1.66f, c.y - r * 0.42f),
                            size = Size(r * 3.32f, r * 0.84f),
                            style = Stroke(width = 2.6f * density, cap = StrokeCap.Round)
                        )
                    }
                }
            }

            if (person.photoUri.isNotBlank()) {
                AvatarBadge(
                    person = person,
                    size = 32.dp,
                    modifier = Modifier.border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                )
            } else {
                Text(
                    text = initialsFor(person),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            // Gender badge at top-left of planet
            Surface(
                color = Color(0xE60F172A),
                shape = CircleShape,
                border = BorderStroke(1.dp, atmoRim),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 6.dp, top = 2.dp)
            ) {
                Text(
                    text = genderGlyph,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = atmoRim,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }

            // Sub-orbit stars count badge at top-right
            if (neighborCount > 0) {
                Surface(
                    color = Color(0xFF0F172A),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 6.dp, top = 2.dp)
                ) {
                    Text(
                        text = "$neighborCount★",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDE68A),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }

        Surface(
            color = Color(0xE60B1226),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ringGlowColor.copy(alpha = 0.85f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$displayName $genderGlyph",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(modifier = Modifier.size(6.dp).background(vitalDot, CircleShape))
                    Text(
                        text = if (isLinkCandidate) "Tap to link" else relationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = Color(0xFFE2E8F0),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                MilestoneDatesBadgeRow(
                    birthDate = person.birthDate,
                    anniversaryDate = anniversaryDate,
                    darkSurface = true
                )
            }
        }
    }
}

private data class PlanetPaletteSpec(
    val lit: Color,
    val mid: Color,
    val dark: Color,
    val atmoRim: Color,
    val band: Color,
    val glyph: String,
)

@Composable
fun PolarisCenterStarNode(
    person: Person,
    displayName: String,
    anniversaryDate: String,
    clusterCount: Int,
    isLinkSource: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val starColor = if (isLinkSource) VioletPlum else Color(0xFF93C5FD)

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(92.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val spikeLen = size.minDimension * 0.48f

                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.White, Color.Transparent),
                        startX = c.x - spikeLen,
                        endX = c.x + spikeLen
                    ),
                    start = Offset(c.x - spikeLen, c.y),
                    end = Offset(c.x + spikeLen, c.y),
                    strokeWidth = 2.2f * density
                )
                drawLine(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, Color.White, Color.Transparent),
                        startY = c.y - spikeLen,
                        endY = c.y + spikeLen
                    ),
                    start = Offset(c.x, c.y - spikeLen),
                    end = Offset(c.x, c.y + spikeLen),
                    strokeWidth = 2.2f * density
                )

                val starPath = buildStarPolygonPath(
                    center = c,
                    points = 8,
                    outerRadius = spikeLen * 0.84f,
                    innerRadius = spikeLen * 0.34f
                )
                drawPath(
                    path = starPath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, starColor, Color(0xFF1D4ED8)),
                        center = c,
                        radius = spikeLen * 0.85f
                    )
                )
                drawPath(
                    path = starPath,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = 1.2f * density)
                )
            }
            if (person.photoUri.isNotBlank()) {
                AvatarBadge(
                    person = person,
                    size = 38.dp,
                    modifier = Modifier.border(1.5.dp, Color.White, CircleShape)
                )
            } else {
                Text(
                    text = initialsFor(person),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF0F172A)
                )
            }
        }

        Surface(
            color = Color(0xEE080F24),
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.2.dp, starColor),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "✦ $displayName",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Close Kin Core • $clusterCount stars • Profile",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = starColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                MilestoneDatesBadgeRow(
                    birthDate = person.birthDate,
                    anniversaryDate = anniversaryDate,
                    darkSurface = true
                )
            }
        }
    }
}

@Composable
fun ConstellationStarNode(
    person: Person,
    displayName: String,
    relationLabel: String,
    anniversaryDate: String,
    indexInChart: Int,
    neighborCount: Int,
    accentColor: Color,
    isLinkCandidate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val starTone = if (isLinkCandidate) VioletPlum else accentColor
    val bayer = ConstellationGreekLetters[indexInChart % ConstellationGreekLetters.size]
    val starPoints = if (indexInChart % 2 == 0) 4 else 6

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(66.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.45f
                val innerR = outerR * (if (starPoints == 4) 0.36f else 0.44f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(starTone.copy(alpha = 0.45f), Color.Transparent),
                        center = c,
                        radius = outerR * 1.15f
                    ),
                    radius = outerR * 1.15f,
                    center = c
                )

                val starPath = buildStarPolygonPath(
                    center = c,
                    points = starPoints,
                    outerRadius = outerR,
                    innerRadius = innerR
                )
                drawPath(
                    path = starPath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, starTone),
                        center = c,
                        radius = outerR
                    )
                )
                drawPath(
                    path = starPath,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = 1.2f * density)
                )
            }

            Text(
                text = initialsFor(person),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF0F172A)
            )

            Surface(
                color = Color(0xFF0F172A),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(1.dp, starTone),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = bayer,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF93C5FD),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }

            if (neighborCount > 0) {
                Surface(
                    color = Color(0xFF0F172A),
                    shape = RoundedCornerShape(4.dp),
                    border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "$neighborCount✦",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDE68A),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }

        Surface(
            color = Color(0xDC080F24),
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(0.9.dp, starTone.copy(alpha = 0.85f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isLinkCandidate) "Tap to link" else relationLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Color(0xFFBAE6FD),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                MilestoneDatesBadgeRow(
                    birthDate = person.birthDate,
                    anniversaryDate = anniversaryDate,
                    darkSurface = true
                )
            }
        }
    }
}

@Composable
fun RealTreeTrunkFocalNode(
    person: Person,
    displayName: String,
    anniversaryDate: String,
    branchCount: Int,
    isLinkSource: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barkDark = if (isLinkSource) VioletPlum else Color(0xFF5D4037)
    val barkWarm = if (isLinkSource) VioletPlum.copy(alpha = 0.75f) else Color(0xFF8D6E63)
    val leafGreen = Color(0xFF15803D)
    val leafMint = Color(0xFF22C55E)

    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(98.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension * 0.45f

                // Crown of botanical leaves around the top & sides of the trunk heartwood
                for (i in 0 until 9) {
                    val ang = (-PI * 0.92 + (PI * 0.84 * i / 8.0)).toFloat()
                    drawBotanicalCrownLeaf(
                        center = c,
                        angleRad = ang,
                        length = r * 1.04f,
                        fillColor = if (i % 2 == 0) leafGreen.copy(alpha = 0.30f) else leafMint.copy(alpha = 0.28f),
                        strokeColor = leafGreen.copy(alpha = 0.78f)
                    )
                }
                // Warm concentric heartwood growth rings
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFD7CCC8), barkWarm, barkDark),
                        center = c,
                        radius = r * 0.70f
                    ),
                    radius = r * 0.70f,
                    center = c
                )
                drawCircle(
                    color = Color(0xFFFFF8E1).copy(alpha = 0.38f),
                    radius = r * 0.54f,
                    center = c,
                    style = Stroke(width = 1.4f * density)
                )
            }
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, Color(0xFFA1887F), CircleShape)
            ) {
                AvatarBadge(person = person, size = 50.dp)
            }
        }

        Surface(
            color = Color(0xFFFFFBF5),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.8.dp, barkDark),
            shadowElevation = 4.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🌳 $displayName",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2D1E17),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tree Trunk • $branchCount branches • Profile",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = leafGreen,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                MilestoneDatesBadgeRow(
                    birthDate = person.birthDate,
                    anniversaryDate = anniversaryDate,
                    darkSurface = false
                )
            }
        }
    }
}

@Composable
fun RealTreeLeafNode(
    person: Person,
    displayName: String,
    relationLabel: String,
    anniversaryDate: String,
    neighborCount: Int,
    accentColor: Color,
    isRootAncestor: Boolean,
    isLinkCandidate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val leafBorder = when {
        isLinkCandidate -> VioletPlum
        isRootAncestor -> Color(0xFF8D4E2A)
        else -> Color(0xFF15803D)
    }
    val surfaceBg = when {
        isRootAncestor -> Color(0xFFFAF3EB)
        else -> Color(0xFFF2FBF4)
    }
    val veinColor = leafBorder.copy(alpha = 0.14f)

    Box(
        modifier = modifier
            .widthIn(min = 112.dp, max = 144.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = if (isRootAncestor) RoundedCornerShape(18.dp) else RealTreeLeafCardShape,
            color = surfaceBg,
            border = BorderStroke(1.8.dp, leafBorder),
            shadowElevation = 3.dp
        ) {
            Box {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val midX = size.width * 0.5f
                    drawLine(
                        color = veinColor,
                        start = Offset(midX, size.height * 0.12f),
                        end = Offset(midX, size.height * 0.90f),
                        strokeWidth = 1.4f * density,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = veinColor,
                        start = Offset(midX, size.height * 0.42f),
                        end = Offset(size.width * 0.22f, size.height * 0.30f),
                        strokeWidth = 1.1f * density,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = veinColor,
                        start = Offset(midX, size.height * 0.42f),
                        end = Offset(size.width * 0.78f, size.height * 0.30f),
                        strokeWidth = 1.1f * density,
                        cap = StrokeCap.Round
                    )
                }
                Column(
                    modifier = Modifier
                        .padding(
                            start = 14.dp,
                            end = 14.dp,
                            top = if (isRootAncestor) 10.dp else 16.dp,
                            bottom = 10.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        AvatarBadge(
                            person = person,
                            size = 36.dp,
                            modifier = Modifier.border(1.6.dp, accentColor, CircleShape)
                        )
                        if (neighborCount > 0) {
                            Surface(
                                color = leafBorder,
                                shape = CircleShape
                            ) {
                                Text(
                                    text = if (isRootAncestor) "${neighborCount}🌱" else "${neighborCount}🍃",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B2E1E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isLinkCandidate) "Tap to link" else relationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = leafBorder,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    MilestoneDatesBadgeRow(
                        birthDate = person.birthDate,
                        anniversaryDate = anniversaryDate,
                        darkSurface = false
                    )
                }
            }
        }
    }
}

@Composable
fun RealTreeFamilyBranchNode(
    familyUnit: FamilyDisplayUnit.FamilyBlock,
    displayNameByPersonId: Map<String, String>,
    relationLabel: String,
    anniversaryDate: String,
    accentColor: Color,
    isRootAncestor: Boolean,
    isLinkCandidate: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val leafBorder = when {
        isLinkCandidate -> VioletPlum
        isRootAncestor -> Color(0xFF8D4E2A)
        else -> Color(0xFF15803D)
    }
    val surfaceBg = if (isRootAncestor) Color(0xFFFAF3EB) else Color(0xFFF1FBF3)
    val veinColor = leafBorder.copy(alpha = 0.13f)

    val headA = familyUnit.headPartnerA
    val headB = familyUnit.headPartnerB
    val deps = familyUnit.unmarriedDependents
    val familyTitle = if (headB != null) {
        val base = PersonNameDisambiguator.formatCoupleTitle(headA, headB, displayNameByPersonId)
        if (deps.isNotEmpty()) "$base (+${deps.size})" else base
    } else {
        "${PersonNameDisambiguator.displayName(headA, displayNameByPersonId)}'s Family"
    }
    val visibleAvatars = familyUnit.members.take(3)
    val extraCount = (familyUnit.members.size - visibleAvatars.size).coerceAtLeast(0)
    val birthSummary = headA.birthDate.ifBlank { headB?.birthDate.orEmpty() }

    Box(
        modifier = modifier
            .widthIn(min = 132.dp, max = 168.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = if (isRootAncestor) RoundedCornerShape(20.dp) else RealTreeLeafCardShape,
            color = surfaceBg,
            border = BorderStroke(1.9.dp, leafBorder),
            shadowElevation = 3.dp
        ) {
            Box {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val midX = size.width * 0.5f
                    drawLine(
                        color = veinColor,
                        start = Offset(midX, size.height * 0.12f),
                        end = Offset(midX, size.height * 0.90f),
                        strokeWidth = 1.4f * density,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = veinColor,
                        start = Offset(midX, size.height * 0.42f),
                        end = Offset(size.width * 0.18f, size.height * 0.28f),
                        strokeWidth = 1.1f * density,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = veinColor,
                        start = Offset(midX, size.height * 0.42f),
                        end = Offset(size.width * 0.82f, size.height * 0.28f),
                        strokeWidth = 1.1f * density,
                        cap = StrokeCap.Round
                    )
                }
                Column(
                    modifier = Modifier.padding(
                        start = 14.dp,
                        end = 14.dp,
                        top = if (isRootAncestor) 10.dp else 15.dp,
                        bottom = 10.dp
                    ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val stripW = when (visibleAvatars.size) {
                        1 -> 30.dp
                        2 -> 46.dp
                        else -> if (extraCount > 0) 70.dp else 62.dp
                    }
                    Box(modifier = Modifier.width(stripW), contentAlignment = Alignment.CenterStart) {
                        visibleAvatars.forEachIndexed { idx, member ->
                            AvatarBadge(
                                person = member,
                                size = 28.dp,
                                modifier = Modifier
                                    .offset(x = (idx * 16).dp)
                                    .border(1.5.dp, accentColor, CircleShape)
                            )
                        }
                        if (extraCount > 0) {
                            Surface(
                                color = leafBorder,
                                shape = CircleShape,
                                modifier = Modifier
                                    .offset(x = (visibleAvatars.size * 16).dp)
                                    .size(20.dp)
                                    .border(1.dp, Color.White, CircleShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "+$extraCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = familyTitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B2E1E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isLinkCandidate) "Tap to link" else "$relationLabel • ${familyUnit.members.size} members",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.5.sp,
                        color = leafBorder,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    MilestoneDatesBadgeRow(
                        birthDate = birthSummary,
                        anniversaryDate = anniversaryDate,
                        darkSurface = false
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBotanicalCrownLeaf(
    center: Offset,
    angleRad: Float,
    length: Float,
    fillColor: Color,
    strokeColor: Color,
) {
    val tipX = center.x + length * cos(angleRad)
    val tipY = center.y + length * sin(angleRad)
    val perpX = -sin(angleRad) * (length * 0.25f)
    val perpY = cos(angleRad) * (length * 0.25f)
    val midX = center.x + length * 0.54f * cos(angleRad)
    val midY = center.y + length * 0.54f * sin(angleRad)

    val path = Path().apply {
        moveTo(center.x, center.y)
        quadraticTo(midX + perpX, midY + perpY, tipX, tipY)
        quadraticTo(midX - perpX, midY - perpY, center.x, center.y)
        close()
    }
    drawPath(path = path, color = fillColor)
    drawPath(path = path, color = strokeColor, style = Stroke(width = 1.2f * density))
}

private fun buildStarPolygonPath(
    center: Offset,
    points: Int,
    outerRadius: Float,
    innerRadius: Float,
): Path {
    val path = Path()
    val totalVertices = points * 2
    val startAngle = -PI / 2.0
    for (i in 0 until totalVertices) {
        val radius = if (i % 2 == 0) outerRadius else innerRadius
        val angle = startAngle + (PI * i / points)
        val x = center.x + (radius * cos(angle)).toFloat()
        val y = center.y + (radius * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun initialsFor(person: Person): String {
    val parts = person.fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "?"
        parts.size == 1 -> parts[0].take(2).uppercase()
        else -> "${parts.first().first()}${parts.last().first()}".uppercase()
    }
}
