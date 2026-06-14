package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

object PdfExporter {

    fun exportLoanReport(
        context: Context,
        principal: Double,
        rate: Double,
        years: Int,
        taxPercent: Double,
        currencySymbol: String,
        result: LoanResult,
        language: AppLanguage
    ): String? {
        val pdfDocument = PdfDocument()

        // Page dimensions for A4 (595 x 842 pt)
        val pageWidth = 595
        val pageHeight = 842
        var pageNumber = 1

        val paint = Paint()
        val titlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 20f
            color = Color.rgb(0, 105, 107) // Teal matching our theme primary
        }

        val subtitlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textSize = 12f
            color = Color.GRAY
        }

        val headerPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 14f
            color = Color.rgb(33, 33, 33)
        }

        val boldPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 11f
            color = Color.BLACK
        }

        val regularPaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textSize = 10f
            color = Color.rgb(40, 40, 40)
        }

        val borderPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = Color.LTGRAY
        }

        val fillPaint = Paint().apply {
            style = Paint.Style.FILL
            color = Color.rgb(240, 248, 248) // Very light teal/grey background
        }

        // --- PAGE 1: Summary report ---
        var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber++).create()
        var page = pdfDocument.startPage(pageInfo)
        var canvas = page.canvas

        // Header Background block
        canvas.drawRect(30f, 30f, 565f, 95f, fillPaint)
        canvas.drawText(Localization.get("app_title", language), 45f, 60f, titlePaint)
        canvas.drawText("Generated on: 2026-06-14 | Precise Financial Calculation", 45f, 80f, subtitlePaint)

        // Loan Parameter Box
        var yPos = 120f
        canvas.drawText("LOAN METRICS", 40f, yPos, headerPaint)
        canvas.drawLine(40f, yPos + 5, 555f, yPos + 5, borderPaint)

        yPos += 30f
        // Parameters Columns
        canvas.drawText("${Localization.get("loan_amount", language)}:", 45f, yPos, boldPaint)
        canvas.drawText("$currencySymbol ${String.format("%,.2f", principal)}", 200f, yPos, regularPaint)

        canvas.drawText("${Localization.get("interest_rate", language)}:", 300f, yPos, boldPaint)
        canvas.drawText("$rate %", 460f, yPos, regularPaint)

        yPos += 20f
        canvas.drawText("${Localization.get("tenure", language)}:", 45f, yPos, boldPaint)
        canvas.drawText("$years Years (${years * 12} months)", 200f, yPos, regularPaint)

        canvas.drawText("${Localization.get("tax_rate", language)}:", 300f, yPos, boldPaint)
        canvas.drawText("$taxPercent %", 460f, yPos, regularPaint)

        // Result Summary Panel
        yPos += 40f
        canvas.drawRect(40f, yPos, 555f, yPos + 110f, fillPaint)
        canvas.drawRect(40f, yPos, 555f, yPos + 110f, borderPaint)

        val py = yPos + 25f
        canvas.drawText(Localization.get("monthly_emi", language), 60f, py, boldPaint)
        canvas.drawText("$currencySymbol ${String.format("%,.2f", result.baseMonthlyEmi)}", 60f, py + 18f, regularPaint)

        canvas.drawText(Localization.get("monthly_tax", language), 220f, py, boldPaint)
        canvas.drawText("$currencySymbol ${String.format("%,.2f", result.monthlyTax)}", 220f, py + 18f, regularPaint)

        canvas.drawText(Localization.get("total_monthly", language), 380f, py, boldPaint)
        canvas.drawText("$currencySymbol ${String.format("%,.2f", result.totalMonthlyPayment)}", 380f, py + 18f, regularPaint)

        val py2 = py + 50f
        canvas.drawText("Total Interest:", 60f, py2, boldPaint)
        canvas.drawText("$currencySymbol ${String.format("%,.2f", result.totalInterestPayable)}", 60f, py2 + 18f, regularPaint)

        canvas.drawText("Total Tax:", 220f, py2, boldPaint)
        canvas.drawText("$currencySymbol ${String.format("%,.2f", result.totalTaxPayable)}", 220f, py2 + 18f, regularPaint)

        canvas.drawText("Total Outflow:", 380f, py2, boldPaint)
        canvas.drawText("$currencySymbol ${String.format("%,.2f", result.totalPayment)}", 380f, py2 + 18f, regularPaint)

        // Yearly Amortization Schedule on Page 1
        yPos += 140f
        canvas.drawText(Localization.get("yearly_schedule", language), 40f, yPos, headerPaint)
        canvas.drawLine(40f, yPos + 5, 555f, yPos + 5, borderPaint)

        yPos += 25f
        // Table Header
        canvas.drawRect(40f, yPos - 15f, 555f, yPos + 8f, fillPaint)
        canvas.drawText("Year", 50f, yPos, boldPaint)
        canvas.drawText(Localization.get("principal", language), 120f, yPos, boldPaint)
        canvas.drawText(Localization.get("interest", language), 210f, yPos, boldPaint)
        canvas.drawText(Localization.get("tax", language), 300f, yPos, boldPaint)
        canvas.drawText("Total Paid", 380f, yPos, boldPaint)
        canvas.drawText(Localization.get("balance", language), 470f, yPos, boldPaint)

        yPos += 20f

        result.yearlySummary.forEachIndexed { idx, yr ->
            if (yPos < pageHeight - 60f) {
                canvas.drawText("Year ${yr.yearNumber}", 50f, yPos, boldPaint)
                canvas.drawText("$currencySymbol ${String.format("%,.0f", yr.principalPaid)}", 120f, yPos, regularPaint)
                canvas.drawText("$currencySymbol ${String.format("%,.0f", yr.interestPaid)}", 210f, yPos, regularPaint)
                canvas.drawText("$currencySymbol ${String.format("%,.0f", yr.taxPaid)}", 300f, yPos, regularPaint)
                canvas.drawText("$currencySymbol ${String.format("%,.0f", yr.totalPaid)}", 380f, yPos, regularPaint)
                canvas.drawText("$currencySymbol ${String.format("%,.0f", yr.endingBalance)}", 470f, yPos, regularPaint)
                canvas.drawLine(40f, yPos + 4f, 555f, yPos + 4f, borderPaint)
                yPos += 18f
            }
        }

        // Draw page footer
        canvas.drawText("Page 1 / 2", pageWidth / 2f - 20f, pageHeight - 30f, subtitlePaint)
        pdfDocument.finishPage(page)

        // --- PAGE 2: Monthly Amortization List (First 24 months for preview) ---
        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber++).create()
        page = pdfDocument.startPage(pageInfo)
        canvas = page.canvas

        yPos = 40f
        canvas.drawText(Localization.get("monthly_schedule", language) + " (First 36 Months)", 40f, yPos, headerPaint)
        canvas.drawLine(40f, yPos + 5, 555f, yPos + 5, borderPaint)

        yPos += 25f
        // Table Header
        canvas.drawRect(40f, yPos - 15f, 555f, yPos + 8f, fillPaint)
        canvas.drawText(Localization.get("month", language), 50f, yPos, boldPaint)
        canvas.drawText(Localization.get("principal", language), 120f, yPos, boldPaint)
        canvas.drawText(Localization.get("interest", language), 210f, yPos, boldPaint)
        canvas.drawText(Localization.get("tax", language), 300f, yPos, boldPaint)
        canvas.drawText("Monthly EMI", 380f, yPos, boldPaint)
        canvas.drawText(Localization.get("balance", language), 470f, yPos, boldPaint)

        yPos += 20f

        // Print first 36 months schedule
        result.schedule.take(36).forEach { row ->
            if (yPos < pageHeight - 60f) {
                canvas.drawText("Month ${row.monthNumber}", 50f, yPos, boldPaint)
                canvas.drawText("$currencySymbol ${String.format("%,.0f", row.principalPaid)}", 120f, yPos, regularPaint)
                canvas.drawText("$currencySymbol ${String.format("%,.0f", row.interestPaid)}", 210f, yPos, regularPaint)
                canvas.drawText("$currencySymbol ${String.format("%,.0f", row.taxPaid)}", 300f, yPos, regularPaint)
                canvas.drawText("$currencySymbol ${String.format("%,.0f", row.totalPayment)}", 380f, yPos, regularPaint)
                canvas.drawText("$currencySymbol ${String.format("%,.0f", row.endingBalance)}", 470f, yPos, regularPaint)
                canvas.drawLine(40f, yPos + 4f, 555f, yPos + 4f, borderPaint)
                yPos += 18f
            }
        }

        canvas.drawText("Page 2 / 2", pageWidth / 2f - 20f, pageHeight - 30f, subtitlePaint)
        pdfDocument.finishPage(page)

        // Save file
        val filename = "HomeLoanEmiReport_${System.currentTimeMillis()}.pdf"
        var savedPath: String? = null

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { outputStream ->
                        pdfDocument.writeTo(outputStream)
                    }
                    savedPath = "Downloads/$filename"
                }
            } else {
                val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                val file = File(downloadsDir, filename)
                val outputStream = FileOutputStream(file)
                pdfDocument.writeTo(outputStream)
                outputStream.close()
                savedPath = file.absolutePath
            }
        } catch (e: Exception) {
            e.printStackTrace()
            savedPath = null
        } finally {
            pdfDocument.close()
        }

        return savedPath
    }
}
