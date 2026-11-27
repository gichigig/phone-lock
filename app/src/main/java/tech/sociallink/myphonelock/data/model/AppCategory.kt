package tech.sociallink.myphonelock.data.model

/**
 * Functional categories for applications, with particular emphasis on essential utilities.
 */
enum class AppCategory(val displayName: String) {
    PHONE("Phone"),
    MESSAGES("Messages"),
    CLOCK("Clock & Alarms"),
    CALENDAR("Calendar"),
    CONTACTS("Contacts"),
    CALCULATOR("Calculator"),
    OTHER("Applications")
}

