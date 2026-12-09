package com.techenglish.domain.usecase

import com.techenglish.domain.FakeLessonContentRepository
import com.techenglish.domain.FakeProgrammingLanguageRepository
import com.techenglish.domain.model.CodeSnippet
import com.techenglish.domain.model.ProgrammingLanguage
import com.techenglish.domain.model.Word

internal object LessonFixtures {
    const val NOW = 1_800_000_000_000L

    val CATEGORIES = listOf(
        "Backend", "Frontend", "Git", "Algorithms", "Soft Skills",
        "DevOps", "Databases", "Programming", "Networking", "Security"
    )
    private val SLUGS = listOf("python", "go", "java", "sql", "kotlin", "javascript", "dart", "bash", "cpp", "rust")
    private val TASKS = listOf(
        "http_request" to "HTTP-запрос", "json_parsing" to "Парсинг JSON", "functions" to "Функции",
        "error_handling" to "Обработка ошибок", "sorting" to "Сортировка", "recursion" to "Рекурсия",
        "async_ops" to "Асинхронные операции"
    )

    fun words(): List<Word> = CATEGORIES.flatMapIndexed { catIndex, category ->
        (1..6).map { n ->
            val id = catIndex * 100 + n
            Word(
                id = id,
                categoryId = catIndex + 1,
                categoryName = category,
                term = "${category.lowercase()} term$n",
                transcription = "",
                translation = "перевод $category $n",
                example = "Our team uses the ${category.lowercase()} term$n in every production release.",
                explanationRu = "",
                // word 1 of each category is overdue, word 2 is scheduled in the future, the rest are new
                repetitions = if (n <= 2) 2 else 0,
                intervalDays = if (n <= 2) 6 else 0,
                nextReviewAt = when (n) {
                    1 -> NOW - 86_400_000L
                    2 -> NOW + 5 * 86_400_000L
                    else -> 0L
                }
            )
        }
    }

    fun languages(): List<ProgrammingLanguage> = SLUGS.mapIndexed { index, slug ->
        ProgrammingLanguage(
            id = index + 1, slug = slug, name = slug.replaceFirstChar { it.uppercase() },
            descriptionEn = "", descriptionRu = "", historyEn = "", historyRu = "",
            paradigms = emptyList(), domains = emptyList(), frameworks = emptyList(),
            typingSystem = "", memoryManagement = "", difficulty = "", yearCreated = 2000,
            creator = "", accentColorHex = "#FFFFFF"
        )
    }

    fun snippets(codeFor: (String) -> String = { task -> "def handle_$task(request):\n    response = process(request)\n    return response" }): List<CodeSnippet> =
        languages().flatMap { lang ->
            TASKS.mapIndexed { i, (key, title) ->
                CodeSnippet(
                    id = lang.id * 100 + i, languageId = lang.id, taskKey = key,
                    taskTitleEn = key, taskTitleRu = title, code = codeFor(key),
                    explanationEn = "", explanationRu = "Пример: $title",
                    lineExplanations = emptyList(), keywords = emptyList()
                )
            }
        }

    fun generator(
        words: List<Word> = words(),
        snippets: List<CodeSnippet> = snippets(),
        languages: List<ProgrammingLanguage> = languages()
    ) = GenerateLessonUseCase(
        FakeLessonContentRepository(words),
        FakeProgrammingLanguageRepository(languages, snippets)
    )
}
