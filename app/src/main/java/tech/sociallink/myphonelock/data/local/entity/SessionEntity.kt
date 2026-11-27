package tech.sociallink.myphonelock.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import tech.sociallink.myphonelock.data.model.FocusSession
import tech.sociallink.myphonelock.data.model.LockMode
import tech.sociallink.myphonelock.data.model.SessionStatus

/**
 * Room persistence entity for Focus Sessions.
 */
@Entity(tableName = "focus_sessions")
data class SessionEntity(
    @PrimaryKey
    val id: String,
    val startTimestamp: Long,
    val expiryTimestamp: Long,
    val selectedPackages: List<String>,
    val status: SessionStatus,
    val durationMinutes: Int,
    val lockMode: LockMode = LockMode.SOFT_LOCK,
    val createdAt: Long
) {
    fun toDomain(): FocusSession {
        return FocusSession(
            id = id,
            startTimestamp = startTimestamp,
            expiryTimestamp = expiryTimestamp,
            selectedPackages = selectedPackages,
            status = status,
            durationMinutes = durationMinutes,
            lockMode = lockMode,
            createdAt = createdAt
        )
    }

    companion object {
        fun fromDomain(session: FocusSession): SessionEntity {
            return SessionEntity(
                id = session.id,
                startTimestamp = session.startTimestamp,
                expiryTimestamp = session.expiryTimestamp,
                selectedPackages = session.selectedPackages,
                status = session.status,
                durationMinutes = session.durationMinutes,
                lockMode = session.lockMode,
                createdAt = session.createdAt
            )
        }
    }
}

