package tech.sociallink.myphonelock.dpc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeDevicePolicyHelper(
    var isDeviceOwnerResult: Boolean = false,
    var isLockTaskActiveResult: Boolean = false
) {
    var setLockTaskPackagesCalledWith: List<String>? = null
    var clearLockTaskPackagesCalled: Boolean = false

    fun isDeviceOwner(): Boolean = isDeviceOwnerResult
    fun isLockTaskActive(): Boolean = isLockTaskActiveResult

    fun setLockTaskPackages(packages: List<String>): Boolean {
        if (!isDeviceOwnerResult) return false
        setLockTaskPackagesCalledWith = packages
        return true
    }

    fun clearLockTaskPackages(): Boolean {
        if (!isDeviceOwnerResult) return false
        clearLockTaskPackagesCalled = true
        return true
    }
}

class DeviceOwnerDetectionAndPrivilegeTest {

    @Test
    fun testUnprovisionedDeviceFailsPrivilegedOperations() {
        val helper = FakeDevicePolicyHelper(isDeviceOwnerResult = false)

        assertFalse("Device Owner must be reported as false when not provisioned", helper.isDeviceOwner())

        val success = helper.setLockTaskPackages(listOf("com.android.dialer"))
        assertFalse("Privileged setLockTaskPackages must fail when not Device Owner", success)
        assertTrue("No packages should be set when unprovisioned", helper.setLockTaskPackagesCalledWith == null)
    }

    @Test
    fun testProvisionedDeviceSucceedsPrivilegedOperations() {
        val helper = FakeDevicePolicyHelper(isDeviceOwnerResult = true)

        assertTrue(helper.isDeviceOwner())

        val packages = listOf("com.google.android.dialer", "com.google.android.calculator")
        val success = helper.setLockTaskPackages(packages)

        assertTrue(success)
        assertTrue(helper.setLockTaskPackagesCalledWith == packages)
    }

    @Test
    fun testClearPackagesFailsWhenNotDeviceOwner() {
        val helper = FakeDevicePolicyHelper(isDeviceOwnerResult = false)
        val success = helper.clearLockTaskPackages()
        assertFalse(success)
        assertFalse(helper.clearLockTaskPackagesCalled)
    }
}

