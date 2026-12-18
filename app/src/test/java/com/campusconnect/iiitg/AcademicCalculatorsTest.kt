package com.campusconnect.iiitg

import com.campusconnect.iiitg.domain.AcademicCalculators
import org.junit.Assert.assertEquals
import org.junit.Test

class AcademicCalculatorsTest {

    @Test
    fun classesNeededFor75_belowThreshold_returnsNeededCount() {
        assertEquals(14, AcademicCalculators.classesNeededFor75(attended = 10, total = 18))
    }

    @Test
    fun classesNeededFor75_atOrAboveThreshold_returnsZero() {
        assertEquals(0, AcademicCalculators.classesNeededFor75(attended = 15, total = 20))
        assertEquals(0, AcademicCalculators.classesNeededFor75(attended = 16, total = 20))
        assertEquals(0, AcademicCalculators.classesNeededFor75(attended = 0, total = 0))
    }

    @Test
    fun calculateRequiredSpi_feasibleTarget_returnsFormattedSpi() {
        val msg = AcademicCalculators.calculateRequiredSpiMessage(
            currentCpiText = "8.0",
            creditsDoneText = "80",
            targetCpiText = "8.5",
            totalProgramCreditsText = "160"
        )
        assertEquals("You need an average of 9.00 SPI in remaining semesters.", msg)
    }

    @Test
    fun calculateRequiredSpi_impossibleTarget_returnsImpossibleMessage() {
        val msg = AcademicCalculators.calculateRequiredSpiMessage(
            currentCpiText = "6.0",
            creditsDoneText = "120",
            targetCpiText = "9.5",
            totalProgramCreditsText = "160"
        )
        assertEquals("Impossible Target (Need > 10 SPI)", msg)
    }

    @Test
    fun calculateRequiredSpi_allCreditsDone_returnsCompletedMessage() {
        val msg = AcademicCalculators.calculateRequiredSpiMessage(
            currentCpiText = "8.5",
            creditsDoneText = "160",
            targetCpiText = "9.0",
            totalProgramCreditsText = "160"
        )
        assertEquals("You have already completed the credits!", msg)
    }
}
