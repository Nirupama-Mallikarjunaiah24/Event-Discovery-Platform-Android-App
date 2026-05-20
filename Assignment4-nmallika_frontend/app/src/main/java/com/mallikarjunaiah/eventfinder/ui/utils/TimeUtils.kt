package com.mallikarjunaiah.eventfinder.ui.utils

fun timeAgo(timestamp: Long): String {
    val seconds = (System.currentTimeMillis() - timestamp) / 1000

    return when {
        seconds < 60 -> "$seconds seconds ago"
        seconds < 3600 -> "${seconds / 60} minutes ago"
        seconds < 86400 -> "${seconds / 3600} hours ago"
        else -> "${seconds / 86400} days ago"
    }
}
