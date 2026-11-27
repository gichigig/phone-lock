package tech.sociallink.myphonelock.discovery

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log

interface PackageChecker {
    fun isPackageInstalled(packageName: String): Boolean
    fun hasLaunchableActivity(packageName: String): Boolean
}

class AndroidPackageChecker(private val packageManager: PackageManager) : PackageChecker {
    override fun isPackageInstalled(packageName: String): Boolean {
        return try {
            packageManager.getPackageInfo(packageName, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    override fun hasLaunchableActivity(packageName: String): Boolean {
        return packageManager.getLaunchIntentForPackage(packageName) != null
    }
}

data class ValidationResult(
    val validPackages: List<String>,
    val discardedPackages: List<String>,
    val finalLockTaskAllowlist: List<String>
)

/**
 * Validates selected applications before applying Lock Task restrictions.
 * Discards missing or non-launchable packages, and guarantees the host application is included.
 */
class AllowlistValidator(
    private val packageChecker: PackageChecker
) {
    companion object {
        private const val TAG = "AllowlistValidator"

        fun create(context: Context): AllowlistValidator {
            return AllowlistValidator(AndroidPackageChecker(context.packageManager))
        }
    }

    fun validate(
        requestedPackages: Collection<String>,
        selfPackageName: String
    ): ValidationResult {
        val valid = mutableListOf<String>()
        val discarded = mutableListOf<String>()

        for (pkg in requestedPackages) {
            if (pkg == selfPackageName) {
                // Self is always valid and handled in the final list
                continue
            }

            val installed = packageChecker.isPackageInstalled(pkg)
            val launchable = installed && packageChecker.hasLaunchableActivity(pkg)

            if (installed && launchable) {
                valid.add(pkg)
            } else {
                Log.w(TAG, "Discarded requested package: $pkg (installed=$installed, launchable=$launchable)")
                discarded.add(pkg)
            }
        }

        // Host application is ALWAYS included in the Lock Task allowlist
        val finalAllowlist = (valid + selfPackageName).distinct()

        return ValidationResult(
            validPackages = valid,
            discardedPackages = discarded,
            finalLockTaskAllowlist = finalAllowlist
        )
    }
}

