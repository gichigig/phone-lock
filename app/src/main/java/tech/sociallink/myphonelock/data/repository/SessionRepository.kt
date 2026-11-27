package tech.sociallink.myphonelock.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import tech.sociallink.myphonelock.data.local.dao.SessionDao
import tech.sociallink.myphonelock.data.local.entity.SessionEntity
import tech.sociallink.myphonelock.data.model.FocusSession
import tech.sociallink.myphonelock.data.model.LockMode
import tech.sociallink.myphonelock.data.model.SessionStatus
import java.util.UUID

class SessionRepository(private val sessionDao: SessionDao) {

    val activeSessionFlow: Flow<FocusSession?> = sessionDao.getActiveSessionFlow().map { entity ->
        entity?.toDomain()
    }

    val allSessionsFlow: Flow<List<FocusSession>> = sessionDao.getAllSessionsFlow().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getActiveSessionSync(): FocusSession? {
        return sessionDao.getActiveSessionSync()?.toDomain()
    }

    suspend fun getAllSessionsSync(): List<FocusSession> {
        return sessionDao.getAllSessionsSync().map { it.toDomain() }
    }

    suspend fun getSessionById(id: String): FocusSession? {
        return sessionDao.getSessionById(id)?.toDomain()
    }

    suspend fun createAndSaveSession(
        durationMinutes: Int,
        selectedPackages: List<String>,
        lockMode: LockMode = LockMode.SOFT_LOCK
    ): FocusSession {
        val now = System.currentTimeMillis()
        val expiry = now + (durationMinutes * 60 * 1000L)
        val session = FocusSession(
            id = UUID.randomUUID().toString(),
            startTimestamp = now,
            expiryTimestamp = expiry,
            selectedPackages = selectedPackages,
            status = SessionStatus.ACTIVE,
            durationMinutes = durationMinutes,
            lockMode = lockMode,
            createdAt = now
        )
        sessionDao.insertSession(SessionEntity.fromDomain(session))
        return session
    }

    suspend fun completeSession(sessionId: String) {
        sessionDao.updateSessionStatus(sessionId, SessionStatus.COMPLETED)
    }

    suspend fun cancelSession(sessionId: String) {
        sessionDao.updateSessionStatus(sessionId, SessionStatus.CANCELLED)
    }

    /**
     * Checks if any currently ACTIVE session has exceeded its expiry timestamp
     * and marks it as COMPLETED.
     */
    suspend fun reconcileExpiredSessions(): Boolean {
        val now = System.currentTimeMillis()
        val count = sessionDao.markExpiredSessionsCompleted(now)
        return count > 0
    }

    suspend fun clearHistory() {
        sessionDao.clearAll()
    }
}

