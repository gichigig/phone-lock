package tech.sociallink.myphonelock.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import tech.sociallink.myphonelock.data.model.FocusSession
import tech.sociallink.myphonelock.data.model.SessionStatus

class SessionLifecycleAndStateTest {

    @Test
    fun testSessionTransitions_activeToCompleted() {
        val now = System.currentTimeMillis()
        val session = FocusSession(
            id = "sess-1",
            startTimestamp = now - 1800000L,
            expiryTimestamp = now,
            selectedPackages = listOf("com.google.android.dialer"),
            status = SessionStatus.ACTIVE,
            durationMinutes = 30
        )

        assertEquals(SessionStatus.ACTIVE, session.status)
        val completedSession = session.copy(status = SessionStatus.COMPLETED)
        assertEquals(SessionStatus.COMPLETED, completedSession.status)
    }

    @Test
    fun testSessionTransitions_activeToCancelled() {
        val now = System.currentTimeMillis()
        val session = FocusSession(
            id = "sess-2",
            startTimestamp = now,
            expiryTimestamp = now + 1800000L,
            selectedPackages = listOf("com.google.android.dialer"),
            status = SessionStatus.ACTIVE,
            durationMinutes = 30
        )

        val cancelledSession = session.copy(status = SessionStatus.CANCELLED)
        assertEquals(SessionStatus.CANCELLED, cancelledSession.status)
    }

    @Test
    fun testStatsCalculationFromSessionList() {
        val now = System.currentTimeMillis()
        val sessions = listOf(
            FocusSession("1", now, now + 1800000L, listOf(), SessionStatus.COMPLETED, 30),
            FocusSession("2", now, now + 3600000L, listOf(), SessionStatus.COMPLETED, 60),
            FocusSession("3", now, now + 1800000L, listOf(), SessionStatus.CANCELLED, 30),
            FocusSession("4", now, now + 1800000L, listOf(), SessionStatus.COMPLETED, 30)
        )

        val total = sessions.size
        val completed = sessions.count { it.status == SessionStatus.COMPLETED }
        val totalMinutes = sessions.filter { it.status == SessionStatus.COMPLETED }.sumOf { it.durationMinutes }
        val completionRate = ((completed.toDouble() / total.toDouble()) * 100).toInt()

        assertEquals(4, total)
        assertEquals(3, completed)
        assertEquals(120, totalMinutes)
        assertEquals(75, completionRate)
    }
}

