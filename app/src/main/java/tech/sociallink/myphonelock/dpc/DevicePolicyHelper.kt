package tech.sociallink.myphonelock.dpc

import android.app.ActivityManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.util.Log

/**
 * Helper class for interacting with Android Enterprise DevicePolicyManager and Lock Task APIs.
 */
class DevicePolicyHelper(private val context: Context) {

    companion object {
        private const val TAG = "DevicePolicyHelper"

        fun getAdminComponent(context: Context): ComponentName {
            return ComponentName(context, FocusDeviceAdminReceiver::class.java)
        }
    }

    private val devicePolicyManager: DevicePolicyManager by lazy {
        context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    }

    private val activityManager: ActivityManager by lazy {
        context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    }

    val adminComponent: ComponentName
        get() = getAdminComponent(context)

    /**
     * Checks if this application is provisioned as an active Device Owner.
     */
    fun isDeviceOwner(): Boolean {
        return try {
            devicePolicyManager.isDeviceOwnerApp(context.packageName)
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Device Owner status", e)
            false
        }
    }

    /**
     * Checks if this application is an active Device Administrator.
     */
    fun isAdminActive(): Boolean {
        return try {
            devicePolicyManager.isAdminActive(adminComponent)
        } catch (e: Exception) {
            Log.e(TAG, "Error checking admin status", e)
            false
        }
    }

    /**
     * Checks if a specific package is currently permitted to be pinned or run in Lock Task mode.
     */
    fun isLockTaskPermitted(packageName: String): Boolean {
        return try {
            devicePolicyManager.isLockTaskPermitted(packageName)
        } catch (e: Exception) {
            Log.e(TAG, "Error checking Lock Task permitted for $packageName", e)
            false
        }
    }

    /**
     * Returns the list of packages currently allowlisted for Lock Task mode.
     */
    fun getLockTaskPackages(): List<String> {
        if (!isDeviceOwner()) return emptyList()
        return try {
            devicePolicyManager.getLockTaskPackages(adminComponent)?.toList() ?: emptyList()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting Lock Task packages", e)
            emptyList()
        }
    }

    /**
     * Sets the packages allowed to enter Lock Task mode.
     * Always ensures that this app itself is present in the allowlist.
     */
    fun setLockTaskPackages(packages: List<String>): Boolean {
        if (!isDeviceOwner()) {
            Log.w(TAG, "Cannot set Lock Task packages: Not a Device Owner")
            return false
        }
        return try {
            val fullList = (packages + context.packageName).distinct().toTypedArray()
            devicePolicyManager.setLockTaskPackages(adminComponent, fullList)
            Log.i(TAG, "Lock Task packages updated: ${fullList.joinToString()}")
            true
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException setting Lock Task packages", e)
            false
        } catch (e: Exception) {
            Log.e(TAG, "Exception setting Lock Task packages", e)
            false
        }
    }

    /**
     * Clears all session-specific Lock Task packages, leaving only this app or none.
     */
    fun clearLockTaskPackages(): Boolean {
        if (!isDeviceOwner()) return false
        return try {
            devicePolicyManager.setLockTaskPackages(adminComponent, arrayOf(context.packageName))
            Log.i(TAG, "Lock Task packages cleared to self only")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing Lock Task packages", e)
            false
        }
    }

    /**
     * Configures permitted system features in Lock Task Mode (status bar, notifications, etc.).
     */
    fun setLockTaskFeatures(config: LockTaskFeaturesConfig): Boolean {
        if (!isDeviceOwner()) {
            Log.w(TAG, "Cannot set Lock Task features: Not a Device Owner")
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return try {
                val flags = config.toFeatureFlags()
                devicePolicyManager.setLockTaskFeatures(adminComponent, flags)
                Log.i(TAG, "Lock Task features configured with flags: $flags")
                true
            } catch (e: Exception) {
                Log.e(TAG, "Error setting Lock Task features", e)
                false
            }
        }
        return true
    }

    /**
     * Returns the current Lock Task state from ActivityManager.
     * 0 = LOCK_TASK_MODE_NONE
     * 1 = LOCK_TASK_MODE_LOCKED (whitelisted / DO)
     * 2 = LOCK_TASK_MODE_PINNED (standard screen pinning)
     */
    fun getLockTaskModeState(): Int {
        return activityManager.lockTaskModeState
    }

    /**
     * Checks if the device is currently locked in Lock Task Mode.
     */
    fun isLockTaskActive(): Boolean {
        return getLockTaskModeState() != ActivityManager.LOCK_TASK_MODE_NONE
    }
}

