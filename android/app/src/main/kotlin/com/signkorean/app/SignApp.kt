package com.signkorean.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.signkorean.core.*
import kotlin.math.abs

@Composable
fun SignApp(vm: SignViewModel, onImport: () -> Unit, onExport: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val t: (String) -> String = { vm.t(it) }
    MaterialTheme(colorScheme = signColorScheme()) {
        val screen = if (!state.settings.onboard && ui.screen == "home") "welcome" else ui.screen
        if (ui.storageError) {
            Page {
                Title(t("storage_error"))
                Primary(t("retry")) { vm.retryStorage() }
            }
            return@MaterialTheme
        }
        if (!ui.loaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@MaterialTheme
        }
        val nav = screen in listOf("home", "category", "review", "settings", "privacy")
        BackHandler(enabled = screen != "home" || ui.modal != null) {
            if (ui.busy) return@BackHandler
            when {
                ui.modal != null -> vm.updateUi { it.copy(modal = null) }.also { vm.stop() }
                screen == "study" -> vm.updateUi { it.copy(modal = "pause") }
                screen == "preview" -> vm.navigate(ui.returnScreen)
                screen == "setup" -> vm.navigate(ui.returnScreen)
                screen == "result" -> vm.finishLearning()
                screen == "privacy" -> vm.navigate("settings")
                else -> vm.navigate("home")
            }
        }
        Scaffold(
            bottomBar = {
                if (nav)
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        listOf("learn" to "home", "review" to "review", "settings" to "settings")
                            .forEach { (label, target) ->
                                NavigationBarItem(
                                    selected = screen == target,
                                    onClick = {
                                        vm.updateUi { it.copy(category = "all") }
                                        vm.navigate(target)
                                    },
                                    icon = {
                                        Text(
                                            when (target) {
                                                "home" -> "▣"
                                                "review" -> "↻"
                                                else -> "☷"
                                            },
                                            fontSize = 24.sp,
                                        )
                                    },
                                    label = { Text(t(label)) },
                                )
                            }
                    }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (screen != "home" && screen != "welcome")
                        TextButton(
                            enabled = !ui.busy,
                            onClick = {
                                when (screen) {
                                    "study" -> vm.updateUi { it.copy(modal = "pause") }
                                    "preview",
                                    "setup" -> vm.navigate(ui.returnScreen)
                                    "privacy" -> vm.navigate("settings")
                                    "result" -> vm.finishLearning()
                                    else -> vm.navigate("home")
                                }
                            },
                        ) {
                            Text("‹")
                        }
                    Text(
                        "한  Sign Korean",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        enabled = !ui.busy,
                        onClick = { vm.updateUi { it.copy(modal = "languages") } },
                    ) {
                        Text(vm.language.uppercase())
                    }
                    if (screen == "home")
                        TextButton(onClick = { vm.navigate("settings") }) {
                            Text(
                                "☷",
                                modifier = Modifier.semantics { contentDescription = t("settings") },
                            )
                        }
                }
                if (ui.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (ui.localeError) {
                    Row(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(t("locale_error"), Modifier.weight(1f))
                        TextButton(enabled = !ui.busy, onClick = { vm.retryLocale() }) {
                            Text(t("retry"))
                        }
                    }
                }
                if (ui.notice != null)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(Modifier.padding(12.dp)) {
                            Text(t(ui.notice!!), modifier = Modifier.weight(1f))
                            TextButton(onClick = { vm.updateUi { it.copy(notice = null) } }) {
                                Text("×")
                            }
                        }
                    }
                Box(Modifier.weight(1f)) {
                    when (screen) {
                        "welcome" ->
                            Page {
                                Title(t("welcome_title"))
                                Text(t("welcome_body"))
                                Primary(t("start")) {
                                    vm.updateUi {
                                        it.copy(
                                            screen = "interests",
                                            interestDraft = state.settings.interests,
                                        )
                                    }
                                }
                            }
                        "interests" ->
                            Page {
                                Title(t("interests"))
                                CategoryChoices(ui.interestDraft, t) { cat ->
                                    vm.updateUi {
                                        it.copy(interestDraft = toggle(it.interestDraft, cat))
                                    }
                                }
                                Primary(t("save")) { vm.saveInterests() }
                                TextButton(
                                    onClick = {
                                        vm.updateUi { it.copy(interestDraft = CATEGORIES) }
                                        vm.saveInterests()
                                    }
                                ) {
                                    Text(t("skip"))
                                }
                            }
                        "home" -> Home(vm, state, ui, t)
                        "category" -> CategoryPage(vm, state, ui, t)
                        "setup" -> SessionSetup(vm, state, ui, t)
                        "study",
                        "preview" -> Study(vm, state, ui, t, screen == "preview")
                        "result" -> ResultPage(vm, state, t)
                        "review" -> ReviewPage(vm, state, ui, t)
                        "quizSetup" ->
                            Page {
                                Title(t("quiz"))
                                Text(t("quiz_intro"))
                                state.quiz
                                    ?.takeIf { !it.complete }
                                    ?.let { Primary(t("continue")) { vm.navigate("quiz") } }
                                Title(t("quiz_count"), small = true)
                                Row {
                                    listOf(5, 10).forEach { n ->
                                        FilterChip(
                                            selected = ui.quizCount == n,
                                            onClick = { vm.setQuizCount(n) },
                                            label = { Text("$n") },
                                        )
                                    }
                                }
                                Primary(t("start"), !ui.busy) { vm.createQuiz() }
                            }
                        "quiz" -> QuizPage(vm, state, ui, t)
                        "quizResult" -> QuizResult(vm, state, t)
                        "settings" -> SettingsPage(vm, state, ui, t, onImport, onExport)
                        "privacy" ->
                            Page {
                                Title(t("privacy"))
                                Text(t("local_data"))
                                Text(t("generated"))
                                Text(t("voice"))
                                Text(t("voice_rights"))
                                Text(t("image_credit"))
                            }
                    }
                }
            }
        }
        if (ui.modal != null) Modal(vm, state, ui, t)
    }
}

