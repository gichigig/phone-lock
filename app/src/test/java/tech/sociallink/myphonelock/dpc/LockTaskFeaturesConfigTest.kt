package tech.sociallink.myphonelock.dpc

import android.app.admin.DevicePolicyManager
import android.os.Build
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LockTaskFeaturesConfigTest {

    @Test
    fun testDefaultFeatureFlags() {
        val config = LockTaskFeaturesConfig(
            enableSystemInfo = true,
            enableNotifications = false,
            enableGlobalActions = true,
            enableHome = false,
            enableKeyguard = false
        )

        val flags = config.toFeatureFlags(sdkInt = 28)

        // System info and Global actions should be set
        assertTrue((flags and DevicePolicyManager.LOCK_TASK_FEATURE_SYSTEM_INFO) != 0)
        assertTrue((flags and DevicePolicyManager.LOCK_TASK_FEATURE_GLOBAL_ACTIONS) != 0)
        // Notifications and home should not be set
        assertEquals(0, flags and DevicePolicyManager.LOCK_TASK_FEATURE_NOTIFICATIONS)
        assertEquals(0, flags and DevicePolicyManager.LOCK_TASK_FEATURE_HOME)
    }

    @Test
    fun testNotificationsEnabledFlag() {
        val config = LockTaskFeaturesConfig(
            enableSystemInfo = true,
            enableNotifications = true,
            enableGlobalActions = true
        )

        val flags = config.toFeatureFlags(sdkInt = 28)
        assertTrue((flags and DevicePolicyManager.LOCK_TASK_FEATURE_NOTIFICATIONS) != 0)
    }

    @Test
    fun testPreAndroidPReturnsZero() {
        val config = LockTaskFeaturesConfig(
            enableSystemInfo = true,
            enableNotifications = true
        )

        val flags = config.toFeatureFlags(sdkInt = 26) // Android O
        assertEquals(0, flags)
    }
}
