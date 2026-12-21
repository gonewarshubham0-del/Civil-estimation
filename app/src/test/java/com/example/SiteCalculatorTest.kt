package com.example

import com.example.data.LocalEngineeringAdvisoryRepository
import com.example.domain.SiteCalculator
import com.example.model.AdvisoryResult
import com.example.model.DrainProximity
import com.example.model.FloodRiskLevel
import com.example.model.PlotSurveyInput
import com.example.model.SoilType
import org.junit.Assert.assertEquals
import org.junit.Test

class SiteCalculatorTest {

    @Test
    fun defaultSamplePlotMatchesExactDesignMetrics() {
        val input = PlotSurveyInput(
            lengthFt = 60.0,
            widthFt = 40.0,
            depthBelowRoadFt = 2.5,
            murumRatePerBrass = 4500.0,
            soilType = SoilType.BLACK_COTTON,
            nearbyDrain = DrainProximity.WITHIN_200M,
        )
        val advisory = AdvisoryResult(
            sourceLabel = "SAMPLE RULES",
            bullets = LocalEngineeringAdvisoryRepository().buildRulesChecklist(
                soil = input.soilType,
                depth = input.depthBelowRoadFt,
                drain = input.nearbyDrain,
                brass = 69.0,
            ),
        )
        val report = SiteCalculator.calculateReport(input, advisory)

        assertEquals(2400.0, report.areaSqFt, 0.001)
        assertEquals(6000.0, report.looseVolumeCuFt, 0.001)
        assertEquals(6900.0, report.compactedVolumeCuFt, 0.001)
        assertEquals(69.0, report.requiredFillBrass, 0.001)
        assertEquals(195.39, report.requiredFillCubicMeters, 0.01)
        assertEquals(310500.0, report.estimatedCostInr, 0.01)
        assertEquals(279450.0, report.costLowInr, 0.01)
        assertEquals(341550.0, report.costHighInr, 0.01)
        assertEquals(FloodRiskLevel.HIGH, report.floodRisk.level)
        assertEquals("₹3,10,500", SiteCalculator.formatIndianCurrency(report.estimatedCostInr))
    }

    @Test
    fun lowAndMediumRiskThresholdsEvaluateCorrectly() {
        val lowRisk = SiteCalculator.evaluateFloodRisk(
            depth = 0.3,
            drain = DrainProximity.WITHIN_50M,
            soil = SoilType.RED_LATERITE,
        )
        assertEquals(FloodRiskLevel.LOW, lowRisk.level)

        val mediumRisk = SiteCalculator.evaluateFloodRisk(
            depth = 1.2,
            drain = DrainProximity.WITHIN_200M,
            soil = SoilType.RED_LATERITE,
        )
        assertEquals(FloodRiskLevel.MEDIUM, mediumRisk.level)

        val highRiskNoDrain = SiteCalculator.evaluateFloodRisk(
            depth = 1.0,
            drain = DrainProximity.NONE,
            soil = SoilType.ROCKY,
        )
        assertEquals(FloodRiskLevel.HIGH, highRiskNoDrain.level)
    }

    @Test
    fun indianCurrencyFormattingHandlesSmallAndLargeValues() {
        assertEquals("₹0", SiteCalculator.formatIndianCurrency(0.0))
        assertEquals("₹950", SiteCalculator.formatIndianCurrency(950.0))
        assertEquals("₹4,500", SiteCalculator.formatIndianCurrency(4500.0))
        assertEquals("₹3,10,500", SiteCalculator.formatIndianCurrency(310500.0))
        assertEquals("₹12,34,567", SiteCalculator.formatIndianCurrency(1234567.0))
    }
}