@Composable
private fun Page(resetKey: Any? = null, content: @Composable ColumnScope.() -> Unit) {
    val scroll = key(resetKey) { rememberScrollState() }
    Column(
        Modifier.fillMaxSize().verticalScroll(scroll).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content,
    )
}

@Composable
internal fun Title(text: String, small: Boolean = false) {
    Text(
        text,
        fontSize = if (small) 22.sp else 32.sp,
        lineHeight = if (small) 30.sp else 48.sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun Primary(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick,
        Modifier.fillMaxWidth().heightIn(min = 52.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
    ) {
        Text(text)
    }
}

private fun toggle(ids: List<String>, id: String) = if (id in ids) ids - id else ids + id

@Composable
private fun CategoryChoices(
    selected: List<String>,
    t: (String) -> String,
    onClick: (String) -> Unit,
) {
    CATEGORIES.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { cat ->
                FilterChip(
                    selected = cat in selected,
                    onClick = { onClick(cat) },
                    label = { Text(t(cat)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Counts(vm: SignViewModel, state: AppState, cards: List<Card>, t: (String) -> String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf("new", "practice", "learned").forEach { status ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    cards.count { (state.progress[it.id]?.status ?: "new") == status }.toString(),
                    fontSize = 28.sp,
                )
                Text(t(status))
            }
        }
    }
}

@Composable
private fun CardRows(vm: SignViewModel, cards: List<Card>, state: AppState, t: (String) -> String) {
    cards.forEach { c ->
        OutlinedCard(onClick = { vm.preview(c.id) }, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    "file:///android_asset/${c.photo}",
                    null,
                    Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                )
                Column(Modifier.padding(start = 12.dp)) {
                    Text(c.korean, fontSize = 22.sp)
                    Text(t(state.progress[c.id]?.status ?: "new"))
                }
            }
        }
    }
}

@Composable
private fun Home(vm: SignViewModel, s: AppState, u: ScreenState, t: (String) -> String) {
    Page {
        Text(t("collection_eyebrow"), letterSpacing = 2.sp, fontSize = 11.sp)
        Title(t("home_title"))
        Text(t("home_body"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        s.learning
            ?.takeIf { !it.complete }
            ?.let {
                Primary(vm.f("resume_progress", it.index, it.ids.size)) { vm.navigate("study") }
            }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(22.dp)) {
                Title(t("free"), true)
                Text(t("free_body"))
            }
        }
        vm.catalog.cards
            .find { it.korean == "세탁소" }
            ?.let { c ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    AsyncImage(
                        "file:///android_asset/${c.photo}",
                        t("generated"),
                        Modifier.fillMaxWidth().height(210.dp),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                    )
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Title(t("learn"))
                        Primary(t("start_learning")) { vm.setup("learn", "all") }
                    }
                }
            }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Title(t("quiz"), true)
                Text(t("quiz_intro"))
                Primary(t(if (s.quiz?.complete == false) "continue" else "start_quiz")) {
                    vm.navigate("quizSetup")
                }
            }
        }
        TextButton(
            onClick = {
                vm.updateUi { it.copy(category = "all") }
                vm.navigate("review")
            }
        ) {
            Text(vm.f("review_total", vm.allDueCards().size))
        }
        Title(t("collection"), true)
        CATEGORIES.forEach { cat ->
            OutlinedCard(
                onClick = {
                    vm.updateUi { it.copy(category = cat) }
                    vm.navigate("category")
                },
                Modifier.fillMaxWidth(),
            ) {
                val c = vm.catalog.cards.first { it.category == cat }
                AsyncImage(
                    "file:///android_asset/${c.photo}",
                    null,
                    Modifier.fillMaxWidth().height(120.dp),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
                Column(Modifier.padding(16.dp)) {
                    Text(t(cat), fontWeight = FontWeight.Bold)
                    Text(vm.f("available_count", vm.catalog.cards.count { it.category == cat }))
                }
            }
        }
        Text(
            t("generated"),
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun CategoryPage(vm: SignViewModel, s: AppState, u: ScreenState, t: (String) -> String) {
    Page {
        val cards = vm.catalog.cards.filter { it.category == u.category }
        Title(t(u.category))
        Counts(vm, s, cards, t)
        Primary(t("learn")) { vm.setup("learn", u.category) }
        Primary(t("review")) { vm.setup("review", u.category) }
        CardRows(vm, cards, s, t)
    }
}

@Composable
private fun SessionSetup(vm: SignViewModel, s: AppState, u: ScreenState, t: (String) -> String) {
    Page {
        Title(t("learn"))
        Text(t("free"))
        Title(t("level"), true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("low", "medium", "high").forEach { l ->
                FilterChip(
                    u.options.level == l,
                    { vm.updateUi { it.copy(options = it.options.copy(level = l)) } },
                    label = { Text(t(l)) },
                )
            }
        }
        Title(t("categories"), true)
        TextButton(
            onClick = {
                vm.updateUi {
                    it.copy(
                        options =
                            it.options.copy(
                                categories =
                                    if (it.options.categories.size == 6) emptyList() else CATEGORIES
                            )
                    )
                }
            }
        ) {
            Text(t(if (u.options.categories.size == 6) "clear_all" else "select_all"))
        }
        CategoryChoices(u.options.categories, t) { cat ->
            vm.updateUi {
                it.copy(options = it.options.copy(categories = toggle(it.options.categories, cat)))
            }
        }
        Title(t("number"), true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 20, 30).forEach { n ->
                FilterChip(
                    u.options.count == n,
                    { vm.updateUi { it.copy(options = it.options.copy(count = n)) } },
                    label = { Text(vm.f("session_estimate", n, n * 3 / 10)) },
                )
            }
        }
        val n = vm.candidates().size.coerceAtMost(u.options.count)
        Text(vm.f("available_count", n))
        if (n == 0) Text(t("none")) else if (n < u.options.count) Text(t("shortage"))
        Primary(vm.f("start_count", n), n > 0 && !u.busy) { vm.launchLearning() }
        TextButton(onClick = { vm.navigate(u.returnScreen) }) { Text(t("cancel")) }
    }
}

@Composable
private fun Study(
    vm: SignViewModel,
    s: AppState,
    u: ScreenState,
    t: (String) -> String,
    preview: Boolean,
) {
    val card = vm.currentCard() ?: return
    val density = LocalDensity.current.density
    val keyboardFocus = remember { FocusRequester() }
    LaunchedEffect(card.id) { keyboardFocus.requestFocus() }
    var dragX by remember(card.id) { mutableFloatStateOf(0f) }
    val frontOffset by animateFloatAsState(dragX * .55f, label = "study-card-offset")
    Column(
        Modifier.fillMaxSize()
            .verticalScroll(remember(card.id) { ScrollState(0) })
            .padding(horizontal = 20.dp)
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyUp || u.busy) false
                else
                    when (e.key) {
                        Key.DirectionLeft,
                        Key.Spacebar -> {
                            vm.showMeaning()
                            true
                        }
                        Key.DirectionRight -> {
                            if (!preview) vm.judge(Judgment.KNOWN, card.id)
                            true
                        }
                        else -> false
                    }
            }
            .focusRequester(keyboardFocus)
            .focusable(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!preview) {
            Text(
                vm.f("position", (s.learning?.index ?: 0) + 1, s.learning?.ids?.size ?: 0),
                modifier = Modifier.align(Alignment.End),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                s.learning?.ids?.forEachIndexed { i, _ ->
                    Box(
                        Modifier.weight(1f)
                            .height(4.dp)
                            .background(
                                if (i < (s.learning?.index ?: 0))
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(4.dp),
                            )
                    )
                }
            }
        }
        Box(
            Modifier.fillMaxWidth()
                .height(360.dp)
                .padding(bottom = 24.dp)
                .testTag("study-photo")
                .pointerInput(card.id, preview, u.busy) {
                    if (!preview && !u.busy)
                        awaitEachGesture {
                            val first = awaitFirstDown(requireUnconsumed = false)
                            var dx = 0f
                            var dy = 0f
                            var cancelled = false
                            var lastTime = first.uptimeMillis
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } > 1) cancelled = true
                                val change = event.changes.find { it.id == first.id } ?: break
                                dx = change.position.x - first.position.x
                                dy = change.position.y - first.position.y
                                lastTime = change.uptimeMillis
                                if (abs(dx) > 12 * density && abs(dx) > abs(dy) * 1.25f) {
                                    dragX = dx
                                    change.consume()
                                }
                                if (!change.pressed) break
                            }
                            val accepted =
                                acceptSwipe(
                                    dx,
                                    dy,
                                    lastTime - first.uptimeMillis,
                                    size.width.toFloat(),
                                    density,
                                    cancelled,
                                )
                            dragX = 0f
                            if (accepted && vm.ui.value.modal == null) {
                                if (dx < 0) vm.showMeaning() else vm.judge(Judgment.KNOWN, card.id)
                            }
                        }
                }
        ) {
            if (!preview)
                s.learning?.upcoming()?.reversed()?.forEachIndexed { i, id ->
                    vm.catalog.cards
                        .find { it.id == id }
                        ?.let { next ->
                            AsyncImage(
                                "file:///android_asset/${next.photo}",
                                null,
                                Modifier.fillMaxSize()
                                    .graphicsLayer {
                                        val depth = (s.learning?.upcoming()?.size ?: 0) - i
                                        translationY = (depth * 10).dp.toPx()
                                        scaleX = 1f - depth * .025f
                                        rotationZ = if (depth == 2) -1f else 1f
                                    }
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(24.dp),
                                    )
                                    .clearAndSetSemantics {},
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            )
                        }
                }
            SignPhoto(
                card,
                u.whole,
                modifier =
                    Modifier.fillMaxSize()
                        .graphicsLayer {
                            translationX = frontOffset
                            rotationZ = frontOffset / 60
                        }
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(24.dp),
                        ),
                onErrorText = t("photo_error"),
                onRetryText = t("retry"),
            )
        }
        Text(
            vm.catalog.cardText(card.id, vm.language).location.ifBlank { card.location },
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row {
            TextButton(onClick = { vm.updateUi { it.copy(whole = !it.whole) } }) {
                Text(t(if (u.whole) "focus_word" else "whole_photo"))
            }
            TextButton(
                onClick = {
                    vm.stop()
                    vm.updateUi { it.copy(modal = "zoom", zoom = 1f) }
                }
            ) {
                Text(t("zoom"))
            }
            TextButton(
                onClick = {
                    vm.stop()
                    vm.updateUi { it.copy(modal = "credits") }
                }
            ) {
                Text("ⓘ")
            }
        }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Title(if (preview) card.korean else t("question"), true)
                Text(t("read_hint"))
            }
        }
        if (preview) {
            Primary(t("meaning")) { vm.showMeaning() }
            Primary(t("listen")) { vm.listen() }
            TextButton(onClick = { vm.navigate(u.returnScreen) }) { Text(t("close")) }
        } else
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(
                    modifier = Modifier.weight(1f),
                    enabled = !u.busy,
                    onClick = { vm.showMeaning() },
                ) {
                    Text("×\n${t("unknown")}")
                }
                TextButton(
                    modifier = Modifier.weight(1f),
                    enabled = s.learning?.undo == true && !u.busy,
                    onClick = { vm.undo() },
                ) {
                    Text("↶\n${t("undo")}")
                }
                Button(
                    modifier = Modifier.weight(1f),
                    enabled = !u.busy,
                    onClick = { vm.judge(Judgment.KNOWN, card.id) },
                ) {
                    Text("✓\n${t("known")}")
                }
            }
    }
}

