package tech.sociallink.myphonelock.data.model

/**
 * Operating restriction mode for focus sessions.
 */
enum class LockMode(val displayName: String, val subtitle: String) {
    /**
     * Standard focus lock mode: works on any device with personal accounts.
     * Uses UsageStats foreground detection and App Pinning to intercept unapproved apps.
     * Does NOT require ADB or Device Owner privileges.
     */
    SOFT_LOCK(
        displayName = "Standard Mode",
        subtitle = "Works with existing accounts. Blocks unapproved apps on launch."
    ),

    /**
     * Strict hardware kiosk mode: powered by Android Enterprise Device Owner.
     * Uncircumventable lock task pinning, blocks Settings and system navigation.
     * Requires Device Owner provisioning.
     */
    HARDWARE_KIOSK(
        displayName = "Strict Mode",
        subtitle = "Hardware kiosk pinning. Requires Device Owner provisioning."
    )
}

