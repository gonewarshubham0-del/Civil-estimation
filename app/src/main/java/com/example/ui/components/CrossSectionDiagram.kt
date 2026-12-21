package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.SiteCalculator
import com.example.model.DrainProximity
import com.example.model.PlotReport
import com.example.model.SoilType
import com.example.ui.theme.MonoTextStyles
import com.example.ui.theme.SiteSenseTheme

@Composable
fun ElevationCrossSectionCard(
    report: PlotReport,
    modifier: Modifier = Modifier,
) {
    val extended = SiteSenseTheme.extendedColors
    val colorScheme = MaterialTheme.colorScheme

    val depthRatioTarget = (report.input.depthBelowRoadFt / 5.0).coerceIn(0.06, 1.0).toFloat()
    val animatedDepthRatio by animateFloatAsState(
        targetValue = depthRatioTarget,
        animationSpec = spring(stiffness = 260f),
        label = "depthRatio",
    )

    val soilColor = when (report.input.soilType) {
        SoilType.BLACK_COTTON -> extended.soilBlackCotton
        SoilType.RED_LATERITE -> extended.soilRedLaterite
        SoilType.SANDY_LOAM -> extended.soilSandyLoam
        SoilType.ROCKY -> extended.soilRocky
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.diagram_title),
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.diagram_unit_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            ) {
                val roadTopY = size.height * 0.20f
                val roadHeight = size.height * 0.16f
                val maxFillDrop = size.height * 0.44f
                val groundY = roadTopY + animatedDepthRatio * maxFillDrop

                val roadRight = size.width * 0.25f
                val plotRight = if (report.input.nearbyDrain == DrainProximity.NONE) {
                    size.width
                } else {
                    size.width * 0.78f
                }

                // Sky / backdrop subtle band
                drawRect(
                    color = colorScheme.surfaceContainerLowest.copy(alpha = 0.55f),
                    topLeft = Offset.Zero,
                    size = Size(size.width, groundY),
                )

                // Existing soil strata across bottom
                drawRect(
                    color = soilColor,
                    topLeft = Offset(0f, groundY),
                    size = Size(size.width, size.height - groundY),
                )
                drawSoilTexture(
                    soilType = report.input.soilType,
                    topY = groundY,
                    bottomY = size.height,
                    width = size.width,
                    tint = colorScheme.surfaceContainerLowest.copy(alpha = 0.20f),
                )

                // Compacted murum fill zone between road level and existing ground
                if (report.input.depthBelowRoadFt > 0.0) {
                    drawRect(
                        color = extended.murumFillTint.copy(alpha = 0.34f),
                        topLeft = Offset(roadRight, roadTopY),
                        size = Size(plotRight - roadRight, groundY - roadTopY),
                    )
                    clipRect(
                        left = roadRight,
                        top = roadTopY,
                        right = plotRight,
                        bottom = groundY,
                    ) {
                        val step = 14.dp.toPx()
                        var x = roadRight - (groundY - roadTopY)
                        while (x < plotRight + step) {
                            drawLine(
                                color = colorScheme.primary.copy(alpha = 0.42f),
                                start = Offset(x, groundY),
                                end = Offset(x + (groundY - roadTopY), roadTopY),
                                strokeWidth = 1.5.dp.toPx(),
                            )
                            x += step
                        }
                    }
                    // Plot side containment line
                    drawLine(
                        color = colorScheme.primary.copy(alpha = 0.8f),
                        start = Offset(plotRight, roadTopY),
                        end = Offset(plotRight, groundY),
                        strokeWidth = 2.dp.toPx(),
                    )
                }

                // Road crown slab on left
                drawRect(
                    color = extended.roadAsphalt,
                    topLeft = Offset(0f, roadTopY),
                    size = Size(roadRight, roadHeight),
                )
                // Road sub-base connecting to soil
                drawRect(
                    color = extended.roadAsphalt.copy(alpha = 0.55f),
                    topLeft = Offset(0f, roadTopY + roadHeight),
                    size = Size(roadRight, (groundY - (roadTopY + roadHeight)).coerceAtLeast(0f)),
                )
                // Road center dash
                drawLine(
                    color = colorScheme.surfaceContainerLowest.copy(alpha = 0.8f),
                    start = Offset(8.dp.toPx(), roadTopY + roadHeight / 2f),
                    end = Offset(roadRight - 8.dp.toPx(), roadTopY + roadHeight / 2f),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                )

                // Nearby drain channel on right
                if (report.input.nearbyDrain != DrainProximity.NONE) {
                    val channelLeft = plotRight + 10.dp.toPx()
                    val channelRight = size.width - 6.dp.toPx()
                    val channelDepth = 18.dp.toPx()
                    val drainPath = Path().apply {
                        moveTo(channelLeft, groundY)
                        lineTo(channelLeft + 6.dp.toPx(), groundY + channelDepth)
                        lineTo(channelRight - 6.dp.toPx(), groundY + channelDepth)
                        lineTo(channelRight, groundY)
                        close()
                    }
                    drawPath(path = drainPath, color = extended.waterDrainBlue.copy(alpha = 0.85f))
                }

                // Dashed finished road datum reference line across entire plot
                drawLine(
                    color = colorScheme.primary,
                    start = Offset(roadRight, roadTopY),
                    end = Offset(size.width, roadTopY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f)),
                )

                // Depth vertical dimension arrow in middle of plot
                val arrowX = roadRight + (plotRight - roadRight) * 0.5f
                if (groundY - roadTopY > 8.dp.toPx()) {
                    drawLine(
                        color = colorScheme.onSurface,
                        start = Offset(arrowX, roadTopY + 2.dp.toPx()),
                        end = Offset(arrowX, groundY - 2.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                    // Top & bottom ticks
                    drawLine(
                        color = colorScheme.onSurface,
                        start = Offset(arrowX - 5.dp.toPx(), roadTopY + 2.dp.toPx()),
                        end = Offset(arrowX + 5.dp.toPx(), roadTopY + 2.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                    drawLine(
                        color = colorScheme.onSurface,
                        start = Offset(arrowX - 5.dp.toPx(), groundY - 2.dp.toPx()),
                        end = Offset(arrowX + 5.dp.toPx(), groundY - 2.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx(),
                    )
                }
            }

            // Crisp legend labels row below canvas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ROAD CROWN",
                    style = MonoTextStyles.Small.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = "FILL: ${SiteCalculator.formatOneDecimal(report.input.depthBelowRoadFt)} ft",
                    style = MonoTextStyles.Small.copy(fontWeight = FontWeight.Bold),
                    color = colorScheme.primary,
                    maxLines = 1,
                )
                Text(
                    text = if (report.input.nearbyDrain == DrainProximity.NONE) {
                        "NO DRAIN"
                    } else {
                        "DRAIN ${report.input.nearbyDrain.displayName.uppercase()}"
                    },
                    style = MonoTextStyles.Small.copy(fontWeight = FontWeight.Bold),
                    color = if (report.input.nearbyDrain == DrainProximity.NONE) {
                        colorScheme.error
                    } else {
                        colorScheme.tertiary
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun DrawScope.drawSoilTexture(
    soilType: SoilType,
    topY: Float,
    bottomY: Float,
    width: Float,
    tint: androidx.compose.ui.graphics.Color,
) {
    val h = (bottomY - topY).coerceAtLeast(1f)
    when (soilType) {
        SoilType.BLACK_COTTON -> {
            val step = 28.dp.toPx()
            var x = 14.dp.toPx()
            while (x < width) {
                drawLine(
                    color = tint,
                    start = Offset(x, topY + h * 0.2f),
                    end = Offset(x - 6.dp.toPx(), topY + h * 0.72f),
                    strokeWidth = 1.2.dp.toPx(),
                )
                x += step
            }
        }
        SoilType.RED_LATERITE -> {
            val stepX = 24.dp.toPx()
            var x = 10.dp.toPx()
            var row = 0
            while (x < width) {
                val cy = topY + h * if (row % 2 == 0) 0.35f else 0.70f
                drawCircle(color = tint, radius = 2.8.dp.toPx(), center = Offset(x, cy))
                x += stepX
                row++
            }
        }
        SoilType.SANDY_LOAM -> {
            val stepX = 16.dp.toPx()
            var x = 8.dp.toPx()
            var row = 0
            while (x < width) {
                val cy = topY + h * if (row % 2 == 0) 0.30f else 0.62f
                drawCircle(color = tint, radius = 1.4.dp.toPx(), center = Offset(x, cy))
                x += stepX
                row++
            }
        }
        SoilType.ROCKY -> {
            val stepX = 34.dp.toPx()
            var x = 6.dp.toPx()
            while (x < width) {
                drawLine(
                    color = tint,
                    start = Offset(x, topY + h * 0.35f),
                    end = Offset(x + 18.dp.toPx(), topY + h * 0.25f),
                    strokeWidth = 1.8.dp.toPx(),
                )
                drawLine(
                    color = tint,
                    start = Offset(x + 10.dp.toPx(), topY + h * 0.72f),
                    end = Offset(x + 26.dp.toPx(), topY + h * 0.58f),
                    strokeWidth = 1.6.dp.toPx(),
                )
                x += stepX
            }
        }
    }
}
