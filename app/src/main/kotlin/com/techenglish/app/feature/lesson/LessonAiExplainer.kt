package com.techenglish.app.feature.lesson

import com.techenglish.app.core.designsystem.toUserMessageRu
import com.techenglish.app.core.network.ApiHttpException
import com.techenglish.app.core.network.ExplainMistakeRequestDto
import com.techenglish.app.core.network.TechEnglishApiClient
import com.techenglish.app.core.security.AndroidKeystoreTokenStore
import com.techenglish.domain.model.LearningTrackId
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

sealed interface MistakeAiExplainResult {
    data class Success(
        val explanation: String,
        val whyWrong: String,
        val rule: String,
        val example: String,
        val remainingQuota: Int
    ) : MistakeAiExplainResult

    data object GuestNotSignedIn : MistakeAiExplainResult

    data class Failure(val messageRu: String) : MistakeAiExplainResult
}

interface LessonAiExplainer {
    suspend fun explainMistake(
        trackId: LearningTrackId,
        stepType: String,
        prompt: String,
        userAnswer: String,
        correctAnswer: String
    ): MistakeAiExplainResult
}

class NetworkLessonAiExplainer @Inject constructor(
    private val apiClient: TechEnglishApiClient,
    private val tokenStore: AndroidKeystoreTokenStore
) : LessonAiExplainer {
    override suspend fun explainMistake(
        trackId: LearningTrackId,
        stepType: String,
        prompt: String,
        userAnswer: String,
        correctAnswer: String
    ): MistakeAiExplainResult {
        if (tokenStore.getAccessToken().isNullOrBlank()) {
            return MistakeAiExplainResult.GuestNotSignedIn
        }
        if (!apiClient.isNetworkAvailable()) {
            return MistakeAiExplainResult.Failure("Нет подключения к сети. Показано локальное объяснение.")
        }
        return try {
            val res = apiClient.explainMistake(
                ExplainMistakeRequestDto(
                    trackId = trackId.name,
                    stepType = stepType,
                    prompt = prompt.ifBlank { correctAnswer },
                    userAnswer = userAnswer,
                    correctAnswer = correctAnswer,
                    locale = "ru"
                )
            )
            MistakeAiExplainResult.Success(
                explanation = res.explanation.ifBlank { listOf(res.whyWrong, res.rule).filter { it.isNotBlank() }.joinToString(" ") },
                whyWrong = res.whyWrong,
                rule = res.rule,
                example = res.example,
                remainingQuota = res.remainingDailyQuota
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (http: ApiHttpException) {
            when (http.statusCode) {
                401 -> MistakeAiExplainResult.GuestNotSignedIn
                429 -> MistakeAiExplainResult.Failure("Дневной лимит AI-запросов исчерпан.")
                else -> MistakeAiExplainResult.Failure(http.toUserMessageRu())
            }
        } catch (err: Exception) {
            MistakeAiExplainResult.Failure(err.toUserMessageRu())
        }
    }
}
