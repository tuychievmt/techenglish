package com.techenglish.app.feature.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techenglish.app.core.designsystem.CodeTextStyle
import com.techenglish.app.core.designsystem.GlassCard
import com.techenglish.app.core.designsystem.IdeTerminalCard
import com.techenglish.app.core.designsystem.IpaTextStyle
import com.techenglish.app.core.designsystem.LocalLiquidGlassPalette
import com.techenglish.app.core.designsystem.LocalShowGlassToast
import com.techenglish.app.core.designsystem.LocalTechInteractionConfig
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.Tactile3DButton
import com.techenglish.app.core.designsystem.TactileButtonTone
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.TermDisplayTextStyle
import com.techenglish.domain.model.DailyProgress
import com.techenglish.domain.model.Word

internal enum class JourneyNodeKind { DONE, ACTIVE, SECONDARY, CHEST }

@Immutable
internal data class JourneyNodeSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: JourneyNodeKind,
    val icon: ImageVector,
    val offsetX: Dp,
    val badgeText: String? = null,
    val isClaimed: Boolean = false,
    val onClick: () -> Unit
)

@Composable
internal fun HeroMissionCard(
    moduleLabel: String,
    daily: DailyProgress,
    onStartLearning: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    val remaining = (daily.dailyGoal - daily.reviewedCardsToday).coerceAtLeast(0)
    val dueDisplay = daily.dueWordsCount.coerceAtLeast(remaining.coerceAtLeast(1))
    val title = if (daily.isGoalReached) "Отличная серия! Цель выполнена" else "Повторение SM-2 · $dueDisplay слов"
    val subtitle = if (daily.isGoalReached) {
        "Дневной ритм закреплён · Ур. ${daily.levelProgress.level}"
    } else {
        "Осталось $remaining карт. · закрепит стрик ${daily.streakDays} дн."
    }

    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = modifier.fillMaxWidth().shadow(10.dp, shape, clip = false),
        shape = shape,
        color = glass.cardSolid,
        border = BorderStroke(1.dp, glass.borderStrong)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glass.cyan.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.12f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.90f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glass.green.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.10f, size.height * 0.90f),
                        radius = size.width * 0.58f
                    ),
                    radius = size.width * 0.58f,
                    center = Offset(size.width * 0.10f, size.height * 0.90f)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, glass.specular, Color.Transparent)))
                    .align(Alignment.TopCenter)
            )
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = moduleLabel.uppercase(),
                            style = MonoTagTextStyle,
                            color = glass.cyan,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.ExtraBold),
                            color = glass.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = glass.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    ActivityRingCanvas(
                        done = daily.reviewedCardsToday,
                        goal = daily.dailyGoal,
                        progress = daily.goalProgressFraction
                    )
                }

                Tactile3DButton(
                    text = "НАЧАТЬ УРОК SM-2",
                    onClick = onStartLearning,
                    tone = TactileButtonTone.GREEN,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
internal fun ActivityRingCanvas(
    done: Int,
    goal: Int,
    progress: Float,
    modifier: Modifier = Modifier,
    ringSize: Dp = 62.dp
) {
    val glass = LocalLiquidGlassPalette.current
    val reduceMotion = LocalTechInteractionConfig.current.reduceMotionEnabled
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 650, easing = FastOutSlowInEasing),
        label = "heroActivityRingProgress"
    )

    Box(
        modifier = modifier
            .size(ringSize)
            .semantics { contentDescription = "Выполнено $done из $goal карточек" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.dp.toPx()
            val inset = strokePx / 2f + 1.dp.toPx()
            val diameter = size.minDimension - inset * 2f
            val topLeft = Offset(inset, inset)
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = glass.elevated,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            val sweep = 360f * animatedProgress
            if (sweep > 0.5f) {
                drawArc(
                    color = glass.green,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        Text(
            text = "$done/$goal",
            style = MonoTagTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.ExtraBold),
            color = glass.textPrimary,
            maxLines = 1
        )
    }
}

internal data class SPathCubicSegment(
    val x1: Float,
    val y1: Float,
    val cx1: Float,
    val cy1: Float,
    val cx2: Float,
    val cy2: Float,
    val x2: Float,
    val y2: Float
)

/**
 * Builds smooth, strictly bounded S-curve cubic Bezier segments in local Canvas coordinates.
 * Control points sit at `(x1, midY)` and `(x2, midY)` so by the convex hull property the curve
 * never overshoots or loops outside the node column.
 */
internal fun computeSPathSegments(
    centers: List<Offset>,
    canvasWidth: Float,
    horizontalMarginPx: Float = 0f
): List<SPathCubicSegment> {
    if (centers.size < 2 || canvasWidth <= 0f) return emptyList()
    val minX = horizontalMarginPx.coerceIn(0f, canvasWidth / 2f)
    val maxX = (canvasWidth - minX).coerceAtLeast(minX)
    return buildList(centers.size - 1) {
        for (i in 0 until centers.size - 1) {
            val p1 = centers[i]
            val p2 = centers[i + 1]
            val x1 = p1.x.coerceIn(minX, maxX)
            val x2 = p2.x.coerceIn(minX, maxX)
            val midY = (p1.y + p2.y) / 2f
            add(
                SPathCubicSegment(
                    x1 = x1,
                    y1 = p1.y,
                    cx1 = x1,
                    cy1 = midY,
                    cx2 = x2,
                    cy2 = midY,
                    x2 = x2,
                    y2 = p2.y
                )
            )
        }
    }
}

private class SPathLocalCoordsCache {
    var containerCoords: LayoutCoordinates? = null
    val nodeCoords = mutableMapOf<Int, LayoutCoordinates>()
    val localCenters = mutableMapOf<Int, Offset>()
    var version by mutableIntStateOf(0)

    fun updateContainer(coords: LayoutCoordinates, nodeCount: Int) {
        containerCoords = coords
        recomputeAll(nodeCount)
    }

    fun updateNode(index: Int, coords: LayoutCoordinates) {
        nodeCoords[index] = coords
        val container = containerCoords ?: return
        if (!container.isAttached || !coords.isAttached) return
        val localCenter = container.localPositionOf(
            coords,
            Offset(coords.size.width / 2f, coords.size.height / 2f)
        )
        val prev = localCenters[index]
        if (prev == null || (prev - localCenter).getDistanceSquared() > 0.25f) {
            localCenters[index] = localCenter
            version++
        }
    }

    fun recomputeAll(nodeCount: Int) {
        val container = containerCoords ?: return
        if (!container.isAttached) return
        var changed = false
        nodeCoords.keys.filter { it >= nodeCount }.forEach {
            nodeCoords.remove(it)
            if (localCenters.remove(it) != null) changed = true
        }
        for (idx in 0 until nodeCount) {
            val coords = nodeCoords[idx] ?: continue
            if (!coords.isAttached) continue
            val localCenter = container.localPositionOf(
                coords,
                Offset(coords.size.width / 2f, coords.size.height / 2f)
            )
            val prev = localCenters[idx]
            if (prev == null || (prev - localCenter).getDistanceSquared() > 0.25f) {
                localCenters[idx] = localCenter
                changed = true
            }
        }
        if (changed) version++
    }
}

@Composable
internal fun SPathJourneyMap(
    nodes: List<JourneyNodeSpec>,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    val coordsCache = remember { SPathLocalCoordsCache() }
    LaunchedEffect(nodes.size) {
        coordsCache.recomputeAll(nodes.size)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 8.dp)
            .clipToBounds()
            .onPlaced { coords -> coordsCache.updateContainer(coords, nodes.size) }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            // Read only inside draw scope so layout coordinate updates invalidate draw, never composition.
            @Suppress("UNUSED_VARIABLE")
            val version = coordsCache.version
            val points = (0 until nodes.size).mapNotNull { idx -> coordsCache.localCenters[idx] }
            val segments = computeSPathSegments(
                centers = points,
                canvasWidth = size.width,
                horizontalMarginPx = 36.dp.toPx()
            )
            if (segments.isNotEmpty()) {
                val path = Path().apply {
                    moveTo(segments[0].x1, segments[0].y1)
                    segments.forEach { seg ->
                        cubicTo(seg.cx1, seg.cy1, seg.cx2, seg.cy2, seg.x2, seg.y2)
                    }
                }
                drawPath(
                    path = path,
                    color = glass.borderStrong,
                    style = Stroke(
                        width = 4.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 8.dp.toPx()), 0f)
                    )
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            nodes.forEachIndexed { index, spec ->
                JourneyPathNodeRow(
                    spec = spec,
                    onNodePlaced = { nodeCoords -> coordsCache.updateNode(index, nodeCoords) }
                )
            }
        }
    }
}

