package com.signkorean.adapters

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.signkorean.core.*
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomContractTest {
    private lateinit var db: LearningDatabase
    private lateinit var store: RoomStateRepository
    private val catalog =
        object : ContentCatalog {
            override val languages = mapOf("en" to "English")
            override val cards =
                listOf("a", "b").map {
                    Card(
                        it,
                        "public",
                        "안내",
                        "annae",
                        "low",
                        "x.jpg",
                        "AI",
                        listOf(0f, 0f, 1f, 1f),
                        100,
                        100,
                    )
                }
            override val questions =
                (1..5).map {
                    Question(
                        "q$it",
                        "a",
                        "Prompt",
                        listOf("a", "b", "c", "d").map { Choice(it, it) },
                        "a",
                        "Explain",
                        listOf(0f, 0f, 1f, 1f),
                    )
                }

            override fun cardText(id: String, locale: String) = CardText("Info", "Tip")

            override fun question(id: String, locale: String) = questions.single { it.id == id }

            override fun audio(korean: String): String? = null

            override fun text(key: String, locale: String) = key
        }

    @Before
    fun prepare() {
        db =
            Room.inMemoryDatabaseBuilder(
                    ApplicationProvider.getApplicationContext<Context>(),
                    LearningDatabase::class.java,
                )
                .build()
        store = RoomStateRepository(db, catalog)
    }

    @After
    fun close() {
        db.close()
    }

    @Test
    fun malformedStoredReferencesAreRejectedWithoutDeletingTheRow() =
        runBlocking<Unit> {
            val bad = AppState(learning = LearningSession(listOf("unknown")))
            val payload = kotlinx.serialization.json.Json.encodeToString(bad)
            db.snapshots().put(SnapshotEntity(revision = 0, payload = payload))
            try {
                store.read()
                fail("Invalid reference accepted")
            } catch (_: IllegalArgumentException) {}
            assertEquals(payload, db.snapshots().read()!!.payload)
            try {
                store.update { AppState() }
                fail("Invalid source overwritten")
            } catch (_: IllegalArgumentException) {}
            assertEquals(payload, db.snapshots().read()!!.payload)
        }

    @Test
    fun revisionAndOperationReceiptsPreventDuplicateWrites() =
        runBlocking<Unit> {
            val first =
                store.update(0, "one") { it.copy(settings = it.settings.copy(roman = true)) }
            assertEquals(1L, first.revision)
            val duplicate = store.update(0, "one") { error("Repeated operation invoked transform") }
            assertEquals(first, duplicate)
            try {
                store.update(0, "two") { it }
                fail("stale update accepted")
            } catch (_: RevisionConflict) {}
        }

    @Test
    fun transactionRollbackLeavesPreviousSnapshotIntact() =
        runBlocking<Unit> {
            val before =
                store.update {
                    it.copy(progress = mapOf("a" to Progress(status = "practice", practice = 2)))
                }
            try {
                store.update { throw IllegalStateException("Injected failure") }
                fail()
            } catch (_: IllegalStateException) {}
            assertEquals(before, store.read())
        }

    @Test
    fun quizAndPreferencesSurviveLearningReset() =
        runBlocking<Unit> {
            store.update {
                it.copy(
                    settings = Settings(onboard = true, roman = true),
                    progress = mapOf("a" to Progress()),
                    learning = LearningSession(listOf("a")),
                    quiz =
                        Rules.createQuiz(
                            catalog.questions,
                            5,
                            object : RandomSource {
                                override fun nextInt(bound: Int) = 0
                            },
                        ),
                )
            }
            val after = store.update { Rules.resetLearning(it) }
            assertTrue(after.progress.isEmpty())
            assertNull(after.learning)
            assertTrue(after.settings.roman)
            assertNotNull(after.quiz)
        }

    @Test
    fun databaseReopenRestoresCommittedPosition() =
        runBlocking<Unit> {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val name = "contract-reopen.db"
            context.deleteDatabase(name)
            val disk = Room.databaseBuilder(context, LearningDatabase::class.java, name).build()
            val r = RoomStateRepository(disk, catalog)
            r.update { it.copy(learning = LearningSession(listOf("a", "b"))) }
            val committed =
                r.update {
                    Rules.judge(it, "a", Judgment.KNOWN, java.time.LocalDate.of(2026, 10, 20), 0)
                }
            disk.close()
            val reopened = Room.databaseBuilder(context, LearningDatabase::class.java, name).build()
            assertEquals(committed, RoomStateRepository(reopened, catalog).read())
            reopened.close()
            context.deleteDatabase(name)
        }

    @Test
    fun sqlFailureRollsBackAValidDomainChange() =
        runBlocking<Unit> {
            val before = store.update { it.copy(settings = it.settings.copy(roman = true)) }
            db.openHelper.writableDatabase.execSQL(
                "CREATE TRIGGER reject_update BEFORE UPDATE ON app_snapshot BEGIN SELECT RAISE(ABORT, 'injected'); END"
            )
            try {
                store.update { it.copy(progress = mapOf("a" to Progress())) }
                fail()
            } catch (_: Exception) {}
            assertEquals(before, store.read())
        }

    @Test
    fun concurrentStaleCommandsOnlyCommitOnce() =
        runBlocking<Unit> {
            val successes =
                kotlinx.coroutines.coroutineScope {
                    (1..20)
                        .map { i ->
                            async(kotlinx.coroutines.Dispatchers.IO) {
                                try {
                                    store.update(0, "operation-$i") {
                                        it.copy(settings = it.settings.copy(roman = true))
                                    }
                                    true
                                } catch (_: RevisionConflict) {
                                    false
                                }
                            }
                        }
                        .map { it.await() }
                        .count { it }
                }
            assertEquals(1, successes)
            assertEquals(1L, store.read().revision)
        }

    @Test
    fun corruptDatabaseFileIsNotAutomaticallyDeleted() =
        runBlocking<Unit> {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val name = "corruption-contract.db"
            context.deleteDatabase(name)
            val file = context.getDatabasePath(name)
            file.parentFile!!.mkdirs()
            val original = ByteArray(512) { 42 }
            file.writeBytes(original)
            val damaged =
                Room.databaseBuilder(context, LearningDatabase::class.java, name)
                    .openHelperFactory(PreservingOpenHelperFactory())
                    .build()
            try {
                RoomStateRepository(damaged, catalog).read()
                fail("Corruption was not detected")
            } catch (_: Exception) {} finally {
                damaged.close()
            }
            assertTrue(file.exists())
            assertTrue(original.contentEquals(file.readBytes()))
            context.deleteDatabase(name)
        }

    @Test
    fun unknownPayloadVersionDoesNotGetSilentlyOverwritten() =
        runBlocking<Unit> {
            val payload = "{\"schemaVersion\":99,\"revision\":7}"
            db.snapshots().put(SnapshotEntity(revision = 7, payload = payload))
            try {
                store.update { AppState() }
                fail()
            } catch (_: Exception) {}
            assertEquals(payload, db.snapshots().read()!!.payload)
        }
}
