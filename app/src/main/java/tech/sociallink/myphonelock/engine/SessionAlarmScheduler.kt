package tech.sociallink.myphonelock.engine

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import tech.sociallink.myphonelock.receiver.SessionExpiryReceiver

/**
 * Handles scheduling persistent system alarms for session expiry using AlarmManager.
 */
class SessionAlarmScheduler(private val context: Context) {

    companion object {
        private const val TAG = "SessionAlarmScheduler"
        const val ACTION_SESSION_EXPIRED = "tech.sociallink.myphonelock.ACTION_SESSION_EXPIRED"
        const val EXTRA_SESSION_ID = "extra_session_id"
        private const val REQUEST_CODE_EXPIRED = 1001
    }

    private val alarmManager: AlarmManager by lazy {
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }

    fun scheduleExpiry(sessionId: String, expiryTimestamp: Long) {
        val intent = Intent(context, SessionExpiryReceiver::class.java).apply {
            action = ACTION_SESSION_EXPIRED
            putExtra(EXTRA_SESSION_ID, sessionId)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_EXPIRED,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        Log.i(TAG, "Scheduling session expiry alarm for session $sessionId at $expiryTimestamp (in ${(expiryTimestamp - System.currentTimeMillis()) / 1000}s)")

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Use setAlarmClock for highest reliability or setExactAndAllowWhileIdle
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    expiryTimestamp,
                    pendingIntent
                )
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    expiryTimestamp,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while scheduling exact alarm. Falling back to inexact alarm.", e)
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                expiryTimestamp,
                pendingIntent
            )
        }
    }

    fun cancelExpiry() {
        val intent = Intent(context, SessionExpiryReceiver::class.java).apply {
            action = ACTION_SESSION_EXPIRED
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_EXPIRED,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.i(TAG, "Session expiry alarm cancelled")
        }
    }
}