@Composable
private fun JourneyPathNodeRow(
    spec: JourneyNodeSpec,
    onNodePlaced: (LayoutCoordinates) -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    val reduceMotion = LocalTechInteractionConfig.current.reduceMotionEnabled
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffsetY by animateDpAsState(if (isPressed) 3.dp else 0.dp, tween(70), label = "pathNodePress")

    val isActive = spec.kind == JourneyNodeKind.ACTIVE
    val nodeWidth = if (isActive) 78.dp else 66.dp
    val nodeHeight = if (isActive) 74.dp else 62.dp
    val lipHeight = 4.dp

    val pulseScale: Float
    val pulseAlpha: Float
    val badgeBobY: Float
    if (isActive && !reduceMotion) {
        val infinite = rememberInfiniteTransition(label = "activeNodePulse")
        pulseScale = infinite.animateFloat(
            1.0f, 1.24f,
            infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
            label = "pulseScale"
        ).value
        pulseAlpha = infinite.animateFloat(
            0.48f, 0f,
            infiniteRepeatable(tween(2000, easing = LinearEasing), RepeatMode.Restart),
            label = "pulseAlpha"
        ).value
        badgeBobY = infinite.animateFloat(
            0f, -4f,
            infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "badgeBobY"
        ).value
    } else {
        pulseScale = 1f
        pulseAlpha = 0f
        badgeBobY = 0f
    }

    val lipColor = when (spec.kind) {
        JourneyNodeKind.ACTIVE -> glass.greenLip
        JourneyNodeKind.CHEST -> if (spec.isClaimed) glass.greenLip else glass.amberLip
        JourneyNodeKind.DONE, JourneyNodeKind.SECONDARY -> glass.keyLip
    }
    val borderColor = when (spec.kind) {
        JourneyNodeKind.DONE -> glass.green
        JourneyNodeKind.ACTIVE -> Color.Transparent
        JourneyNodeKind.SECONDARY -> glass.keyBorder
        JourneyNodeKind.CHEST -> if (spec.isClaimed) glass.green else glass.amber
    }
    val iconTint = when (spec.kind) {
        JourneyNodeKind.DONE -> glass.green
        JourneyNodeKind.ACTIVE -> glass.greenInk
        JourneyNodeKind.SECONDARY -> glass.cyan
        JourneyNodeKind.CHEST -> if (spec.isClaimed) glass.green else glass.amber
    }
    val nodeIcon = when {
        spec.kind == JourneyNodeKind.DONE -> Icons.Rounded.Check
        spec.kind == JourneyNodeKind.ACTIVE -> Icons.Rounded.PlayArrow
        spec.kind == JourneyNodeKind.CHEST && spec.isClaimed -> Icons.Rounded.Check
        spec.kind == JourneyNodeKind.CHEST -> Icons.Rounded.CardGiftcard
        else -> spec.icon
    }

    Column(
        modifier = Modifier.fillMaxWidth().offset(x = spec.offsetX),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (spec.badgeText != null) {
            Surface(
                shape = CircleShape,
                color = glass.cardSolid,
                border = BorderStroke(1.5.dp, glass.green),
                shadowElevation = 4.dp,
                modifier = Modifier.padding(bottom = 8.dp).graphicsLayer { translationY = badgeBobY }
            ) {
                Text(
                    text = spec.badgeText,
                    style = MonoTagTextStyle.copy(fontSize = 10.5.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 0.8.sp),
                    color = glass.green,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .onPlaced(onNodePlaced),
            contentAlignment = Alignment.Center
        ) {
            if (isActive && pulseAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .size(nodeWidth, nodeHeight)
                        .graphicsLayer { scaleX = pulseScale; scaleY = pulseScale; alpha = pulseAlpha }
                        .clip(CircleShape)
                        .border(3.dp, glass.green, CircleShape)
                )
            }

            Box(
                modifier = Modifier
                    .size(nodeWidth, nodeHeight + lipHeight)
                    .clickable(interactionSource, indication = null, role = Role.Button, onClick = spec.onClick)
                    .semantics { contentDescription = "${spec.title}: ${spec.subtitle}" }
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .size(nodeWidth, nodeHeight)
                        .clip(CircleShape)
                        .background(lipColor)
                )

                val faceModifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = pressOffsetY)
                    .size(nodeWidth, nodeHeight)
                    .clip(CircleShape)
                    .then(
                        if (isActive) {
                            Modifier.background(Brush.verticalGradient(listOf(Color(0xFF34D399), glass.green)))
                        } else {
                            val bg = when (spec.kind) {
                                JourneyNodeKind.DONE -> glass.elevated
                                JourneyNodeKind.SECONDARY -> glass.keySurface
                                JourneyNodeKind.CHEST -> if (spec.isClaimed) glass.greenSoft else glass.amberSoft
                                JourneyNodeKind.ACTIVE -> glass.green
                            }
                            Modifier
                                .background(bg)
                                .border(if (spec.kind == JourneyNodeKind.SECONDARY) 1.5.dp else 2.dp, borderColor, CircleShape)
                        }
                    )

                Box(modifier = faceModifier, contentAlignment = Alignment.Center) {
                    Icon(nodeIcon, contentDescription = null, tint = iconTint, modifier = Modifier.size(if (isActive) 32.dp else 24.dp))
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = spec.title,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
            color = glass.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        Text(
            text = spec.subtitle,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
            color = glass.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun WordOfTheDaySpotlightCard(
    word: Word?,
    onSpeak: (String) -> Unit,
    onOpenVocabulary: () -> Unit
) {
    val glass = LocalLiquidGlassPalette.current
    val showToast = LocalShowGlassToast.current
    val term = word?.term ?: "idempotency"
    val ipa = word?.transcription?.takeIf { it.isNotBlank() } ?: "/ˌaɪdɛmˈpoʊtənsi/"
    val translation = word?.translation ?: "Идемпотентность"
    val explanation = word?.explanationRu?.takeIf { it.isNotBlank() }
        ?: "Свойство операции, при котором повторный запрос с тем же ключом не изменяет состояние системы."
    val badgeText = word?.categoryName?.uppercase() ?: "C1 · NOUN"

    GlassCard(onClick = onOpenVocabulary, contentPadding = PaddingValues(16.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(6.dp), color = glass.cyanSoft) {
                    Text("СЛОВО ДНЯ", style = MonoTagTextStyle, color = glass.cyan, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
                Surface(shape = RoundedCornerShape(50), color = glass.violetSoft) {
                    Text(badgeText, style = MonoTagTextStyle, color = glass.violet, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(term, style = TermDisplayTextStyle, color = glass.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(50), color = glass.elevated, border = BorderStroke(1.dp, glass.border)) {
                            Text(ipa, style = IpaTextStyle, color = glass.textSecondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                        Surface(shape = RoundedCornerShape(50), color = glass.cyanSoft) {
                            Text(
                                text = translation,
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.cyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = glass.cyanSoft,
                    border = BorderStroke(1.dp, glass.cyan.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            onSpeak(term)
                            showToast("Озвучка: $term", glass.cyan)
                        }
                        .semantics { contentDescription = "Воспроизвести произношение $term" }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = glass.cyan, modifier = Modifier.size(22.dp))
                    }
                }
            }

            Text(explanation, style = MaterialTheme.typography.bodyMedium, color = glass.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)

            IdeTerminalCard(fileName = resolveTerminalFileName(word)) {
                val exampleText = word?.example?.takeIf { it.isNotBlank() }
                if (exampleText == null) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = TechColors.TerminalPink)) { append("POST ") }
                            withStyle(SpanStyle(color = TechColors.Cyan)) { append("/v1/payments\n") }
                            withStyle(SpanStyle(color = TechColors.Violet)) { append("Idempotency-Key: ") }
                            withStyle(SpanStyle(color = TechColors.TerminalTextLight)) { append("9f8a-4c21\n") }
                            withStyle(SpanStyle(color = TechColors.Emerald)) { append("200 OK") }
                            withStyle(SpanStyle(color = TechColors.TerminalMuted)) { append(" · cached response") }
                        },
                        style = CodeTextStyle
                    )
                } else {
                    Text(exampleText, style = CodeTextStyle, color = TechColors.TerminalTextLight)
                }
            }
        }
    }
}

internal fun resolveTerminalFileName(word: Word?): String {
    if (word == null) return "payments.http"
    val lang = word.languageName?.trim()?.lowercase().orEmpty()
    when (lang) {
        "kotlin" -> return "snippet.kt"
        "python" -> return "snippet.py"
        "java" -> return "Main.java"
        "javascript" -> return "index.js"
        "typescript" -> return "index.ts"
        "go", "golang" -> return "handler.go"
        "rust" -> return "main.rs"
        "c++", "cpp" -> return "main.cpp"
        "c#", "csharp" -> return "Program.cs"
        "swift" -> return "App.swift"
        "sql" -> return "query.sql"
        "bash", "shell" -> return "git-workflow.sh"
    }
    val cat = word.categoryName.trim().lowercase()
    return when {
        cat.contains("git") || cat.contains("vcs") || cat.contains("верси") -> "git-workflow.sh"
        cat.contains("sec") || cat.contains("безопас") || cat.contains("auth") || cat.contains("crypt") -> "security.conf"
        cat.contains("http") || cat.contains("api") || cat.contains("rest") || cat.contains("web") ||
            cat.contains("сеть") || cat.contains("network") || cat.contains("backend") -> "payments.http"
        cat.contains("sql") || cat.contains("db") || cat.contains("data") || cat.contains("баз") -> "query.sql"
        cat.contains("devops") || cat.contains("docker") || cat.contains("cloud") || cat.contains("ci") -> "deploy.yaml"
        cat.contains("test") || cat.contains("qa") || cat.contains("тест") -> "spec.test.ts"
        else -> "example.txt"
    }
}
