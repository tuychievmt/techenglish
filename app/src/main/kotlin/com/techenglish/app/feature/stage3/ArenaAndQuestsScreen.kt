package com.techenglish.app.feature.stage3

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.domain.model.DailyQuest
import com.techenglish.domain.model.DailyQuestType
import kotlinx.collections.immutable.ImmutableList

fun dailyQuestCardTestTag(type: DailyQuestType): String = "daily_quest_${type.name.lowercase()}"

private fun questIcon(type: DailyQuestType): ImageVector = when (type) {
    DailyQuestType.COMPLETE_LESSON -> Icons.Rounded.School
    DailyQuestType.REVIEW_10_TERMS -> Icons.Rounded.AutoAwesome
    DailyQuestType.PRACTICE_OR_ARENA -> Icons.Rounded.Bolt
}

/**
 * Block 1 of the Arena tab: 3 Daily Quests from `daily_quests_state` with tactile progress bars
 * and a 3D «ЗАБРАТЬ» chest reward button when completed.
 */
@Composable
internal fun DailyQuestsSection(
    quests: ImmutableList<DailyQuest>,
    onClaimQuest: (DailyQuestType) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = TactileTheme.palette
    val itemsToShow = if (quests.isNotEmpty()) quests else DailyQuestType.entries.map { DailyQuest(it) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Задания дня",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.textPrimary
            )
            val completedCount = itemsToShow.count { it.isCompleted }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.surfaceCard)
                    .border(2.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "$completedCount / ${itemsToShow.size}",
                    style = MonoTagTextStyle.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (completedCount == itemsToShow.size) palette.primaryGreen else palette.accentGold
                )
            }
        }

        itemsToShow.forEach { quest ->
            DailyQuestCard(
                quest = quest,
                onClaim = { onClaimQuest(quest.type) }
            )
        }
    }
}

@Composable
private fun DailyQuestCard(
    quest: DailyQuest,
    onClaim: () -> Unit
) {
    val palette = TactileTheme.palette
    val accent: Color = when (quest.type) {
        DailyQuestType.COMPLETE_LESSON -> palette.primaryGreen
        DailyQuestType.REVIEW_10_TERMS -> palette.accentBlue
        DailyQuestType.PRACTICE_OR_ARENA -> palette.accentGold
    }
    val borderColor = when {
        quest.canClaim -> palette.accentGold
        quest.claimed -> palette.primaryGreen
        else -> palette.borderSubtle
    }

    TactileCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(dailyQuestCardTestTag(quest.type)),
        borderColor = borderColor,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.bgCanvas)
                    .border(2.dp, accent, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = questIcon(quest.type),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = quest.type.titleRu,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${quest.progress}/${quest.target}",
                        style = MonoTagTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.ExtraBold),
                        color = accent
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(palette.bgCanvas)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(5.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(quest.progressFraction)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (quest.isCompleted) palette.accentGold else accent)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.bgCanvas)
                    .border(
                        2.dp,
                        if (quest.claimed) palette.primaryGreen else palette.accentGold,
                        RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (quest.claimed) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                    contentDescription = if (quest.claimed) "Награда получена" else "Сундук +${quest.rewardXp} XP",
                    tint = if (quest.claimed) palette.primaryGreen else palette.accentGold,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (quest.canClaim) {
            Spacer(Modifier.height(10.dp))
            Chunky3DButton(
                text = "ЗАБРАТЬ +${quest.rewardXp} XP",
                onClick = onClaim,
                containerColor = palette.accentGold,
                lipColor = palette.accentGoldLip,
                contentColor = palette.onAccentGold,
                leadingIcon = Icons.Rounded.CardGiftcard,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
