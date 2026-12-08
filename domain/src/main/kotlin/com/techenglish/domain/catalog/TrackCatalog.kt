package com.techenglish.domain.catalog

import com.techenglish.domain.model.CheatSheetEntry
import com.techenglish.domain.model.LearningTrackId
import com.techenglish.domain.model.PathNode
import com.techenglish.domain.model.PathNodeType
import com.techenglish.domain.model.TrackDefinition
import com.techenglish.domain.model.TrackUnit

/**
 * Offline catalog of the five 4.0 IT tracks: 4 modules per track, 6 path nodes per module (120 nodes).
 * Vocabulary and code come from the seeded `tech_english.db` (categories + 19 languages); the cheat sheets
 * here double as an offline fallback when the seed DB has too few rows for a module.
 */
object TrackCatalog {

    const val GREEN = "#58CC02"
    const val BLUE = "#1CB0F6"
    const val PURPLE = "#CE82FF"
    const val GOLD = "#FFC800"
    const val RED = "#FF4B4B"

    /** Node layout of every module: урок → урок → практика SM-2 → сундук → дебаг-босс → экзамен модуля. */
    val NODE_PATTERN: List<PathNodeType> = listOf(
        PathNodeType.LESSON,
        PathNodeType.LESSON,
        PathNodeType.SM2_PRACTICE,
        PathNodeType.CHEST,
        PathNodeType.DEBUG_BOSS,
        PathNodeType.UNIT_EXAM
    )

    val tracks: List<TrackDefinition> by lazy {
        listOf(backend(), androidKotlin(), frontend(), systemDesign(), algorithms())
    }

    fun track(id: LearningTrackId): TrackDefinition = tracks.first { it.id == id }

    fun nodeId(trackId: LearningTrackId, unitNumber: Int, nodeOrder: Int): String =
        "${trackId.name.lowercase()}-u$unitNumber-n$nodeOrder"

    private fun unit(
        trackId: LearningTrackId,
        number: Int,
        titleRu: String,
        titleEn: String,
        accent: String,
        categories: List<String>,
        tasks: List<String>,
        cheatSheet: List<CheatSheetEntry>
    ): TrackUnit {
        val unitId = "${trackId.name.lowercase()}-u$number"
        return TrackUnit(
            id = unitId,
            trackId = trackId,
            number = number,
            titleRu = titleRu,
            titleEn = titleEn,
            accentColorHex = accent,
            wordCategoryNames = categories,
            snippetTaskKeys = tasks,
            cheatSheet = cheatSheet,
            nodes = NODE_PATTERN.mapIndexed { index, type ->
                PathNode(id = nodeId(trackId, number, index + 1), unitId = unitId, order = index + 1, type = type)
            }
        )
    }

    private fun e(term: String, translationRu: String, code: String) = CheatSheetEntry(term, translationRu, code)