@Composable
private fun ResultPage(vm: SignViewModel, s: AppState, t: (String) -> String) {
    Page {
        val session = s.learning ?: return@Page
        Title(t("result"))
        Text(vm.f("answered_count", session.actions.size))
        Text(vm.f("known_count", session.actions.count { it.j == "known" }))
        Text(vm.f("practice_count", session.actions.count { it.j == "practice" }))
        Primary(t("undo"), session.undo) { vm.undo() }
        if (session.actions.any { it.j == "practice" })
            Primary(t("repeat")) { vm.setup("repeat", "all") }
        Primary(t(if (session.source == "review") "review" else "learn")) { vm.finishLearning() }
    }
}

@Composable
private fun ReviewPage(vm: SignViewModel, s: AppState, u: ScreenState, t: (String) -> String) {
    Page {
        Title(t("review"))
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            (listOf("all") + CATEGORIES).forEach { cat ->
                FilterChip(
                    u.category == cat,
                    { vm.updateUi { it.copy(category = cat) } },
                    label = { Text(t(cat)) },
                )
            }
        }
        val due = vm.dueCards()
        Title(vm.f("due_count", due.size), true)
        if (due.isEmpty()) {
            Text(t("empty_review"))
            vm.nextReviewDate()?.let {
                Text(
                    "${t("next_review")}: ${java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(java.util.Locale.forLanguageTag(vm.language)).format(java.time.LocalDate.parse(it))}"
                )
            }
            Primary(t(if (u.category == "all") "learn" else "all")) {
                if (u.category == "all") vm.navigate("home")
                else vm.updateUi { it.copy(category = "all") }
            }
        } else {
            Primary(t("review")) { vm.setup("review", u.category) }
            CardRows(vm, due, s, t)
        }
    }
}

