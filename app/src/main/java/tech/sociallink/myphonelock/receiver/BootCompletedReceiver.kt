package tech.sociallink.myphonelock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import tech.sociallink.myphonelock.FocusLockApplication
import tech.sociallink.myphonelock.engine.SessionAlarmScheduler
import tech.sociallink.myphonelock.service.FocusLockService

/**
 * Handles device reboot to restore or expire active focus sessions.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "BootCompletedReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            return
        }

        Log.i(TAG, "Device reboot detected (${intent.action}). Reconciling focus session...")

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
                    if (activeSession.isExpired) {
                        Log.i(TAG, "Active session ${activeSession.id} expired while device was powered off. Finalizing...")
                        app.sessionRepository.completeSession(activeSession.id)
                        app.restrictionEngine.removeRestrictions()
                    } else {
                        Log.i(TAG, "Active session ${activeSession.id} is still valid. Restoring restrictions...")
                        // Re-apply Lock Task package allowlist
                        app.devicePolicyHelper.setLockTaskPackages(activeSession.selectedPackages)

                        // Re-schedule exact expiry alarm
                        val scheduler = SessionAlarmScheduler(context)
                        scheduler.scheduleExpiry(activeSession.id, activeSession.expiryTimestamp)

                        // Restart foreground countdown service
                        FocusLockService.start(
                            context,
                            activeSession.expiryTimestamp,
                            activeSession.selectedPackages.size
                        )

                        // Launch application into foreground to re-enter lock task mode
                        val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
                        launchIntent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        if (launchIntent != null) {
                            context.startActivity(launchIntent)
                        }
                    }
                } else {
                    Log.i(TAG, "No active session found upon reboot.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error recovering session after reboot", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

