package com.notebookplush.update

// Dismissing a prompt that came up by itself quiets all automatic update prompts for seven days, including
// newer releases. Checking by hand ends that week.
internal const val UpdateReminderDelayMillis = 7L * 24 * 60 * 60 * 1000

internal data class UpdateReminder(val dismissedAtMillis: Long = 0) {
    fun mayPrompt(now: Long): Boolean = dismissedAtMillis <= 0 ||
        (now >= dismissedAtMillis && now - dismissedAtMillis >= UpdateReminderDelayMillis)
}