@Composable
private fun QuizPage(vm: SignViewModel, s: AppState, u: ScreenState, t: (String) -> String) {
    val session = s.quiz ?: return
    val id = session.questionIds.getOrNull(session.index) ?: return
    Page(resetKey = id) {
        val q = vm.catalog.question(id, vm.language)
        val c = vm.catalog.cards.single { it.id == q.cardId }
        val answer = session.answers[id]
        Text(vm.f("position", session.index + 1, session.questionIds.size))
        Title(q.prompt, true)
        SignPhoto(
            c,
            u.whole,
            region = if (u.whole) null else q.region,
            modifier = Modifier.fillMaxWidth().height(240.dp),
            onErrorText = t("photo_error"),
            onRetryText = t("retry"),
        )
        Row {
            TextButton(onClick = { vm.updateUi { it.copy(whole = !it.whole) } }) {
                Text(t("whole_photo"))
            }
            TextButton(onClick = { vm.updateUi { it.copy(modal = "quizZoom", zoom = 1f) } }) {
                Text(t("zoom"))
            }
        }
        var info by remember(id) { mutableStateOf(false) }
        TextButton(onClick = { info = !info }) { Text(t("credits")) }
        if (info) Text(t("generated"))
        session.choiceOrders.getValue(id).forEach { choice ->
            val a = q.choices.single { it.id == choice }
            OutlinedButton(
                onClick = { vm.answer(choice) },
                enabled = answer == null && !u.busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    (if (answer != null && choice == q.correct) "✓ "
                    else if (answer == choice) "× " else "") + a.text
                )
            }
        }
        if (answer != null) {
            Title(t(if (answer == q.correct) "correct" else "wrong"), true)
            Text(q.explanation)
            TextButton(onClick = { vm.listen(c) }) {
                Text(t(if (u.playing) "playing" else "listen"))
            }
            Primary(t("next"), !u.busy) { vm.nextQuiz() }
        }
    }
}

