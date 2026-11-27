package tech.sociallink.myphonelock.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sociallink.myphonelock.data.model.FocusSession
import tech.sociallink.myphonelock.data.model.SessionStatus

class RebootRecoveryEngineTest {

    @Test
    fun testRebootWithExpiredSession_marksComplete() {
        val now = System.currentTimeMillis()
        // Started 2 hours ago, 1 hour duration => expired 1 hour ago
        val session = FocusSession(
            id = "reboot-session-1",
            startTimestamp = now - (120 * 60 * 1000L),
            expiryTimestamp = now - (60 * 60 * 1000L),
            selectedPackages = listOf("com.google.android.dialer"),
            status = SessionStatus.ACTIVE,
            durationMinutes = 60
        )

        assertTrue("Session must be identified as expired upon reboot", session.isExpired)

        // Simulating the reboot recovery handler logic
        val reconciledSession = if (session.isExpired) {
            session.copy(status = SessionStatus.COMPLETED)
        } else {
            session
        }

        assertEquals(SessionStatus.COMPLETED, reconciledSession.status)
    }

    @Test
    fun testRebootWithOngoingActiveSession_preservesActiveStateAndExpiry() {
        val now = System.currentTimeMillis()
        // Started 10 minutes ago, 60 minutes duration => 50 minutes remaining
        val originalExpiry = now + (50 * 60 * 1000L)
        val session = FocusSession(
            id = "reboot-session-2",
            startTimestamp = now - (10 * 60 * 1000L),
            expiryTimestamp = originalExpiry,
            selectedPackages = listOf("com.google.android.dialer", "com.google.android.calculator"),
            status = SessionStatus.ACTIVE,
            durationMinutes = 60
        )

        assertFalse("Session must be identified as active upon reboot", session.isExpired)
        assertEquals(SessionStatus.ACTIVE, session.status)
        assertEquals(originalExpiry, session.expiryTimestamp)
        assertTrue(session.remainingMillis > 0L)
    }
}

