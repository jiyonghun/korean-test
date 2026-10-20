package com.signkorean.adapters

import androidx.room.*
import com.signkorean.core.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

@Entity(tableName = "app_snapshot")
data class SnapshotEntity(@PrimaryKey val id: Int = 1, val revision: Long, val payload: String)

@Dao
interface SnapshotDao {
    @Query("SELECT * FROM app_snapshot WHERE id = 1") suspend fun read(): SnapshotEntity?

    @Query("SELECT * FROM app_snapshot WHERE id = 1") fun observe(): Flow<SnapshotEntity?>

    @Upsert suspend fun put(snapshot: SnapshotEntity)
}

@Database(entities = [SnapshotEntity::class], version = 1, exportSchema = true)
abstract class LearningDatabase : RoomDatabase() {
    abstract fun snapshots(): SnapshotDao
}

/** One bounded snapshot row keeps learning, quiz, settings and import rollback atomic. */
class RoomStateRepository(private val db: LearningDatabase, private val catalog: ContentCatalog) :
    StateRepository {
    private val codec = Json { encodeDefaults = true }
    override val states = db.snapshots().observe().map { decode(it) }

    private fun decode(row: SnapshotEntity?): AppState {
        if (row == null) return AppState()
        val state = StateJsonCodec.decode(row.payload)
        check(state.schemaVersion == 2 && state.revision == row.revision) {
            "Unsupported or inconsistent saved state"
        }
        WebProgressCodec.validate(state, catalog)
        return state
    }

    override suspend fun read() = decode(db.snapshots().read())

    override suspend fun update(
        expectedRevision: Long?,
        operationId: String?,
        transform: (AppState) -> AppState,
    ) =
        db.withTransaction {
            val before = read()
            if (operationId != null && operationId in before.receipts) return@withTransaction before
            if (expectedRevision != null && expectedRevision != before.revision)
                throw RevisionConflict()
            val changed = transform(before)
            val next =
                changed.copy(
                    revision = Math.addExact(before.revision, 1),
                    receipts = (before.receipts + listOfNotNull(operationId)).takeLast(512),
                )
            WebProgressCodec.validate(next, catalog)
            db.snapshots()
                .put(SnapshotEntity(revision = next.revision, payload = codec.encodeToString(next)))
            next
        }
}