    private fun backend(): TrackDefinition {
        val id = LearningTrackId.BACKEND
        return TrackDefinition(
            id = id,
            descriptionRu = "REST API, базы данных, очереди и надёжность серверов.",
            accentColorHex = GREEN,
            languageSlugs = listOf("python", "go", "java", "sql"),
            units = listOf(
                unit(
                    id, 1, "HTTP и REST API", "HTTP & REST APIs", GREEN, listOf("Backend", "Networking"),
                    listOf("http_request", "json_parsing", "functions"),
                    listOf(
                        e("endpoint", "конечная точка API", "GET /v1/users/{id}"),
                        e("status code", "код ответа", "return Response(status=404)"),
                        e("payload", "полезная нагрузка", "body = json.dumps(payload)"),
                        e("idempotency", "идемпотентность", "headers[\"Idempotency-Key\"] = key")
                    )
                ),
                unit(
                    id, 2, "Базы данных и SQL", "Databases & SQL", BLUE, listOf("Databases", "Backend"),
                    listOf("variables", "arrays", "sorting"),
                    listOf(
                        e("index", "индекс", "CREATE INDEX idx_email ON users(email);"),
                        e("transaction", "транзакция", "BEGIN; UPDATE ...; COMMIT;"),
                        e("query", "запрос", "SELECT * FROM orders WHERE id = ?;"),
                        e("migration", "миграция схемы", "ALTER TABLE users ADD COLUMN age INT;")
                    )
                ),
                unit(
                    id, 3, "Ошибки и надёжность", "Errors & Reliability", GOLD, listOf("Backend", "DevOps"),
                    listOf("error_handling", "async_ops", "unit_testing"),
                    listOf(
                        e("retry", "повторная попытка", "for attempt in range(3): call()"),
                        e("timeout", "тайм-аут", "client.get(url, timeout=5)"),
                        e("exception", "исключение", "raise ValueError(\"bad input\")"),
                        e("logging", "журналирование", "log.error(\"payment failed\")")
                    )
                ),
                unit(
                    id, 4, "Безопасность API", "API Security", RED, listOf("Security", "Backend"),
                    listOf("classes", "string_manipulation", "regex_matching"),
                    listOf(
                        e("authentication", "аутентификация", "Authorization: Bearer <token>"),
                        e("hashing", "хеширование", "bcrypt.hashpw(pw, salt)"),
                        e("rate limiting", "ограничение частоты запросов", "@limiter.limit(\"10/minute\")"),
                        e("injection", "инъекция", "cursor.execute(sql, (user_id,))")
                    )
                )
            )
        )
    }

    private fun androidKotlin(): TrackDefinition {
        val id = LearningTrackId.ANDROID_KOTLIN
        return TrackDefinition(
            id = id,
            descriptionRu = "Kotlin, корутины, Compose и архитектура Android-приложений.",
            accentColorHex = BLUE,
            languageSlugs = listOf("kotlin", "java"),
            units = listOf(
                unit(
                    id, 1, "Основы Kotlin", "Kotlin Basics", GREEN, listOf("Programming"),
                    listOf("variables", "conditions", "functions"),
                    listOf(
                        e("immutable", "неизменяемый", "val name = \"Ada\""),
                        e("nullable", "допускающий null", "val email: String? = null"),
                        e("extension function", "функция-расширение", "fun String.slug() = lowercase()"),
                        e("data class", "класс данных", "data class User(val id: Int)")
                    )
                ),
                unit(
                    id, 2, "Коллекции и дженерики", "Collections & Generics", BLUE, listOf("Programming", "Algorithms"),
                    listOf("arrays", "generics", "sorting"),
                    listOf(
                        e("collection", "коллекция", "val ids = listOf(1, 2, 3)"),
                        e("lambda", "лямбда", "ids.map { it * 2 }"),
                        e("generic", "обобщённый тип", "class Box<T>(val value: T)"),
                        e("iterate", "перебирать", "for (id in ids) println(id)")
                    )
                ),
                unit(
                    id, 3, "Корутины и асинхронность", "Coroutines & Async", PURPLE, listOf("Programming", "Backend"),
                    listOf("async_ops", "error_handling", "http_request"),
                    listOf(
                        e("coroutine", "корутина", "viewModelScope.launch { load() }"),
                        e("suspend", "приостанавливаемая функция", "suspend fun fetch(): User"),
                        e("flow", "поток данных", "val state: StateFlow<UiState>"),
                        e("dispatcher", "диспетчер потоков", "withContext(Dispatchers.IO) { }")
                    )
                ),
                unit(
                    id, 4, "Архитектура и Git", "Architecture & Git", GOLD, listOf("Git", "Soft Skills"),
                    listOf("classes", "singleton_pattern", "unit_testing"),
                    listOf(
                        e("repository", "репозиторий", "class UserRepository(dao: UserDao)"),
                        e("dependency injection", "внедрение зависимостей", "@Inject constructor(repo: Repo)"),
                        e("pull request", "запрос на слияние", "git push origin feature/login"),
                        e("code review", "ревью кода", "// TODO: extract use case")
                    )
                )
            )
        )
    }

