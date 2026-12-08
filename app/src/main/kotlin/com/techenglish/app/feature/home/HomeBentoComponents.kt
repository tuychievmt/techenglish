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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
import com.techenglish.app.core.designsystem.SparklineWaveCanvas
import com.techenglish.app.core.designsystem.Tactile3DButton
import com.techenglish.app.core.designsystem.TactileButtonTone
import com.techenglish.app.core.designsystem.TechColors
import com.techenglish.app.core.designsystem.TermDisplayTextStyle
import com.techenglish.app.core.designsystem.categoryIconVector
import com.techenglish.domain.model.CategoryProgress
import com.techenglish.domain.model.DailyProgress
import com.techenglish.domain.model.DayActivity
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

@Composable
internal fun SPathJourneyMap(
    nodes: List<JourneyNodeSpec>,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    var containerRootPos by remember { mutableStateOf(Offset.Zero) }
    val nodeRootCenters = remember { mutableStateMapOf<Int, Offset>() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 8.dp)
            .onGloballyPositioned { coords ->
                val root = coords.positionInRoot()
                if (containerRootPos != root) containerRootPos = root
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val points = nodes.indices.mapNotNull { idx ->
                nodeRootCenters[idx]?.let { centerRoot -> centerRoot - containerRootPos }
            }
            if (points.size >= 2) {
                val path = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    for (i in 0 until points.size - 1) {
                        val p1 = points[i]
                        val p2 = points[i + 1]
                        val midY = (p1.y + p2.y) / 2f
                        cubicTo(p1.x, midY, p2.x, midY, p2.x, p2.y)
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
                    onNodeCenterPositioned = { rootCenter ->
                        val prev = nodeRootCenters[index]
                        if (prev == null || (prev - rootCenter).getDistanceSquared() > 0.25f) {
                            nodeRootCenters[index] = rootCenter
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun JourneyPathNodeRow(
    spec: JourneyNodeSpec,
    onNodeCenterPositioned: (Offset) -> Unit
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
                .onGloballyPositioned { coords ->
                    val root = coords.positionInRoot()
                    onNodeCenterPositioned(Offset(root.x + coords.size.width / 2f, root.y + coords.size.height / 2f))
                },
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
internal fun StreakBentoTile(
    streakDays: Int,
    bestStreak: Int,
    last7Days: List<DayActivity>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    val fallbackLabels = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

    GlassCard(
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        borderColor = glass.amber.copy(alpha = 0.28f),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("СЕРИЯ", style = MonoTagTextStyle, color = glass.amber)
                Surface(shape = CircleShape, color = glass.amberSoft, modifier = Modifier.size(28.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = glass.amber, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("$streakDays дн.", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
                Text("Рекорд: $bestStreak дн.", style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
            }

            Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                for (idx in 0 until 7) {
                    val day = last7Days.getOrNull(idx)
                    val label = day?.dayLabel ?: fallbackLabels[idx]
                    val active = day?.count?.let { it > 0 } ?: (idx < streakDays.coerceAtMost(6))
                    val isToday = idx == 6
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(18.dp)
                                .clip(CircleShape)
                                .background(when { active -> glass.amber; isToday -> glass.amberSoft; else -> glass.elevated })
                                .then(if (isToday && !active) Modifier.border(1.5.dp, glass.amber, CircleShape) else Modifier)
                        )
                        Text(label, style = MaterialTheme.typography.labelSmall, color = if (isToday) glass.amber else glass.textSecondary)
                    }
                }
            }
        }
    }
}

@Composable
internal fun MasteredBentoTile(
    learnedCount: Int,
    weeklyDelta: Int,
    accuracyPercent: Int,
    sparkValues: List<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current

    GlassCard(
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        borderColor = glass.green.copy(alpha = 0.28f),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("ОСВОЕНО", style = MonoTagTextStyle, color = glass.green)
                Surface(shape = RoundedCornerShape(50), color = glass.greenSoft) {
                    Text("+$weeklyDelta/нед", style = MonoTagTextStyle, color = glass.green, modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("$learnedCount", style = MaterialTheme.typography.headlineMedium, color = glass.textPrimary)
                Text("$accuracyPercent% точность", style = MaterialTheme.typography.bodySmall, color = glass.textSecondary)
            }

            SparklineWaveCanvas(
                values = sparkValues,
                lineStartColor = glass.green,
                lineEndColor = glass.cyan,
                modifier = Modifier.fillMaxWidth().height(40.dp)
            )
        }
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

@Composable
internal fun OfflinePackBentoCard(
    pack: CategoryProgress,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    GlassCard(
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(10.dp), color = accent.copy(alpha = 0.16f), modifier = Modifier.size(32.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(categoryIconVector(pack.categoryIcon), contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(shape = RoundedCornerShape(6.dp), color = glass.greenSoft) {
                    Text("OFFLINE", style = MonoTagTextStyle, color = glass.green, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(pack.categoryName, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${pack.learnedWords} / ${pack.totalWords} слов", style = IpaTextStyle, color = glass.textSecondary)
            }
            Spacer(Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(glass.elevated)) {
                Box(modifier = Modifier.fillMaxWidth(pack.progressFraction.coerceIn(0.08f, 1f)).fillMaxHeight().clip(CircleShape).background(accent))
            }
        }
    }
}

@Composable
internal fun OfflinePackFallbackCard(
    title: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OfflinePackBentoCard(CategoryProgress(0, title, "code", 100, 80, 60), accent, onClick, modifier)
}

@Composable
internal fun CompactModuleTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlassPalette.current
    GlassCard(
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 56.dp),
        cornerRadius = 18.dp,
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(shape = RoundedCornerShape(10.dp), color = accent.copy(alpha = 0.16f), modifier = Modifier.size(34.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = glass.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = glass.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
