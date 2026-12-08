package com.techenglish.domain.usecase

import com.techenglish.domain.FakeVocabularyRepository
import com.techenglish.domain.model.AcademicDomainSummary
import com.techenglish.domain.model.AcademicMajorCategorySummary
import com.techenglish.domain.model.AcademicSearchFilter
import com.techenglish.domain.model.AcademicSrsMode
import com.techenglish.domain.model.AcademicTerm
import com.techenglish.domain.model.AcademicTermDetail
import com.techenglish.domain.model.ReviewItemSource
import com.techenglish.domain.model.TranslationLanguage
import com.techenglish.domain.model.Word
import com.techenglish.domain.repository.AcademicVocabularyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class StubAcademicDueRepository(
    initialTerms: List<AcademicTerm>
) : AcademicVocabularyRepository {
    private val termsFlow = MutableStateFlow(initialTerms)

    override fun observeVerifiedCount(): Flow<Int> = termsFlow.map { it.size }
    override fun observeStudiedCount(): Flow<Int> = termsFlow.map { list -> list.count { it.isLearned } }
    override fun observeFavoritesCount(): Flow<Int> = termsFlow.map { list -> list.count { it.isFavorite } }
    override fun observeDifficultCount(): Flow<Int> = termsFlow.map { list -> list.count { it.isDifficult } }
    override fun observeDueSrsCount(nowMillis: Long): Flow<Int> =
        termsFlow.map { list -> list.count { it.isDue(nowMillis) } }
    override fun observeMajorCategoryCounts(): Flow<List<AcademicMajorCategorySummary>> =
        MutableStateFlow(emptyList())
    override fun observeDomainCounts(): Flow<List<AcademicDomainSummary>> =
        MutableStateFlow(emptyList())
    override fun observeRecentlyStudied(limit: Int): Flow<List<AcademicTerm>> =
        MutableStateFlow(emptyList())
    override suspend fun getVerifiedCount(): Int = termsFlow.value.size
    override suspend fun getDueSrsCount(nowMillis: Long): Int = termsFlow.value.count { it.isDue(nowMillis) }
    override suspend fun searchPaginated(filter: AcademicSearchFilter, nowMillis: Long, limit: Int, offset: Int): List<AcademicTerm> = emptyList()
    override suspend fun countMatching(filter: AcademicSearchFilter, nowMillis: Long): Int = 0
    override suspend fun getTermDetail(termId: Int): AcademicTermDetail? = null
    override suspend fun findByNormalizedTerm(normalizedTerm: String): AcademicTerm? = null
    override suspend fun getSrsDeckForMode(mode: AcademicSrsMode, nowMillis: Long, limit: Int): List<AcademicTerm> =
        termsFlow.value.filter { it.isDue(nowMillis) }.take(limit)
    override suspend fun setFavorite(termId: Int, isFavorite: Boolean) = Unit
    override suspend fun setInSrs(termId: Int, isInSrs: Boolean) = Unit
    override suspend fun updateSrsProgress(termId: Int, repetitions: Int, easeFactor: Float, intervalDays: Int, nextReviewAt: Long, nowMillis: Long) = Unit
}

class GetUnifiedDueReviewsUseCaseTest {

    private fun sampleWord(
        id: Int,
        term: String,
        repetitions: Int = 0,
        nextReviewAt: Long = 0L
    ) = Word(
        id = id,
        categoryId = 1,
        categoryName = "Backend",
        term = term,
        transcription = "/$term/",
        translation = "перевод $term",
        example = "Use $term.",
        explanationRu = "Пояснение $term",
        isFavorite = true,
        repetitions = repetitions,
        nextReviewAt = nextReviewAt
    )

    private fun sampleAcademicTerm(
        id: Int,
        term: String,
        translationTg: String = "",
        practicalExplanation: String = "Практика $term",
        repetitions: Int = 1,
        nextReviewAt: Long = 1_000L,
        isInSrs: Boolean = true
    ) = AcademicTerm(
        id = id,
        term = term,
        normalizedTerm = term.lowercase(),
        phoneticTranscription = "/$term/",
        partOfSpeech = "noun",
        translationRu = "академ $term",
        translationTg = translationTg,
        definitionEn = "Def $term",
        definitionRu = "Опр $term",
        academicExplanationEn = "Acad EN $term",
        academicExplanationRu = "Acad RU $term",
        practicalExplanation = practicalExplanation,
        exampleEn = "Example $term",
        exampleRu = "Пример $term",
        majorCategory = "Computer Science",
        categoryId = 101,
        subcategoryId = 1,
        domain = "Distributed Systems",
        subdomain = "Consensus",
        difficultyLevel = "Advanced",
        cefrLevel = "C1",
        isFavorite = false,
        isInSrs = isInSrs,
        repetitions = repetitions,
        nextReviewAt = nextReviewAt
    )