    private fun frontend(): TrackDefinition {
        val id = LearningTrackId.FRONTEND
        return TrackDefinition(
            id = id,
            descriptionRu = "JavaScript, браузер, вёрстка и работа с API.",
            accentColorHex = GOLD,
            languageSlugs = listOf("javascript", "dart"),
            units = listOf(
                unit(
                    id, 1, "JavaScript в браузере", "JavaScript in the Browser", GREEN, listOf("Frontend", "Programming"),
                    listOf("variables", "functions", "conditions"),
                    listOf(
                        e("variable", "переменная", "const total = price * qty;"),
                        e("callback", "функция обратного вызова", "button.addEventListener('click', onClick)"),
                        e("DOM", "объектная модель документа", "document.querySelector('#app')"),
                        e("event", "событие", "input.oninput = (e) => search(e.target.value)")
                    )
                ),
                unit(
                    id, 2, "Компоненты и состояние", "Components & State", BLUE, listOf("Frontend"),
                    listOf("classes", "arrays", "string_manipulation"),
                    listOf(
                        e("component", "компонент", "function Card({ title }) { }"),
                        e("state", "состояние", "const [count, setCount] = useState(0)"),
                        e("props", "входные свойства", "<Card title=\"Hi\" />"),
                        e("render", "отрисовка", "root.render(<App />)")
                    )
                ),
                unit(
                    id, 3, "Сеть и асинхронность", "Network & Async", PURPLE, listOf("Networking", "Frontend"),
                    listOf("http_request", "async_ops", "json_parsing"),
                    listOf(
                        e("promise", "промис", "fetch(url).then(r => r.json())"),
                        e("async/await", "асинхронное ожидание", "const data = await res.json()"),
                        e("CORS", "межсайтовые запросы", "Access-Control-Allow-Origin: *"),
                        e("cache", "кеш", "Cache-Control: max-age=3600")
                    )
                ),
                unit(
                    id, 4, "Сборка и качество", "Tooling & Quality", RED, listOf("Frontend", "Git", "DevOps"),
                    listOf("unit_testing", "error_handling", "regex_matching"),
                    listOf(
                        e("bundle", "сборка (бандл)", "npm run build"),
                        e("linter", "линтер", "npx eslint src/"),
                        e("test", "тест", "expect(sum(1, 2)).toBe(3)"),
                        e("deploy", "развёртывание", "git push heroku main")
                    )
                )
            )
        )
    }

