package tech.sociallink.myphonelock.dpc

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.util.Log

/**
 * RestrictionEngine manages the orchestration of applying and lifting
 * device restrictions using Android Enterprise Lock Task Mode.
 */
class RestrictionEngine(
    private val context: Context,
    private val devicePolicyHelper: DevicePolicyHelper = DevicePolicyHelper(context)
) {

    companion object {
        private const val TAG = "RestrictionEngine"
    }

    /**
     * Checks whether the device is capable of applying strict Lock Task kiosk restrictions.
     */
    fun canApplyRestrictions(): Boolean {
        return devicePolicyHelper.isDeviceOwner()
    }

    /**
     * Applies focus session restrictions:
     * 1. Validates Device Owner.
     * 2. Sets Lock Task allowlist with allowed apps + this app.
     * 3. Configures system features (system info, notifications, global actions).
     * 4. Enters Lock Task Mode on the provided foreground Activity.
     * 5. Verifies Lock Task Mode state.
     */
    fun applyRestrictions(
        activity: Activity,
        allowedPackages: List<String>,
        featuresConfig: LockTaskFeaturesConfig = LockTaskFeaturesConfig()
    ): Result<Unit> {
        Log.i(TAG, "Attempting to apply restrictions with ${allowedPackages.size} packages")

        // 1. Validate Device Owner status
        if (!devicePolicyHelper.isDeviceOwner()) {
            val errorMsg = "Application is not provisioned as Device Owner. Privileged restrictions cannot be applied."
            Log.e(TAG, errorMsg)
            return Result.failure(IllegalStateException(errorMsg))
        }

        // 2. Configure Lock Task allowlist
        val packagesSet = devicePolicyHelper.setLockTaskPackages(allowedPackages)
        if (!packagesSet) {
            val errorMsg = "Failed to configure Lock Task packages via DevicePolicyManager."
            Log.e(TAG, errorMsg)
            return Result.failure(SecurityException(errorMsg))
        }

        // 3. Configure Lock Task features
        devicePolicyHelper.setLockTaskFeatures(featuresConfig)

        // 4. Enter Lock Task Mode
        try {
            activity.startLockTask()
            Log.i(TAG, "activity.startLockTask() called successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start Lock Task", e)
            return Result.failure(e)
        }

        // 5. Verify that Lock Task mode was entered
        val state = devicePolicyHelper.getLockTaskModeState()
        if (state == ActivityManager.LOCK_TASK_MODE_NONE) {
            Log.w(TAG, "Lock task state is still NONE immediately after startLockTask. Will be verified asynchronously.")
        } else {
            Log.i(TAG, "Verified Lock Task state: $state")
        }

        return Result.success(Unit)
    }

    /**
     * Safely lifts restrictions upon session expiry or cancellation:
     * 1. Stops Lock Task mode on the activity.
     * 2. Clears temporary session packages from the allowlist.
     */
    fun removeRestrictions(activity: Activity? = null): Result<Unit> {
        Log.i(TAG, "Lifting restrictions and exiting Lock Task Mode")
        try {
            if (activity != null && devicePolicyHelper.isLockTaskActive()) {
                activity.stopLockTask()
                Log.i(TAG, "activity.stopLockTask() called")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception while stopping Lock Task", e)
        }

        // Clear temporary packages from allowlist
        devicePolicyHelper.clearLockTaskPackages()

        return Result.success(Unit)
    }

    /**
     * Checks if Lock Task Mode is currently active.
     */
    fun isLockTaskActive(): Boolean {
        return devicePolicyHelper.isLockTaskActive()
    }
}

