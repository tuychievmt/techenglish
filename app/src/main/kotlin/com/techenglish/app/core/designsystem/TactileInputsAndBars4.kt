package com.techenglish.app.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Unified Flat Tactile 4.0 top bar for child/secondary screens with >= 48.dp back button
 * and a crisp 2.dp bottom border.
 */
@Composable
fun TactileTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backContentDescription: String = "Назад",
    actions: @Composable RowScope.() -> Unit = {}
) {
    val palette = TactileTheme.palette
    val backShape = RoundedCornerShape(12.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.bgCanvas)
            .statusBarsPadding()
            .defaultMinSize(minHeight = 56.dp)
            .drawBehind {
                val stroke = 2.dp.toPx()
                drawLine(
                    color = palette.borderSubtle,
                    start = Offset(0f, size.height - stroke * 0.5f),
                    end = Offset(size.width, size.height - stroke * 0.5f),
                    strokeWidth = stroke
                )
            }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(backShape)
                    .clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(backShape)
                        .background(palette.surfaceCard)
                        .border(2.dp, palette.borderSubtle, backShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = backContentDescription,
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = if (onBack == null) 6.dp else 0.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MonoTagTextStyle,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = actions
        )
    }
}

/**
 * Flat Tactile 4.0 text field with opaque matte fill, 2.dp border tokens for Dark & Light.
 */
@Composable
fun TactileTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    leadingIcon: ImageVector? = null,
    showClearButton: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(14.dp)

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        isError = isError,
        visualTransformation = visualTransformation,
        shape = shape,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
        label = label?.let {
            {
                Text(
                    text = it,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        placeholder = placeholder?.let {
            {
                Text(
                    text = it,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        supportingText = supportingText?.let {
            {
                Text(
                    text = it,
                    color = if (isError) palette.dangerRed else palette.textSecondary
                )
            }
        },
        leadingIcon = leadingIcon?.let { icon ->
            {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        },
        trailingIcon = when {
            trailingContent != null -> trailingContent
            showClearButton && value.isNotEmpty() -> {
                {
                    IconButton(
                        onClick = { onValueChange("") },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Очистить",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            else -> null
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = palette.surfaceCard,
            unfocusedContainerColor = palette.surfaceCard,
            disabledContainerColor = palette.disabledSurface,
            errorContainerColor = palette.surfaceCard,
            focusedBorderColor = palette.accentBlue,
            unfocusedBorderColor = palette.borderSubtle,
            disabledBorderColor = palette.borderSubtle,
            errorBorderColor = palette.dangerRed,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            disabledTextColor = palette.disabledText,
            errorTextColor = palette.textPrimary,
            focusedLabelColor = palette.accentBlue,
            unfocusedLabelColor = palette.textSecondary,
            disabledLabelColor = palette.disabledText,
            errorLabelColor = palette.dangerRed,
            focusedPlaceholderColor = palette.textSecondary,
            unfocusedPlaceholderColor = palette.textSecondary,
            cursorColor = palette.accentBlue
        )
    )
}

/**
 * Flat Tactile 4.0 filter/selection chip with 2.dp border and explicit Dark & Light palette tokens.
 */
@Composable
fun TactileChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = TactileTheme.palette.accentBlue,
    leadingIcon: ImageVector? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    useMonoStyle: Boolean = false
) {
    val palette = TactileTheme.palette
    val shape = RoundedCornerShape(12.dp)
    val selectedBg = when (accentColor) {
        palette.primaryGreen -> palette.correctTileSurface
        palette.dangerRed -> palette.wrongTileSurface
        else -> palette.selectedTileSurface
    }
    val bgColor = if (selected) selectedBg else palette.surfaceCard
    val borderColor = if (selected) accentColor else palette.borderSubtle
    val fgColor = when {
        selected && palette.isDark -> accentColor
        selected -> palette.textPrimary
        else -> palette.textSecondary
    }
    val textStyle = if (useMonoStyle) {
        MonoTagTextStyle.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold)
    } else {
        MaterialTheme.typography.labelMedium.copy(
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
        )
    }

    Box(
        modifier = modifier
            .sizeIn(minWidth = 44.dp, minHeight = 40.dp)
            .clip(shape)
            .background(bgColor)
            .border(2.dp, borderColor, shape)
            .semantics { this.selected = selected }
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = textStyle,
                color = fgColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            if (trailingContent != null) {
                trailingContent()
            }
        }
    }
}

/**
 * Flat Tactile 4.0 segmented switcher with explicit Light/Dark surface tokens (never #000000 in Light mode).
 */
@Composable
fun TactileSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    itemTestTagPrefix: String? = null
) {
    val palette = TactileTheme.palette
    val containerShape = RoundedCornerShape(if (compact) 12.dp else 14.dp)
    val pillShape = RoundedCornerShape(if (compact) 9.dp else 10.dp)
    val activeBg = if (palette.isDark) palette.selectedTileSurface else palette.surfaceCard
    val activeFg = if (palette.isDark) palette.accentBlue else palette.textPrimary

    Row(
        modifier = modifier
            .clip(containerShape)
            .background(palette.surfaceElevated)
            .border(2.dp, palette.borderSubtle, containerShape)
            .padding(if (compact) 3.dp else 4.dp),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { idx, label ->
            val isActive = idx == selectedIndex
            val itemModifier = if (compact) {
                Modifier.heightIn(min = 32.dp)
            } else {
                Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
            }
            Box(
                modifier = itemModifier
                    .clip(pillShape)
                    .background(if (isActive) activeBg else Color.Transparent)
                    .then(
                        if (isActive) Modifier.border(2.dp, palette.accentBlue, pillShape)
                        else Modifier
                    )
                    .then(
                        if (!itemTestTagPrefix.isNullOrBlank()) Modifier.testTag("${itemTestTagPrefix}_$idx")
                        else Modifier
                    )
                    .semantics { selected = isActive }
                    .clickable(role = Role.Tab) { onSelect(idx) }
                    .padding(horizontal = if (compact) 10.dp else 8.dp, vertical = if (compact) 5.dp else 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold
                    ),
                    color = if (isActive) activeFg else palette.textSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun tactileSwitchColors(): SwitchColors {
    val palette = TactileTheme.palette
    return SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = palette.primaryGreen,
        checkedBorderColor = palette.primaryGreenLip,
        uncheckedThumbColor = palette.textSecondary,
        uncheckedTrackColor = palette.surfaceElevated,
        uncheckedBorderColor = palette.borderSubtle
    )
}

@Composable
fun tactileSliderColors(): SliderColors {
    val palette = TactileTheme.palette
    return SliderDefaults.colors(
        thumbColor = palette.primaryGreen,
        activeTrackColor = palette.primaryGreen,
        inactiveTrackColor = palette.borderSubtle,
        activeTickColor = palette.onPrimaryGreen,
        inactiveTickColor = palette.textSecondary
    )
}

fun localizeDifficultyRu(raw: String, isRussian: Boolean = true): String {
    if (!isRussian) return raw
    return when (raw.trim().lowercase()) {
        "beginner" -> "Начальный"
        "intermediate" -> "Средний"
        "advanced" -> "Продвинутый"
        "expert" -> "Эксперт"
        "research level" -> "Исследовательский"
        else -> raw
    }
}
