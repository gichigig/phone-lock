package tech.sociallink.myphonelock.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.telecom.TelecomManager
import android.util.Log
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import tech.sociallink.myphonelock.FocusLockApplication
import tech.sociallink.myphonelock.data.model.LockMode
import java.util.Locale

/**
 * Persistent Foreground Service that maintains the active focus session notification,
 * broadcasts remaining time updates, and runs the foreground app interceptor for
 * Standard (Soft Lock) mode.
 */
class FocusLockService : Service() {

    companion object {
        private const val TAG = "FocusLockService"

        const val ACTION_START = "tech.sociallink.myphonelock.service.ACTION_START"
        const val ACTION_STOP = "tech.sociallink.myphonelock.service.ACTION_STOP"

        const val EXTRA_EXPIRY_TIME = "extra_expiry_time"
        const val EXTRA_ALLOWED_APPS_COUNT = "extra_allowed_apps_count"
        const val EXTRA_LOCK_MODE = "extra_lock_mode"
        const val EXTRA_ALLOWED_PACKAGES = "extra_allowed_packages"
        const val EXTRA_BLOCKED_APP = "extra_blocked_app"

        private const val NOTIFICATION_ID = 2001

        fun start(
            context: Context,
            expiryTimestamp: Long,
            allowedAppsCount: Int,
            lockMode: LockMode = LockMode.SOFT_LOCK,
            allowedPackages: List<String> = emptyList()
        ) {
            val intent = Intent(context, FocusLockService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_EXPIRY_TIME, expiryTimestamp)
                putExtra(EXTRA_ALLOWED_APPS_COUNT, allowedAppsCount)
                putExtra(EXTRA_LOCK_MODE, lockMode.name)
                putStringArrayListExtra(EXTRA_ALLOWED_PACKAGES, ArrayList(allowedPackages))
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FocusLockService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(Dispatchers.Main + Job())
    private var tickerJob: Job? = null
    private var interceptorJob: Job? = null

    private var expiryTimestamp: Long = 0L
    private var allowedAppsCount: Int = 0
    private var currentLockMode: LockMode = LockMode.SOFT_LOCK
    private var allowedPackagesList: List<String> = emptyList()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                expiryTimestamp = intent.getLongExtra(EXTRA_EXPIRY_TIME, System.currentTimeMillis())
                allowedAppsCount = intent.getIntExtra(EXTRA_ALLOWED_APPS_COUNT, 0)
                val modeName = intent.getStringExtra(EXTRA_LOCK_MODE)
                currentLockMode = if (modeName != null) {
                    try { LockMode.valueOf(modeName) } catch (_: Exception) { LockMode.SOFT_LOCK }
                } else {
                    LockMode.SOFT_LOCK
                }
                allowedPackagesList = intent.getStringArrayListExtra(EXTRA_ALLOWED_PACKAGES) ?: emptyList()

                startForegroundWithNotification()
                startTicker()

                if (currentLockMode == LockMode.SOFT_LOCK) {
                    startSoftLockInterceptor(allowedPackagesList.toSet())
                }
            }
            ACTION_STOP -> {
                stopTicker()
                stopSoftLockInterceptor()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                } else {
                    @Suppress("DEPRECATION")
                    stopForeground(true)
                }
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startForegroundWithNotification() {
        val notification = buildNotification(formatRemainingTime(expiryTimestamp - System.currentTimeMillis()))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                val remaining = expiryTimestamp - System.currentTimeMillis()
                if (remaining <= 0) {
                    val app = application as? FocusLockApplication
                    app?.let {
                        val activeSession = it.sessionRepository.getActiveSessionSync()
                        if (activeSession != null) {
                            it.sessionRepository.completeSession(activeSession.id)
                            if (activeSession.lockMode == LockMode.HARDWARE_KIOSK) {
                                it.restrictionEngine.removeRestrictions()
                            }
                        }
                    }
                    stopSelf()
                    break
                }
                updateNotification(formatRemainingTime(remaining))
                delay(1000L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    /**
     * Soft Lock Interceptor polling loop.
     * Continuously checks the current foreground application via UsageStatsManager.
     * If an unapproved application is detected, brings MainActivity back to the front.
     */
    private fun startSoftLockInterceptor(allowedPackages: Set<String>) {
        interceptorJob?.cancel()
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
        val telecomManager = getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        val defaultDialer = try {
            telecomManager?.defaultDialerPackage
        } catch (_: Exception) {
            null
        }

        val approvedPackages = HashSet<String>().apply {
            addAll(allowedPackages)
            add(packageName) // tech.sociallink.myphonelock
            add("com.android.systemui")
            if (!defaultDialer.isNullOrEmpty()) {
                add(defaultDialer)
            }
            // Essential dialer packages across common OEMs
            add("com.google.android.dialer")
            add("com.android.dialer")
            add("com.transsion.dialer")
            add("com.samsung.android.dialer")
        }

        interceptorJob = serviceScope.launch(Dispatchers.Default) {
            Log.i(TAG, "Soft Lock Interceptor started with ${approvedPackages.size} approved packages")
            while (isActive) {
                delay(750L)
                if (!isActive) break

                val foregroundPkg = getForegroundPackage(usageStatsManager)
                if (foregroundPkg != null && !approvedPackages.contains(foregroundPkg)) {
                    Log.w(TAG, "Soft Lock Intercept: Blocked unapproved app '$foregroundPkg'")

                    val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
                        addFlags(
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                        )
                        putExtra(EXTRA_BLOCKED_APP, foregroundPkg)
                    }
                    if (launchIntent != null) {
                        try {
                            startActivity(launchIntent)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to launch MainActivity to front", e)
                        }
                    }
                }
            }
        }
    }

    private fun stopSoftLockInterceptor() {
        interceptorJob?.cancel()
        interceptorJob = null
    }

    private fun getForegroundPackage(usageStatsManager: UsageStatsManager?): String? {
        if (usageStatsManager == null) return null
        val endTime = System.currentTimeMillis()
        val beginTime = endTime - 4000L
        try {
            val events = usageStatsManager.queryEvents(beginTime, endTime)
            var lastForegroundPackage: String? = null
            val event = UsageEvents.Event()
            while (events != null && events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                    lastForegroundPackage = event.packageName
                }
            }
            if (!lastForegroundPackage.isNullOrEmpty()) {
                return lastForegroundPackage
            }

            // Fallback: Check most recently used app in last 10 seconds
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_BEST,
                endTime - 10_000L,
                endTime
            )
            val mostRecent = stats?.maxByOrNull { it.lastTimeUsed }
            if (mostRecent != null && (endTime - mostRecent.lastTimeUsed) < 5000L) {
                return mostRecent.packageName
            }
        } catch (e: Exception) {
            Log.d(TAG, "Error querying foreground app: ${e.message}")
        }
        return null
    }

    private fun updateNotification(timeText: String) {
        val notification = buildNotification(timeText)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(remainingText: String): Notification {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val pendingIntent = if (launchIntent != null) {
            PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        } else null

        val modeLabel = if (currentLockMode == LockMode.HARDWARE_KIOSK) "Strict Kiosk" else "Standard Focus"

        return NotificationCompat.Builder(this, FocusLockApplication.FOCUS_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("$modeLabel Active: $remainingText")
            .setContentText("$allowedAppsCount approved application(s) accessible")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun formatRemainingTime(millis: Long): String {
        val totalSecs = (millis / 1000).coerceAtLeast(0)
        val hours = totalSecs / 3600
        val minutes = (totalSecs % 3600) / 60
        val seconds = totalSecs % 60
        return if (hours > 0) {
            String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopTicker()
        stopSoftLockInterceptor()
    }
}
