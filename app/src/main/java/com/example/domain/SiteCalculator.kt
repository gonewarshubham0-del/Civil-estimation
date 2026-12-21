package com.example.domain

import com.example.model.AdvisoryResult
import com.example.model.DrainProximity
import com.example.model.FloodRiskAssessment
import com.example.model.FloodRiskLevel
import com.example.model.PlotReport
import com.example.model.PlotSurveyInput
import com.example.model.SoilType
import com.example.model.WhiteLabelConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object SiteCalculator {
    private const val COMPACTION_ALLOWANCE_FACTOR = 1.15
    private const val CU_FT_PER_BRASS = 100.0
    private const val CU_FT_TO_CUBIC_METERS = 0.0283168

    fun calculateReport(
        input: PlotSurveyInput,
        advisory: AdvisoryResult,
        timestampMillis: Long = System.currentTimeMillis(),
    ): PlotReport {
        val length = input.lengthFt.coerceAtLeast(0.0)
        val width = input.widthFt.coerceAtLeast(0.0)
        val depth = input.depthBelowRoadFt.coerceAtLeast(0.0)
        val rate = input.murumRatePerBrass.coerceAtLeast(0.0)

        val area = length * width
        val looseVol = area * depth
        val compactedVol = looseVol * COMPACTION_ALLOWANCE_FACTOR
        val brass = ((compactedVol / CU_FT_PER_BRASS) * 100.0).roundToLong() / 100.0
        val cubicMeters = compactedVol * CU_FT_TO_CUBIC_METERS
        val cost = brass * rate
        val costLow = cost * 0.9
        val costHigh = cost * 1.1

        val risk = evaluateFloodRisk(depth = depth, drain = input.nearbyDrain, soil = input.soilType)
        val refId = "SS-${length.roundToLong()}x${width.roundToLong()}-${area.roundToLong()}"
        val dateLabel = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(timestampMillis))

        return PlotReport(
            input = input.copy(
                lengthFt = length,
                widthFt = width,
                depthBelowRoadFt = depth,
                murumRatePerBrass = rate,
            ),
            areaSqFt = area,
            looseVolumeCuFt = looseVol,
            compactedVolumeCuFt = compactedVol,
            requiredFillBrass = brass,
            requiredFillCubicMeters = cubicMeters,
            estimatedCostInr = cost,
            costLowInr = costLow,
            costHighInr = costHigh,
            floodRisk = risk,
            advisory = advisory,
            referenceId = refId,
            generatedDateLabel = dateLabel,
        )
    }

    fun evaluateFloodRisk(
        depth: Double,
        drain: DrainProximity,
        soil: SoilType,
    ): FloodRiskAssessment {
        val isHigh =
            depth > 2.0 ||
                (depth >= 1.0 && drain == DrainProximity.NONE) ||
                (soil == SoilType.BLACK_COTTON && depth >= 1.0)

        if (isHigh) {
            val reasons = buildList {
                if (depth > 2.0) {
                    add("depth (${formatOneDecimal(depth)} ft) exceeds 2.0 ft below road level")
                }
                if (depth >= 1.0 && drain == DrainProximity.NONE) {
                    add("no nearby storm drain is available")
                }
                if (soil == SoilType.BLACK_COTTON && depth >= 1.0) {
                    add("expansive Black Cotton Soil retains moisture")
                }
            }
            return FloodRiskAssessment(
                level = FloodRiskLevel.HIGH,
                reason = "High flood & sub-grade risk: ${reasons.joinToString(" and ")}.",
            )
        }

        if (depth < 0.5 && drain == DrainProximity.WITHIN_50M) {
            return FloodRiskAssessment(
                level = FloodRiskLevel.LOW,
                reason = "Low flood risk: plot is near road grade (${formatOneDecimal(depth)} ft < 0.5 ft) with storm drainage within 50m.",
            )
        }

        if (depth in 0.5..2.0 && drain == DrainProximity.WITHIN_200M) {
            return FloodRiskAssessment(
                level = FloodRiskLevel.MEDIUM,
                reason = "Moderate flood risk: plot sits ${formatOneDecimal(depth)} ft below road level (0.5–2.0 ft) with drain outfall within 200m.",
            )
        }

        return FloodRiskAssessment(
            level = FloodRiskLevel.MEDIUM,
            reason = "Moderate flood risk: verify local road-crown slope and storm-water outfall before raising plinth level.",
        )
    }

    fun formatIndianCurrency(amount: Double): String {
        val rounded = amount.roundToLong()
        val prefix = if (rounded < 0) "-₹" else "₹"
        return prefix + formatIndianInteger(abs(rounded))
    }

    fun formatIndianNumber(amount: Double): String {
        val rounded = amount.roundToLong()
        val prefix = if (rounded < 0) "-" else ""
        return prefix + formatIndianInteger(abs(rounded))
    }

    private fun formatIndianInteger(value: Long): String {
        val digits = value.toString()
        if (digits.length <= 3) return digits
        val lastThree = digits.takeLast(3)
        val remaining = digits.dropLast(3)
        val groupedRemaining = remaining.reversed().chunked(2).joinToString(",").reversed()
        return "$groupedRemaining,$lastThree"
    }

    fun formatOneDecimal(value: Double): String = String.format(Locale.US, "%.1f", value)

    fun formatTwoDecimals(value: Double): String = String.format(Locale.US, "%.2f", value)

    fun formatDimension(value: Double): String {
        return if (value % 1.0 == 0.0) value.roundToLong().toString() else formatOneDecimal(value)
    }

    fun buildShareSummary(report: PlotReport, whiteLabel: WhiteLabelConfig): String = buildString {
        if (whiteLabel.enabled) {
            appendLine("PREPARED BY: ${whiteLabel.resolvedFirmName} (${whiteLabel.resolvedPhoneNumber})")
            appendLine()
        }
        appendLine("SiteSense — Plot Readiness Report")
        appendLine("Ref: ${report.referenceId} | ${report.generatedDateLabel}")
        appendLine(
            "Plot: ${formatDimension(report.input.lengthFt)} × ${formatDimension(report.input.widthFt)} ft · " +
                "${report.input.soilType.displayName} · Drain ${report.input.nearbyDrain.displayName}"
        )
        appendLine()
        appendLine("Flood Risk: ${report.floodRisk.level.label}")
        appendLine(report.floodRisk.reason)
        appendLine()
        appendLine("Estimated Earthwork Cost: ${formatIndianCurrency(report.estimatedCostInr)}")
        appendLine(
            "±10% Range: ${formatIndianCurrency(report.costLowInr)} – ${formatIndianCurrency(report.costHighInr)} " +
                "(@ ${formatIndianCurrency(report.input.murumRatePerBrass)}/Brass)"
        )
        appendLine()
        appendLine("Plot Area: ${formatIndianNumber(report.areaSqFt)} sq.ft")
        appendLine("Loose Volume: ${formatIndianNumber(report.looseVolumeCuFt)} cu.ft")
        appendLine("Compacted (+15%): ${formatIndianNumber(report.compactedVolumeCuFt)} cu.ft")
        appendLine(
            "Required Fill: ${formatTwoDecimals(report.requiredFillBrass)} Brass " +
                "(${formatTwoDecimals(report.requiredFillCubicMeters)} m³)"
        )
        appendLine()
        appendLine("Site Advisory & Buyer Checklist (${report.advisory.sourceLabel}):")
        report.advisory.bullets.forEach { bullet ->
            appendLine("• $bullet")
        }
    }
}
