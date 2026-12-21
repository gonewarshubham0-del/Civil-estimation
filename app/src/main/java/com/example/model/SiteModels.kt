package com.example.model

enum class SoilType(val displayName: String) {
    BLACK_COTTON("Black Cotton Soil"),
    RED_LATERITE("Red Laterite / Murum"),
    SANDY_LOAM("Sandy / Alluvial Loam"),
    ROCKY("Rocky / Hard Strata"),
}

enum class DrainProximity(val displayName: String) {
    WITHIN_50M("Within 50m"),
    WITHIN_200M("Within 200m"),
    NONE("None"),
}

enum class FloodRiskLevel(val label: String) {
    HIGH("HIGH RISK"),
    MEDIUM("MEDIUM RISK"),
    LOW("LOW RISK"),
}

data class WhiteLabelConfig(
    val enabled: Boolean = false,
    val firmName: String = "Deccan Infra & Estates",
    val phoneNumber: String = "+91 98230 41120",
) {
    val resolvedFirmName: String
        get() = firmName.trim().ifEmpty { "Authorized Real Estate Partner" }

    val resolvedPhoneNumber: String
        get() = phoneNumber.trim().ifEmpty { "Contact on file" }
}

data class PlotSurveyInput(
    val lengthFt: Double = 60.0,
    val widthFt: Double = 40.0,
    val depthBelowRoadFt: Double = 2.5,
    val murumRatePerBrass: Double = 4500.0,
    val soilType: SoilType = SoilType.BLACK_COTTON,
    val nearbyDrain: DrainProximity = DrainProximity.WITHIN_200M,
)

data class FloodRiskAssessment(
    val level: FloodRiskLevel,
    val reason: String,
)

data class AdvisoryResult(
    val sourceLabel: String,
    val bullets: List<String>,
    val isLiveAi: Boolean = false,
)

data class PlotReport(
    val input: PlotSurveyInput,
    val areaSqFt: Double,
    val looseVolumeCuFt: Double,
    val compactedVolumeCuFt: Double,
    val requiredFillBrass: Double,
    val requiredFillCubicMeters: Double,
    val estimatedCostInr: Double,
    val costLowInr: Double,
    val costHighInr: Double,
    val floodRisk: FloodRiskAssessment,
    val advisory: AdvisoryResult,
    val referenceId: String,
    val generatedDateLabel: String,
)