    private fun systemDesign(): TrackDefinition {
        val id = LearningTrackId.SYSTEM_DESIGN
        return TrackDefinition(
            id = id,
            descriptionRu = "Масштабирование, кеши, очереди и распределённые системы.",
            accentColorHex = PURPLE,
            languageSlugs = listOf("go", "sql", "bash"),
            units = listOf(
                unit(
                    id, 1, "Масштабирование", "Scalability", PURPLE, listOf("Backend", "DevOps"),
                    listOf("http_request", "async_ops", "functions"),
                    listOf(
                        e("load balancer", "балансировщик нагрузки", "upstream api { server a; server b; }"),
                        e("horizontal scaling", "горизонтальное масштабирование", "kubectl scale deploy api --replicas=5"),
                        e("latency", "задержка", "p99 < 200ms"),
                        e("throughput", "пропускная способность", "10k requests/sec")
                    )
                ),
                unit(
                    id, 2, "Хранилища и кеши", "Storage & Caching", BLUE, listOf("Databases", "Backend"),
                    listOf("variables", "arrays", "json_parsing"),
                    listOf(
                        e("replication", "репликация", "primary -> replica (async)"),
                        e("sharding", "шардирование", "shard = hash(user_id) % 16"),
                        e("cache invalidation", "инвалидация кеша", "redis.delete(\"user:42\")"),
                        e("consistency", "согласованность", "read-your-writes")
                    )
                ),
                unit(
                    id, 3, "Очереди и события", "Queues & Events", GOLD, listOf("Backend", "Networking"),
                    listOf("async_ops", "error_handling", "factory_pattern"),
                    listOf(
                        e("message broker", "брокер сообщений", "channel.publish(\"orders\", msg)"),
                        e("event-driven", "событийно-ориентированный", "on OrderCreated -> send email"),
                        e("backpressure", "обратное давление", "queue.maxSize = 1000"),
                        e("dead letter queue", "очередь недоставленных", "x-dead-letter-exchange: dlq")
                    )
                ),
                unit(
                    id, 4, "Надёжность и сети", "Reliability & Networking", RED, listOf("Networking", "Security", "DevOps"),
                    listOf("error_handling", "unit_testing", "singleton_pattern"),
                    listOf(
                        e("circuit breaker", "автоматический выключатель", "breaker.call(inventoryApi)"),
                        e("failover", "переключение при отказе", "dns -> standby region"),
                        e("observability", "наблюдаемость", "tracer.startSpan(\"checkout\")"),
                        e("SLA", "соглашение об уровне сервиса", "uptime >= 99.9%")
                    )
                )
            )
        )
    }

    private fun algorithms(): TrackDefinition {
        val id = LearningTrackId.ALGORITHMS
        return TrackDefinition(
            id = id,
            descriptionRu = "Сложность, структуры данных, сортировки и рекурсия.",
            accentColorHex = RED,
            languageSlugs = listOf("python", "cpp", "java", "rust"),
            units = listOf(
                unit(
                    id, 1, "Сложность алгоритмов", "Complexity", GREEN, listOf("Algorithms"),
                    listOf("loops", "conditions", "functions"),
                    listOf(
                        e("time complexity", "временная сложность", "O(n log n)"),
                        e("loop", "цикл", "for i in range(n):"),
                        e("constant time", "константное время", "value = table[key]  # O(1)"),
                        e("edge case", "граничный случай", "if not items: return []")
                    )
                ),
                unit(
                    id, 2, "Структуры данных", "Data Structures", BLUE, listOf("Algorithms", "Programming"),
                    listOf("arrays", "classes", "generics"),
                    listOf(
                        e("array", "массив", "nums = [3, 1, 2]"),
                        e("hash map", "хеш-таблица", "counts = {}"),
                        e("stack", "стек", "stack.append(x); stack.pop()"),
                        e("queue", "очередь", "queue.popleft()")
                    )
                ),
                unit(
                    id, 3, "Сортировка и поиск", "Sorting & Searching", GOLD, listOf("Algorithms"),
                    listOf("sorting", "string_manipulation", "regex_matching"),
                    listOf(
                        e("binary search", "бинарный поиск", "mid = (lo + hi) // 2"),
                        e("sort", "сортировать", "nums.sort()"),
                        e("comparator", "компаратор", "key=lambda u: u.age"),
                        e("in-place", "на месте (без копии)", "nums[i], nums[j] = nums[j], nums[i]")
                    )
                ),
                unit(
                    id, 4, "Рекурсия и графы", "Recursion & Graphs", PURPLE, listOf("Algorithms", "Programming"),
                    listOf("recursion", "unit_testing", "error_handling"),
                    listOf(
                        e("recursion", "рекурсия", "def fact(n): return 1 if n < 2 else n * fact(n - 1)"),
                        e("base case", "базовый случай", "if n == 0: return 0"),
                        e("graph", "граф", "graph = {\"a\": [\"b\", \"c\"]}"),
                        e("memoization", "мемоизация", "@lru_cache(maxsize=None)")
                    )
                )
            )
        )
    }
}
