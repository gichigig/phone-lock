package tech.sociallink.myphonelock.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sociallink.myphonelock.data.model.FocusSession
import tech.sociallink.myphonelock.data.model.SessionStatus

class SessionReconciliationTest {

    @Test
    fun testSessionReconciliation_identifiesExpiredSession() {
        val now = System.currentTimeMillis()
        val expiredSession = FocusSession(
            id = "session-1",
            startTimestamp = now - 3600000L,
            expiryTimestamp = now - 60000L, // expired 1 minute ago
            selectedPackages = listOf("com.google.android.dialer"),
            status = SessionStatus.ACTIVE,
            durationMinutes = 60
        )

        assertTrue(expiredSession.isExpired)
        assertEquals(0L, expiredSession.remainingMillis)
    }

    @Test
    fun testSessionReconciliation_activeSessionStaysActive() {
        val now = System.currentTimeMillis()
        val activeSession = FocusSession(
            id = "session-2",
            startTimestamp = now - 600000L,
            expiryTimestamp = now + 1800000L, // 30 minutes remaining
            selectedPackages = listOf("com.google.android.dialer", "com.google.android.calculator"),
            status = SessionStatus.ACTIVE,
            durationMinutes = 40
        )

        assertFalse(activeSession.isExpired)
        assertTrue(activeSession.remainingMillis > 0L)
    }
}

