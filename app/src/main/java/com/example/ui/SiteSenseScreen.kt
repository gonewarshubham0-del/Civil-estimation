package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.pdf.CertificatePdfExporter
import com.example.ui.components.AdvisorySettingsDrawer
import com.example.ui.components.BrokerWhiteLabelCard
import com.example.ui.components.PlotReadinessReportCard
import com.example.ui.components.PlotSurveyFormCard
import com.example.ui.components.SiteSenseTopHeader
import kotlinx.coroutines.launch

@Composable
fun SiteSenseScreen(
    viewModel: SiteSenseViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var reportOffsetY by remember { mutableIntStateOf(0) }

    val updatedMessage = stringResource(R.string.report_updated_snackbar)
    val printErrorMessage = stringResource(R.string.print_error_unavailable)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            StickyCertificateActionBar(
                onPrintClick = {
                    val started = CertificatePdfExporter.printCertificate(
                        context = context,
                        report = uiState.report,
                        whiteLabel = uiState.whiteLabel,
                    )
                    if (!started) {
                        scope.launch { snackbarHostState.showSnackbar(printErrorMessage) }
                    }
                },
                onShareClick = {
                    CertificatePdfExporter.shareTextSummary(
                        context = context,
                        report = uiState.report,
                        whiteLabel = uiState.whiteLabel,
                    )
                },
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            val isExpanded = maxWidth >= 840.dp
            val maxContentWidth = if (isExpanded) 1140.dp else 600.dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = maxContentWidth)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SiteSenseTopHeader(
                        isSettingsOpen = uiState.isSettingsOpen,
                        onToggleSettings = viewModel::toggleSettingsPanel,
                    )

                    AdvisorySettingsDrawer(
                        visible = uiState.isSettingsOpen,
                        themeMode = uiState.themeMode,
                        onThemeModeSelected = viewModel::setThemeMode,
                        onResetSamplePlot = {
                            viewModel.resetToSamplePlot()
                            scope.launch { snackbarHostState.showSnackbar(updatedMessage) }
                        },
                    )

                    if (isExpanded) {
                        // Canonical two-pane supporting layout for tablets / foldables
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.weight(0.46f),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                BrokerWhiteLabelCard(
                                    config = uiState.whiteLabel,
                                    onToggleEnabled = viewModel::setWhiteLabelEnabled,
                                    onFirmNameChange = viewModel::updateFirmName,
                                    onPhoneChange = viewModel::updatePhoneNumber,
                                )
                                PlotSurveyFormCard(
                                    uiState = uiState,
                                    onLengthChange = viewModel::updateLength,
                                    onWidthChange = viewModel::updateWidth,
                                    onDepthChange = viewModel::updateDepth,
                                    onMurumRateChange = viewModel::updateMurumRate,
                                    onSoilTypeChange = viewModel::updateSoilType,
                                    onDrainChange = viewModel::updateNearbyDrain,
                                    onGenerateClick = {
                                        viewModel.generateReport {
                                            scope.launch { snackbarHostState.showSnackbar(updatedMessage) }
                                        }
                                    },
                                )
                            }
                            PlotReadinessReportCard(
                                report = uiState.report,
                                whiteLabel = uiState.whiteLabel,
                                modifier = Modifier.weight(0.54f),
                            )
                        }
                    } else {
                        // Faithful single-column phone layout matching Stitch design
                        BrokerWhiteLabelCard(
                            config = uiState.whiteLabel,
                            onToggleEnabled = viewModel::setWhiteLabelEnabled,
                            onFirmNameChange = viewModel::updateFirmName,
                            onPhoneChange = viewModel::updatePhoneNumber,
                        )

                        PlotSurveyFormCard(
                            uiState = uiState,
                            onLengthChange = viewModel::updateLength,
                            onWidthChange = viewModel::updateWidth,
                            onDepthChange = viewModel::updateDepth,
                            onMurumRateChange = viewModel::updateMurumRate,
                            onSoilTypeChange = viewModel::updateSoilType,
                            onDrainChange = viewModel::updateNearbyDrain,
                            onGenerateClick = {
                                viewModel.generateReport {
                                    scope.launch {
                                        if (reportOffsetY > 0) {
                                            scrollState.animateScrollTo(reportOffsetY)
                                        }
                                        snackbarHostState.showSnackbar(updatedMessage)
                                    }
                                }
                            },
                        )

                        PlotReadinessReportCard(
                            report = uiState.report,
                            whiteLabel = uiState.whiteLabel,
                            modifier = Modifier.onGloballyPositioned { coords ->
                                reportOffsetY = coords.positionInParent().y.toInt()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StickyCertificateActionBar(
    onPrintClick: () -> Unit,
    onShareClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onPrintClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("print_pdf_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Print,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_print_pdf),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    OutlinedIconButton(
                        onClick = onShareClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("share_report_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.cd_share_report),
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