@Composable
private fun QuizResult(vm: SignViewModel, s: AppState, t: (String) -> String) {
    Page {
        val session = s.quiz ?: return@Page
        Title(t("result"))
        Text(
            vm.f(
                "correct_count",
                Rules.correctCount(session, vm.catalog.questions),
                session.questionIds.size,
            )
        )
        Title(t("wrong_review"), true)
        session.questionIds
            .filter {
                session.answers[it] != vm.catalog.questions.single { q -> q.id == it }.correct
            }
            .forEach { id ->
                val q = vm.catalog.question(id, vm.language)
                var expanded by remember(id) { mutableStateOf(false) }
                OutlinedCard(onClick = { expanded = !expanded }, Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(q.prompt, fontWeight = FontWeight.Bold)
                        if (expanded) {
                            val c = vm.catalog.cards.single { it.id == q.cardId }
                            SignPhoto(
                                c,
                                false,
                                region = q.region,
                                modifier = Modifier.fillMaxWidth().height(160.dp),
                            )
                            Text("× " + q.choices.single { it.id == session.answers[id] }.text)
                            Text("✓ " + q.choices.single { it.id == q.correct }.text)
                            Text(q.explanation)
                        }
                    }
                }
            }
        Primary(t("quiz_retry")) { vm.createQuiz(true, session.questionIds.size) }
        Primary(t("change_count")) { vm.navigate("quizSetup") }
        TextButton(onClick = { vm.navigate("home") }) { Text(t("learn")) }
    }
}

