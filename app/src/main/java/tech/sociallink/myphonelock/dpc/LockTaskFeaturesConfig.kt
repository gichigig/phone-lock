package tech.sociallink.myphonelock.dpc

import android.app.admin.DevicePolicyManager
import android.os.Build

/**
 * Configuration options for system features permitted during Lock Task Mode.
 */
data class LockTaskFeaturesConfig(
    val enableSystemInfo: Boolean = true,
    val enableNotifications: Boolean = false,
    val enableGlobalActions: Boolean = true,
    val enableHome: Boolean = false,
    val enableKeyguard: Boolean = false
) {
    fun toFeatureFlags(sdkInt: Int = Build.VERSION.SDK_INT): Int {
        if (sdkInt < Build.VERSION_CODES.P) {
            return 0
        }

        var flags = DevicePolicyManager.LOCK_TASK_FEATURE_NONE

        if (enableSystemInfo) {
            flags = flags or DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO
        }
        if (enableNotifications) {
            flags = flags or DevicePolicyManager.LOCK_TASK_FEATURE_NOTIFICATIONS
        }
        if (enableGlobalActions) {
            flags = flags or DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS
        }
        if (enableHome) {
            flags = flags or DevicePolicyManager.LOCK_TASK_FEATURE_HOME
        }
        if (enableKeyguard) {
            flags = flags or DevicePolicyManager.LOCK_TASK_FEATURE_KEYGUARD
        }

        return flags
    }
}
