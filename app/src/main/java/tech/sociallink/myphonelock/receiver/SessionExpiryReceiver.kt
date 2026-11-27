package tech.sociallink.myphonelock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import tech.sociallink.myphonelock.FocusLockApplication
import tech.sociallink.myphonelock.service.FocusLockService

/**
 * Handles AlarmManager triggers when a focus session expires.
 * Safely lifts Lock Task restrictions and marks the session completed.
 */
class SessionExpiryReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "SessionExpiryReceiver"
        const val ACTION_SESSION_COMPLETED_BROADCAST = "tech.sociallink.myphonelock.SESSION_COMPLETED"
    }

    override fun onReceive(context: Context, intent: Intent) {
        Log.i(TAG, "Session expiry intent received: ${intent.action}")

        val pendingResult = goAsync()
        val app = context.applicationContext as? FocusLockApplication

        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val activeSession = app.sessionRepository.getActiveSessionSync()
                if (activeSession != null) {
                    Log.i(TAG, "Expiring session: ${activeSession.id}")
                    // 1. Mark completed in persistence
                    app.sessionRepository.completeSession(activeSession.id)

                    // 2. Clear restriction engine allowlist
                    app.restrictionEngine.removeRestrictions()

                    // 3. Stop foreground notification service
                    FocusLockService.stop(context)

                    // 4. Broadcast completion to any active activity
                    val completionIntent = Intent(ACTION_SESSION_COMPLETED_BROADCAST).apply {
                        setPackage(context.packageName)
                    }
                    context.sendBroadcast(completionIntent)
                } else {
                    Log.w(TAG, "Expiry alarm fired but no ACTIVE session was found in database")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling session expiry", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

