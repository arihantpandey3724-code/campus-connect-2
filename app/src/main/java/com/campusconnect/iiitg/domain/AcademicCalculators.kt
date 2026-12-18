package com.campusconnect.iiitg.domain

import java.util.Locale
import kotlin.math.ceil

object AcademicCalculators {

    fun calculateRequiredSpiMessage(
        currentCpiText: String,
        creditsDoneText: String,
        targetCpiText: String,
        totalProgramCreditsText: String
    ): String {
        val cur = currentCpiText.toDoubleOrNull() ?: 0.0
        val done = creditsDoneText.toDoubleOrNull() ?: 0.0
        val target = targetCpiText.toDoubleOrNull() ?: 0.0
        val totalCredits = totalProgramCreditsText.toDoubleOrNull() ?: 160.0
        val remaining = totalCredits - done

        if (remaining <= 0) {
            return "You have already completed the credits!"
        }
        val neededSpi = ((target * totalCredits) - (cur * done)) / remaining
        return if (neededSpi > 10.0) {
            "Impossible Target (Need > 10 SPI)"
        } else {
            "You need an average of ${String.format(Locale.US, "%.2f", neededSpi)} SPI in remaining semesters."
        }
    }

    fun classesNeededFor75(attended: Int, total: Int): Int {
        if (total <= 0) return 0
        val percentage = attended.toFloat() / total.toFloat()
        return if (percentage < 0.75f) {
            ceil((0.75 * total - attended) / 0.25).toInt()
        } else {
            0
        }
    }
}
