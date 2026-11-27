package tech.sociallink.myphonelock.discovery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakePackageChecker(
    private val installed: Set<String>,
    private val launchable: Set<String>
) : PackageChecker {
    override fun isPackageInstalled(packageName: String): Boolean = installed.contains(packageName)
    override fun hasLaunchableActivity(packageName: String): Boolean = launchable.contains(packageName)
}

class AllowlistValidatorTest {

    private val selfPkg = "tech.sociallink.myphonelock"

    @Test
    fun testValidAndDiscardedPackages() {
        val installed = setOf("com.google.android.dialer", "com.google.android.calculator", "com.ghost.package")
        val launchable = setOf("com.google.android.dialer", "com.google.android.calculator") // ghost package is not launchable

        val fakeChecker = FakePackageChecker(installed, launchable)
        val validator = AllowlistValidator(fakeChecker)

        val requested = listOf(
            "com.google.android.dialer",
            "com.google.android.calculator",
            "com.ghost.package", // not launchable
            "com.uninstalled.app" // not installed
        )

        val result = validator.validate(requested, selfPkg)

        // Valid packages
        assertEquals(2, result.validPackages.size)
        assertTrue(result.validPackages.contains("com.google.android.dialer"))
        assertTrue(result.validPackages.contains("com.google.android.calculator"))

        // Discarded packages
        assertEquals(2, result.discardedPackages.size)
        assertTrue(result.discardedPackages.contains("com.ghost.package"))
        assertTrue(result.discardedPackages.contains("com.uninstalled.app"))

        // Final allowlist must contain valid packages + host application
        assertEquals(3, result.finalLockTaskAllowlist.size)
        assertTrue(result.finalLockTaskAllowlist.contains(selfPkg))
        assertTrue(result.finalLockTaskAllowlist.contains("com.google.android.dialer"))
        assertTrue(result.finalLockTaskAllowlist.contains("com.google.android.calculator"))
    }

    @Test
    fun testSelfPackageHandledAutomatically() {
        val fakeChecker = FakePackageChecker(emptySet(), emptySet())
        val validator = AllowlistValidator(fakeChecker)

        val requested = listOf(selfPkg)
        val result = validator.validate(requested, selfPkg)

        assertTrue(result.validPackages.isEmpty())
        assertTrue(result.discardedPackages.isEmpty())
        assertEquals(listOf(selfPkg), result.finalLockTaskAllowlist)
    }

    @Test
    fun testEmptySelectionStillIncludesSelf() {
        val fakeChecker = FakePackageChecker(emptySet(), emptySet())
        val validator = AllowlistValidator(fakeChecker)

        val result = validator.validate(emptyList(), selfPkg)

        assertTrue(result.validPackages.isEmpty())
        assertTrue(result.discardedPackages.isEmpty())
        assertEquals(listOf(selfPkg), result.finalLockTaskAllowlist)
    }
}