    @Test
    fun `merges due words and academic terms prioritizing overdue scheduled reviews over new cards`() = runTest {
        val now = 10_000L
        val vocabRepo = FakeVocabularyRepository(
            initialWords = listOf(
                sampleWord(id = 1, term = "Sharding", repetitions = 0, nextReviewAt = 0L),
                sampleWord(id = 2, term = "Mutex", repetitions = 2, nextReviewAt = 5_000L),
                sampleWord(id = 3, term = "FutureWord", repetitions = 3, nextReviewAt = 50_000L)
            )
        )
        val academicRepo = StubAcademicDueRepository(
            initialTerms = listOf(
                sampleAcademicTerm(id = 10, term = "Idempotency", repetitions = 1, nextReviewAt = 3_000L),
                sampleAcademicTerm(id = 11, term = "NotDueAcademic", repetitions = 2, nextReviewAt = 25_000L)
            )
        )

        val useCase = GetUnifiedDueReviewsUseCase(vocabRepo, academicRepo)
        val queue = useCase(limit = 10, nowMillis = now)

        assertEquals(3, queue.size)
        assertEquals("Idempotency", queue[0].term)
        assertEquals(ReviewItemSource.ACADEMIC_TERM, queue[0].source)
        assertEquals("academic:10", queue[0].key)
        assertTrue(queue[0].isDue(now))

        assertEquals("Mutex", queue[1].term)
        assertEquals(ReviewItemSource.CORE_WORD, queue[1].source)
        assertEquals("word:2", queue[1].key)

        assertEquals("Sharding", queue[2].term)
        assertFalse(queue[1].isDue(4_000L))
        assertFalse(queue[2].isDue(-1L))
    }

    @Test
    fun `deduplicates overlapping normalized terms preferring higher repetitions`() = runTest {
        val now = 20_000L
        val vocabRepo = FakeVocabularyRepository(
            initialWords = listOf(
                sampleWord(id = 1, term = "Consensus", repetitions = 1, nextReviewAt = 8_000L)
            )
        )
        val academicRepo = StubAcademicDueRepository(
            initialTerms = listOf(
                sampleAcademicTerm(
                    id = 20,
                    term = "Consensus",
                    translationTg = "Консенсус_TJ",
                    practicalExplanation = "",
                    repetitions = 4,
                    nextReviewAt = 7_000L
                )
            )
        )

        val useCase = GetUnifiedDueReviewsUseCase(vocabRepo, academicRepo)
        val queue = useCase(
            limit = 5,
            nowMillis = now,
            translationLanguage = TranslationLanguage.TJ
        )

        assertEquals(1, queue.size)
        assertEquals(ReviewItemSource.ACADEMIC_TERM, queue.first().source)
        assertEquals("Консенсус_TJ", queue.first().translation)
        assertEquals("Acad RU Consensus", queue.first().explanationRu)
    }

    @Test
    fun `respects limit bounds and computes combined due counts`() = runTest {
        val now = 15_000L
        val vocabRepo = FakeVocabularyRepository(
            initialWords = listOf(
                sampleWord(1, "Alpha", repetitions = 1, nextReviewAt = 1_000L),
                sampleWord(2, "Beta", repetitions = 1, nextReviewAt = 2_000L)
            )
        )
        val academicRepo = StubAcademicDueRepository(
            initialTerms = listOf(
                sampleAcademicTerm(3, "Gamma", repetitions = 1, nextReviewAt = 3_000L),
                sampleAcademicTerm(4, "Delta", repetitions = 1, nextReviewAt = 4_000L)
            )
        )

        val useCase = GetUnifiedDueReviewsUseCase(vocabRepo, academicRepo)
        assertEquals(4, useCase.getTotalDueCount(now))
        assertEquals(4, useCase.observeTotalDueCount(now).first())

        val limited = useCase(limit = 2, nowMillis = now)
        assertEquals(2, limited.size)
        assertEquals(listOf("Alpha", "Beta"), limited.map { it.term })

        val minClamped = useCase(limit = 0, nowMillis = now)
        assertEquals(1, minClamped.size)
    }
}
