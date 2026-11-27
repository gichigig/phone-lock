package tech.sociallink.myphonelock

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import tech.sociallink.myphonelock.data.local.FocusLockDatabase
import tech.sociallink.myphonelock.data.local.UserPreferencesRepository
import tech.sociallink.myphonelock.data.repository.SessionRepository
import tech.sociallink.myphonelock.discovery.AllowlistValidator
import tech.sociallink.myphonelock.discovery.AppDiscoveryRepository
import tech.sociallink.myphonelock.dpc.DevicePolicyHelper
import tech.sociallink.myphonelock.dpc.RestrictionEngine
import tech.sociallink.myphonelock.engine.SessionAlarmScheduler
import tech.sociallink.myphonelock.engine.SessionEngine

/**
 * Application class for Android Focus Lock.
 * Initializes notification channels and provides dependency singletons.
 */
class FocusLockApplication : Application() {

    companion object {
        const val FOCUS_NOTIFICATION_CHANNEL_ID = "focus_lock_session_channel"
        const val FOCUS_NOTIFICATION_CHANNEL_NAME = "Active Focus Session"
        lateinit var instance: FocusLockApplication
            private set
    }

    val database: FocusLockDatabase by lazy {
        FocusLockDatabase.getInstance(this)
    }

    val sessionRepository: SessionRepository by lazy {
        SessionRepository(database.sessionDao())
    }

    val preferencesRepository: UserPreferencesRepository by lazy {
        UserPreferencesRepository(this)
    }

    val devicePolicyHelper: DevicePolicyHelper by lazy {
        DevicePolicyHelper(this)
    }

    val restrictionEngine: RestrictionEngine by lazy {
        RestrictionEngine(this, devicePolicyHelper)
    }

    val appDiscoveryRepository: AppDiscoveryRepository by lazy {
        AppDiscoveryRepository(this)
    }

    val allowlistValidator: AllowlistValidator by lazy {
        AllowlistValidator.create(this)
    }

    val alarmScheduler: SessionAlarmScheduler by lazy {
        SessionAlarmScheduler(this)
    }

    val sessionEngine: SessionEngine by lazy {
        SessionEngine(
            context = this,
            sessionRepository = sessionRepository,
            devicePolicyHelper = devicePolicyHelper,
            restrictionEngine = restrictionEngine,
            allowlistValidator = allowlistValidator,
            alarmScheduler = alarmScheduler
        )
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                FOCUS_NOTIFICATION_CHANNEL_ID,
                FOCUS_NOTIFICATION_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows remaining time and status for ongoing focus sessions"
                setShowBadge(false)
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager?.createNotificationChannel(channel)
        }
    }
}
