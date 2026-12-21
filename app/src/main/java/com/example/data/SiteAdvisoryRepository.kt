package com.example.data

import com.example.domain.SiteCalculator
import com.example.model.AdvisoryResult
import com.example.model.DrainProximity
import com.example.model.PlotSurveyInput
import com.example.model.SoilType

/**
 * Single boundary interface for all SiteSense advisory checklist generation.
 *
 * Currently backed by [LocalEngineeringAdvisoryRepository] because Firebase AI Logic
 * was declined during project setup. Enabling Firebase AI Logic allows swapping in
 * a Gemini-powered implementation without altering ViewModel or UI contracts.
 */
interface SiteAdvisoryRepository {
    suspend fun fetchAdvisoryChecklist(
        input: PlotSurveyInput,
        requiredFillBrass: Double,
    ): AdvisoryResult
}

class LocalEngineeringAdvisoryRepository : SiteAdvisoryRepository {

    override suspend fun fetchAdvisoryChecklist(
        input: PlotSurveyInput,
        requiredFillBrass: Double,
    ): AdvisoryResult {
        return AdvisoryResult(
            sourceLabel = "SAMPLE RULES",
            bullets = buildRulesChecklist(
                soil = input.soilType,
                depth = input.depthBelowRoadFt,
                drain = input.nearbyDrain,
                brass = requiredFillBrass,
            ),
            isLiveAi = false,
        )
    }

    fun buildRulesChecklist(
        soil: SoilType,
        depth: Double,
        drain: DrainProximity,
        brass: Double,
    ): List<String> {
        val bullets = mutableListOf<String>()

        bullets += when (soil) {
            SoilType.BLACK_COTTON ->
                "Black Cotton Soil exhibits high shrink-swell behavior; budget for under-reamed piles or excavating footings to hard strata (minimum 1.5–2.0 m depth)."
            SoilType.RED_LATERITE ->
                "Red Laterite / Murum provides good natural bearing capacity; strip organic topsoil before placing compacted fill."
            SoilType.SANDY_LOAM ->
                "Sandy / Alluvial Loam is prone to lateral washout during heavy rain; provide perimeter edge-curbing and verify SBC via soil test."
            SoilType.ROCKY ->
                "Rocky / Hard Strata offers high bearing strength; check for perched water pockets and plan rock-anchoring if blasting is restricted."
        }

        bullets += when {
            depth > 2.0 ->
                "Depth (${SiteCalculator.formatOneDecimal(depth)} ft) exceeds 2.0 ft below road level—construct a reinforced masonry or RCC retaining toe-wall along the perimeter before dumping murum."
            depth >= 1.0 ->
                "At ${SiteCalculator.formatOneDecimal(depth)} ft below road level, raise plinth at least 1.5 ft above finished road crown to prevent monsoon backflow."
            else ->
                "Minimal fill depth (${SiteCalculator.formatOneDecimal(depth)} ft) keeps earthwork economical; maintain a 1:50 surface slope toward the road side."
        }

        bullets += if (drain == DrainProximity.NONE) {
            "No nearby drain reported—budget for an on-site soak pit, French drain, and rainwater harvesting trench to manage runoff."
        } else {
            "Verify natural storm-water outfall gradient toward the drain (${drain.displayName}) so monsoon runoff does not pond against your plinth."
        }

        bullets += "Order ${SiteCalculator.formatTwoDecimals(brass)} Brass of clean murum and compact in 150 mm (6-inch) watered layers using a vibratory roller for uniform settlement."

        return bullets
    }
}
