package tech.sociallink.myphonelock.data.local.dao

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext
import tech.sociallink.myphonelock.data.local.Converters
import tech.sociallink.myphonelock.data.local.entity.SessionEntity
import tech.sociallink.myphonelock.data.model.LockMode
import tech.sociallink.myphonelock.data.model.SessionStatus

class FocusLockDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        const val DATABASE_NAME = "focus_lock_db"
        const val DATABASE_VERSION = 2
        const val TABLE_NAME = "focus_sessions"

        const val COL_ID = "id"
        const val COL_START_TIMESTAMP = "startTimestamp"
        const val COL_EXPIRY_TIMESTAMP = "expiryTimestamp"
        const val COL_SELECTED_PACKAGES = "selectedPackages"
        const val COL_STATUS = "status"
        const val COL_DURATION_MINUTES = "durationMinutes"
        const val COL_LOCK_MODE = "lockMode"
        const val COL_CREATED_AT = "createdAt"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createSql = """
            CREATE TABLE IF NOT EXISTS $TABLE_NAME (
                $COL_ID TEXT PRIMARY KEY NOT NULL,
                $COL_START_TIMESTAMP INTEGER NOT NULL,
                $COL_EXPIRY_TIMESTAMP INTEGER NOT NULL,
                $COL_SELECTED_PACKAGES TEXT NOT NULL,
                $COL_STATUS TEXT NOT NULL,
                $COL_DURATION_MINUTES INTEGER NOT NULL,
                $COL_LOCK_MODE TEXT NOT NULL,
                $COL_CREATED_AT INTEGER NOT NULL
            )
        """.trimIndent()
        db.execSQL(createSql)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COL_LOCK_MODE TEXT DEFAULT 'SOFT_LOCK'")
            } catch (e: Exception) {
                // Column might already exist
            }
        }
    }
}

