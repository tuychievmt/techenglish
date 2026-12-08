package com.techenglish.domain.usecase

import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.LessonStep
import com.techenglish.domain.model.PathNodeType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GenerateLessonUseCaseTest {

    private val now = LessonFixtures.NOW

    @Test
    fun `catalog has 5 tracks with at least 4 units of 5-6 nodes and 100+ unique nodes`() {
        assertEquals(LearningTrackId.entries.toSet(), TrackCatalog.tracks.map { it.id }.toSet())
        TrackCatalog.tracks.forEach { track ->
            assertTrue(track.units.size >= 4)
            track.units.forEach { unit ->
                assertTrue(unit.nodes.size in 5..6)
                assertTrue("cheat sheet of ${unit.id}", unit.cheatSheet.size >= 4)
                assertTrue(unit.nodes.all { it.unitId == unit.id && it.trackId() == track.id })
            }
        }
        val ids = TrackCatalog.tracks.flatMap { it.allNodes }.map { it.id }
        assertTrue(ids.size >= 100)
        assertEquals(ids.size, ids.toSet().size)
        assertEquals(PathNodeType.entries.toSet(), TrackCatalog.NODE_PATTERN.toSet())
    }

    private fun com.techenglish.domain.model.PathNode.trackId(): LearningTrackId =
        TrackCatalog.tracks.first { t -> t.allNodes.any { it.id == id } }.id

    @Test
    fun `every node of all 5 tracks yields 8 valid steps covering all 6 step types`() = runTest {
        val generate = LessonFixtures.generator()
        TrackCatalog.tracks.forEach { track ->
            track.allNodes.forEach { node ->
                val lesson = generate(track.id, node.id, now)
                assertEquals(GenerateLessonUseCase.STEPS_PER_LESSON, lesson.steps.size)
                assertEquals(node.type, lesson.nodeType)
                assertEquals(6, lesson.steps.map { it::class }.toSet().size)
                lesson.steps.forEach { assertStepValid(it, "${node.id}") }
            }
        }
    }

    private fun assertStepValid(step: LessonStep, where: String) {
        when (step) {
            is LessonStep.SelectMeaning -> {
                assertEquals(where, 4, step.options.size)
                assertEquals(where, 4, step.options.toSet().size)
                assertTrue(where, step.correctIndex in step.options.indices)
                assertEquals(step.prompt, step.audioText)
            }
            is LessonStep.BuildPhrase -> {
                assertTrue(where, step.targetTokens.size >= 2)
                val target = step.targetTokens.map { it.lowercase() }.toSet()
                assertTrue(where, step.distractorTokens.none { it.lowercase() in target })
                assertTrue(where, step.explanation.isNotBlank())
                assertTrue(where, step.contextHintRu.isNotBlank())
            }
            is LessonStep.MatchPairs -> {
                assertEquals(where, 4, step.pairs.size)
                assertEquals(where, 4, step.pairs.map { it.first }.toSet().size)
            }
            is LessonStep.DebugSnippet -> {
                assertEquals(where, 4, step.options.size)
                assertTrue(where, step.correctIndex in step.options.indices)
                assertTrue(where, step.explanation.isNotBlank())
                assertTrue(step.wordIds.isEmpty())
            }
            is LessonStep.ListenOrSpeak -> {
                assertTrue(step.canSkipAudio)
                assertTrue(where, step.targetText.lowercase() in step.acceptableVariants)
            }
            is LessonStep.ExplainCode -> {
                assertEquals(where, 4, step.options.size)
                assertEquals(where, 4, step.options.toSet().size)
                assertTrue(where, step.correctIndex in step.options.indices)
                assertTrue(step.codeSnippet.isNotBlank())
                assertTrue(step.wordIds.isEmpty())
            }
        }
    }

    @Test
    fun `generation is deterministic for the same node and state and differs between nodes`() = runTest {
        val generate = LessonFixtures.generator()
        val a = generate(LearningTrackId.BACKEND, "backend-u1-n1", now)
        val b = generate(LearningTrackId.BACKEND, "backend-u1-n1", now)
        val c = generate(LearningTrackId.BACKEND, "backend-u1-n2", now)
        assertEquals(a, b)
        assertNotEquals(a.steps, c.steps)
        assertEquals("HTTP и REST API", a.unitTitleRu)
    }

    @Test
    fun `overdue SM-2 words of the module categories come first`() = runTest {
        val lesson = LessonFixtures.generator()(LearningTrackId.BACKEND, "backend-u1-n1", now)
        val first = lesson.steps.first() as LessonStep.SelectMeaning
        // unit 1 categories: Backend (index 0) then Networking (index 8); word 1 of each is overdue
        assertEquals(1, first.wordId)
        assertEquals("backend term1", first.prompt)
        assertTrue(lesson.wordIds.contains(801))
        // future-scheduled word of the unit is not picked before new ones
        val match = lesson.steps[1] as LessonStep.MatchPairs
        assertFalse(match.wordIds.contains(2))
    }

    @Test
    fun `code steps use the snippet catalog of the track language`() = runTest {
        val lesson = LessonFixtures.generator()(LearningTrackId.ANDROID_KOTLIN, "android_kotlin-u1-n1", now)
        val explain = lesson.steps.filterIsInstance<LessonStep.ExplainCode>().first()
        // (unit 1 + order 1) % 2 languages = kotlin
        assertEquals("Kotlin", explain.language)
        assertTrue(explain.explanation.startsWith("Пример:"))
        val debug = lesson.steps.filterIsInstance<LessonStep.DebugSnippet>().first()
        assertTrue(debug.options[debug.correctIndex].contains("заменить"))
        assertNotEquals(debug.buggyCode, LessonFixtures.snippets().first().code)
    }

    @Test
    fun `empty database falls back to the module cheat sheet and still builds 8 steps`() = runTest {
        val generate = LessonFixtures.generator(words = emptyList(), snippets = emptyList(), languages = emptyList())
        LearningTrackId.entries.forEach { trackId ->
            val node = TrackCatalog.track(trackId).allNodes.first()
            val lesson = generate(trackId, node.id, now)
            assertEquals(8, lesson.steps.size)
            assertTrue(lesson.wordIds.isEmpty())
            val select = lesson.steps.filterIsInstance<LessonStep.SelectMeaning>().first()
            assertNull(select.wordId)
            val cheat = TrackCatalog.track(trackId).units.first().cheatSheet.map { it.term }
            assertTrue(select.prompt in cheat)
            val explain = lesson.steps.filterIsInstance<LessonStep.ExplainCode>().first()
            assertEquals(TrackCatalog.track(trackId).languageSlugs[2 % TrackCatalog.track(trackId).languageSlugs.size], explain.language)
        }
    }

    @Test
    fun `snippet without misspellable identifiers produces a bracket debug step`() = runTest {
        val generate = LessonFixtures.generator(snippets = LessonFixtures.snippets { "x = 1" })
        val lesson = generate(LearningTrackId.BACKEND, "backend-u1-n5", now)
        val debug = lesson.steps.first() as LessonStep.DebugSnippet
        assertEquals("x = 1 (", debug.buggyCode)
        assertEquals("Удалить лишнюю `(` в конце", debug.options[debug.correctIndex])
    }

    @Test
    fun `words without examples build phrases from a template`() = runTest {
        val bare = LessonFixtures.words().map { it.copy(example = "") }
        val lesson = LessonFixtures.generator(words = bare)(LearningTrackId.FRONTEND, "frontend-u1-n1", now)
        val build = lesson.steps.filterIsInstance<LessonStep.BuildPhrase>().first()
        assertTrue(build.explanation.startsWith("We need to discuss the"))
        assertEquals(build.wordIds.size, 1)
    }

    @Test
    fun `explain code distractors come only from code construct titles without REST or DB vocabulary`() = runTest {
        val loopSnippets = LessonFixtures.snippets().map {
            it.copy(
                taskKey = "loops",
                taskTitleRu = "Циклы",
                code = "for i in range(10):\n    print(i)",
                explanationRu = "Цикл перебирает диапазон чисел."
            )
        }
        val lesson = LessonFixtures.generator(snippets = loopSnippets)(
            LearningTrackId.ALGORITHMS,
            "algorithms-u1-n1",
            now
        )
        val explain = lesson.steps.filterIsInstance<LessonStep.ExplainCode>().first()
        val forbiddenVocabTitles = TrackCatalog.tracks
            .flatMap { t -> t.units.flatMap { u -> u.cheatSheet.map { it.translationRu } } }
            .toSet()
        assertEquals("Циклы", explain.options[explain.correctIndex])
        assertTrue(explain.options.none { it in forbiddenVocabTitles })
    }

    @Test(expected = IllegalArgumentException::class)
    fun `unknown node is rejected`() = runTest {
        LessonFixtures.generator()(LearningTrackId.BACKEND, "frontend-u1-n1", now)
    }
}
