package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flood
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.SiteCalculator
import com.example.model.FloodRiskLevel
import com.example.model.PlotReport
import com.example.model.WhiteLabelConfig
import com.example.ui.theme.MonoTextStyles
import com.example.ui.theme.SiteSenseTheme

@Composable
fun PlotReadinessReportCard(
    report: PlotReport,
    whiteLabel: WhiteLabelConfig,
    modifier: Modifier = Modifier,
) {
    val extended = SiteSenseTheme.extendedColors
    val colorScheme = MaterialTheme.colorScheme

    val riskVisuals = when (report.floodRisk.level) {
        FloodRiskLevel.HIGH -> RiskVisuals(
            containerColor = colorScheme.errorContainer,
            contentColor = colorScheme.onErrorContainer,
            badgeIcon = Icons.Rounded.Warning,
            bannerIcon = Icons.Rounded.Flood,
            labelRes = R.string.risk_high,
        )
        FloodRiskLevel.MEDIUM -> RiskVisuals(
            containerColor = extended.warningContainer,
            contentColor = extended.onWarningContainer,
            badgeIcon = Icons.Rounded.Info,
            bannerIcon = Icons.Rounded.Water,
            labelRes = R.string.risk_medium,
        )
        FloodRiskLevel.LOW -> RiskVisuals(
            containerColor = extended.successContainer,
            contentColor = extended.onSuccessContainer,
            badgeIcon = Icons.Rounded.VerifiedUser,
            bannerIcon = Icons.Rounded.WaterDrop,
            labelRes = R.string.risk_low,
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("report_certificate_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Optional White-Label Agency Banner
            AnimatedVisibility(
                visible = whiteLabel.enabled,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("whitelabel_report_banner"),
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val stack = maxWidth < 340.dp
                        if (stack) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.whitelabel_prepared_by),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.primary,
                                )
                                Text(
                                    text = whiteLabel.resolvedFirmName,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Call,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = whiteLabel.resolvedPhoneNumber,
                                        style = MonoTextStyles.Small,
                                        color = colorScheme.onSurface,
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = stringResource(R.string.whitelabel_prepared_by),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.primary,
                                    )
                                    Text(
                                        text = whiteLabel.resolvedFirmName,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Call,
                                        contentDescription = null,
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = whiteLabel.resolvedPhoneNumber,
                                        style = MonoTextStyles.Small,
                                        color = colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Certificate Header with Risk Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.report_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colorScheme.onSurface,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        text = "${SiteCalculator.formatDimension(report.input.lengthFt)} × " +
                            "${SiteCalculator.formatDimension(report.input.widthFt)} ft · " +
                            "${report.input.soilType.displayName} · Drain ${report.input.nearbyDrain.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = riskVisuals.containerColor,
                    modifier = Modifier.testTag("risk_status_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = riskVisuals.badgeIcon,
                            contentDescription = null,
                            tint = riskVisuals.contentColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = stringResource(riskVisuals.labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = riskVisuals.contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Flood-Risk Rationale Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = riskVisuals.containerColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("risk_rationale_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = riskVisuals.bannerIcon,
                        contentDescription = null,
                        tint = riskVisuals.contentColor,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(20.dp),
                    )
                    Text(
                        text = report.floodRisk.reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = riskVisuals.contentColor,
                    )
                }
            }

            // Live Elevation Cross-Section Diagram
            ElevationCrossSectionCard(report = report)

            // Estimated Earthwork Cost Hero Tile
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cost_hero_tile"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.cost_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.cost_range_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary,
                        )
                    }
                    Text(
                        text = SiteCalculator.formatIndianCurrency(report.estimatedCostInr),
                        style = MonoTextStyles.DisplayMobile,
                        color = colorScheme.primary,
                        modifier = Modifier.testTag("estimated_cost_value"),
                    )
                    Text(
                        text = "Range: ${SiteCalculator.formatIndianCurrency(report.costLowInr)} – " +
                            "${SiteCalculator.formatIndianCurrency(report.costHighInr)} " +
                            "(@ ${SiteCalculator.formatIndianCurrency(report.input.murumRatePerBrass)}/Brass)",
                        style = MonoTextStyles.Small,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Engineering Metrics 2x2 Grid
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MetricTile(
                        label = stringResource(R.string.metric_plot_area),
                        value = "${SiteCalculator.formatIndianNumber(report.areaSqFt)} sq.ft",
                        valueColor = colorScheme.onSurface,
                        testTag = "metric_area",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = stringResource(R.string.metric_loose_volume),
                        value = "${SiteCalculator.formatIndianNumber(report.looseVolumeCuFt)} cu.ft",
                        valueColor = colorScheme.onSurface,
                        testTag = "metric_loose",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    MetricTile(
                        label = stringResource(R.string.metric_compacted_volume),
                        value = "${SiteCalculator.formatIndianNumber(report.compactedVolumeCuFt)} cu.ft",
                        valueColor = colorScheme.onSurface,
                        testTag = "metric_compacted",
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = stringResource(R.string.metric_required_fill),
                        value = "${SiteCalculator.formatTwoDecimals(report.requiredFillBrass)} Brass",
                        subValue = "${SiteCalculator.formatTwoDecimals(report.requiredFillCubicMeters)} m³",
                        valueColor = colorScheme.secondary,
                        testTag = "metric_fill",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Site Advisory & Buyer Checklist
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("advisory_checklist_section"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.advisory_title),
                                style = MaterialTheme.typography.headlineMedium,
                                color = colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = report.advisory.sourceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // Clear inline notice stating live Gemini AI requires Firebase
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = colorScheme.secondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.advisory_firebase_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        report.advisory.bullets.forEach { bullet ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(18.dp),
                                )
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Certificate Reference & Engineering Disclaimer Footer
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "REF: ${report.referenceId}",
                        style = MonoTextStyles.Small,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = report.generatedDateLabel,
                        style = MonoTextStyles.Small,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(R.string.report_disclaimer),
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    valueColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    subValue: String? = null,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MonoTextStyles.Medium,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subValue != null) {
                Text(
                    text = subValue,
                    style = MonoTextStyles.Small,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private data class RiskVisuals(
    val containerColor: Color,
    val contentColor: Color,
    val badgeIcon: ImageVector,
    val bannerIcon: ImageVector,
    val labelRes: Int,
)
