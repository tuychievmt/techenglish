package com.techenglish.app.feature.stage3

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techenglish.app.core.database.dao.SocialCacheDao
import com.techenglish.domain.model.LeagueTier
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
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
    val leagueLabel: String = OFFLINE_ARENA_LEAGUE_LABEL
)

@HiltViewModel
class ArenaHubViewModel @Inject constructor(
    socialCacheDao: SocialCacheDao
) : ViewModel() {
    val uiState: StateFlow<ArenaHubUiState> = socialCacheDao.observeProfile()
        .map { profile -> ArenaHubUiState(leagueLabel = resolveArenaLeagueLabel(profile?.league)) }
        .catch { emit(ArenaHubUiState()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ArenaHubUiState()
        )
}
