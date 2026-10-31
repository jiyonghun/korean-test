package com.signkorean.app

import androidx.lifecycle.SavedStateHandle
import com.signkorean.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*

@OptIn(ExperimentalCoroutinesApi::class)
class PresentationContractTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun start() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun stop() {
        Dispatchers.resetMain()
    }

    private val catalog =
        object : ContentCatalog {
            override val languages = mapOf("en" to "English", "ja" to "日本語")
            override val cards = emptyList<Card>()
            override val questions = emptyList<Question>()

            override fun cardText(id: String, locale: String) = CardText("", "")

            override fun question(id: String, locale: String): Question = error("unused")

            override fun audio(korean: String): String? = null

            override fun text(key: String, locale: String) = key
        }

    private class Store(initial: AppState = AppState(settings = Settings(onboard = true))) :
        StateRepository {
        private val state = MutableStateFlow(initial)
        override val states = state.asStateFlow()

        override suspend fun read() = state.value

        override suspend fun update(
            expectedRevision: Long?,
            operationId: String?,
            transform: (AppState) -> AppState,
        ): AppState {
            val before = state.value
            if (expectedRevision != null && before.revision != expectedRevision)
                throw RevisionConflict()
            return transform(before).copy(revision = before.revision + 1).also { state.value = it }
        }
    }

    private val clock =
        object : DateProvider {
            override fun today() = java.time.LocalDate.of(2026, 10, 20)

            override fun now() = 0L
        }
    private val random =
        object : RandomSource {
            override fun nextInt(bound: Int) = 0
        }
    private val monotonic =
        object : MonotonicClock {
            var value = 1000L

            override fun now() = value
        }
    private val player =
        object : PronunciationPlayer {
            override fun play(asset: String, onFinished: () -> Unit, onError: () -> Unit) {}

            override fun stop() {}

            override fun close() {}
        }
    private val locale =
        object : LocaleController {
            var value = "en"

            override fun current() = value

            override fun set(locale: String) {
                value = locale
            }
        }

    private val codec =
        object : ProgressTransferCodec {
            override suspend fun inspect(
                bytes: ByteArray,
                expectedRevision: Long,
            ): TransferPreview = error("unused")

            override suspend fun export(state: AppState, locale: String) = byteArrayOf()
        }

    @Test
    fun reviewSetupMatchesVisibleListAndRecordReviewKeepsOneCard() {
        val cards = listOf(
            Card("a", "transport", "역", "", "low", "a.jpg", "", listOf(0f, 0f, 1f, 1f), 100, 100),
            Card("b", "food", "식당", "", "medium", "b.jpg", "", listOf(0f, 0f, 1f, 1f), 100, 100),
        )
        val content = object : ContentCatalog by catalog { override val cards = cards }
        val state = AppState(
            settings = Settings(onboard = true, recent = SessionOptions("high", 10, listOf("food"))),
            progress = cards.associate { it.id to Progress(status = "practice") },
        )
        val vm = SignViewModel(content, Store(state), clock, random, monotonic, player, locale, SavedStateHandle(), codec)
        vm.setup("review", "all")
        assertEquals(vm.allDueCards(), vm.candidates())
        vm.setup("review", "food")
        assertEquals(listOf("b"), vm.candidates().map { it.id })
        vm.reviewFromRecords("a")
        assertEquals(listOf("a"), vm.candidates().map { it.id })
        vm.launchLearning()
        assertEquals(listOf("a"), vm.state.value.learning!!.ids)
        assertEquals("record_review", vm.state.value.learning!!.source)
        assertEquals(state.settings, vm.state.value.settings)
    }

    @Test
    fun failedStorageReadShowsRetryAndNeverCreatesReplacementState() =
        runTest(dispatcher) {
            var fail = true
            var writes = 0
            val persisted =
                AppState(revision = 7, settings = Settings(onboard = true, roman = true))
            val store =
                object : StateRepository {
                    override val states: Flow<AppState> = flow {
                        if (fail) error("damaged") else emit(persisted)
                    }

                    override suspend fun read() = persisted

                    override suspend fun update(
                        expectedRevision: Long?,
                        operationId: String?,
                        transform: (AppState) -> AppState,
                    ): AppState {
                        writes++
                        return transform(persisted)
                    }
                }
            val vm =
                SignViewModel(
                    catalog,
                    store,
                    clock,
                    random,
                    monotonic,
                    player,
                    locale,
                    SavedStateHandle(),
                    codec,
                )
            assertTrue(vm.ui.value.storageError)
            vm.reset()
            assertEquals(0, writes)
            fail = false
            vm.retryStorage()
            advanceUntilIdle()
            assertFalse(vm.ui.value.storageError)
            assertEquals(persisted, vm.state.value)
            assertEquals(0, writes)
        }

    @Test
    fun reconstructedViewModelKeepsQuizRouteInsteadOfReturningHome() {
        val handle = SavedStateHandle(mapOf("screen" to "quiz", "category" to "food"))
        val vm =
            SignViewModel(
                catalog,
                Store(
                    AppState(
                        settings = Settings(onboard = true),
                        quiz = QuizSession(listOf("q1", "q2", "q3", "q4", "q5")),
                    )
                ),
                clock,
                random,
                monotonic,
                player,
                locale,
                handle,
                codec,
            )
        assertEquals("quiz", vm.ui.value.screen)
        assertEquals("food", vm.ui.value.category)
    }

    @Test
    fun synchronousLocaleAcknowledgementCannotRollStateRevisionBack() {
        val store = Store()
        val vm =
            SignViewModel(catalog, store, clock, random, monotonic, player, locale, SavedStateHandle(), codec)
        vm.changeLanguage("ja")
        assertEquals("ja", locale.current())
        runTest {
            assertEquals(store.read().revision, vm.state.value.revision)
            assertNull(vm.state.value.pendingLocale)
        }
    }

    @Test
    fun unsupportedSavedKoreanLocaleFallsBackToEnglish() =
        runTest(dispatcher) {
            locale.value = "ja"
            val store = Store(AppState(settings = Settings(onboard = true), pendingLocale = "ko"))
            SignViewModel(
                catalog,
                store,
                clock,
                random,
                monotonic,
                player,
                locale,
                SavedStateHandle(),
                codec,
            )
            advanceUntilIdle()
            assertEquals("en", locale.current())
            assertNull(store.read().pendingLocale)
        }

    @Test
    fun localeAcknowledgementKeepsWritesBlockedUntilItsCommit() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            val flow = MutableStateFlow(AppState(settings = Settings(onboard = true)))
            val store =
                object : StateRepository {
                    override val states = flow.asStateFlow()

                    override suspend fun read() = flow.value

                    override suspend fun update(
                        expectedRevision: Long?,
                        operationId: String?,
                        transform: (AppState) -> AppState,
                    ): AppState {
                        val old = flow.value
                        val next = transform(old)
                        if (old.pendingLocale != null && next.pendingLocale == null) gate.await()
                        return next.copy(revision = old.revision + 1).also { flow.value = it }
                    }
                }
            val vm =
                SignViewModel(
                    catalog,
                    store,
                    clock,
                    random,
                    monotonic,
                    player,
                    locale,
                    SavedStateHandle(),
                    codec,
                )
            vm.changeLanguage("ja")
            assertTrue(vm.ui.value.busy)
            gate.complete(Unit)
            advanceUntilIdle()
            assertFalse(vm.ui.value.busy)
            assertNull(vm.state.value.pendingLocale)
        }

    @Test
    fun speedReadingStartsManuallyThenNextSignOpensImmediately() {
        val cards =
            (1..12).map { index ->
                Card(
                    "card_$index",
                    "public",
                    "단어$index",
                    "",
                    "low",
                    "photo-$index.jpg",
                    "AI",
                    listOf(0f, 0f, 1f, 1f),
                    100,
                    100,
                )
            }
        val content = object : ContentCatalog by catalog { override val cards = cards }
        val vm =
            SignViewModel(
                content,
                Store(),
                clock,
                random,
                monotonic,
                player,
                locale,
                SavedStateHandle(),
                codec,
            )

        vm.createSpeedReading()
        assertEquals("speed", vm.ui.value.screen)
        assertEquals("ready", vm.ui.value.speedPhase)

        vm.showSpeedSign()
        assertEquals("exposure", vm.ui.value.speedPhase)
        vm.finishSpeedExposure()
        assertEquals("question", vm.ui.value.speedPhase)

        monotonic.value = 1450
        val first = vm.state.value.speedReading!!.cardIds.first()
        vm.answerSpeedReading(first)
        assertEquals("feedback", vm.ui.value.speedPhase)
        assertEquals(450, vm.state.value.speedReading!!.answers.getValue(first).responseMs)

        vm.nextSpeedReading()
        assertEquals(1, vm.state.value.speedReading!!.index)
        assertEquals("exposure", vm.ui.value.speedPhase)
    }
}
