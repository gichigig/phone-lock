package tech.sociallink.myphonelock.data.model

import android.graphics.drawable.Drawable

/**
 * Representation of an installed application discovered on the device.
 */
data class AppInfo(
    val packageName: String,
    val appName: String,
    val icon: Drawable? = null,
    val isSystemApp: Boolean = false,
    val isLaunchable: Boolean = true,
    val category: AppCategory = AppCategory.OTHER,
    val isSelected: Boolean = false
)