@Composable
private fun SettingsPage(
    vm: SignViewModel,
    s: AppState,
    u: ScreenState,
    t: (String) -> String,
    onImport: () -> Unit,
    onExport: () -> Unit,
) {
    Page {
        Title(t("settings"))
        TextButton(
            onClick = {
                vm.updateUi {
                    it.copy(
                        screen = "interests",
                        interestDraft = s.settings.interests,
                        returnScreen = "settings",
                    )
                }
            }
        ) {
            Text(t("interests"))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t("roman"), Modifier.weight(1f))
            Switch(
                s.settings.roman,
                { value -> vm.command() { it.copy(settings = it.settings.copy(roman = value)) } },
                enabled = !u.busy,
                modifier = Modifier.semantics { contentDescription = t("roman") },
            )
        }
        TextButton(onClick = { vm.updateUi { it.copy(modal = "languages") } }) {
            Text(t("language"))
        }
        Text(t("voice"))
        Text(
            vm.f(
                "ready_count",
                vm.catalog.cards.count { vm.catalog.audio(it.korean) != null },
                vm.catalog.cards.size,
            )
        )
        Text(t("voice_rights"))
        Text("${t("version")}: 0.1.0")
        TextButton(onClick = { vm.navigate("privacy") }) { Text(t("privacy")) }
        TextButton(onClick = { vm.navigate("welcome") }) { Text(t("replay")) }
        Primary(t("import"), !u.busy, onImport)
        Text(t("import_intro"))
        Primary(t("export"), !u.busy, onExport)
        if (s.recovery != null) {
            TextButton(onClick = { vm.updateUi { it.copy(modal = "restore") } }) {
                Text(t("restore"))
            }
            TextButton(onClick = { vm.updateUi { it.copy(modal = "deleteBackup") } }) {
                Text(t("delete_backup"))
            }
        }
        TextButton(enabled = !u.busy, onClick = { vm.updateUi { it.copy(modal = "reset") } }) {
            Text(t("reset"))
        }
        Text(t("local_data"), fontSize = 12.sp)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Modal(vm: SignViewModel, s: AppState, u: ScreenState, t: (String) -> String) {
    val dismiss = {
        if (!u.busy) {
            vm.stop()
            vm.updateUi { it.copy(modal = null) }
        }
    }
    if (u.modal == "meaning") {
        val c = vm.currentCard() ?: return
        val text = vm.catalog.cardText(c.id, vm.language)
        ModalBottomSheet(onDismissRequest = dismiss) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                TextButton(enabled = !u.busy, onClick = dismiss) { Text(t("close")) }
                Text(t("meaning"), fontSize = 12.sp)
                Title(c.korean)
                Title(text.gloss, true)
                if (s.settings.roman) Text(c.roman)
                Text(text.tip)
                Primary(t(if (u.playing) "playing" else "listen")) { vm.listen() }
                if (u.previewId == null) {
                    Text(t("practice_tip"))
                    Primary(
                        t(
                            if (s.learning?.index == s.learning?.ids?.lastIndex) "finish"
                            else "next"
                        ),
                        !u.busy,
                    ) {
                        vm.judge(Judgment.PRACTICE, c.id)
                    }
                }
            }
        }
        return
    }
    if (u.modal == "zoom" || u.modal == "quizZoom") {
        val q =
            if (u.modal == "quizZoom")
                s.quiz?.let { session ->
                    vm.catalog.question(session.questionIds[session.index], vm.language)
                }
            else null
        val c =
            q?.let { vm.catalog.cards.single { c -> c.id == it.cardId } }
                ?: vm.currentCard()
                ?: return
        androidx.compose.ui.window.Dialog(
            onDismissRequest = dismiss,
            properties =
                androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                Modifier.fillMaxWidth().fillMaxHeight(.9f),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(onClick = dismiss) { Text(t("close")) }
                    SignPhoto(
                        c,
                        u.whole,
                        u.zoom,
                        if (u.whole) null else q?.region,
                        Modifier.fillMaxWidth().weight(1f),
                        panX = u.panX,
                        panY = u.panY,
                        onTransform = { scale, dx, dy ->
                            vm.updateUi {
                                it.copy(
                                    zoom = (it.zoom * scale).coerceIn(1f, 6f),
                                    panX = it.panX + dx,
                                    panY = it.panY + dy,
                                )
                            }
                        },
                        onDoubleTap = {
                            vm.updateUi { it.copy(zoom = if (it.zoom == 1f) 2f else 1f) }
                        },
                        onErrorText = t("photo_error"),
                        onRetryText = t("retry"),
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        TextButton(
                            onClick = {
                                vm.updateUi { it.copy(zoom = (it.zoom / 1.5f).coerceAtLeast(1f)) }
                            }
                        ) {
                            Text("−")
                        }
                        TextButton(
                            onClick = { vm.updateUi { it.copy(zoom = 1f, panX = 0f, panY = 0f) } }
                        ) {
                            Text("${(u.zoom*100).toInt()}%")
                        }
                        TextButton(
                            onClick = {
                                vm.updateUi { it.copy(zoom = (it.zoom * 1.5f).coerceAtMost(6f)) }
                            }
                        ) {
                            Text("+")
                        }
                    }
                    TextButton(
                        onClick = { vm.updateUi { it.copy(whole = !it.whole, zoom = 1f) } }
                    ) {
                        Text(t(if (u.whole) "focus_word" else "whole_photo"))
                    }
                }
            }
        }
        return
    }
    val title =
        when (u.modal) {
            "languages" -> "language"
            "pause" -> "paused"
            "conflict" -> "session_conflict"
            "quizConflict" -> "quiz_replace"
            "reset" -> "reset"
            "credits" -> "credits"
            "import" -> "import_preview"
            "restore" -> "restore"
            else -> "delete_backup"
        }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(t(title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (u.modal) {
                    "languages" ->
                        vm.catalog.languages.forEach { (id, label) ->
                            TextButton(
                                enabled = !u.busy,
                                onClick = {
                                    vm.changeLanguage(id)
                                    dismiss()
                                },
                            ) {
                                Text(label)
                            }
                        }
                    "credits" -> Text(t("generated"))
                    "reset" -> Text(t("reset_body"))
                    "restore" -> Text(t("restore_body"))
                    "import" ->
                        u.importPreview?.let { p ->
                            Text(t("import_intro"))
                            listOf("current_records" to s, "incoming_records" to p.state).forEach {
                                (title, record) ->
                                Text(t(title), fontWeight = FontWeight.Bold)
                                Text(
                                    vm.f(
                                        "answered_count",
                                        record.progress.values.count { it.status != "new" },
                                    )
                                )
                                Text(
                                    vm.f(
                                        "position",
                                        record.learning?.index ?: 0,
                                        record.learning?.ids?.size ?: 0,
                                    )
                                )
                                Text(vm.f("quiz_answer_count", record.quiz?.answers?.size ?: 0))
                            }
                        }
                }
            }
        },
        confirmButton = {
            when (u.modal) {
                "pause" ->
                    TextButton(enabled = !u.busy, onClick = { vm.navigate("home") }) {
                        Text(t("leave"))
                    }
                "conflict" ->
                    Column {
                        TextButton(onClick = { vm.navigate("study") }) { Text(t("continue")) }
                        TextButton(onClick = { vm.launchLearning(true) }) { Text(t("replace")) }
                    }
                "quizConflict" ->
                    TextButton(onClick = { vm.createQuiz(true) }) { Text(t("replace")) }
                "reset" ->
                    TextButton(enabled = !u.busy, onClick = { vm.reset() }) { Text(t("confirm")) }
                "import" ->
                    TextButton(enabled = !u.busy, onClick = { vm.applyImport() }) {
                        Text(t("import_apply"))
                    }
                "restore" ->
                    TextButton(enabled = !u.busy, onClick = { vm.restore() }) { Text(t("confirm")) }
                "deleteBackup" ->
                    TextButton(enabled = !u.busy, onClick = { vm.deleteRecovery() }) {
                        Text(t("confirm"))
                    }
                else -> TextButton(onClick = dismiss) { Text(t("close")) }
            }
        },
        dismissButton = {
            if (u.modal !in listOf("credits", "languages"))
                TextButton(enabled = !u.busy, onClick = dismiss) { Text(t("cancel")) }
        },
    )
}
