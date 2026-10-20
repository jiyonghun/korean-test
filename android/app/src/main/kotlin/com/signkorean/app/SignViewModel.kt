package com.signkorean.app

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.signkorean.core.*
import com.signkorean.core.ProgressTransferCodec
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// Presentation state contains only transient navigation, never the persisted source of truth.
data class ScreenState(
    val screen: String = "home",
    val modal: String? = null,
    val category: String = "all",
    val previewId: String? = null,
    val mode: String = "learn",
    val options: SessionOptions = SessionOptions(),
    val busy: Boolean = false,
    val notice: String? = null,
    val quizCount: Int = 5,
    val playing: Boolean = false,
    val whole: Boolean = false,
    val zoom: Float = 1f,
    val interestDraft: List<String> = CATEGORIES,
    val loaded: Boolean = false,
    val localeError: Boolean = false,
    val storageError: Boolean = false,
    val importPreview: TransferPreview? = null,
    val returnScreen: String = "home",
    val meaningCardId: String? = null,
    val panX: Float = 0f,
    val panY: Float = 0f,
)

@HiltViewModel
class SignViewModel
@Inject
constructor(
    val catalog: ContentCatalog,
    private val repo: StateRepository,
    private val clock: DateProvider,
    private val random: RandomSource,
    private val player: PronunciationPlayer,
    private val locales: LocaleController,
    private val saved: SavedStateHandle,
    private val transferCodec: ProgressTransferCodec,
) : ViewModel() {
    private val _state = MutableStateFlow(AppState())
    val state = _state.asStateFlow()
    private val _ui =
        MutableStateFlow(
            ScreenState(
                screen = saved["screen"] ?: "home",
                mode = saved["mode"] ?: "learn",
                interestDraft =
                    saved.get<ArrayList<String>>("interestDraft")?.toList() ?: CATEGORIES,
                options =
                    SessionOptions(
                        level = saved["draftLevel"] ?: "low",
                        count = saved["draftCount"] ?: 10,
                        categories =
                            saved.get<ArrayList<String>>("draftCategories")?.toList() ?: CATEGORIES,
                    ),
                category = saved["category"] ?: "all",
                previewId = saved["previewId"],
                modal = saved["modal"],
                meaningCardId = saved["meaningCardId"],
                returnScreen = saved["returnScreen"] ?: "home",
            )
        )
    val ui = _ui.asStateFlow()
    val language
        get() = locales.current()

    private var observer: kotlinx.coroutines.Job? = null
    private var activeWrites = 0

    private fun beginWrite() {
        activeWrites++
        _ui.update { it.copy(busy = true) }
    }

    private fun endWrite() {
        activeWrites--
        check(activeWrites >= 0)
        _ui.update { it.copy(busy = activeWrites > 0) }
    }

    private suspend fun acknowledgeLocale(pending: String) {
        beginWrite()
        try {
            locales.set(pending)
            val next =
                repo.update { s0 ->
                    if (s0.pendingLocale == pending) s0.copy(pendingLocale = null) else s0
                }
            _state.update { if (next.revision >= it.revision) next else it }
            _ui.update { it.copy(localeError = false) }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            _ui.update { it.copy(localeError = true) }
        } finally {
            endWrite()
        }
    }

    fun retryLocale() {
        if (ui.value.busy) return
        state.value.pendingLocale?.let { tag -> viewModelScope.launch { acknowledgeLocale(tag) } }
    }

    init {
        viewModelScope.launch {
            _ui.collect { u ->
                saved["screen"] = u.screen
                saved["category"] = u.category
                saved["previewId"] = u.previewId
                saved["returnScreen"] = u.returnScreen
                saved["modal"] = u.modal?.takeIf { it != "import" }
                saved["meaningCardId"] = u.meaningCardId
                saved["mode"] = u.mode
                saved["interestDraft"] = ArrayList(u.interestDraft)
                saved["draftLevel"] = u.options.level
                saved["draftCount"] = u.options.count
                saved["draftCategories"] = ArrayList(u.options.categories)
            }
        }
        startObserver()
    }

    private fun startObserver() {
        observer?.cancel()
        _ui.update { it.copy(loaded = false, storageError = false) }
        observer =
            viewModelScope.launch {
                try {
                    repo.states.collect { s ->
                        if (s.revision < _state.value.revision) return@collect
                        _state.value = s
                        _ui.update { u ->
                            u.copy(
                                loaded = true,
                                screen =
                                    when {
                                        u.screen in listOf("study", "result") &&
                                            s.learning == null -> "home"
                                        u.screen in listOf("quiz", "quizResult") &&
                                            s.quiz == null -> "quizSetup"
                                        u.screen == "study" && s.learning?.complete == true ->
                                            "result"
                                        u.screen == "quiz" && s.quiz?.complete == true ->
                                            "quizResult"
                                        else -> u.screen
                                    },
                                quizCount = s.quizCount,
                                modal =
                                    if (
                                        u.modal == "meaning" && u.meaningCardId != currentCard()?.id
                                    )
                                        null
                                    else u.modal,
                            )
                        }
                        val pending = s.pendingLocale
                        if (pending != null) acknowledgeLocale(pending)
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (_: Exception) {
                    _ui.update { it.copy(loaded = true, storageError = true, notice = null) }
                }
            }
    }

    fun retryStorage() {
        startObserver()
    }

    fun t(key: String) = catalog.text(key, language)

    fun f(key: String, vararg args: Any) = catalog.format(key, language, *args)

    fun updateUi(change: (ScreenState) -> ScreenState) {
        val before = ui.value
        _ui.update(change)
        if (before.modal != ui.value.modal || before.screen != ui.value.screen) stop()
    }

    fun stop() {
        player.stop()
        _ui.update { it.copy(playing = false) }
    }

    fun navigate(screen: String) {
        stop()
        _ui.update {
            it.copy(
                screen = screen,
                modal = null,
                previewId = null,
                whole = false,
                zoom = 1f,
                panX = 0f,
                panY = 0f,
            )
        }
    }

    fun currentCard(): Card? =
        catalog.cards.find {
            it.id ==
                (ui.value.previewId ?: state.value.learning?.let { s -> s.ids.getOrNull(s.index) })
        }

    fun command(after: (AppState) -> Unit = {}, transform: (AppState) -> AppState) {
        if (ui.value.busy || ui.value.storageError || !ui.value.loaded) return
        val before = state.value
        beginWrite()
        _ui.update { it.copy(notice = null) }
        viewModelScope.launch {
            try {
                val next =
                    repo.update(
                        before.revision,
                        "ui:${before.revision}:${java.util.UUID.randomUUID()}",
                        transform,
                    )
                if (next.revision >= _state.value.revision) _state.value = next
                after(next)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _ui.update { it.copy(notice = "save_error") }
            } finally {
                endWrite()
            }
        }
    }

    fun saveInterests() {
        val draft = ui.value.interestDraft.ifEmpty { CATEGORIES }
        val target =
            if (state.value.settings.onboard && ui.value.returnScreen == "settings") "settings"
            else "home"
        command({ navigate(target) }) {
            it.copy(
                settings =
                    it.settings.copy(
                        onboard = true,
                        interests = draft,
                        recent =
                            if (it.settings.onboard) it.settings.recent
                            else it.settings.recent.copy(categories = draft),
                    )
            )
        }
    }

    fun setup(mode: String = "learn", category: String = ui.value.category) {
        stop()
        val old = state.value.settings.recent
        _ui.update {
            it.copy(
                screen = "setup",
                mode = mode,
                options =
                    old.copy(
                        categories = if (category == "all") old.categories else listOf(category)
                    ),
                returnScreen = it.screen,
                modal = null,
                previewId = null,
            )
        }
    }

    fun candidates(): List<Card> =
        if (ui.value.options.categories.isEmpty()) emptyList()
        else
            Rules.candidates(
                catalog.cards,
                state.value,
                ui.value.options,
                ui.value.mode,
                clock.today(),
            )

    fun launchLearning(force: Boolean = false) {
        if (state.value.learning?.complete == false && !force) {
            updateUi { it.copy(modal = "conflict") }
            return
        }
        val ids = candidates().map { it.id }
        if (ids.isEmpty()) return
        val options = ui.value.options
        val source =
            if (ui.value.mode == "review") "review"
            else if (ui.value.mode == "repeat") state.value.learning?.source ?: "home" else "home"
        command({ navigate("study") }) { Rules.startLearning(it, ids, options, source) }
    }

    fun showMeaning() {
        if (!ui.value.busy && currentCard() != null) {
            stop()
            updateUi { it.copy(modal = "meaning", meaningCardId = currentCard()?.id) }
        }
    }

    fun judge(j: Judgment, expectedCardId: String) {
        val id = currentCard()?.id ?: return
        if (
            id != expectedCardId ||
                ui.value.previewId != null ||
                (j == Judgment.PRACTICE && ui.value.meaningCardId != id)
        )
            return
        stop()
        command({ s -> navigate(if (s.learning!!.complete) "result" else "study") }) {
            Rules.judge(it, id, j, clock.today(), clock.now())
        }
    }

    fun finishLearning() {
        val source = state.value.learning?.source ?: "home"
        command({ navigate(if (source == "review") "review" else "home") }) {
            Rules.finishLearning(it)
        }
    }

    fun undo() {
        stop()
        command({ navigate("study") }) { Rules.undo(it) }
    }

    fun allDueCards() = Rules.review(catalog.cards, state.value, clock.today())

    fun nextReviewDate() =
        state.value.progress.values
            .mapNotNull { it.date }
            .filter { it > clock.today().toString() }
            .minOrNull()

    fun dueCards() =
        Rules.review(catalog.cards, state.value, clock.today()).filter {
            ui.value.category == "all" || it.category == ui.value.category
        }

    fun preview(id: String) {
        stop()
        updateUi {
            it.copy(
                returnScreen = it.screen,
                screen = "preview",
                previewId = id,
                modal = null,
                whole = false,
            )
        }
    }

    fun setQuizCount(count: Int) {
        require(count in listOf(5, 10))
        command() { it.copy(quizCount = count) }
    }

    fun createQuiz(force: Boolean = false, count: Int = state.value.quizCount) {
        if (state.value.quiz?.complete == false && !force) {
            updateUi { it.copy(modal = "quizConflict") }
            return
        }
        val q = Rules.createQuiz(catalog.questions, count, random)
        command({ navigate("quiz") }) { it.copy(quiz = q, quizCount = count) }
    }

    fun answer(choice: String) {
        val s = state.value.quiz ?: return
        val id = s.questionIds.getOrNull(s.index) ?: return
        command() {
            it.copy(quiz = Rules.answerQuiz(requireNotNull(it.quiz), catalog.questions, id, choice))
        }
    }

    fun nextQuiz() {
        command({ s -> navigate(if (s.quiz!!.complete) "quizResult" else "quiz") }) {
            it.copy(quiz = Rules.advanceQuiz(requireNotNull(it.quiz)))
        }
    }

    fun listen(card: Card? = currentCard()) {
        if (ui.value.playing) {
            stop()
            return
        }
        val asset = card?.let { catalog.audio(it.korean) }
        if (asset == null) {
            updateUi { it.copy(notice = "audio_error") }
            return
        }
        _ui.update { it.copy(playing = true) }
        player.play(
            asset,
            { _ui.update { it.copy(playing = false) } },
            { _ui.update { it.copy(playing = false, notice = "audio_error") } },
        )
    }

    fun changeLanguage(language: String) {
        stop()
        command() { it.copy(pendingLocale = language) }
    }

    fun reset() {
        command({ navigate("settings") }) { Rules.resetLearning(it) }
    }

    suspend fun exportProgress(): ByteArray = transferCodec.export(state.value, language)

    fun inspectImport(bytes: ByteArray) {
        if (ui.value.busy || ui.value.storageError) return
        val revision = state.value.revision
        beginWrite()
        viewModelScope.launch {
            try {
                val preview = transferCodec.inspect(bytes, revision)
                stop()
                _ui.update { it.copy(modal = "import", importPreview = preview, notice = null) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _ui.update { it.copy(notice = "import_error") }
            } finally {
                endWrite()
            }
        }
    }

    fun applyImport() {
        val preview = ui.value.importPreview ?: return
        command({
            navigate("home")
            updateUi { it.copy(notice = "import_success") }
        }) {
            Transfer.apply(it, preview, language)
        }
    }

    fun restore() {
        command({ navigate("settings") }) { Transfer.restore(it) }
    }

    fun deleteRecovery() {
        command({ updateUi { it.copy(modal = null) } }) { it.copy(recovery = null) }
    }

    override fun onCleared() {
        player.stop()
        super.onCleared()
    }
}
