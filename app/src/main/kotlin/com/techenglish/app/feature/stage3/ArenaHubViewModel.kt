package com.techenglish.app.feature.stage3

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techenglish.app.core.database.dao.SocialCacheDao
import com.techenglish.app.core.security.AndroidKeystoreTokenStore
import com.techenglish.domain.model.DailyQuest
import com.techenglish.domain.model.DailyQuestType
import com.techenglish.domain.model.LeagueTier
import com.techenglish.domain.usecase.ClaimDailyQuestRewardUseCase
import com.techenglish.domain.usecase.ObserveDailyQuestsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

internal const val OFFLINE_ARENA_LEAGUE_LABEL = "Старт"

internal fun resolveArenaLeagueLabel(profileLeague: String?): String {
    val raw = profileLeague?.trim().orEmpty()
    if (raw.isEmpty()) return OFFLINE_ARENA_LEAGUE_LABEL
    return LeagueTier.entries
        .firstOrNull { it.name.equals(raw, ignoreCase = true) }
        ?.labelRu
        ?: OFFLINE_ARENA_LEAGUE_LABEL
}

@Immutable
data class ArenaHubUiState(
    val leagueLabel: String = OFFLINE_ARENA_LEAGUE_LABEL,
    val dailyQuests: ImmutableList<DailyQuest> = persistentListOf(),
    val isGuest: Boolean = true
)

@HiltViewModel
class ArenaHubViewModel @Inject constructor(
    socialCacheDao: SocialCacheDao,
    tokenStore: AndroidKeystoreTokenStore,
    observeDailyQuests: ObserveDailyQuestsUseCase,
    private val claimDailyQuestReward: ClaimDailyQuestRewardUseCase
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val uiState: StateFlow<ArenaHubUiState> = combine(
        socialCacheDao.observeProfile(),
        observeDailyQuests(),
        tokenStore.sessionFlow
    ) { profile, questsState, session ->
        ArenaHubUiState(
            leagueLabel = resolveArenaLeagueLabel(profile?.league),
            dailyQuests = questsState.quests.toImmutableList(),
            isGuest = session.isGuest
        )
    }
        .catch { emit(ArenaHubUiState()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ArenaHubUiState(
                dailyQuests = DailyQuestType.entries.map { DailyQuest(it) }.toImmutableList()
            )
        )

    fun claimQuest(type: DailyQuestType) {
        viewModelScope.launch {
            val xp = claimDailyQuestReward(type)
            if (xp > 0) {
                _events.emit("Награда получена: +$xp XP!")
            }
        }
    }
}
