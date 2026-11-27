package tech.sociallink.myphonelock.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import tech.sociallink.myphonelock.data.local.entity.SessionEntity
import tech.sociallink.myphonelock.data.model.SessionStatus

@Dao
interface SessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SessionEntity)

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Query("SELECT * FROM focus_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: String): SessionEntity?

    @Query("SELECT * FROM focus_sessions WHERE status = 'ACTIVE' ORDER BY startTimestamp DESC LIMIT 1")
    fun getActiveSessionFlow(): Flow<SessionEntity?>

    @Query("SELECT * FROM focus_sessions WHERE status = 'ACTIVE' ORDER BY startTimestamp DESC LIMIT 1")
    suspend fun getActiveSessionSync(): SessionEntity?

    @Query("SELECT * FROM focus_sessions ORDER BY startTimestamp DESC")
    fun getAllSessionsFlow(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY startTimestamp DESC")
    suspend fun getAllSessionsSync(): List<SessionEntity>

    @Query("UPDATE focus_sessions SET status = :status WHERE id = :id")
    suspend fun updateSessionStatus(id: String, status: SessionStatus)

    @Query("UPDATE focus_sessions SET status = 'COMPLETED' WHERE status = 'ACTIVE' AND expiryTimestamp <= :currentTime")
    suspend fun markExpiredSessionsCompleted(currentTime: Long): Int

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()
}

