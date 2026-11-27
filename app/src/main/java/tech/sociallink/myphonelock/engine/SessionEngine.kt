package tech.sociallink.myphonelock.engine

import android.app.Activity
import android.content.Context
import android.util.Log
import tech.sociallink.myphonelock.data.model.FocusSession
import tech.sociallink.myphonelock.data.model.LockMode
import tech.sociallink.myphonelock.data.repository.SessionRepository
import tech.sociallink.myphonelock.discovery.AllowlistValidator
import tech.sociallink.myphonelock.dpc.DevicePolicyHelper
import tech.sociallink.myphonelock.dpc.LockTaskFeaturesConfig
import tech.sociallink.myphonelock.dpc.RestrictionEngine
import tech.sociallink.myphonelock.service.FocusLockService

/**
 * High-level coordinator managing the focus session lifecycle, persistence,
 * restrictions (Standard Soft Lock or Hardware Kiosk), system alarms, and foreground services.
 */
class SessionEngine(
    private val context: Context,
    private val sessionRepository: SessionRepository,
    private val devicePolicyHelper: DevicePolicyHelper,
    private val restrictionEngine: RestrictionEngine,
    private val allowlistValidator: AllowlistValidator,
    private val alarmScheduler: SessionAlarmScheduler = SessionAlarmScheduler(context)
) {

    companion object {
        private const val TAG = "SessionEngine"
    }

    /**
     * Starts a new focus session:
     * 1. Validates prerequisites (Device Owner for Hardware Kiosk; none for Soft Lock).
     * 2. Validates and filters selected applications.
     * 3. Saves the session with chosen LockMode to persistent SQLite.
     * 4. Applies restrictions: DPC kiosk for Hardware Kiosk; App Pinning for Soft Lock.
     * 5. Schedules an exact system alarm for absolute expiry.
     * 6. Starts the foreground countdown service with ongoing notification and interceptor.
     */
    suspend fun startSession(
        activity: Activity,
        durationMinutes: Int,
        requestedPackages: List<String>,
        featuresConfig: LockTaskFeaturesConfig = LockTaskFeaturesConfig(),
        lockMode: LockMode = LockMode.SOFT_LOCK
    ): Result<FocusSession> {
        Log.i(TAG, "Starting session: duration=$durationMinutes mins, packages=${requestedPackages.size}, mode=$lockMode")

        // 1. Validate Device Owner status if Hardware Kiosk mode selected
        if (lockMode == LockMode.HARDWARE_KIOSK) {
            if (!devicePolicyHelper.isDeviceOwner()) {
                val error = "Device Owner privileges are required to start a Hardware Kiosk session."
                Log.e(TAG, error)
                return Result.failure(IllegalStateException(error))
            }
        }

        // 2. Validate selected packages
        val validation = allowlistValidator.validate(requestedPackages, context.packageName)
        Log.i(TAG, "Validated packages: ${validation.validPackages.size} valid, ${validation.discardedPackages.size} discarded")

        // 3. Save session to database
        val session = sessionRepository.createAndSaveSession(
            durationMinutes = durationMinutes,
            selectedPackages = validation.validPackages,
            lockMode = lockMode
        )

        // 4. Apply restrictions based on mode
        if (lockMode == LockMode.HARDWARE_KIOSK) {
            val restrictionResult = restrictionEngine.applyRestrictions(
                activity = activity,
                allowedPackages = validation.validPackages,
                featuresConfig = featuresConfig
            )

            if (restrictionResult.isFailure) {
                val exception = restrictionResult.exceptionOrNull() ?: Exception("Failed to apply restrictions")
                Log.e(TAG, "Restriction application failed. Cancelling session.", exception)
                sessionRepository.cancelSession(session.id)
                return Result.failure(exception)
            }
        } else {
            // Standard Soft Lock: Call standard Android Screen Pinning
            try {
                activity.startLockTask()
                Log.i(TAG, "Standard screen pinning engaged via startLockTask()")
            } catch (e: Exception) {
                Log.w(TAG, "Standard screen pinning startLockTask could not be engaged: ${e.message}")
            }
        }

        // 5. Schedule exact expiry alarm
        alarmScheduler.scheduleExpiry(session.id, session.expiryTimestamp)

        // 6. Start foreground notification service
        FocusLockService.start(
            context = context,
            expiryTimestamp = session.expiryTimestamp,
            allowedAppsCount = validation.validPackages.size,
            lockMode = lockMode,
            allowedPackages = validation.validPackages
        )

        Log.i(TAG, "Focus session started successfully: ${session.id} ($lockMode)")
        return Result.success(session)
    }

    /**
     * Safely ends the active focus session:
     * 1. Stops foreground service and interceptor.
     * 2. Cancels scheduled expiry alarm.
     * 3. Lifts restrictions (clears DPC policies or stops screen pinning).
     * 4. Marks the session completed in database.
     */
    suspend fun endSession(sessionId: String, activity: Activity? = null): Result<Unit> {
        Log.i(TAG, "Ending session: $sessionId")

        val activeSession = sessionRepository.getActiveSessionSync()

        // 1. Stop service
        FocusLockService.stop(context)

        // 2. Cancel alarm
        alarmScheduler.cancelExpiry()

        // 3. Lift restrictions
        if (activeSession?.lockMode == LockMode.HARDWARE_KIOSK) {
            restrictionEngine.removeRestrictions(activity)
        } else {
            if (activity != null) {
                try {
                    activity.stopLockTask()
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to stop lock task", e)
                }
            }
        }

        // 4. Mark completed
        sessionRepository.completeSession(sessionId)

        Log.i(TAG, "Session ended successfully: $sessionId")
        return Result.success(Unit)
    }

    /**
     * Reconciles the current session state during app launch or activity resume.
     * If an active session expired while away, it ends it.
     * If an active session is still running, ensures lock state is maintained.
     */
    suspend fun reconcileSession(activity: Activity? = null): FocusSession? {
        val activeSession = sessionRepository.getActiveSessionSync() ?: return null

        if (activeSession.isExpired) {
            Log.i(TAG, "Active session ${activeSession.id} has expired. Finalizing...")
            endSession(activeSession.id, activity)
            return null
        }

        // Session is still active: ensure restrictions are engaged
        if (activity != null) {
            if (activeSession.lockMode == LockMode.HARDWARE_KIOSK) {
                if (!restrictionEngine.isLockTaskActive() && devicePolicyHelper.isDeviceOwner()) {
                    Log.i(TAG, "Re-engaging Lock Task Mode for ongoing kiosk session: ${activeSession.id}")
                    restrictionEngine.applyRestrictions(
                        activity = activity,
                        allowedPackages = activeSession.selectedPackages
                    )
                }
            } else {
                try {
                    activity.startLockTask()
                } catch (_: Exception) {}
            }
        }

        return activeSession
    }
}