class SQLiteSessionDao(
    private val dbHelper: FocusLockDatabaseHelper,
    private val converters: Converters = Converters()
) : SessionDao {

    // Triggers emissions in Flow observers whenever database mutations occur
    private val updateNotifier = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private fun notifyChanged() {
        updateNotifier.tryEmit(Unit)
    }

    override suspend fun insertSession(session: SessionEntity) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(FocusLockDatabaseHelper.COL_ID, session.id)
            put(FocusLockDatabaseHelper.COL_START_TIMESTAMP, session.startTimestamp)
            put(FocusLockDatabaseHelper.COL_EXPIRY_TIMESTAMP, session.expiryTimestamp)
            put(FocusLockDatabaseHelper.COL_SELECTED_PACKAGES, converters.fromPackageList(session.selectedPackages))
            put(FocusLockDatabaseHelper.COL_STATUS, converters.fromSessionStatus(session.status))
            put(FocusLockDatabaseHelper.COL_DURATION_MINUTES, session.durationMinutes)
            put(FocusLockDatabaseHelper.COL_LOCK_MODE, session.lockMode.name)
            put(FocusLockDatabaseHelper.COL_CREATED_AT, session.createdAt)
        }
        db.insertWithOnConflict(
            FocusLockDatabaseHelper.TABLE_NAME,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
        notifyChanged()
    }

    override suspend fun updateSession(session: SessionEntity) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(FocusLockDatabaseHelper.COL_START_TIMESTAMP, session.startTimestamp)
            put(FocusLockDatabaseHelper.COL_EXPIRY_TIMESTAMP, session.expiryTimestamp)
            put(FocusLockDatabaseHelper.COL_SELECTED_PACKAGES, converters.fromPackageList(session.selectedPackages))
            put(FocusLockDatabaseHelper.COL_STATUS, converters.fromSessionStatus(session.status))
            put(FocusLockDatabaseHelper.COL_DURATION_MINUTES, session.durationMinutes)
            put(FocusLockDatabaseHelper.COL_LOCK_MODE, session.lockMode.name)
            put(FocusLockDatabaseHelper.COL_CREATED_AT, session.createdAt)
        }
        db.update(
            FocusLockDatabaseHelper.TABLE_NAME,
            values,
            "${FocusLockDatabaseHelper.COL_ID} = ?",
            arrayOf(session.id)
        )
        notifyChanged()
    }

    override suspend fun getSessionById(id: String): SessionEntity? = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            FocusLockDatabaseHelper.TABLE_NAME,
            null,
            "${FocusLockDatabaseHelper.COL_ID} = ?",
            arrayOf(id),
            null,
            null,
            null,
            "1"
        )
        cursor.use {
            if (it.moveToFirst()) parseSession(it) else null
        }
    }

    override fun getActiveSessionFlow(): Flow<SessionEntity?> {
        return kotlinx.coroutines.flow.flow {
            emit(getActiveSessionSync())
            updateNotifier.collect {
                emit(getActiveSessionSync())
            }
        }
    }

    override suspend fun getActiveSessionSync(): SessionEntity? = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            FocusLockDatabaseHelper.TABLE_NAME,
            null,
            "${FocusLockDatabaseHelper.COL_STATUS} = ?",
            arrayOf("ACTIVE"),
            null,
            null,
            "${FocusLockDatabaseHelper.COL_START_TIMESTAMP} DESC",
            "1"
        )
        cursor.use {
            if (it.moveToFirst()) parseSession(it) else null
        }
    }

    override fun getAllSessionsFlow(): Flow<List<SessionEntity>> {
        return kotlinx.coroutines.flow.flow {
            emit(getAllSessionsSync())
            updateNotifier.collect {
                emit(getAllSessionsSync())
            }
        }
    }

    override suspend fun getAllSessionsSync(): List<SessionEntity> = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val cursor = db.query(
            FocusLockDatabaseHelper.TABLE_NAME,
            null,
            null,
            null,
            null,
            null,
            "${FocusLockDatabaseHelper.COL_START_TIMESTAMP} DESC"
        )
        val list = mutableListOf<SessionEntity>()
        cursor.use {
            while (it.moveToNext()) {
                list.add(parseSession(it))
            }
        }
        list
    }

    override suspend fun updateSessionStatus(id: String, status: SessionStatus) = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(FocusLockDatabaseHelper.COL_STATUS, converters.fromSessionStatus(status))
        }
        db.update(
            FocusLockDatabaseHelper.TABLE_NAME,
            values,
            "${FocusLockDatabaseHelper.COL_ID} = ?",
            arrayOf(id)
        )
        notifyChanged()
    }

    override suspend fun markExpiredSessionsCompleted(currentTime: Long): Int = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        val values = ContentValues().apply {
            put(FocusLockDatabaseHelper.COL_STATUS, converters.fromSessionStatus(SessionStatus.COMPLETED))
        }
        val count = db.update(
            FocusLockDatabaseHelper.TABLE_NAME,
            values,
            "${FocusLockDatabaseHelper.COL_STATUS} = ? AND ${FocusLockDatabaseHelper.COL_EXPIRY_TIMESTAMP} <= ?",
            arrayOf("ACTIVE", currentTime.toString())
        )
        if (count > 0) {
            notifyChanged()
        }
        count
    }

    override suspend fun clearAll() = withContext(Dispatchers.IO) {
        val db = dbHelper.writableDatabase
        db.delete(FocusLockDatabaseHelper.TABLE_NAME, null, null)
        notifyChanged()
    }

    private fun parseSession(cursor: Cursor): SessionEntity {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(FocusLockDatabaseHelper.COL_ID))
        val startTimestamp = cursor.getLong(cursor.getColumnIndexOrThrow(FocusLockDatabaseHelper.COL_START_TIMESTAMP))
        val expiryTimestamp = cursor.getLong(cursor.getColumnIndexOrThrow(FocusLockDatabaseHelper.COL_EXPIRY_TIMESTAMP))
        val selectedPackagesRaw = cursor.getString(cursor.getColumnIndexOrThrow(FocusLockDatabaseHelper.COL_SELECTED_PACKAGES))
        val statusRaw = cursor.getString(cursor.getColumnIndexOrThrow(FocusLockDatabaseHelper.COL_STATUS))
        val durationMinutes = cursor.getInt(cursor.getColumnIndexOrThrow(FocusLockDatabaseHelper.COL_DURATION_MINUTES))
        val lockModeIndex = cursor.getColumnIndex(FocusLockDatabaseHelper.COL_LOCK_MODE)
        val lockMode = if (lockModeIndex != -1 && !cursor.isNull(lockModeIndex)) {
            try {
                LockMode.valueOf(cursor.getString(lockModeIndex))
            } catch (e: Exception) {
                LockMode.SOFT_LOCK
            }
        } else {
            LockMode.SOFT_LOCK
        }
        val createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(FocusLockDatabaseHelper.COL_CREATED_AT))

        return SessionEntity(
            id = id,
            startTimestamp = startTimestamp,
            expiryTimestamp = expiryTimestamp,
            selectedPackages = converters.toPackageList(selectedPackagesRaw),
            status = converters.toSessionStatus(statusRaw),
            durationMinutes = durationMinutes,
            lockMode = lockMode,
            createdAt = createdAt
        )
    }
}

