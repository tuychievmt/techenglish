package com.techenglish.domain.usecase

import com.techenglish.domain.catalog.TrackCatalog
import com.techenglish.domain.model.CodeSnippet
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.Lesson
import com.techenglish.domain.model.LessonStep
import com.techenglish.domain.model.PathNode
import com.techenglish.domain.model.PathNodeType
import com.techenglish.domain.model.TrackDefinition
import com.techenglish.domain.model.TrackUnit
import com.techenglish.domain.model.Word
import com.techenglish.domain.repository.LessonContentRepository
import com.techenglish.domain.repository.ProgrammingLanguageRepository
import javax.inject.Inject
import kotlin.random.Random

/**
 * Builds the 8-step lesson of a path node fully offline from `tech_english.db`.
 *
 * - Deterministic: the same track/node and the same SM-2 state always give the same lesson.
 * - Alive: overdue SM-2 words of the module categories come first, then new words, so the
 *   lesson changes as the learner progresses.
 * - Every lesson mixes all 6 [LessonStep] types; code steps use the 19-language snippet catalog.
 */
class GenerateLessonUseCase @Inject constructor(
    private val lessonContentRepository: LessonContentRepository,
    private val programmingLanguageRepository: ProgrammingLanguageRepository
) {

    suspend operator fun invoke(
        trackId: LearningTrackId,
        nodeId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Lesson {
        val track = TrackCatalog.track(trackId)
        val node = requireNotNull(track.findNode(nodeId)) { "Unknown node $nodeId for track $trackId" }
        val unit = requireNotNull(track.unitOf(nodeId))

        val categories = (unit.wordCategoryNames + track.units.flatMap { it.wordCategoryNames }).distinct()
        val words = lessonContentRepository.getWordsByCategoryNames(categories)
        val languageSlug = track.languageSlugs[(unit.number + node.order) % track.languageSlugs.size]
        val language = programmingLanguageRepository.getAllLanguages().firstOrNull { it.slug == languageSlug }
        val snippets = language?.let { programmingLanguageRepository.getSnippetsByLanguage(it.id) }.orEmpty()

        return LessonGenerator(
            track = track,
            unit = unit,
            node = node,
            words = words,
            languageName = language?.name ?: languageSlug,
            snippets = snippets,
            nowMillis = nowMillis
        ).build()
    }

    companion object {
        const val STEPS_PER_LESSON: Int = 8

        internal val TEMPLATES: Map<PathNodeType, List<StepKind>> = mapOf(
            PathNodeType.LESSON to listOf(
                StepKind.SELECT, StepKind.MATCH, StepKind.SELECT, StepKind.BUILD,
                StepKind.EXPLAIN, StepKind.LISTEN, StepKind.DEBUG, StepKind.SELECT
            ),
            PathNodeType.SM2_PRACTICE to listOf(
                StepKind.SELECT, StepKind.SELECT, StepKind.MATCH, StepKind.LISTEN,
                StepKind.SELECT, StepKind.BUILD, StepKind.EXPLAIN, StepKind.DEBUG
            ),
            PathNodeType.CHEST to listOf(
                StepKind.SELECT, StepKind.MATCH, StepKind.BUILD, StepKind.LISTEN,
                StepKind.EXPLAIN, StepKind.SELECT, StepKind.DEBUG, StepKind.MATCH
            ),
            PathNodeType.DEBUG_BOSS to listOf(
                StepKind.DEBUG, StepKind.EXPLAIN, StepKind.SELECT, StepKind.DEBUG,
                StepKind.BUILD, StepKind.MATCH, StepKind.LISTEN, StepKind.DEBUG
            ),
            PathNodeType.UNIT_EXAM to listOf(
                StepKind.SELECT, StepKind.BUILD, StepKind.MATCH, StepKind.EXPLAIN,
                StepKind.DEBUG, StepKind.LISTEN, StepKind.SELECT, StepKind.EXPLAIN
            )
        )
    }
}

internal enum class StepKind { SELECT, BUILD, MATCH, DEBUG, LISTEN, EXPLAIN }

private data class VocabItem(
    val wordId: Int?,
    val term: String,
    val translation: String,
    val example: String,
    val explanationRu: String = "",
    val code: String
)

private data class CodeSample(
    val code: String,
    val titleRu: String,
    val explanationRu: String,
    val isSnippetCatalog: Boolean
)

private class LessonGenerator(
    private val track: TrackDefinition,
    private val unit: TrackUnit,
    private val node: PathNode,
    words: List<Word>,
    private val languageName: String,
    snippets: List<CodeSnippet>,
    nowMillis: Long
) {
    private val random = Random("${track.id.name}:${node.id}".hashCode())
    private val vocab: List<VocabItem> = prioritize(words, nowMillis)
    private var vocabCursor = 0
    private val codeSamples: List<CodeSample> = orderSnippets(snippets)
    private var codeCursor = 0
    private val fallbackTitles: List<String> = TrackCatalog.tracks
        .flatMap { t -> t.units.flatMap { u -> u.cheatSheet.map { it.translationRu } } }
        .distinct()

    fun build(): Lesson {
        val template = GenerateLessonUseCase.TEMPLATES.getValue(node.type)
        val steps = template.map { kind ->
            when (kind) {
                StepKind.SELECT -> selectMeaning(nextVocab())
                StepKind.BUILD -> buildPhrase(nextVocab())
                StepKind.MATCH -> matchPairs()
                StepKind.DEBUG -> debugSnippet(nextCode())
                StepKind.LISTEN -> listenOrSpeak(nextVocab())
                StepKind.EXPLAIN -> explainCode(nextCode())
            }
        }
        return Lesson(
            trackId = track.id,
            nodeId = node.id,
            nodeType = node.type,
            unitTitleRu = unit.titleRu,
            steps = steps
        )
    }

    // ---------------------------------------------------------------- content pools

    private fun prioritize(words: List<Word>, nowMillis: Long): List<VocabItem> {
        val unitCategories = unit.wordCategoryNames.toSet()
        val (unitWords, trackWords) = words.partition { it.categoryName in unitCategories }
        val ordered = rank(unitWords, nowMillis) + rank(trackWords, nowMillis)
        val fromDb = ordered.map {
            VocabItem(it.id, it.term, it.translation, it.example, explanationRu = it.explanationRu, code = "")
        }
        val fromCheatSheet = unit.cheatSheet.map {
            VocabItem(null, it.term, it.translationRu, example = "", explanationRu = "", code = it.code)
        }
        return (fromDb + fromCheatSheet)
            .filter { it.term.isNotBlank() && it.translation.isNotBlank() }
            .distinctBy { it.term.trim().lowercase() }
    }

    /** Overdue SM-2 cards first (oldest due first), then new words, then cards scheduled in the future. */
    private fun rank(words: List<Word>, nowMillis: Long): List<Word> {
        val overdue = words.filter { !it.isNew && it.nextReviewAt <= nowMillis }
            .sortedWith(compareBy<Word> { it.nextReviewAt }.thenBy { it.id })
        val fresh = words.filter { it.isNew }.shuffled(random)
        val scheduled = words.filter { !it.isNew && it.nextReviewAt > nowMillis }.shuffled(random)
        return overdue + fresh + scheduled
    }

    private fun orderSnippets(snippets: List<CodeSnippet>): List<CodeSample> {
        val preferred = unit.snippetTaskKeys.mapNotNull { key -> snippets.firstOrNull { it.taskKey == key } }
        val others = snippets.filter { it !in preferred }.shuffled(random)
        val fromDb = (preferred.shuffled(random) + others)
            .filter { it.code.isNotBlank() }
            .map {
                CodeSample(
                    code = trimCode(it.code),
                    titleRu = it.taskTitleRu,
                    explanationRu = it.explanationRu.ifBlank { it.taskTitleRu },
                    isSnippetCatalog = true
                )
            }
        val fromCheatSheet = unit.cheatSheet.map {
            CodeSample(
                code = it.code,
                titleRu = it.translationRu,
                explanationRu = "«${it.term}» — ${it.translationRu}: ${it.code}",
                isSnippetCatalog = false
            )
        }
        return fromDb + fromCheatSheet
    }

    private fun nextVocab(): VocabItem = vocab[vocabCursor++ % vocab.size]

    private fun nextCode(): CodeSample = codeSamples[codeCursor++ % codeSamples.size]

    // ---------------------------------------------------------------- step builders

    private fun selectMeaning(item: VocabItem): LessonStep.SelectMeaning {
        val distractors = (vocab.map { it.translation } + fallbackTitles)
            .filter { !it.equals(item.translation, ignoreCase = true) }
            .distinct()
            .shuffled(random)
            .take(3)
        val (options, correctIndex) = shuffleWithAnswer(item.translation, distractors)
        return LessonStep.SelectMeaning(
            wordId = item.wordId,
            prompt = item.term,
            audioText = item.term,
            options = options,
            correctIndex = correctIndex
        )
    }

    private fun buildPhrase(item: VocabItem): LessonStep.BuildPhrase {
        val (tokens, prompt, contextHintRu, explanation) = when {
            item.example.isNotBlank() -> {
                val (enTpl, ruTpl) = BILINGUAL_PHRASE_TEMPLATES[random.nextInt(BILINGUAL_PHRASE_TEMPLATES.size)]
                val sentence = enTpl.replace("%TERM%", item.term)
                val hintRu = ruTpl.replace("%RU%", item.translation)
                PhraseParts(
                    tokens = tokenize(sentence),
                    prompt = "Переведите на английский",
                    contextHintRu = hintRu,
                    explanation = "$sentence. ${item.example}"
                )
            }
            item.code.isNotBlank() && tokenize(item.code).size >= 2 -> PhraseParts(
                tokens = tokenize(item.code).take(MAX_PHRASE_TOKENS),
                prompt = "Соберите строку кода",
                contextHintRu = "Конструкция для «${item.translation}» (${item.term})",
                explanation = "«${item.term}» — ${item.translation}: ${item.code}"
            )
            else -> {
                val sentence = "We need to discuss the ${item.term} today"
                PhraseParts(
                    tokens = tokenize(sentence),
                    prompt = "Переведите на английский",
                    contextHintRu = "Нам нужно обсудить «${item.translation}» сегодня",
                    explanation = sentence
                )
            }
        }
        val used = tokens.map { it.lowercase() }.toSet()
        val distractors = vocab.flatMap { tokenize(it.example) + tokenize(it.term) }
            .filter { it.lowercase() !in used && it.length > 1 }
            .distinct()
            .shuffled(random)
            .take(DISTRACTOR_TOKENS)
        return LessonStep.BuildPhrase(
            prompt = prompt,
            targetTokens = tokens,
            distractorTokens = distractors,
            explanation = explanation,
            contextHintRu = contextHintRu,
            wordIds = listOfNotNull(item.wordId)
        )
    }

    private data class PhraseParts(
        val tokens: List<String>,
        val prompt: String,
        val contextHintRu: String,
        val explanation: String
    )

    private fun matchPairs(): LessonStep.MatchPairs {
        val items = List(MATCH_PAIRS) { nextVocab() }.distinctBy { it.term.lowercase() }
        return LessonStep.MatchPairs(
            pairs = items.map { it.term to it.translation },
            wordIds = items.mapNotNull { it.wordId }
        )
    }

    private fun listenOrSpeak(item: VocabItem): LessonStep.ListenOrSpeak {
        val variants = listOf(
            item.term.trim().lowercase(),
            item.term.replace('-', ' ').trim().lowercase()
        ).distinct()
        return LessonStep.ListenOrSpeak(
            prompt = "Послушайте и произнесите: ${item.translation}",
            targetText = item.term,
            acceptableVariants = variants,
            canSkipAudio = true,
            wordIds = listOfNotNull(item.wordId)
        )
    }

    private fun explainCode(sample: CodeSample): LessonStep.ExplainCode {
        val pool = if (sample.isSnippetCatalog) {
            codeSamples.filter { it.isSnippetCatalog }.map { it.titleRu } + CODE_CONSTRUCT_TITLES_RU
        } else {
            codeSamples.filter { !it.isSnippetCatalog }.map { it.titleRu } + fallbackTitles
        }
        val distractors = pool
            .filter { !it.equals(sample.titleRu, ignoreCase = true) }
            .distinct()
            .shuffled(random)
            .take(3)
        val (options, correctIndex) = shuffleWithAnswer(sample.titleRu, distractors)
        return LessonStep.ExplainCode(
            language = languageName,
            codeSnippet = sample.code,
            options = options,
            correctIndex = correctIndex,
            explanation = sample.explanationRu
        )
    }

    private fun debugSnippet(sample: CodeSample): LessonStep.DebugSnippet {
        val candidates = IDENTIFIER.findAll(sample.code).filter { breakToken(it.value) != null }.toList()
        val match = candidates.getOrNull(random.nextInt(candidates.size.coerceAtLeast(1)))
            ?: return debugFallback(sample)
        val good = match.value
        val bad = breakToken(good)!!
        val buggy = sample.code.replaceRange(match.range, bad)
        val line = sample.code.substring(0, match.range.first).count { it == '\n' } + 1
        val totalLines = sample.code.count { it == '\n' } + 1
        val otherLine = if (totalLines > 1) (line % totalLines) + 1 else line
        val correct = "Строка $line: заменить `$bad` на `$good`"
        val distractors = listOf(
            "Строка $line: удалить `$bad` целиком",
            "Строка $otherLine: добавить `;` в конец строки",
            "Строка $line: заменить `$bad` на `${bad.uppercase()}`"
        )
        val (options, correctIndex) = shuffleWithAnswer(correct, distractors)
        return LessonStep.DebugSnippet(
            language = languageName,
            buggyCode = buggy,
            options = options,
            correctIndex = correctIndex,
            explanation = "В строке $line опечатка: `$bad` вместо `$good`. ${sample.explanationRu}".trim()
        )
    }

    /** Snippets without any identifier long enough to misspell: a missing closing bracket. */
    private fun debugFallback(sample: CodeSample): LessonStep.DebugSnippet {
        val buggy = sample.code + " ("
        val correct = "Удалить лишнюю `(` в конце"
        val (options, correctIndex) = shuffleWithAnswer(
            correct,
            listOf("Добавить ещё одну `(`", "Заменить `(` на `[`", "Код корректен, ничего не менять")
        )
        return LessonStep.DebugSnippet(languageName, buggy, options, correctIndex, "Незакрытая скобка ломает синтаксис. ${sample.explanationRu}".trim())
    }

    // ---------------------------------------------------------------- helpers

    private fun shuffleWithAnswer(answer: String, distractors: List<String>): Pair<List<String>, Int> {
        val options = (listOf(answer) + distractors).shuffled(random)
        return options to options.indexOf(answer)
    }

    private fun phraseWindow(tokens: List<String>, term: String): List<String> {
        val head = term.trim().split(WHITESPACE).first().lowercase()
        val termIndex = tokens.indexOfFirst { it.lowercase().startsWith(head) }.coerceAtLeast(0)
        val size = minOf(MAX_PHRASE_TOKENS, tokens.size)
        val start = termIndex.coerceAtMost(tokens.size - size)
        return tokens.subList(start, start + size)
    }

    private fun tokenize(text: String): List<String> =
        text.trim().split(WHITESPACE).map { it.trimEnd('.', ',', '!', '?', ';', ':') }.filter { it.isNotBlank() }

    private fun breakToken(token: String): String? {
        if (token.length < 4) return null
        val chars = token.toCharArray()
        for (i in 1 until chars.size - 1) {
            if (chars[i] != chars[i + 1]) {
                val tmp = chars[i]
                chars[i] = chars[i + 1]
                chars[i + 1] = tmp
                return String(chars)
            }
        }
        return null
    }

    private fun trimCode(code: String): String = code.trimEnd().lines().take(MAX_CODE_LINES).joinToString("\n")

    companion object {
        const val MATCH_PAIRS = 4
        const val MIN_PHRASE_TOKENS = 4
        const val MAX_PHRASE_TOKENS = 6
        const val DISTRACTOR_TOKENS = 3
        const val MAX_CODE_LINES = 12
        val WHITESPACE = Regex("\\s+")
        val IDENTIFIER = Regex("[A-Za-z_]{4,}")

        val BILINGUAL_PHRASE_TEMPLATES: List<Pair<String, String>> = listOf(
            "Check the %TERM% before deploy" to "Проверьте «%RU%» перед деплоем",
            "Always test the %TERM% first" to "Всегда сначала тестируйте «%RU%»",
            "The team reviewed the %TERM% today" to "Команда проверила «%RU%» сегодня",
            "We use %TERM% in production" to "Мы используем «%RU%» в продакшене",
            "Please update the %TERM% config" to "Пожалуйста, обновите настройку «%RU%»",
            "Fix the %TERM% before release" to "Исправьте «%RU%» перед релизом",
            "Document the %TERM% for the team" to "Задокументируйте «%RU%» для команды",
            "Monitor the %TERM% under load" to "Отслеживайте «%RU%» под нагрузкой"
        )

        val CODE_CONSTRUCT_TITLES_RU: List<String> = listOf(
            "Вывод Hello World",
            "Переменные и типы",
            "Условные конструкции",
            "Циклы",
            "Функции",
            "Массивы и коллекции",
            "Классы и структуры",
            "Чтение файла",
            "Асинхронные операции",
            "HTTP-запрос",
            "Обработка ошибок",
            "Парсинг JSON",
            "Регулярные выражения",
            "Юнит-тестирование",
            "Паттерн Одиночка (Singleton)",
            "Паттерн Фабрика (Factory)",
            "Работа со строками",
            "Сортировка",
            "Рекурсия",
            "Дженерики и шаблоны"
        )
    }
}
