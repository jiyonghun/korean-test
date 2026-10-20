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
            override val languages = mapOf("en" to "English", "ja" to "日本語", "ko" to "한국어")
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
            SignViewModel(catalog, store, clock, random, player, locale, SavedStateHandle(), codec)
        vm.changeLanguage("ja")
        assertEquals("ja", locale.current())
        runTest {
            assertEquals(store.read().revision, vm.state.value.revision)
            assertNull(vm.state.value.pendingLocale)
        }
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
}
