package tech.sociallink.myphonelock.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sociallink.myphonelock.data.model.FocusSession
import tech.sociallink.myphonelock.data.model.LockMode
import tech.sociallink.myphonelock.data.model.SessionStatus

class FocusSessionTest {

    @Test
    fun testSessionCalculations_activeSession() {
        val now = System.currentTimeMillis()
        val durationMinutes = 30
        val durationMs = durationMinutes * 60 * 1000L
        val expiry = now + durationMs

        val session = FocusSession(
            id = "test-session-1",
            startTimestamp = now,
            expiryTimestamp = expiry,
            selectedPackages = listOf("com.google.android.dialer", "com.google.android.calculator"),
            status = SessionStatus.ACTIVE,
            durationMinutes = durationMinutes,
            createdAt = now
        )

        assertFalse(session.isExpired)
        assertTrue(session.remainingMillis > 0L)
        assertTrue(session.remainingMillis <= durationMs)
        assertTrue(session.progress in 0.0f..1.0f)
    }

    @Test
    fun testSessionCalculations_expiredSession() {
        val now = System.currentTimeMillis()
        val start = now - (60 * 60 * 1000L) // 1 hour ago
        val expiry = now - (10 * 60 * 1000L) // expired 10 minutes ago

        val session = FocusSession(
            id = "test-session-2",
            startTimestamp = start,
            expiryTimestamp = expiry,
            selectedPackages = listOf("com.google.android.dialer"),
            status = SessionStatus.ACTIVE,
            durationMinutes = 50,
            createdAt = start
        )

        assertTrue(session.isExpired)
        assertEquals(0L, session.remainingMillis)
        assertEquals(1.0f, session.progress, 0.001f)
    }

    @Test
    fun testSession_defaultLockMode_isSoftLock() {
        val session = FocusSession(
            id = "sess-mode-1",
            startTimestamp = System.currentTimeMillis(),
            expiryTimestamp = System.currentTimeMillis() + 60000L,
            selectedPackages = emptyList(),
            status = SessionStatus.ACTIVE,
            durationMinutes = 1
        )
        assertEquals(LockMode.SOFT_LOCK, session.lockMode)
    }

    @Test
    fun testSession_customLockMode_hardwareKiosk() {
        val session = FocusSession(
            id = "sess-mode-2",
            startTimestamp = System.currentTimeMillis(),
            expiryTimestamp = System.currentTimeMillis() + 60000L,
            selectedPackages = emptyList(),
            status = SessionStatus.ACTIVE,
            durationMinutes = 1,
            lockMode = LockMode.HARDWARE_KIOSK
        )
        assertEquals(LockMode.HARDWARE_KIOSK, session.lockMode)
    }
}

