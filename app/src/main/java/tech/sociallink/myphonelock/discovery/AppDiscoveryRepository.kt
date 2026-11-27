package tech.sociallink.myphonelock.discovery

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.Telephony
import android.telecom.TelecomManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tech.sociallink.myphonelock.data.model.AppCategory
import tech.sociallink.myphonelock.data.model.AppInfo

/**
 * Discovers installed, launchable applications on the device.
 * Dynamically resolves essential categories (Phone, Messages, Clock, etc.)
 * without hardcoding manufacturer package names.
 */
class AppDiscoveryRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager

    suspend fun getInstalledApplications(): List<AppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(launcherIntent, 0)
        }

        val categoryMap = resolveEssentialCategoryPackages()
        val selfPackage = context.packageName

        val apps = mutableListOf<AppInfo>()
        val seenPackages = mutableSetOf<String>()

        for (resolveInfo in resolveInfos) {
            val pkgName = resolveInfo.activityInfo.packageName
            if (pkgName == selfPackage || seenPackages.contains(pkgName)) {
                continue
            }
            seenPackages.add(pkgName)

            val appName = try {
                resolveInfo.loadLabel(packageManager).toString()
            } catch (e: Exception) {
                pkgName
            }

            val icon = try {
                resolveInfo.loadIcon(packageManager)
            } catch (e: Exception) {
                null
            }

            val isSystem = (resolveInfo.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val category = categoryMap[pkgName] ?: detectCategoryFromKeywords(appName, pkgName)

            apps.add(
                AppInfo(
                    packageName = pkgName,
                    appName = appName,
                    icon = icon,
                    isSystemApp = isSystem,
                    isLaunchable = true,
                    category = category
                )
            )
        }

        // Sort alphabetically by app name
        apps.sortedBy { it.appName.lowercase() }
    }

    /**
     * Dynamically identifies package names for essential categories using system intents and managers.
     */
    private fun resolveEssentialCategoryPackages(): Map<String, AppCategory> {
        val map = mutableMapOf<String, AppCategory>()

        // 1. Phone / Dialer
        try {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
            telecom?.defaultDialerPackage?.let { map[it] = AppCategory.PHONE }

            val dialerIntent = Intent(Intent.ACTION_DIAL)
            queryPackagesForIntent(dialerIntent).forEach { map[it] = AppCategory.PHONE }
        } catch (_: Exception) {}

        // 2. Messages / SMS
        try {
            Telephony.Sms.getDefaultSmsPackage(context)?.let { map[it] = AppCategory.MESSAGES }

            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"))
            queryPackagesForIntent(smsIntent).forEach { map[it] = AppCategory.MESSAGES }
        } catch (_: Exception) {}

        // 3. Clock & Alarms
        try {
            val clockIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
            queryPackagesForIntent(clockIntent).forEach { map[it] = AppCategory.CLOCK }
        } catch (_: Exception) {}

        // 4. Calendar
        try {
            val calendarIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALENDAR)
            }
            queryPackagesForIntent(calendarIntent).forEach { map[it] = AppCategory.CALENDAR }
        } catch (_: Exception) {}

        // 5. Contacts
        try {
            val contactsIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CONTACTS)
            }
            queryPackagesForIntent(contactsIntent).forEach { map[it] = AppCategory.CONTACTS }
        } catch (_: Exception) {}

        // 6. Calculator
        try {
            val calcIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_CALCULATOR)
            }
            queryPackagesForIntent(calcIntent).forEach { map[it] = AppCategory.CALCULATOR }
        } catch (_: Exception) {}

        return map
    }

    private fun queryPackagesForIntent(intent: Intent): List<String> {
        val resolves = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
        }
        return resolves.map { it.activityInfo.packageName }
    }

    private fun detectCategoryFromKeywords(appName: String, pkgName: String): AppCategory {
        val lower = "${appName.lowercase()} ${pkgName.lowercase()}"
        return when {
            lower.contains("dialer") || lower.contains("phone") || lower.contains("call") -> AppCategory.PHONE
            lower.contains("message") || lower.contains("sms") || lower.contains("mms") -> AppCategory.MESSAGES
            lower.contains("clock") || lower.contains("alarm") || lower.contains("timer") -> AppCategory.CLOCK
            lower.contains("calendar") -> AppCategory.CALENDAR
            lower.contains("contact") || lower.contains("people") -> AppCategory.CONTACTS
            lower.contains("calculator") || lower.contains("calc") -> AppCategory.CALCULATOR
            else -> AppCategory.OTHER
        }
    }
}

