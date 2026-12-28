package com.example.dmsonly.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.dmsonly.data.DeReelMetrics
import com.example.dmsonly.data.WeeklyReceipt
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a clean 1080x1350 pure-black weekly receipt card and launches the
 * Android share sheet. No fake "clean day" streaks — only real DeReel stats.
 */
object WeeklyReceiptExporter {
    fun shareReceipt(context: Context, userName: String, receipt: WeeklyReceipt) {
        val bitmap = renderBitmap(userName, receipt)
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val file = File(dir, "dereel-weekly-receipt.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "My week on DeReel: ${DeReelMetrics.formatDuration(receipt.weekSavedMinutes)} est. saved, ${receipt.weekShieldSaves} rabbit holes stopped."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share weekly receipt"))
    }

    private fun renderBitmap(userName: String, receipt: WeeklyReceipt): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.parseColor("#070709"))

        // Subtle outer card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111115") }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.parseColor("#24242C")
        }
        val cardRect = RectF(72f, 96f, w - 72f, h - 96f)
        canvas.drawRoundRect(cardRect, 52f, 52f, cardPaint)
        canvas.drawRoundRect(cardRect, 52f, 52f, borderPaint)

        // Sunset accent top strip
        val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                140f, 0f, w - 140f, 0f,
                intArrayOf(
                    Color.parseColor("#FCAF45"),
                    Color.parseColor("#E1306C"),
                    Color.parseColor("#833AB4"),
                ),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRoundRect(RectF(140f, 178f, 340f, 192f), 7f, 7f, stripPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2F2F5")
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#92929D")
            textSize = 36f
        }
        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFFFFF")
            textSize = 132f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F2F2F5")
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        canvas.drawText("DeReel", 140f, 272f, titlePaint)
        canvas.drawText("Weekly receipt · ${userName.trim().ifBlank { "You" }}", 140f, 330f, mutedPaint)

        canvas.drawText("Estimated time reclaimed", 140f, 470f, mutedPaint)
        canvas.drawText(DeReelMetrics.formatDuration(receipt.weekSavedMinutes), 140f, 610f, bigPaint)
        canvas.drawText(
            "vs. ${DeReelMetrics.formatDuration(receipt.ageBenchmarkMinutes)}/day avg (ages ${receipt.ageBracketLabel})",
            140f, 672f, mutedPaint
        )

        val dividerPaint = Paint().apply {
            color = Color.parseColor("#24242C")
            strokeWidth = 2f
        }
        canvas.drawLine(140f, 745f, w - 140f, 745f, dividerPaint)

        // Two honest metric columns
        canvas.drawText("Rabbit holes stopped", 140f, 835f, mutedPaint)
        canvas.drawText("${receipt.weekShieldSaves}", 140f, 920f, statValuePaint)

        canvas.drawText("Avg DeReel / day", 580f, 835f, mutedPaint)
        canvas.drawText(DeReelMetrics.formatDuration(receipt.avgDailyMinutes), 580f, 920f, statValuePaint)

        canvas.drawLine(140f, 995f, w - 140f, 995f, dividerPaint)

        canvas.drawText("Focus grade", 140f, 1082f, mutedPaint)
        canvas.drawText(receipt.focusGrade, 140f, 1168f, statValuePaint)

        canvas.drawText("dereel-4of.pages.dev", 580f, 1160f, mutedPaint)

        return bmp
    }
}
