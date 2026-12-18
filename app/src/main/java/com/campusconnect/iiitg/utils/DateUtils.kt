package com.campusconnect.iiitg.utils

import java.util.Locale

fun formatIsoDate(year: Int, month: Int, day: Int): String =
    String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

fun matchesDisplayMonth(rawDate: String?, year: Int, month: Int): Boolean {
    if (rawDate.isNullOrBlank()) return false
    val paddedPrefix = String.format(Locale.US, "%04d-%02d-", year, month)
    val unpaddedPrefix = "$year-$month-"
    return rawDate.startsWith(paddedPrefix) || rawDate.startsWith(unpaddedPrefix)
}

fun matchesDate(rawDate: String?, year: Int, month: Int, day: Int): Boolean {
    if (rawDate.isNullOrBlank()) return false
    return rawDate == formatIsoDate(year, month, day) || rawDate == "$year-$month-$day"
}

fun getNationalHoliday(month: Int, day: Int): String? {
    return when ("$month-$day") {
        "1-26" -> "Republic Day"
        "8-15" -> "Independence Day"
        "10-2" -> "Gandhi Jayanti"
        "12-25" -> "Christmas"
        "1-1" -> "New Year's Day"
        "5-1" -> "Labour Day"
        "10-31" -> "Sardar Patel Jayanti"
        else -> null
    }
}
