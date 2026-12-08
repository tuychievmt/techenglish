package com.techenglish.domain.usecase

import com.techenglish.domain.model.AcademicSrsMode
import com.techenglish.domain.model.TranslationLanguage
import com.techenglish.domain.model.UnifiedReviewItem
import com.techenglish.domain.model.toUnifiedReviewItem
import com.techenglish.domain.repository.AcademicVocabularyRepository
import com.techenglish.domain.repository.VocabularyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * Merges due [Word] cards and due [AcademicTerm] SRS cards into a single prioritized review queue (A-07).
 */
class GetUnifiedDueReviewsUseCase @Inject constructor(
    private val vocabularyRepository: VocabularyRepository,
    private val academicVocabularyRepository: AcademicVocabularyRepository
) {
    suspend operator fun invoke(
        limit: Int = DEFAULT_LIMIT,
        nowMillis: Long = System.currentTimeMillis(),
        translationLanguage: TranslationLanguage = TranslationLanguage.RU,
        academicMode: AcademicSrsMode = AcademicSrsMode.ACADEMIC_VOCABULARY
    ): List<UnifiedReviewItem> {
        val safeLimit = limit.coerceIn(1, MAX_LIMIT)
        val dueWords = vocabularyRepository.getDueWords(nowMillis = nowMillis, limit = safeLimit)
            .map { it.toUnifiedReviewItem() }
        val dueAcademic = academicVocabularyRepository.getSrsDeckForMode(
            mode = academicMode,
            nowMillis = nowMillis,
            limit = safeLimit
        ).map { it.toUnifiedReviewItem(translationLanguage) }

        val mergedByTerm = LinkedHashMap<String, UnifiedReviewItem>()
        for (item in dueWords + dueAcademic) {
            val existing = mergedByTerm[item.normalizedTerm]
            if (existing == null || item.repetitions > existing.repetitions) {
                mergedByTerm[item.normalizedTerm] = item
            }
        }

        return mergedByTerm.values
            .sortedWith(
                compareBy<UnifiedReviewItem>(
                    { if (it.nextReviewAt == 0L) 1 else 0 },
                    { it.nextReviewAt },
                    { it.term.lowercase() }
                )
            )
            .take(safeLimit)
    }

    suspend fun getTotalDueCount(nowMillis: Long = System.currentTimeMillis()): Int {
        return vocabularyRepository.getDueCount(nowMillis) +
            academicVocabularyRepository.getDueSrsCount(nowMillis)
    }

    fun observeTotalDueCount(nowMillis: Long = System.currentTimeMillis()): Flow<Int> {
        return combine(
            vocabularyRepository.observeDueCount(nowMillis),
            academicVocabularyRepository.observeDueSrsCount(nowMillis)
        ) { wordDue, academicDue ->
            wordDue + academicDue
        }
    }

    companion object {
        const val DEFAULT_LIMIT = 20
        const val MAX_LIMIT = 100
    }
}
