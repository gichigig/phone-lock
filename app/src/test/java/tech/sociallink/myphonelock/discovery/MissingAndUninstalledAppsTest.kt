package tech.sociallink.myphonelock.discovery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MissingAndUninstalledAppsTest {

    private val selfPkg = "tech.sociallink.myphonelock"

    @Test
    fun testAppUninstalledDuringSessionLifecycle() {
        // App was originally permitted, but is now uninstalled (isPackageInstalled returns false)
        val installed = setOf("com.google.android.dialer") // Calculator is no longer installed
        val launchable = setOf("com.google.android.dialer")

        val checker = FakePackageChecker(installed, launchable)
        val validator = AllowlistValidator(checker)

        val previouslySavedPackages = listOf("com.google.android.dialer", "com.google.android.calculator")
        val result = validator.validate(previouslySavedPackages, selfPkg)

        assertEquals(1, result.validPackages.size)
        assertTrue(result.validPackages.contains("com.google.android.dialer"))
        assertFalse(result.validPackages.contains("com.google.android.calculator"))

        assertEquals(1, result.discardedPackages.size)
        assertTrue(result.discardedPackages.contains("com.google.android.calculator"))

        // Final allowlist contains valid packages + host application
        assertEquals(2, result.finalLockTaskAllowlist.size)
        assertTrue(result.finalLockTaskAllowlist.contains("com.google.android.dialer"))
        assertTrue(result.finalLockTaskAllowlist.contains(selfPkg))
    }

    @Test
    fun testAppDisabledOrNoLaunchableActivity() {
        // App is installed as a background service without a launcher activity
        val installed = setOf("com.example.background.service")
        val launchable = emptySet<String>()

        val checker = FakePackageChecker(installed, launchable)
        val validator = AllowlistValidator(checker)

        val result = validator.validate(listOf("com.example.background.service"), selfPkg)

        assertTrue(result.validPackages.isEmpty())
        assertEquals(1, result.discardedPackages.size)
        assertEquals(listOf(selfPkg), result.finalLockTaskAllowlist)
    }
}

