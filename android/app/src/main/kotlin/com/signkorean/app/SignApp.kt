package com.signkorean.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.signkorean.core.*
import kotlin.math.abs
import kotlinx.coroutines.delay

@Composable
fun SignApp(vm: SignViewModel, onImport: () -> Unit, onExport: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val t: (String) -> String = { vm.t(it) }
    MaterialTheme(colorScheme = signColorScheme(), typography = signTypography(vm.language)) {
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
        val nav = screen in listOf("home", "category", "review", "records", "settings", "privacy")
        val navigateBack = {
            if (!ui.busy)
                when {
                    ui.modal != null -> vm.updateUi { it.copy(modal = null) }.also { vm.stop() }
                    screen == "study" -> vm.updateUi { it.copy(modal = "pause") }
                    screen == "preview" -> vm.navigate(ui.returnScreen)
                    screen == "setup" -> vm.navigate(ui.returnScreen)
                    screen == "result" -> vm.finishLearning()
                    screen == "privacy" -> vm.navigate("settings")
                    screen == "interests" && ui.returnScreen == "settings" && state.settings.onboard -> vm.navigate("settings")
                    else -> vm.navigate("home")
                }
        }
        BackHandler(enabled = screen != "home" || ui.modal != null) { navigateBack() }
        Scaffold(
            containerColor = SignPaper,
            bottomBar = {
                if (nav)
                    NavigationBar(containerColor = SignPaper) {
                        listOf("home" to "home", "review" to "review", "records" to "records", "settings" to "settings")
                            .forEach { (label, target) ->
                                NavigationBarItem(
                                    selected = screen == target || (screen == "category" && target == "home") || (screen == "privacy" && target == "settings"),
                                    onClick = {
                                        vm.updateUi { it.copy(category = "all") }
                                        vm.navigate(target)
                                    },
                                    icon = { NavigationGlyph(target) },
                                    label = { Text(t(label)) },
                                    colors =
                                        NavigationBarItemDefaults.colors(
                                            selectedIconColor = SignBlack,
                                            selectedTextColor = SignBlack,
                                            indicatorColor = SignAloe,
                                            unselectedIconColor = SignMuted,
                                            unselectedTextColor = SignMuted,
                                        ),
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
                    if (screen !in listOf("home", "welcome", "review", "records", "settings"))
                        AppBackButton(
                            enabled = !ui.busy,
                            contentDescription = t("back"),
                            onClick = navigateBack,
                        )
                    Image(
                        painterResource(com.signkorean.app.R.drawable.korean_word_master_logo),
                        contentDescription = "Korean Word Master",
                        modifier = Modifier.padding(start = 6.dp).size(38.dp).clip(RoundedCornerShape(11.dp)),
                    )
                    Text("Korean Word Master", fontWeight = FontWeight.Bold, fontSize = if (screen in listOf("home", "welcome", "review", "records", "settings")) 18.sp else 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 9.dp))
                    SignTextButton(
                        enabled = !ui.busy,
                        onClick = { vm.updateUi { it.copy(modal = "languages") } },
                        modifier = Modifier.semantics { contentDescription = t("language") },
                    ) {
                        LanguageLabel(vm.language)
                    }
                }
                if (ui.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (ui.localeError) {
                    Row(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(t("locale_error"), Modifier.weight(1f))
                        SignTextButton(enabled = !ui.busy, onClick = { vm.retryLocale() }) {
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
                            SignTextButton(onClick = { vm.updateUi { it.copy(notice = null) } }) {
                                Text("×")
                            }
                        }
                    }
                Box(Modifier.weight(1f)) {
                    when (screen) {
                        "welcome" ->
                            Page {
                                vm.catalog.cards.find { it.korean == "화장실" }?.let { c ->
                                    Box {
                                        AsyncImage(
                                            "file:///android_asset/${c.photo}",
                                            t("generated"),
                                            Modifier.fillMaxWidth().height(265.dp).clip(RoundedCornerShape(24.dp)),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                            alignment = Alignment.TopCenter,
                                        )
                                        Text(
                                            vm.catalog.cardText(c.id, vm.language).location.ifBlank { c.location },
                                            color = SignWhite,
                                            fontSize = 11.sp,
                                            modifier =
                                                Modifier.align(Alignment.BottomStart)
                                                    .padding(12.dp)
                                                    .background(Color.Black.copy(alpha = .55f), RoundedCornerShape(999.dp))
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Eyebrow(t("welcome_eyebrow"))
                                Title(t("welcome_title"))
                                Text(t("welcome_body"), color = SignMuted)
                                Primary(t("start")) {
                                    vm.updateUi {
                                        it.copy(
                                            screen = "interests",
                                            interestDraft = state.settings.interests,
                                            returnScreen = "home",
                                        )
                                    }
                                }
                                SignTextButton(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        vm.updateUi { it.copy(interestDraft = CATEGORIES, returnScreen = "home") }
                                        vm.saveInterests()
                                    },
                                ) {
                                    Text(t("skip_setup"))
                                }
                                Text(t("welcome_foot"), fontSize = 12.sp, color = SignMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                        "interests" ->
                            Page {
                                Title(t("interests"))
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CATEGORIES.forEach { cat ->
                                        CategoryToggle(cat, t(cat), cat in ui.interestDraft, Modifier.fillMaxWidth()) {
                                            vm.updateUi { it.copy(interestDraft = toggle(it.interestDraft, cat)) }
                                        }
                                    }
                                }
                                Primary(t("save")) { vm.saveInterests() }
                                if (!(state.settings.onboard && ui.returnScreen == "settings"))
                                SignTextButton(
                                    modifier = Modifier.fillMaxWidth(),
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
                        "records" -> RecordsPage(vm, state, t)
                        "quizSetup" ->
                            Page {
                                Title(t("quiz"))
                                Text(t("quiz_intro"), color = SignMuted)
                                Surface(color = SignWhite, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, SignLine)) {
                                    Text(t("quiz_free"), Modifier.fillMaxWidth().padding(16.dp))
                                }
                                state.quiz
                                    ?.takeIf { !it.complete }
                                    ?.let { Secondary(t("continue")) { vm.navigate("quiz") } }
                                Title(t("quiz_count"), small = true)
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    listOf(5, 10).forEach { n ->
                                        SegmentButton(vm.f("question_count", n), ui.quizCount == n, Modifier.weight(1f)) { vm.setQuizCount(n) }
                                    }
                                }
                                Primary(t("start_quiz"), !ui.busy) { vm.createQuiz() }
                            }
                        "quiz" -> QuizPage(vm, state, ui, t)
                        "quizResult" -> QuizResult(vm, state, t)
                        "speedSetup" -> SpeedReadingSetup(vm, state, ui, t)
                        "speed" -> SpeedReadingPage(vm, state, ui, t)
                        "speedResult" -> SpeedReadingResultPage(vm, state, t)
                        "settings" -> SettingsPage(vm, state, ui, t, onImport, onExport)
                        "privacy" ->
                            Page {
                                Title(t("privacy"))
                                listOf(
                                    "privacy_account" to t("local_data"),
                                    "privacy_free" to t("privacy_free_body"),
                                    "privacy_images" to "${t("generated")} ${t("image_credit")}",
                                    "privacy_voice" to t("voice"),
                                ).forEach { (heading, body) ->
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(t(heading), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                        Text(body, color = SignMuted)
                                    }
                                }
                            }
                    }
                }
            }
        }
        if (ui.modal != null) Modal(vm, state, ui, t)
    }
}

@Composable
private fun NavigationGlyph(name: String) {
    val color = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        scale(size.width / 24f, size.height / 24f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            val stroke = Stroke(width = 1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(color, androidx.compose.ui.geometry.Offset(x1, y1), androidx.compose.ui.geometry.Offset(x2, y2), 1.65f, cap = StrokeCap.Round)
            fun path(points: Path) = drawPath(points, color, style = stroke)
            when (name) {
                "home" -> path(Path().apply {
                    moveTo(3f, 10.5f); lineTo(12f, 3f); lineTo(21f, 10.5f)
                    moveTo(5f, 9f); lineTo(5f, 21f); lineTo(19f, 21f); lineTo(19f, 9f)
                    moveTo(9f, 21f); lineTo(9f, 14f); lineTo(15f, 14f); lineTo(15f, 21f)
                })
                "review" -> {
                    drawArc(color, -55f, 295f, false, androidx.compose.ui.geometry.Offset(3.5f, 3.5f), androidx.compose.ui.geometry.Size(17f, 17f), style = stroke)
                    line(15f, 3f, 21f, 3f); line(21f, 3f, 21f, 9f); line(21f, 3f, 16.5f, 7.5f)
                }
                "records" -> {
                    line(4f, 20f, 4f, 4f); line(4f, 20f, 21f, 20f)
                    line(8f, 17f, 8f, 13f); line(12f, 17f, 12f, 8f); line(16f, 17f, 16f, 5f)
                }
                else -> {
                    line(3f, 6f, 21f, 6f); line(3f, 12f, 21f, 12f); line(3f, 18f, 21f, 18f)
                    drawCircle(color, 2f, androidx.compose.ui.geometry.Offset(9f, 6f))
                    drawCircle(color, 2f, androidx.compose.ui.geometry.Offset(15f, 12f))
                    drawCircle(color, 2f, androidx.compose.ui.geometry.Offset(7f, 18f))
                }
            }
        }
    }
}

@Composable
private fun Page(resetKey: Any? = null, content: @Composable ColumnScope.() -> Unit) {
    val scroll = key(resetKey) { rememberScrollState() }
    Column(
        Modifier.fillMaxSize().background(SignPaper).verticalScroll(scroll).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content,
    )
}

@Composable
private fun RecordsPage(vm: SignViewModel, state: AppState, t: (String) -> String) {
    var selectedDate by remember { mutableStateOf(vm.today()) }
    val questions = vm.catalog.questions.associateBy { it.id }
    val cards = vm.catalog.cards.associateBy { it.id }
    val days = (6 downTo 0).map { selectedDate.minusDays(it.toLong()) }
    val eventsByDay = state.learningEvents.groupBy { it.date }
    val selectedEvents = eventsByDay[selectedDate.toString()].orEmpty()
    val learned = selectedEvents.filter { it.kind == "card" }
    val quizAnswers = selectedEvents.count { it.kind == "quiz" }
    val dateFormatter = java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(java.util.Locale.forLanguageTag(vm.language))
    Page(resetKey = selectedDate) {
        Title(t("records"))
        Text(t("records_body"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SignIconButton("back", t("previous_day")) { selectedDate = selectedDate.minusDays(1) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(selectedDate.format(dateFormatter), fontWeight = FontWeight.Bold)
                    Text("${t("studied_items")} · ${learned.size}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Text("${t("quiz_answers")} · $quizAnswers", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
                SignIconButton("next", t("next_day"), enabled = selectedDate < vm.today()) { selectedDate = selectedDate.plusDays(1) }
            }
        }
        Title(t("weekly_activity"), true)
        Text(t("activity_count_note"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        val maxCount = days.maxOfOrNull { eventsByDay[it.toString()]?.size ?: 0 }?.coerceAtLeast(1) ?: 1
        ElevatedCard(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = SignWhite),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                days.forEach { day ->
                    val count = eventsByDay[day.toString()]?.size ?: 0
                    val progress = (count.toFloat() / maxCount).coerceIn(0f, 1f)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.forLanguageTag(vm.language)), modifier = Modifier.width(38.dp), fontSize = 12.sp)
                        Box(
                            Modifier
                                .weight(1f)
                                .height(9.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SignLine),
                        ) {
                            if (progress > 0f) {
                                Box(
                                    Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(progress)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }
                        Text(count.toString(), modifier = Modifier.width(24.dp), fontSize = 12.sp)
                    }
                }
            }
        }
        Title("${t("studied_items")} · ${learned.size}", true)
        if (learned.isEmpty()) Text(t("no_records"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        learned.forEach { event ->
            val card = cards[event.itemId] ?: return@forEach
            OutlinedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage("file:///android_asset/${card.photo}", null, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(card.korean, fontWeight = FontWeight.Bold)
                        Text(t("status_${event.result}"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Title(t("wrong_notebook"), true)
        val wrong = selectedEvents.filter { it.kind == "quiz" && it.result == "wrong" }
        val practiceCards = learned.filter { it.result == "practice" }
        if (wrong.isEmpty() && practiceCards.isEmpty()) Text(t("no_mistakes"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        practiceCards.forEach { event ->
            val card = cards[event.itemId] ?: return@forEach
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(card.korean, fontWeight = FontWeight.Bold)
                    val resolved = state.progress[event.itemId]?.status != "practice"
                    Text(
                        if (resolved) "✓ ${t("review_completed")}" else t("review_needed"),
                        color = if (resolved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!resolved) {
                        SignTextButton(onClick = { vm.reviewFromRecords(card.id) }) {
                            Text(t("review_now"))
                        }
                    }
                }
            }
        }
        wrong.forEach { event ->
            val question = questions[event.itemId] ?: return@forEach
            val localized = vm.catalog.question(question.id, vm.language)
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(localized.prompt, fontWeight = FontWeight.Bold)
                    Text("${t("your_answer")}: ${localized.choices.firstOrNull { it.id == event.selected }?.text.orEmpty()}")
                    Text("${t("correct_answer")}: ${localized.choices.firstOrNull { it.id == question.correct }?.text.orEmpty()}", color = MaterialTheme.colorScheme.onSurface)
                    Text(localized.explanation, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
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
private fun AppBackButton(enabled: Boolean, contentDescription: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier.size(42.dp)
                .clip(CircleShape)
                .background(SignWhite, CircleShape)
                .border(1.dp, SignLineStrong, CircleShape)
                .semantics { this.contentDescription = contentDescription },
    ) {
        Text("←", fontSize = 21.sp, color = SignBlack)
    }
}

@Composable
private fun Primary(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Button(
        onClick,
        Modifier.fillMaxWidth()
            .heightIn(min = 52.dp)
            .background(
                if (enabled) Brush.horizontalGradient(listOf(SignPrimary, SignMagenta))
                else Brush.horizontalGradient(listOf(SignLine, SignLine)),
                shape,
            ),
        enabled = enabled,
        shape = shape,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = SignWhite,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = SignTextSubtle,
            ),
    ) {
        Text(text, textAlign = TextAlign.Center)
    }
}

@Composable
private fun HeroPrimary(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick,
        Modifier.fillMaxWidth().heightIn(min = 52.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = SignWhite,
                contentColor = SignBlack,
                disabledContainerColor = SignLine,
                disabledContentColor = SignTextSubtle,
            ),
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CATEGORIES.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { cat ->
                    CategoryToggle(cat, t(cat), cat in selected, Modifier.weight(1f).fillMaxHeight()) { onClick(cat) }
                }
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
        val status = state.progress[c.id]?.status ?: "new"
        OutlinedCard(onClick = { vm.preview(c.id) }, modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp)) {
            Row(
                Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    "file:///android_asset/${c.photo}",
                    null,
                    Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
                Column(Modifier.weight(1f)) {
                    Text(c.korean, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${t(c.category)} · ${t(c.level)}", fontSize = 12.sp, color = SignMuted)
                }
                StatusBadge(status, t)
                LineGlyph("next", Modifier.size(18.dp), SignMuted)
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String, t: (String) -> String) {
    val (bg, fg) =
        when (status) {
            "learned" -> SignOk to SignOkInk
            "practice" -> Color(0xfffff1d6) to Color(0xff8a5200)
            else -> SignAloe to SignPrimaryActive
        }
    Text(
        t(status),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        color = fg,
        maxLines = 1,
        modifier = Modifier.background(bg, RoundedCornerShape(999.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun Home(vm: SignViewModel, s: AppState, u: ScreenState, t: (String) -> String) {
    Page {
        Surface(
            color = SignBlack,
            contentColor = SignWhite,
            shape = RoundedCornerShape(26.dp),
        ) {
            Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(t("collection_eyebrow"), letterSpacing = 2.sp, fontSize = 11.sp, color = SignTextOnDarkSubtle)
                Title(t("home_title"))
                Text(t("home_body"), color = SignTextOnDarkSubtle)
                s.learning?.takeIf { !it.complete }?.let {
                    HeroPrimary(vm.f("resume_progress", it.index, it.ids.size)) { vm.navigate("study") }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ElevatedCard(
                onClick = {
                    vm.updateUi { it.copy(category = "all") }
                    vm.navigate("review")
                },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                colors = CardDefaults.elevatedCardColors(containerColor = SignPistachio),
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NavigationGlyph("review")
                    Text(t("review"), fontWeight = FontWeight.Bold)
                    Text(vm.f("review_total", vm.allDueCards().size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            ElevatedCard(
                onClick = { vm.navigate("records") },
                modifier = Modifier.weight(1f).fillMaxHeight(),
                colors = CardDefaults.elevatedCardColors(containerColor = SignWhite),
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompositionLocalProvider(LocalContentColor provides SignRecords) { NavigationGlyph("records") }
                    Text(t("records"), fontWeight = FontWeight.Bold)
                    Text(t("records_body"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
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
        ElevatedCard(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = SignWhite),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Eyebrow(t("quiz_eyebrow"))
                Title(t("quiz"), true)
                Text(t("quiz_intro"))
                Primary(t(if (s.quiz?.complete == false) "continue" else "start_quiz")) {
                    vm.navigate("quizSetup")
                }
            }
        }
        ElevatedCard(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = SignWhite),
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Eyebrow(t("speed_eyebrow"))
                Title(t("speed_reading"), true)
                Text(t("speed_intro"))
                val speed = s.speedReading
                Primary(
                    if (speed?.complete == false)
                        vm.f("speed_progress", speed.index, speed.cardIds.size)
                    else t("speed_start")
                ) {
                    if (speed?.complete == false) vm.navigate("speed")
                    else vm.navigate("speedSetup")
                }
                Text(t("speed_detail"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t("collection"), fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(vm.f("collection_count", CATEGORIES.size), fontSize = 13.sp, color = SignMuted)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            CATEGORIES.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { cat ->
                        OutlinedCard(
                            onClick = {
                                vm.updateUi { it.copy(category = cat) }
                                vm.navigate("category")
                            },
                            Modifier.weight(1f).fillMaxHeight(),
                        ) {
                            val c = vm.catalog.cards.first { it.category == cat }
                            AsyncImage(
                                "file:///android_asset/${c.photo}",
                                null,
                                Modifier.fillMaxWidth().height(118.dp),
                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            )
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(t(cat), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text(vm.f("category_count", vm.catalog.cards.count { it.category == cat }), fontSize = 12.sp, color = SignMuted)
                            }
                        }
                    }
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
        cards.firstOrNull()?.let { c ->
            AsyncImage(
                "file:///android_asset/${c.photo}",
                null,
                Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(22.dp)),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Eyebrow(vm.f("category_eyebrow", cards.size))
            Title(t(u.category))
            Text(t("desc_${u.category}"), color = SignMuted)
            Text(vm.f("category_free", cards.size), fontSize = 13.sp, color = SignMuted)
        }
        Counts(vm, s, cards, t)
        Primary(t("learn")) { vm.setup("learn", u.category) }
        val due = vm.allDueCards().count { it.category == u.category }
        if (due == 0) Secondary(t("review_none"), enabled = false) {}
        else Secondary(vm.f("start_review", due)) { vm.setup("review", u.category) }
        CardRows(vm, cards, s, t)
    }
}

@Composable
private fun SessionSetup(vm: SignViewModel, s: AppState, u: ScreenState, t: (String) -> String) {
    if (u.mode == "review") {
        Page {
            val dueCount = vm.candidates().size
            Title(t("review"))
            if (dueCount == 0) {
                Text(t("empty_review"))
                Primary(t("learn_new")) {
                    val returnScreen = u.returnScreen
                    vm.setup("learn", u.category)
                    vm.updateUi { it.copy(returnScreen = returnScreen) }
                }
            } else {
                Text(vm.f("due_count", dueCount))
                Primary(vm.f("start_review", dueCount), !u.busy) { vm.launchLearning() }
            }
            SignTextButton(modifier = Modifier.fillMaxWidth(), onClick = { vm.navigate(u.returnScreen) }) { Text(t("cancel")) }
        }
        return
    }
    val sessionSize = vm.candidates().size.coerceAtMost(u.options.count)
    PageWithFooter(
        footer = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${t(u.options.level)} · ${u.options.categories.joinToString(", ") { t(it) }.ifEmpty { "—" }}",
                    Modifier.weight(1f).padding(end = 8.dp),
                    fontSize = 12.sp,
                    color = SignMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(vm.f("session_total", sessionSize), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            if (sessionSize == 0) Text(t("none"), fontSize = 12.sp, color = SignErrorInk)
            else if (sessionSize < u.options.count) Text(t("shortage"), fontSize = 12.sp, color = SignMuted)
            Primary(vm.f("start_count", sessionSize), sessionSize > 0 && !u.busy) { vm.launchLearning() }
            SignTextButton(modifier = Modifier.fillMaxWidth(), onClick = { vm.navigate(u.returnScreen) }) { Text(t("cancel")) }
        }
    ) {
        Title(t("learn"))
        Text(t("free"), color = SignMuted)
        Title(t("level"), true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("low", "medium", "high").forEach { l ->
                SegmentButton(
                    t(l),
                    u.options.level == l,
                    Modifier.weight(1f),
                    subtitle = vm.f("level_count", vm.catalog.cards.count { it.level == l }),
                ) {
                    vm.updateUi { it.copy(options = it.options.copy(level = l)) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(t("categories"), fontSize = 22.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            SignTextButton(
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
        }
        CategoryChoices(u.options.categories, t) { cat ->
            vm.updateUi {
                it.copy(options = it.options.copy(categories = toggle(it.options.categories, cat)))
            }
        }
        Title(t("number"), true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(10, 20, 30).forEach { count ->
                SegmentButton(
                    "$count",
                    u.options.count == count,
                    Modifier.weight(1f),
                    subtitle = vm.f("minutes_estimate", count * 3 / 10),
                ) {
                    vm.updateUi { it.copy(options = it.options.copy(count = count)) }
                }
            }
        }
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
    val frontOffset by animateFloatAsState(dragX * .7f, label = "study-card-offset")
    Column(Modifier.fillMaxSize()) {
    Column(
        Modifier.weight(1f)
            .fillMaxWidth()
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
        BoxWithConstraints(
            Modifier.fillMaxWidth()
                .height(330.dp)
                .padding(bottom = 18.dp)
                .testTag("study-photo")
                .pointerInput(card.id, preview, u.busy) {
                    if (!preview && !u.busy)
                        awaitEachGesture {
                            val first = awaitFirstDown(requireUnconsumed = false)
                            var dx = 0f
                            var dy = 0f
                            var cancelled = false
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } > 1) cancelled = true
                                val change = event.changes.find { it.id == first.id } ?: break
                                dx = change.position.x - first.position.x
                                dy = change.position.y - first.position.y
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
                                    size.width.toFloat(),
                                    cancelled,
                                )
                            dragX = 0f
                            if (accepted && vm.ui.value.modal == null) {
                                if (dx < 0) vm.showMeaning() else vm.judge(Judgment.KNOWN, card.id)
                            }
                        }
                }
        ) {
            val cueWidth = with(LocalDensity.current) { maxWidth.toPx() }
            val cueAlpha by
                animateFloatAsState(
                    swipeCueProgress(dragX, cueWidth),
                    label = "study-swipe-cue",
                )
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
            if (!preview)
                SwipeActionCue(
                    known = dragX > 0,
                    alpha = cueAlpha,
                    knownText = t("known"),
                    unknownText = t("unknown"),
                )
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ToolChip(t(if (u.whole) "focus_word" else "whole_photo"), "expand") { vm.updateUi { it.copy(whole = !it.whole) } }
            ToolChip(t("zoom"), "plus") {
                vm.stop()
                vm.updateUi { it.copy(modal = "zoom", zoom = 1f) }
            }
            IconButton(
                onClick = {
                    vm.stop()
                    vm.updateUi { it.copy(modal = "credits") }
                },
                modifier = Modifier.semantics { contentDescription = t("credits") },
            ) {
                LineGlyph("info", Modifier.size(20.dp), SignPrimary)
            }
        }
        OutlinedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Title(if (preview) card.korean else t("question"), true)
                Text(
                    if (preview) vm.f("preview_hint", t("show_meaning")) else t("read_hint"),
                    color = SignMuted,
                )
            }
        }
        if (preview) {
            Primary(t("show_meaning")) { vm.showMeaning() }
            Secondary(t("listen"), glyph = "speaker") { vm.listen() }
            SignTextButton(modifier = Modifier.fillMaxWidth(), onClick = { vm.navigate(u.returnScreen) }) { Text(t("close")) }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (!preview)
        Surface(color = SignPaper, shadowElevation = 8.dp) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Top,
            ) {
                JudgeButton("unknown", t("judge_unknown"), "unknown", !u.busy, Modifier.weight(1f)) { vm.showMeaning() }
                JudgeButton("undo", t("judge_undo"), "undo", s.learning?.undo == true && !u.busy, Modifier.weight(1f)) { vm.undo() }
                JudgeButton("check", t("judge_known"), "known", !u.busy, Modifier.weight(1f)) { vm.judge(Judgment.KNOWN, card.id) }
            }
        }
    }
}

@Composable
private fun SwipeActionCue(
    known: Boolean,
    alpha: Float,
    knownText: String,
    unknownText: String,
) {
    if (alpha <= 0f) return
    val label = if (known) knownText else unknownText
    val cueColor = if (known) SignPrimary else SignMagenta
    Box(
        Modifier.fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
            .background(if (known) SignAloe else SignQuiz)
            .graphicsLayer { this.alpha = alpha }
            .padding(horizontal = 24.dp),
        contentAlignment = if (known) Alignment.CenterStart else Alignment.CenterEnd,
    ) {
        Column(
            horizontalAlignment = if (known) Alignment.Start else Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = SignWhite,
                border = BorderStroke(2.dp, cueColor),
            ) {
                Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                    Text(if (known) "✓" else "×", fontSize = 30.sp, color = cueColor)
                }
            }
            Text(
                label,
                color = cueColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                textAlign = if (known) TextAlign.Start else TextAlign.End,
            )
        }
    }
}

@Composable
private fun ResultPage(vm: SignViewModel, s: AppState, t: (String) -> String) {
    Page {
        val session = s.learning ?: return@Page
        val known = session.actions.count { it.j == "known" }
        val practice = session.actions.count { it.j == "practice" }
        Column(
            Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(SignOk), contentAlignment = Alignment.Center) {
                LineGlyph("check", Modifier.size(30.dp), SignOkInk)
            }
            Eyebrow(t("result_eyebrow"))
            Text(t("result"), fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(vm.f("answered_count", session.actions.size), color = SignMuted)
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(known to "status_known", practice to "status_practice").forEach { (count, label) ->
                Surface(
                    color = SignWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, SignLine),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                    Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$count", fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold)
                        Text(t(label), color = SignMuted, textAlign = TextAlign.Center)
                    }
                }
            }
        }
        val back = t(if (session.source in listOf("review", "record_review")) "review" else "home")
        if (practice > 0) {
            Primary(t("repeat")) { vm.setup("repeat", "all") }
            Secondary(t("undo"), session.undo, glyph = "undo") { vm.undo() }
            SignTextButton(modifier = Modifier.fillMaxWidth(), onClick = { vm.finishLearning() }) { Text(back) }
        } else {
            Primary(back) { vm.finishLearning() }
            Secondary(t("undo"), session.undo, glyph = "undo") { vm.undo() }
        }
    }
}

@Composable
private fun ReviewPage(vm: SignViewModel, s: AppState, u: ScreenState, t: (String) -> String) {
    Page {
        val due = vm.dueCards()
        ElevatedCard(
            Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(containerColor = SignPistachio),
        ) {
            Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                NavigationGlyph("review")
                Column {
                    Title(t("review"), true)
                    Text(vm.f("due_count", due.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            (listOf("all") + CATEGORIES).forEach { cat ->
                if (u.category == cat)
                    FilterChip(
                        true,
                        { vm.updateUi { it.copy(category = cat) } },
                        label = { Text(t(cat)) },
                        leadingIcon = { LineGlyph("check", Modifier.size(16.dp)) },
                        modifier = Modifier.padding(end = 8.dp),
                    )
                else
                    FilterChip(
                        false,
                        { vm.updateUi { it.copy(category = cat) } },
                        label = { Text(t(cat)) },
                        modifier = Modifier.padding(end = 8.dp),
                    )
            }
        }
        if (due.isEmpty()) {
            Surface(color = SignWhite, shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LineGlyph("check", Modifier.size(28.dp), SignPrimary)
                    Text(if (u.category == "all") t("empty_review") else vm.f("empty_review_category", t(u.category)))
                }
            }
            vm.nextReviewDate()?.let {
                Text(
                    "${t("next_review")}: ${java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(java.util.Locale.forLanguageTag(vm.language)).format(java.time.LocalDate.parse(it))}"
                )
            }
            Primary(t("learn_new")) { vm.setup("learn", u.category) }
            if (u.category != "all")
                SignTextButton(modifier = Modifier.fillMaxWidth(), onClick = { vm.updateUi { it.copy(category = "all") } }) {
                    Text(t("show_all_categories"))
                }
        } else {
            Primary(vm.f("start_review", due.size)) { vm.setup("review", u.category) }
            CardRows(vm, due, s, t)
        }
    }
}

@Composable
private fun SpeedReadingSetup(
    vm: SignViewModel,
    s: AppState,
    u: ScreenState,
    t: (String) -> String,
) {
    Page {
        Title(t("speed_reading"))
        Text(t("speed_intro"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..3).forEach { step ->
                Surface(
                    color = SignWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SignLine),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("$step", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(t("speed_step$step"), fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
            }
        }
        s.speedReading?.takeIf { !it.complete }?.let { session ->
            Secondary(vm.f("speed_progress", session.index, session.cardIds.size), !u.busy) {
                vm.navigate("speed")
            }
        }
        Title(t("speed_duration"), true)
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1000, 3000, 5000).forEach { duration ->
                SegmentButton(
                    vm.f("speed_seconds", duration / 1000),
                    s.speedReadingSettings.exposureMs == duration,
                    Modifier.weight(1f).fillMaxHeight(),
                    subtitle = if (duration == 3000) t("recommended") else null,
                    enabled = !u.busy,
                ) {
                    vm.setSpeedSettings(exposureMs = duration)
                }
            }
        }
        Title(t("speed_count"), true)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10).forEach { count ->
                SegmentButton(
                    vm.f("speed_sign_count", count),
                    s.speedReadingSettings.count == count,
                    Modifier.weight(1f),
                    enabled = !u.busy,
                ) {
                    vm.setSpeedSettings(count = count)
                }
            }
        }
        Primary(t("speed_start"), !u.busy) { vm.createSpeedReading() }
        Text(t("speed_detail"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    }
}

@Composable
private fun SpeedReadingPage(
    vm: SignViewModel,
    s: AppState,
    u: ScreenState,
    t: (String) -> String,
) {
    val session = s.speedReading ?: return
    val card = vm.currentSpeedCard() ?: return
    val id = card.id
    var exposureLoaded by remember(id, u.speedPhase) { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) vm.resetSpeedExposure()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(id, u.speedPhase, exposureLoaded) {
        if (u.speedPhase == "exposure" && exposureLoaded) {
            delay(session.exposureMs.toLong())
            vm.finishSpeedExposure()
        }
    }
    Page(resetKey = "$id:${u.speedPhase}") {
        Text(vm.f("position", session.index + 1, session.cardIds.size), modifier = Modifier.align(Alignment.End))
        when (u.speedPhase) {
            "ready" -> {
                Title(t("speed_get_ready"))
                Text(t("speed_ready_body"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Surface(
                    color = SignWhite,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().height(280.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) { Text("한", fontSize = 72.sp, fontWeight = FontWeight.Bold) }
                }
                Primary(t("speed_show_sign"), !u.busy) { vm.showSpeedSign() }
            }
            "exposure" -> {
                Surface(
                    color = SignSpeed,
                    contentColor = SignWhite,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Title(t("speed_exposure"), true)
                        SignPhoto(
                            card,
                            true,
                            modifier = Modifier.fillMaxWidth().height(360.dp),
                            onErrorText = t("photo_error"),
                            onRetryText = t("retry"),
                            onLoaded = { exposureLoaded = true },
                            showOutline = false,
                        )
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = SignWhite,
                            trackColor = SignWhite.copy(alpha = .18f),
                        )
                    }
                }
            }
            "question" -> {
                Title(t("speed_question"))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) { Text("?", fontSize = 64.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth < 280.dp) 1 else 2
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        vm.speedChoiceCards().chunked(columns).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                row.forEach { choice ->
                                    OutlinedButton(
                                        onClick = { vm.answerSpeedReading(choice.id) },
                                        enabled = !u.busy,
                                        modifier = Modifier.weight(1f).heightIn(min = 78.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.5.dp, SignLine),
                                        colors = ButtonDefaults.outlinedButtonColors(containerColor = SignWhite, contentColor = SignBlack),
                                    ) {
                                        Text(choice.korean, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                val answer = session.answers[id] ?: return@Page
                val correct = answer.selectedCardId == id
                Text(
                    t(if (correct) "correct" else "wrong"),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (correct) SignOkInk else SignErrorInk,
                )
                SignPhoto(
                    card,
                    false,
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    onErrorText = t("photo_error"),
                    onRetryText = t("retry"),
                )
                val cardText = vm.catalog.cardText(id, vm.language)
                if (!correct) {
                    val picked = vm.catalog.cards.find { it.id == answer.selectedCardId }
                    Surface(
                        color = SignError,
                        contentColor = SignErrorInk,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, SignErrorInk),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LineGlyph("close", Modifier.size(20.dp), SignErrorInk)
                            Column {
                                Text(t("your_answer"), fontSize = 12.sp)
                                Text(picked?.korean.orEmpty(), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Surface(
                    color = SignOk,
                    contentColor = SignBlack,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, SignOkInk),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LineGlyph("check", Modifier.size(16.dp), SignOkInk)
                            Text(t("correct_answer"), fontSize = 12.sp, color = SignOkInk, fontWeight = FontWeight.Bold)
                        }
                        Title(card.korean)
                        Text(cardText.gloss, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(cardText.tip)
                    }
                }
                val last = session.index >= session.cardIds.lastIndex
                Primary(t(if (last) "speed_see_results" else "speed_next_sign"), !u.busy) { vm.nextSpeedReading() }
            }
        }
    }
}

@Composable
private fun SpeedReadingResultPage(vm: SignViewModel, s: AppState, t: (String) -> String) {
    val session = s.speedReading ?: return
    if (!session.complete) return
    val result = Rules.speedReadingResult(session)
    Page {
        Title(t("speed_result"))
        Text(vm.f("correct_count", result.correct, result.total), fontSize = 22.sp, fontWeight = FontWeight.Bold)
        val average = String.format(java.util.Locale.forLanguageTag(vm.language), "%.1f", result.averageResponseMs / 1000.0)
        Text(vm.f("speed_average", average), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Title(t("wrong_review"), true)
        if (result.wrongCardIds.isEmpty()) Text(t("speed_no_mistakes"))
        result.wrongCardIds.forEach { id ->
            val card = vm.catalog.cards.single { it.id == id }
            val text = vm.catalog.cardText(id, vm.language)
            OutlinedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        "file:///android_asset/${card.photo}",
                        card.korean,
                        Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(card.korean, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                        Text(text.gloss, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Primary(t("speed_retry")) { vm.createSpeedReading(true) }
        Secondary(t("speed_change")) { vm.navigate("speedSetup") }
        SignTextButton(modifier = Modifier.fillMaxWidth(), onClick = { vm.navigate("home") }) { Text(t("home")) }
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
        var info by remember(id) { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            ToolChip(t(if (u.whole) "focus_word" else "whole_photo"), "expand") { vm.updateUi { it.copy(whole = !it.whole) } }
            ToolChip(t("zoom"), "plus") { vm.updateUi { it.copy(modal = "quizZoom", zoom = 1f) } }
            IconButton(onClick = { info = !info }, modifier = Modifier.semantics { contentDescription = t("credits") }) {
                LineGlyph("info", Modifier.size(20.dp), SignPrimary)
            }
        }
        if (info) Text(t("generated"), fontSize = 13.sp, color = SignMuted)
        session.choiceOrders.getValue(id).forEachIndexed { index, choice ->
            val a = q.choices.single { it.id == choice }
            val correctChoice = answer != null && choice == q.correct
            val wrongChoice = answer != null && choice == answer && choice != q.correct
            val mark = if (correctChoice) SignOkInk else if (wrongChoice) SignErrorInk else null
            Surface(
                onClick = { vm.answer(choice) },
                enabled = answer == null && !u.busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                shape = RoundedCornerShape(16.dp),
                color = if (correctChoice) SignOk else if (wrongChoice) SignError else SignWhite,
                contentColor = if (answer != null && mark == null) SignTextSubtle else SignBlack,
                border = BorderStroke(if (mark != null) 2.dp else 1.dp, mark ?: SignLineStrong),
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        Modifier.size(28.dp)
                            .clip(CircleShape)
                            .then(
                                if (mark != null) Modifier.background(mark)
                                else Modifier.border(1.5.dp, SignLineStrong, CircleShape)
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(('A' + index).toString(), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (mark != null) SignWhite else LocalContentColor.current)
                    }
                    Text(a.text, Modifier.weight(1f), textAlign = TextAlign.Start)
                    if (correctChoice) Text("✓ ${t("correct")}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SignOkInk)
                    if (wrongChoice) Text("✕ ${t("your_answer")}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SignErrorInk)
                }
            }
        }
        if (answer != null) {
            Text(
                t(if (answer == q.correct) "correct" else "wrong"),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = if (answer == q.correct) SignOkInk else SignErrorInk,
            )
            Text(q.explanation)
            Secondary(t(if (u.playing) "playing" else "listen"), glyph = "speaker") { vm.listen(c) }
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(q.prompt, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            LineGlyph(if (expanded) "minus" else "plus", Modifier.size(18.dp), SignMuted)
                        }
                        if (expanded) {
                            val c = vm.catalog.cards.single { it.id == q.cardId }
                            SignPhoto(
                                c,
                                false,
                                region = q.region,
                                modifier = Modifier.fillMaxWidth().height(160.dp),
                            )
                            Text("✕ ${t("your_answer")}: " + q.choices.single { it.id == session.answers[id] }.text, color = SignErrorInk)
                            Text("✓ ${t("correct_answer")}: " + q.choices.single { it.id == q.correct }.text, color = SignOkInk)
                            Text(q.explanation)
                        }
                    }
                }
            }
        Primary(t("quiz_retry")) { vm.createQuiz(true, session.questionIds.size) }
        Secondary(t("change_count")) { vm.navigate("quizSetup") }
        SignTextButton(modifier = Modifier.fillMaxWidth(), onClick = { vm.navigate("home") }) { Text(t("home")) }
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
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Title(t("preferences"), true)
                SignTextButton(
                    onClick = {
                        vm.updateUi {
                            it.copy(
                                screen = "interests",
                                interestDraft = s.settings.interests,
                                returnScreen = "settings",
                            )
                        }
                    }
                ) { Text(t("interests")) }
                HorizontalDivider()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(t("roman"), Modifier.weight(1f))
                    Switch(
                        s.settings.roman,
                        { value -> vm.command() { it.copy(settings = it.settings.copy(roman = value)) } },
                        enabled = !u.busy,
                        modifier = Modifier.semantics { contentDescription = t("roman") },
                    )
                }
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { vm.updateUi { it.copy(modal = "languages") } },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(t("language"), Modifier.weight(1f))
                    Text(vm.catalog.languages[vm.language] ?: vm.language, color = SignMuted)
                    LineGlyph("next", Modifier.size(18.dp), SignMuted)
                }
            }
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Title(t("audio"), true)
                Text(t("voice"))
                Text(
                    vm.f("ready_count", vm.catalog.cards.count { vm.catalog.audio(it.korean) != null }, vm.catalog.cards.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Title(t("data"), true)
                Text(t("import_intro"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Secondary(t("import"), !u.busy, onClick = onImport)
                Secondary(t("export"), !u.busy, onClick = onExport)
                Text(vm.f("export_file", exportFileName(vm.today())), fontSize = 12.sp, color = SignMuted)
                if (s.recovery != null) {
                    SignTextButton(onClick = { vm.updateUi { it.copy(modal = "restore") } }) { Text(t("restore")) }
                    SignTextButton(onClick = { vm.updateUi { it.copy(modal = "deleteBackup") } }) { Text(t("delete_backup")) }
                }
            }
        }
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Title(t("about"), true)
                Text(vm.f("version_label", "0.1.0"))
                SignTextButton(onClick = { vm.navigate("privacy") }) { Text(t("privacy")) }
                SignTextButton(onClick = { vm.navigate("welcome") }) { Text(t("replay")) }
                Text(t("local_data"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        DangerButton(t("reset"), !u.busy) { vm.updateUi { it.copy(modal = "reset") } }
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
        val meaningSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = dismiss, sheetState = meaningSheetState) {
            Column(
                Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Eyebrow(t("meaning_eyebrow"))
                Title(c.korean)
                Title(text.gloss, true)
                if (s.settings.roman) Text(c.roman)
                Text(text.tip)
                Secondary(t(if (u.playing) "playing" else "listen"), glyph = "speaker") { vm.listen() }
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
            Surface(Modifier.fillMaxSize(), color = Color.Black, contentColor = SignWhite) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            vm.catalog.cardText(c.id, vm.language).location.ifBlank { c.location },
                            Modifier.weight(1f),
                            fontWeight = FontWeight.Bold,
                            color = SignWhite,
                        )
                        SignIconButton("close", t("close"), dark = true, onClick = dismiss)
                    }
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        AssistChip(
                            onClick = { vm.updateUi { it.copy(whole = !it.whole, zoom = 1f) } },
                            label = { Text(t(if (u.whole) "focus_word" else "whole_photo")) },
                            leadingIcon = { LineGlyph("expand", Modifier.size(16.dp), SignWhite) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = Color(0xff1d1b24), labelColor = SignWhite),
                            border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = Color(0xff3a3646)),
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SignIconButton("minus", t("zoom_out"), dark = true) {
                            vm.updateUi { it.copy(zoom = (it.zoom / 1.5f).coerceAtLeast(1f)) }
                        }
                        SignIconButton("reset", t("zoom_reset"), dark = true) {
                            vm.updateUi { it.copy(zoom = 1f, panX = 0f, panY = 0f) }
                        }
                        SignIconButton("plus", t("zoom_in"), dark = true) {
                            vm.updateUi { it.copy(zoom = (it.zoom * 1.5f).coerceAtMost(6f)) }
                        }
                        Text("${(u.zoom * 100).toInt()}%", color = SignWhite, fontWeight = FontWeight.Bold, modifier = Modifier.widthIn(min = 52.dp))
                    }
                }
            }
        }
        return
    }
    if (u.modal == "languages") {
        ModalBottomSheet(
            onDismissRequest = dismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(t("language"), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                vm.catalog.languages.forEach { (id, label) ->
                    val current = id == vm.language
                    Surface(
                        selected = current,
                        onClick = {
                            if (!u.busy) {
                                vm.changeLanguage(id)
                                dismiss()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = if (current) SignAloe else SignWhite,
                        border = BorderStroke(1.5.dp, if (current) SignPrimary else SignLine),
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(label, Modifier.weight(1f), fontWeight = if (current) FontWeight.Bold else FontWeight.Normal)
                            CheckBadge(current)
                        }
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
            "speedConflict" -> "speed_replace"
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
                            SignTextButton(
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
                    "deleteBackup" -> Text(t("delete_backup_body"))
                    "speedConflict" -> Text(t("speed_replace_body"))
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
                    SignTextButton(enabled = !u.busy, onClick = { vm.navigate("home") }) {
                        Text(t("leave"))
                    }
                "conflict" ->
                    Column {
                        SignTextButton(onClick = { vm.navigate("study") }) { Text(t("continue")) }
                        SignTextButton(onClick = { vm.launchLearning(true) }) { Text(t("replace")) }
                    }
                "quizConflict" ->
                    SignTextButton(onClick = { vm.createQuiz(true) }) { Text(t("replace")) }
                "speedConflict" ->
                    SignTextButton(onClick = { vm.createSpeedReading(true) }) { Text(t("replace")) }
                "reset" ->
                    TextButton(
                        enabled = !u.busy,
                        onClick = { vm.reset() },
                        colors = ButtonDefaults.textButtonColors(contentColor = SignErrorInk),
                    ) {
                        Text(t("reset_confirm"), fontWeight = FontWeight.Bold)
                    }
                "import" ->
                    SignTextButton(enabled = !u.busy, onClick = { vm.applyImport() }) {
                        Text(t("import_apply"))
                    }
                "restore" ->
                    SignTextButton(enabled = !u.busy, onClick = { vm.restore() }) { Text(t("confirm")) }
                "deleteBackup" ->
                    SignTextButton(enabled = !u.busy, onClick = { vm.deleteRecovery() }) {
                        Text(t("delete_backup"))
                    }
                else -> SignTextButton(onClick = dismiss) { Text(t("close")) }
            }
        },
        dismissButton = {
            if (u.modal !in listOf("credits", "languages"))
                SignTextButton(enabled = !u.busy, onClick = dismiss) { Text(t("cancel")) }
        },
    )
}

// ---------------------------------------------------------------------------
// QA fixes 2026-10-31: shared components (buttons, segments, glyphs, typography)
// ---------------------------------------------------------------------------

internal fun exportFileName(date: java.time.LocalDate) = "korean-word-master-progress-$date.json"

/** QA-12: phrase-based line breaking for Japanese so words are not split mid-phrase. */
private fun signTypography(language: String): Typography {
    val base = Typography()
    if (language != "ja") return base
    fun TextStyle.phrase() =
        copy(
            lineBreak = LineBreak.Paragraph.copy(wordBreak = LineBreak.WordBreak.Phrase),
            localeList = LocaleList("ja-JP"),
        )
    return base.copy(
        displayLarge = base.displayLarge.phrase(),
        displayMedium = base.displayMedium.phrase(),
        displaySmall = base.displaySmall.phrase(),
        headlineLarge = base.headlineLarge.phrase(),
        headlineMedium = base.headlineMedium.phrase(),
        headlineSmall = base.headlineSmall.phrase(),
        titleLarge = base.titleLarge.phrase(),
        titleMedium = base.titleMedium.phrase(),
        titleSmall = base.titleSmall.phrase(),
        bodyLarge = base.bodyLarge.phrase(),
        bodyMedium = base.bodyMedium.phrase(),
        bodySmall = base.bodySmall.phrase(),
        labelLarge = base.labelLarge.phrase(),
        labelMedium = base.labelMedium.phrase(),
        labelSmall = base.labelSmall.phrase(),
    )
}

@Composable
private fun Eyebrow(text: String, color: Color = SignMuted) {
    Text(text, fontSize = 11.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold, color = color)
}

@Composable
private fun LanguageLabel(language: String) {
    Text(
        buildAnnotatedString {
            listOf("en" to "EN", "ja" to "日本語").forEachIndexed { i, (id, label) ->
                if (i > 0) append(" / ")
                if (id == language)
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, textDecoration = TextDecoration.Underline)) { append(label) }
                else append(label)
            }
        },
        fontSize = 13.sp,
        maxLines = 1,
    )
}

@Composable
private fun LineGlyph(name: String, modifier: Modifier = Modifier.size(20.dp), color: Color = LocalContentColor.current) {
    Canvas(modifier) {
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun l(x1: Float, y1: Float, x2: Float, y2: Float) =
                drawLine(color, Offset(x1, y1), Offset(x2, y2), 2f, cap = StrokeCap.Round)
            fun p(block: Path.() -> Unit) = drawPath(Path().apply(block), color, style = stroke)
            when (name) {
                "back" -> p { moveTo(15f, 5f); lineTo(8f, 12f); lineTo(15f, 19f) }
                "next" -> p { moveTo(9f, 5f); lineTo(16f, 12f); lineTo(9f, 19f) }
                "close", "unknown" -> { l(6f, 6f, 18f, 18f); l(18f, 6f, 6f, 18f) }
                "check" -> p { moveTo(5f, 12.5f); lineTo(10f, 17f); lineTo(19f, 7f) }
                "minus" -> l(5f, 12f, 19f, 12f)
                "plus" -> { l(12f, 5f, 12f, 19f); l(5f, 12f, 19f, 12f) }
                "undo" -> {
                    p { moveTo(9f, 14f); lineTo(4f, 9f); lineTo(9f, 4f) }
                    p { moveTo(4f, 9f); lineTo(15f, 9f); cubicTo(20.5f, 9f, 20.5f, 19f, 15f, 19f); lineTo(12f, 19f) }
                }
                "reset" -> {
                    drawArc(color, -60f, 300f, false, Offset(4f, 4f), Size(16f, 16f), style = stroke)
                    p { moveTo(15f, 2.5f); lineTo(16.2f, 5.2f); lineTo(13.4f, 6.6f) }
                }
                "expand" -> {
                    p { moveTo(4f, 9f); lineTo(4f, 4f); lineTo(9f, 4f) }
                    p { moveTo(20f, 9f); lineTo(20f, 4f); lineTo(15f, 4f) }
                    p { moveTo(4f, 15f); lineTo(4f, 20f); lineTo(9f, 20f) }
                    p { moveTo(20f, 15f); lineTo(20f, 20f); lineTo(15f, 20f) }
                }
                "info" -> {
                    drawCircle(color, 9f, Offset(12f, 12f), style = stroke)
                    l(12f, 11f, 12f, 16.5f)
                    drawCircle(color, 1.2f, Offset(12f, 7.6f))
                }
                "speaker" -> {
                    p { moveTo(11f, 5f); lineTo(6f, 9f); lineTo(3f, 9f); lineTo(3f, 15f); lineTo(6f, 15f); lineTo(11f, 19f); close() }
                    drawArc(color, -50f, 100f, false, Offset(9f, 7f), Size(10f, 10f), style = stroke)
                }
                "transport" -> {
                    drawRoundRect(color, Offset(6f, 3f), Size(12f, 13f), CornerRadius(3f), style = stroke)
                    l(6f, 10f, 18f, 10f); l(9f, 20f, 10.5f, 16f); l(15f, 20f, 13.5f, 16f)
                }
                "food" -> {
                    l(7f, 3f, 7f, 21f)
                    p { moveTo(4f, 3f); lineTo(4f, 8f); cubicTo(4f, 10.5f, 10f, 10.5f, 10f, 8f); lineTo(10f, 3f) }
                    p { moveTo(17f, 21f); lineTo(17f, 3f); cubicTo(14.5f, 5f, 14.5f, 10f, 17f, 12f) }
                }
                "shopping" -> {
                    p { moveTo(6f, 8f); lineTo(18f, 8f); lineTo(17f, 20f); lineTo(7f, 20f); close() }
                    p { moveTo(9f, 8f); cubicTo(9f, 4f, 15f, 4f, 15f, 8f) }
                }
                "stays" -> {
                    l(3f, 18f, 3f, 7f)
                    p { moveTo(3f, 14f); lineTo(21f, 14f); lineTo(21f, 18f) }
                    p { moveTo(11f, 14f); lineTo(11f, 9f); lineTo(18f, 9f); cubicTo(20f, 9f, 21f, 10f, 21f, 12f); lineTo(21f, 14f) }
                    drawCircle(color, 2f, Offset(7f, 11f), style = stroke)
                }
                "safety" -> p {
                    moveTo(12f, 3f); lineTo(20f, 6f); lineTo(20f, 12f)
                    cubicTo(20f, 17f, 16.5f, 20f, 12f, 21f); cubicTo(7.5f, 20f, 4f, 17f, 4f, 12f); lineTo(4f, 6f); close()
                }
                "public" -> {
                    l(3f, 21f, 21f, 21f)
                    p { moveTo(5f, 21f); lineTo(5f, 10f); lineTo(12f, 5f); lineTo(19f, 10f); lineTo(19f, 21f) }
                    p { moveTo(9f, 21f); lineTo(9f, 15f); lineTo(15f, 15f); lineTo(15f, 21f) }
                }
            }
        }
    }
}

/** QA-03: secondary action — white surface with a soft violet outline. */
@Composable
private fun Secondary(text: String, enabled: Boolean = true, glyph: String? = null, onClick: () -> Unit) {
    OutlinedButton(
        onClick,
        Modifier.fillMaxWidth().heightIn(min = 52.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, if (enabled) SignOutlineSoft else SignLine),
        colors =
            ButtonDefaults.outlinedButtonColors(
                containerColor = SignWhite,
                contentColor = SignPrimary,
                disabledContainerColor = SignPaper,
                disabledContentColor = SignTextSubtle,
            ),
    ) {
        if (glyph != null) {
            LineGlyph(glyph, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DangerButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick,
        Modifier.fillMaxWidth().heightIn(min = 52.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, SignErrorInk.copy(alpha = .45f)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = SignWhite, contentColor = SignErrorInk),
    ) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun CheckBadge(selected: Boolean) {
    Box(
        Modifier.size(22.dp)
            .clip(CircleShape)
            .then(
                if (selected) Modifier.background(SignPrimary)
                else Modifier.border(1.5.dp, SignLineStrong, CircleShape)
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) LineGlyph("check", Modifier.size(13.dp), SignWhite)
    }
}

/** QA-02/04: equal-width segment with a filled selected state and a check badge. */
@Composable
private fun SegmentButton(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = if (subtitle == null) 52.dp else 68.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) SignPrimary else SignWhite,
        contentColor = if (selected) SignWhite else SignBlack,
        border = BorderStroke(1.5.dp, if (selected) SignPrimary else SignLine),
    ) {
        Box(Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
                if (subtitle != null)
                    Text(
                        subtitle,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        textAlign = TextAlign.Center,
                        color = if (selected) SignTextOnDarkSubtle else SignMuted,
                    )
            }
            if (selected)
                Box(
                    Modifier.align(Alignment.TopEnd).size(16.dp).clip(CircleShape).background(SignWhite),
                    contentAlignment = Alignment.Center,
                ) {
                    LineGlyph("check", Modifier.size(11.dp), SignPrimary)
                }
        }
    }
}

/** QA-04/09.2: category row — icon, name and a check on the right. */
@Composable
private fun CategoryToggle(cat: String, label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) SignAloe else SignWhite,
        contentColor = if (selected) SignPrimaryActive else SignBlack,
        border = BorderStroke(1.5.dp, if (selected) SignPrimary else SignLine),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LineGlyph(cat)
            Text(label, Modifier.weight(1f), fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            CheckBadge(selected)
        }
    }
}

/** QA-01: fixed study judgment button — 52dp circle plus a one-line label. */
@Composable
private fun JudgeButton(
    glyph: String,
    label: String,
    kind: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val ring = when (kind) { "known" -> SignOkInk; "undo" -> SignLineStrong; else -> SignPrimary }
    val fill = if (kind == "known") SignOk else SignWhite
    val ink = when (kind) { "known" -> SignOkInk; "undo" -> SignMuted; else -> SignPrimary }
    val circle = if (kind == "undo") 44.dp else 52.dp
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp)
            .graphicsLayer { alpha = if (enabled) 1f else .4f },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.height(52.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(circle).clip(CircleShape).background(fill).border(2.dp, ring, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                LineGlyph(glyph, Modifier.size(22.dp), ink)
            }
        }
        Text(
            label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (kind == "undo") SignMuted else SignBlack,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SignIconButton(
    glyph: String,
    description: String,
    enabled: Boolean = true,
    dark: Boolean = false,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier =
            Modifier.size(44.dp)
                .clip(CircleShape)
                .background(if (dark) Color(0xff1d1b24) else SignWhite, CircleShape)
                .border(1.dp, if (dark) Color(0xff3a3646) else SignLineStrong, CircleShape)
                .semantics { contentDescription = description },
    ) {
        LineGlyph(glyph, Modifier.size(20.dp), if (!enabled) SignTextSubtle.copy(alpha = .5f) else if (dark) SignWhite else SignBlack)
    }
}

@Composable
private fun ToolChip(text: String, glyph: String, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(text, maxLines = 1) },
        leadingIcon = { LineGlyph(glyph, Modifier.size(16.dp), SignPrimary) },
        shape = RoundedCornerShape(999.dp),
        colors = AssistChipDefaults.assistChipColors(containerColor = SignWhite, labelColor = SignPrimary),
        border = AssistChipDefaults.assistChipBorder(enabled = true, borderColor = SignLine),
    )
}

/** QA-02: scrolling content with a fixed summary/action footer. */
@Composable
private fun PageWithFooter(footer: @Composable ColumnScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(SignPaper)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            content = content,
        )
        Surface(color = SignWhite, shadowElevation = 6.dp) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = footer,
            )
        }
    }
}
