package tech.sociallink.myphonelock.data.model

import java.util.UUID

/**
 * Domain model for a focus session.
 * Uses absolute timestamps to ensure resilience across reboots and process recreation.
 */
data class FocusSession(
    val id: String = UUID.randomUUID().toString(),
    val startTimestamp: Long = System.currentTimeMillis(),
    val expiryTimestamp: Long,
    val selectedPackages: List<String>,
    val status: SessionStatus = SessionStatus.ACTIVE,
    val durationMinutes: Int,
    val lockMode: LockMode = LockMode.SOFT_LOCK,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isExpired: Boolean
        get() = System.currentTimeMillis() >= expiryTimestamp

    val remainingMillis: Long
        get() = (expiryTimestamp - System.currentTimeMillis()).coerceAtLeast(0L)

    val elapsedMillis: Long
        get() = (System.currentTimeMillis() - startTimestamp).coerceAtLeast(0L)

    val progress: Float
        get() {
            val total = (expiryTimestamp - startTimestamp).coerceAtLeast(1L)
            val elapsed = (System.currentTimeMillis() - startTimestamp).coerceAtLeast(0L)
            return (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
}

