package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.LocalEngineeringAdvisoryRepository
import com.example.data.SiteAdvisoryRepository
import com.example.domain.SiteCalculator
import com.example.model.DrainProximity
import com.example.model.PlotReport
import com.example.model.PlotSurveyInput
import com.example.model.SoilType
import com.example.model.WhiteLabelConfig
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SiteSenseUiState(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val isSettingsOpen: Boolean = false,
    val whiteLabel: WhiteLabelConfig = WhiteLabelConfig(),
    val lengthInput: String = "60",
    val widthInput: String = "40",
    val depthInput: String = "2.5",
    val murumRateInput: String = "4500",
    val soilType: SoilType = SoilType.BLACK_COTTON,
    val nearbyDrain: DrainProximity = DrainProximity.WITHIN_200M,
    val lengthError: Boolean = false,
    val widthError: Boolean = false,
    val depthError: Boolean = false,
    val murumRateError: Boolean = false,
    val isGenerating: Boolean = false,
    val report: PlotReport = SiteCalculator.calculateReport(
        input = PlotSurveyInput(),
        advisory = LocalEngineeringAdvisoryRepository().let { repo ->
            com.example.model.AdvisoryResult(
                sourceLabel = "SAMPLE RULES",
                bullets = repo.buildRulesChecklist(
                    soil = SoilType.BLACK_COTTON,
                    depth = 2.5,
                    drain = DrainProximity.WITHIN_200M,
                    brass = 69.0,
                ),
                isLiveAi = false,
            )
        },
    ),
)

class SiteSenseViewModel(
    private val advisoryRepository: SiteAdvisoryRepository = LocalEngineeringAdvisoryRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(SiteSenseUiState())
    val uiState: StateFlow<SiteSenseUiState> = _uiState.asStateFlow()

    fun toggleSettingsPanel() {
        _uiState.update { it.copy(isSettingsOpen = !it.isSettingsOpen) }
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setWhiteLabelEnabled(enabled: Boolean) {
        _uiState.update { it.copy(whiteLabel = it.whiteLabel.copy(enabled = enabled)) }
    }

    fun updateFirmName(value: String) {
        _uiState.update { it.copy(whiteLabel = it.whiteLabel.copy(firmName = value)) }
    }

    fun updatePhoneNumber(value: String) {
        _uiState.update { it.copy(whiteLabel = it.whiteLabel.copy(phoneNumber = value)) }
    }

    fun updateLength(value: String) {
        _uiState.update { it.copy(lengthInput = sanitizeDecimal(value), lengthError = false) }
    }

    fun updateWidth(value: String) {
        _uiState.update { it.copy(widthInput = sanitizeDecimal(value), widthError = false) }
    }

    fun updateDepth(value: String) {
        _uiState.update { it.copy(depthInput = sanitizeDecimal(value), depthError = false) }
    }

    fun updateMurumRate(value: String) {
        _uiState.update { it.copy(murumRateInput = sanitizeDecimal(value), murumRateError = false) }
    }

    fun updateSoilType(soil: SoilType) {
        _uiState.update { it.copy(soilType = soil) }
    }

    fun updateNearbyDrain(drain: DrainProximity) {
        _uiState.update { it.copy(nearbyDrain = drain) }
    }

    fun resetToSamplePlot() {
        _uiState.update {
            it.copy(
                lengthInput = "60",
                widthInput = "40",
                depthInput = "2.5",
                murumRateInput = "4500",
                soilType = SoilType.BLACK_COTTON,
                nearbyDrain = DrainProximity.WITHIN_200M,
                lengthError = false,
                widthError = false,
                depthError = false,
                murumRateError = false,
            )
        }
        generateReport()
    }

    fun generateReport(onComplete: (() -> Unit)? = null) {
        val state = _uiState.value
        val length = state.lengthInput.toDoubleOrNull()
        val width = state.widthInput.toDoubleOrNull()
        val depth = state.depthInput.toDoubleOrNull()
        val rate = state.murumRateInput.toDoubleOrNull()

        val lengthInvalid = length == null || length <= 0.0
        val widthInvalid = width == null || width <= 0.0
        val depthInvalid = depth == null || depth < 0.0
        val rateInvalid = rate == null || rate < 0.0

        if (lengthInvalid || widthInvalid || depthInvalid || rateInvalid) {
            _uiState.update {
                it.copy(
                    lengthError = lengthInvalid,
                    widthError = widthInvalid,
                    depthError = depthInvalid,
                    murumRateError = rateInvalid,
                )
            }
            return
        }

        val input = PlotSurveyInput(
            lengthFt = length,
            widthFt = width,
            depthBelowRoadFt = depth,
            murumRatePerBrass = rate,
            soilType = state.soilType,
            nearbyDrain = state.nearbyDrain,
        )

        val preliminaryBrass = SiteCalculator.calculateReport(
            input = input,
            advisory = state.report.advisory,
        ).requiredFillBrass

        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true) }
            val advisory = advisoryRepository.fetchAdvisoryChecklist(input, preliminaryBrass)
            val updatedReport = SiteCalculator.calculateReport(input = input, advisory = advisory)
            _uiState.update { it.copy(report = updatedReport, isGenerating = false) }
            onComplete?.invoke()
        }
    }

    private fun sanitizeDecimal(raw: String): String {
        val filtered = raw.filter { it.isDigit() || it == '.' }
        val firstDot = filtered.indexOf('.')
        return if (firstDot == -1) {
            filtered
        } else {
            filtered.substring(0, firstDot + 1) + filtered.substring(firstDot + 1).replace(".", "")
        }
    }
}
