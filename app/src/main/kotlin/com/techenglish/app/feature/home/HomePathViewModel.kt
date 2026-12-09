package com.techenglish.app.feature.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.techenglish.app.core.audio.TechAudioController
import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.PathNode
import com.techenglish.domain.model.PathNodeType
import com.techenglish.domain.model.StudyActionType
import com.techenglish.domain.model.StudyLog
import com.techenglish.domain.model.TrackPath
import com.techenglish.domain.model.TrackUnit
import com.techenglish.domain.repository.LearningPathRepository
import com.techenglish.domain.repository.StudyLogRepository
import com.techenglish.domain.usecase.GetDailyProgressUseCase
import com.techenglish.domain.usecase.ResolveTrackPathUseCase
import com.techenglish.domain.usecase.SelectActiveTrackUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class TrackSwitcherItem(
    val trackId: LearningTrackId,
    val titleRu: String,
    val accentColorHex: String,
    val completedNodes: Int,
    val totalNodes: Int,
    val isActive: Boolean
) {
    val progressPercent: Int
        get() = if (totalNodes <= 0) 0 else ((completedNodes * 100) / totalNodes).coerceIn(0, 100)
}

@Immutable
data class HomePathUiState(
    val isLoading: Boolean = true,
    val activeTrackId: LearningTrackId = LearningTrackId.DEFAULT,
    val trackTitleRu: String = LearningTrackId.DEFAULT.titleRu,
    val totalXp: Int = 0,
    val streakDays: Int = 0,
    val aiCharges: Int = DEFAULT_AI_CHARGES,
    val units: ImmutableList<TrackUnit> = persistentListOf(),
    val activeNodeId: String? = null,
    val tracks: ImmutableList<TrackSwitcherItem> = persistentListOf(),
    val errorMessage: String? = null
) {
    companion object {
        const val DEFAULT_AI_CHARGES: Int = 15
    }
}

@Immutable
data class ChestRewardEvent(
    val nodeId: String,
    val xpEarned: Int
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomePathViewModel @Inject constructor(
    private val learningPathRepository: LearningPathRepository,
    private val selectActiveTrack: SelectActiveTrackUseCase,
    private val resolveTrackPath: ResolveTrackPathUseCase,
    private val studyLogRepository: StudyLogRepository,
    getDailyProgress: GetDailyProgressUseCase,
    val audioController: TechAudioController
) : ViewModel() {

    private val _chestEvents = MutableSharedFlow<ChestRewardEvent>(extraBufferCapacity = 4)
    val chestEvents: SharedFlow<ChestRewardEvent> = _chestEvents.asSharedFlow()

    private val activeTrackFlow = learningPathRepository.observeActiveTrackId()
        .map { it ?: LearningTrackId.DEFAULT }

    private val allTracksProgressFlow = combine(
        LearningTrackId.entries.map { id ->
            learningPathRepository.observeTrackProgress(id).map { id to it }
        }
    ) { pairs -> pairs.toMap() }

    private val activeTrackPathFlow = activeTrackFlow.flatMapLatest { trackId ->
        val definition = TrackCatalog.track(trackId)
        learningPathRepository.observeTrackProgress(trackId).map { progress ->
            resolveTrackPath(definition, progress)
        }
    }

    val uiState: StateFlow<HomePathUiState> = combine(
        activeTrackPathFlow,
        allTracksProgressFlow,
        getDailyProgress()
    ) { trackPath: TrackPath, allProgress, daily ->
        val trackItems = LearningTrackId.entries.map { id ->
            val def = TrackCatalog.track(id)
            val progress = allProgress[id]
            val completedCount = progress?.completedNodeIds?.size ?: 0
            TrackSwitcherItem(
                trackId = id,
                titleRu = def.titleRu,
                accentColorHex = def.accentColorHex,
                completedNodes = completedCount,
                totalNodes = def.allNodes.size,
                isActive = id == trackPath.track.id
            )
        }.toImmutableList()

        HomePathUiState(
            isLoading = false,
            activeTrackId = trackPath.track.id,
            trackTitleRu = trackPath.track.titleRu,
            totalXp = daily.levelProgress.totalXp,
            streakDays = daily.streakDays,
            aiCharges = HomePathUiState.DEFAULT_AI_CHARGES,
            units = trackPath.units.toImmutableList(),
            activeNodeId = trackPath.activeNode?.id,
            tracks = trackItems,
            errorMessage = null
        )
    }
        .catch { err ->
            emit(
                HomePathUiState(
                    isLoading = false,
                    errorMessage = err.message ?: "Не удалось загрузить путь обучения"
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HomePathUiState(isLoading = true)
        )

    fun onSelectTrack(trackId: LearningTrackId) {
        viewModelScope.launch {
            selectActiveTrack(trackId)
        }
    }

    fun onClaimChest(node: PathNode) {
        if (node.type != PathNodeType.CHEST) return
        viewModelScope.launch {
            val trackId = uiState.value.activeTrackId
            val track = TrackCatalog.track(trackId)
            val now = System.currentTimeMillis()
            val prev = learningPathRepository.getTrackProgress(trackId)
            if (node.id in prev.completedNodeIds) return@launch

            val completed = prev.completedNodeIds + node.id
            val allNodes = track.allNodes
            val idx = allNodes.indexOfFirst { it.id == node.id }
            val nextNode = (allNodes.drop(idx + 1) + allNodes.take(idx + 1))
                .firstOrNull { it.id !in completed }

            val updated = prev.copy(
                isActive = true,
                currentNodeId = nextNode?.id,
                completedNodeIds = completed,
                totalXpEarned = prev.totalXpEarned + CHEST_XP_REWARD,
                completedAtMillis = now
            )
            learningPathRepository.saveTrackProgress(updated, now)
            studyLogRepository.insertLog(
                StudyLog(
                    actionType = StudyActionType.QUEST_REWARD,
                    isCorrect = true,
                    xpEarned = CHEST_XP_REWARD,
                    timestamp = now
                )
            )
            _chestEvents.emit(ChestRewardEvent(nodeId = node.id, xpEarned = CHEST_XP_REWARD))
        }
    }

    fun onSpeakTerm(term: String) {
        audioController.speakQuick(term)
    }

    companion object {
        const val CHEST_XP_REWARD: Int = 25
    }
}
