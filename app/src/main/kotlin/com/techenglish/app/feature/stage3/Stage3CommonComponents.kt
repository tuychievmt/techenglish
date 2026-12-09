package com.techenglish.app.feature.stage3

import com.techenglish.app.core.designsystem.TactileCardTone
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TechColors

// =========================================================================
// Shared Stage 3 UI Components
// =========================================================================

@Composable
fun OfflineModeBanner(message: String) {
    val palette = TactileTheme.palette
    TactileCard(
        tone = TactileCardTone.Inset,
        contentPadding = PaddingValues(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = palette.accentGold)
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary
            )
        }
    }
}

@Composable
internal fun PresetAvatarBadge(avatarKey: String, sizeDp: Int) {
    val (bg, icon) = when (avatarKey) {
        "preset_kotlin" -> TechColors.Indigo to Icons.Rounded.Code
        "preset_python" -> TechColors.Sky to Icons.Rounded.Terminal
        "preset_rust" -> TechColors.AmberDark to Icons.Rounded.Shield
        "preset_linux" -> TechColors.EmeraldDark to Icons.Rounded.Badge
        "preset_architect" -> TechColors.Violet to Icons.Rounded.EmojiEvents
        else -> MaterialTheme.colorScheme.primary to Icons.Rounded.Terminal
    }
    Surface(
        shape = CircleShape,
        color = bg.copy(alpha = 0.18f),
        modifier = Modifier.size(sizeDp.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = bg,
                modifier = Modifier.size((sizeDp * 0.56f).dp)
            )
        }
    }
}

internal fun badgeIconFor(iconKey: String): ImageVector = when (iconKey) {
    "flame" -> Icons.Rounded.LocalFireDepartment
    "bolt" -> Icons.Rounded.Bolt
    "bug" -> Icons.Rounded.BugReport
    "code" -> Icons.Rounded.Code
    "terminal" -> Icons.Rounded.Terminal
    else -> Icons.Rounded.Star
}
