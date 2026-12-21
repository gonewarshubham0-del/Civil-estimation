package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.R
import com.example.domain.SiteCalculator
import com.example.model.DrainProximity
import com.example.model.FloodRiskLevel
import com.example.model.PlotReport
import com.example.model.WhiteLabelConfig
import java.io.FileOutputStream
import java.io.IOException

object CertificatePdfExporter {

    fun printCertificate(
        context: Context,
        report: PlotReport,
        whiteLabel: WhiteLabelConfig,
    ): Boolean {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
            ?: return false
        val jobName = context.getString(R.string.print_job_name)
        printManager.print(
            jobName,
            CertificatePrintAdapter(report, whiteLabel),
            PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build(),
        )
        return true
    }

    fun shareTextSummary(
        context: Context,
        report: PlotReport,
        whiteLabel: WhiteLabelConfig,
    ) {
        val summary = SiteCalculator.buildShareSummary(report, whiteLabel)
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "SiteSense Plot Readiness Report (${report.referenceId})")
            putExtra(Intent.EXTRA_TEXT, summary)
        }
        val chooser = Intent.createChooser(
            sendIntent,
            context.getString(R.string.share_chooser_title),
        )
        context.startActivity(chooser)
    }
}

private class CertificatePrintAdapter(
    private val report: PlotReport,
    private val whiteLabel: WhiteLabelConfig,
) : PrintDocumentAdapter() {

    private var pdfDocument: PdfDocument? = null
    private val pageWidth = 595 // A4 points (72 dpi)
    private val pageHeight = 842

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback?,
        extras: Bundle?,
    ) {
        pdfDocument = PdfDocument()
        if (cancellationSignal?.isCanceled == true) {
            callback?.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder("SiteSense_${report.referenceId}.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(1)
            .build()
        callback?.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor?,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback?,
    ) {
        val doc = pdfDocument ?: run {
            callback?.onWriteFailed("PDF document not initialized")
            return
        }
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)

        if (cancellationSignal?.isCanceled == true) {
            doc.finishPage(page)
            callback?.onWriteCancelled()
            return
        }

        drawCertificatePage(page.canvas)
        doc.finishPage(page)

        try {
            FileOutputStream(destination?.fileDescriptor).use { out ->
                doc.writeTo(out)
            }
            callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: IOException) {
            callback?.onWriteFailed(e.localizedMessage ?: "Failed to write PDF")
        } finally {
            doc.close()
            pdfDocument = null
        }
    }

    private fun drawCertificatePage(canvas: Canvas) {
        val margin = 38f
        val contentWidth = pageWidth - margin * 2
        var y = 36f

        val primaryColor = Color.parseColor("#781F00")
        val secondaryColor = Color.parseColor("#006A63")
        val onSurface = Color.parseColor("#1B1C1A")
        val onSurfaceVariant = Color.parseColor("#57423C")
        val surfaceLow = Color.parseColor("#F5F3F0")
        val surfaceVariant = Color.parseColor("#FCDCD3")
        val outline = Color.parseColor("#DEC0B7")

        val (riskBg, riskFg) = when (report.floodRisk.level) {
            FloodRiskLevel.HIGH -> Color.parseColor("#FFDAD6") to Color.parseColor("#93000A")
            FloodRiskLevel.MEDIUM -> Color.parseColor("#FEF3C7") to Color.parseColor("#78350F")
            FloodRiskLevel.LOW -> Color.parseColor("#DCFCE7") to Color.parseColor("#14532D")
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)

        // Subtle outer certificate border
        canvas.drawColor(Color.WHITE)
        strokePaint.color = outline
        strokePaint.strokeWidth = 1f
        canvas.drawRoundRect(RectF(20f, 20f, pageWidth - 20f, pageHeight - 20f), 14f, 14f, strokePaint)

        // Top accent bar
        fillPaint.color = primaryColor
        canvas.drawRoundRect(RectF(margin, y, margin + contentWidth, y + 6f), 3f, 3f, fillPaint)
        y += 20f

        // Optional Broker White-Label banner
        if (whiteLabel.enabled) {
            val bannerRect = RectF(margin, y, margin + contentWidth, y + 54f)
            fillPaint.color = surfaceLow
            canvas.drawRoundRect(bannerRect, 10f, 10f, fillPaint)

            textPaint.color = primaryColor
            textPaint.textSize = 9f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText("PREPARED BY", margin + 16f, y + 20f, textPaint)

            textPaint.color = onSurface
            textPaint.textSize = 15f
            canvas.drawText(whiteLabel.resolvedFirmName, margin + 16f, y + 40f, textPaint)

            textPaint.color = onSurfaceVariant
            textPaint.textSize = 11f
            textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            val phoneW = textPaint.measureText(whiteLabel.resolvedPhoneNumber)
            canvas.drawText(whiteLabel.resolvedPhoneNumber, margin + contentWidth - 16f - phoneW, y + 32f, textPaint)
            y += 70f
        }

        // Certificate title + risk pill
        textPaint.color = onSurface
        textPaint.textSize = 22f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("Plot Readiness Report", margin, y + 22f, textPaint)

        // Risk Badge
        textPaint.textSize = 9.5f
        val badgeText = report.floodRisk.level.label
        val badgeWidth = textPaint.measureText(badgeText) + 28f
        val badgeRect = RectF(margin + contentWidth - badgeWidth, y + 4f, margin + contentWidth, y + 26f)
        fillPaint.color = riskBg
        canvas.drawRoundRect(badgeRect, 11f, 11f, fillPaint)
        textPaint.color = riskFg
        canvas.drawText(badgeText, badgeRect.left + 14f, badgeRect.top + 14.5f, textPaint)

        y += 38f
        textPaint.color = onSurfaceVariant
        textPaint.textSize = 10.5f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val meta = "${SiteCalculator.formatDimension(report.input.lengthFt)} × " +
            "${SiteCalculator.formatDimension(report.input.widthFt)} ft · " +
            "${report.input.soilType.displayName} · Drain ${report.input.nearbyDrain.displayName}"
        canvas.drawText(meta, margin, y, textPaint)
        y += 14f
        textPaint.textSize = 9f
        canvas.drawText("Ref: ${report.referenceId}   ·   Generated ${report.generatedDateLabel}", margin, y, textPaint)
        y += 20f

        // Flood-Risk Rationale Banner
        textPaint.color = riskFg
        textPaint.textSize = 10.5f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        val riskLayout = StaticLayout.Builder.obtain(
            report.floodRisk.reason,
            0,
            report.floodRisk.reason.length,
            textPaint,
            (contentWidth - 28f).toInt(),
        ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setLineSpacing(2f, 1.15f).build()
        val riskRect = RectF(margin, y, margin + contentWidth, y + riskLayout.height + 22f)
        fillPaint.color = riskBg
        canvas.drawRoundRect(riskRect, 10f, 10f, fillPaint)
        canvas.save()
        canvas.translate(margin + 14f, y + 11f)
        riskLayout.draw(canvas)
        canvas.restore()
        y += riskRect.height() + 16f

        // Simple Elevation Cross-Section Sketch
        val diagramRect = RectF(margin, y, margin + contentWidth, y + 92f)
        fillPaint.color = surfaceLow
        canvas.drawRoundRect(diagramRect, 10f, 10f, fillPaint)
        drawMiniCrossSection(canvas, diagramRect, report, textPaint, fillPaint, strokePaint)
        y += diagramRect.height() + 16f

        // Cost Hero Box
        val heroRect = RectF(margin, y, margin + contentWidth, y + 84f)
        fillPaint.color = surfaceVariant
        canvas.drawRoundRect(heroRect, 10f, 10f, fillPaint)
        textPaint.color = onSurfaceVariant
        textPaint.textSize = 9f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("ESTIMATED EARTHWORK COST", margin + 16f, y + 20f, textPaint)
        textPaint.color = primaryColor
        val rangeBadge = "±10% RANGE"
        canvas.drawText(rangeBadge, margin + contentWidth - 16f - textPaint.measureText(rangeBadge), y + 20f, textPaint)

        textPaint.textSize = 26f
        textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        canvas.drawText(SiteCalculator.formatIndianCurrency(report.estimatedCostInr), margin + 16f, y + 52f, textPaint)

        textPaint.color = onSurfaceVariant
        textPaint.textSize = 9.5f
        textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        val rangeLine = "Range: ${SiteCalculator.formatIndianCurrency(report.costLowInr)} – " +
            "${SiteCalculator.formatIndianCurrency(report.costHighInr)} " +
            "(@ ${SiteCalculator.formatIndianCurrency(report.input.murumRatePerBrass)}/Brass)"
        canvas.drawText(rangeLine, margin + 16f, y + 70f, textPaint)
        y += heroRect.height() + 14f

        // Metrics 2x2 grid
        val gap = 12f
        val cellW = (contentWidth - gap) / 2f
        val cellH = 56f
        val metrics = listOf(
            Triple("PLOT AREA", "${SiteCalculator.formatIndianNumber(report.areaSqFt)} sq.ft", onSurface),
            Triple("LOOSE VOLUME", "${SiteCalculator.formatIndianNumber(report.looseVolumeCuFt)} cu.ft", onSurface),
            Triple("COMPACTED (+15%)", "${SiteCalculator.formatIndianNumber(report.compactedVolumeCuFt)} cu.ft", onSurface),
            Triple("REQUIRED FILL", "${SiteCalculator.formatTwoDecimals(report.requiredFillBrass)} Brass", secondaryColor),
        )
        metrics.forEachIndexed { idx, (label, value, valueColor) ->
            val col = idx % 2
            val row = idx / 2
            val left = margin + col * (cellW + gap)
            val top = y + row * (cellH + gap)
            fillPaint.color = surfaceLow
            canvas.drawRoundRect(RectF(left, top, left + cellW, top + cellH), 8f, 8f, fillPaint)

            textPaint.color = onSurfaceVariant
            textPaint.textSize = 8.5f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            canvas.drawText(label, left + 14f, top + 20f, textPaint)

            textPaint.color = valueColor
            textPaint.textSize = 14f
            textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            canvas.drawText(value, left + 14f, top + 40f, textPaint)

            if (idx == 3) {
                textPaint.color = onSurfaceVariant
                textPaint.textSize = 9f
                textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                val cumText = "${SiteCalculator.formatTwoDecimals(report.requiredFillCubicMeters)} m³"
                canvas.drawText(cumText, left + cellW - 14f - textPaint.measureText(cumText), top + 40f, textPaint)
            }
        }
        y += cellH * 2 + gap + 18f

        // Site Advisory Checklist Box
        val checklistHeaderY = y
        val bulletLayouts = report.advisory.bullets.map { bullet ->
            textPaint.color = onSurface
            textPaint.textSize = 10f
            textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            StaticLayout.Builder.obtain(
                bullet,
                0,
                bullet.length,
                textPaint,
                (contentWidth - 46f).toInt(),
            ).setLineSpacing(2f, 1.15f).build()
        }
        val totalBulletsH = bulletLayouts.sumOf { it.height + 10 }.toFloat()
        val advisoryBox = RectF(margin, checklistHeaderY, margin + contentWidth, checklistHeaderY + 50f + totalBulletsH)
        fillPaint.color = surfaceLow
        canvas.drawRoundRect(advisoryBox, 10f, 10f, fillPaint)

        textPaint.color = onSurface
        textPaint.textSize = 12.5f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("Site Advisory & Buyer Checklist", margin + 16f, checklistHeaderY + 24f, textPaint)

        textPaint.color = secondaryColor
        textPaint.textSize = 8.5f
        val src = report.advisory.sourceLabel
        canvas.drawText(src, margin + contentWidth - 16f - textPaint.measureText(src), checklistHeaderY + 23f, textPaint)

        var by = checklistHeaderY + 40f
        bulletLayouts.forEach { layout ->
            fillPaint.color = primaryColor
            canvas.drawCircle(margin + 21f, by + 6f, 3.2f, fillPaint)
            canvas.save()
            canvas.translate(margin + 32f, by)
            layout.draw(canvas)
            canvas.restore()
            by += layout.height + 10f
        }

        // Footer disclaimer
        textPaint.color = onSurfaceVariant
        textPaint.textSize = 8f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
        val disclaimer = "Preliminary engineering estimate for planning purposes. Verify safe bearing capacity (SBC) and high flood level (HFL) with a licensed geotechnical engineer before construction."
        val footerLayout = StaticLayout.Builder.obtain(
            disclaimer,
            0,
            disclaimer.length,
            textPaint,
            contentWidth.toInt(),
        ).setAlignment(Layout.Alignment.ALIGN_CENTER).build()
        canvas.save()
        canvas.translate(margin, pageHeight - 58f)
        footerLayout.draw(canvas)
        canvas.restore()
    }

    private fun drawMiniCrossSection(
        canvas: Canvas,
        rect: RectF,
        report: PlotReport,
        textPaint: TextPaint,
        fillPaint: Paint,
        strokePaint: Paint,
    ) {
        val roadTopY = rect.top + 32f
        val depthRatio = (report.input.depthBelowRoadFt / 5.0).coerceIn(0.08, 1.0).toFloat()
        val groundY = roadTopY + depthRatio * 34f
        val plotLeft = rect.left + 94f
        val plotRight = if (report.input.nearbyDrain == DrainProximity.NONE) rect.right - 22f else rect.right - 88f

        textPaint.color = Color.parseColor("#57423C")
        textPaint.textSize = 8f
        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        canvas.drawText("ELEVATION CROSS-SECTION (NOT TO SCALE)", rect.left + 14f, rect.top + 16f, textPaint)

        // Road slab
        fillPaint.color = Color.parseColor("#454644")
        canvas.drawRect(rect.left + 14f, roadTopY, plotLeft, roadTopY + 12f, fillPaint)
        textPaint.color = Color.WHITE
        textPaint.textSize = 7.5f
        canvas.drawText("ROAD CROWN", rect.left + 20f, roadTopY + 8.5f, textPaint)

        // Murum fill zone
        fillPaint.color = Color.parseColor("#E6A089")
        canvas.drawRect(plotLeft, roadTopY, plotRight, groundY, fillPaint)

        // Existing soil
        fillPaint.color = Color.parseColor("#57423C")
        canvas.drawRect(rect.left + 14f, groundY, rect.right - 14f, rect.bottom - 10f, fillPaint)

        // Road datum dashed line
        strokePaint.color = Color.parseColor("#781F00")
        strokePaint.strokeWidth = 1.1f
        strokePaint.pathEffect = DashPathEffect(floatArrayOf(5f, 4f), 0f)
        canvas.drawLine(plotLeft, roadTopY, rect.right - 14f, roadTopY, strokePaint)
        strokePaint.pathEffect = null

        // Drain channel on right
        if (report.input.nearbyDrain != DrainProximity.NONE) {
            fillPaint.color = Color.parseColor("#0284C7")
            canvas.drawRect(plotRight + 10f, groundY - 2f, rect.right - 16f, groundY + 10f, fillPaint)
            textPaint.color = Color.parseColor("#004172")
            textPaint.textSize = 7.5f
            canvas.drawText(report.input.nearbyDrain.displayName, plotRight + 12f, groundY - 6f, textPaint)
        }

        // Fill depth callout
        textPaint.color = Color.parseColor("#5F1600")
        textPaint.textSize = 8.5f
        textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        val fillLabel = "FILL: ${SiteCalculator.formatOneDecimal(report.input.depthBelowRoadFt)} ft"
        canvas.drawText(fillLabel, plotLeft + 12f, (roadTopY + groundY) / 2f + 3f, textPaint)
    }
}
