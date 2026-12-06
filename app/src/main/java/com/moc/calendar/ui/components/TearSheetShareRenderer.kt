package com.moc.calendar.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.domain.lunar.VietnameseLunarCalendar
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import kotlin.random.Random

/**
 * Renders a high-resolution (1080x1440px) print-style retro tear-off calendar PNG
 * for sharing custom milestone pages (e.g. "Happy Birthday Mom") or printing.
 */
object TearSheetShareRenderer {

    fun renderCustomSheetBitmap(
        date: LocalDate,
        customTitle: String,
        subtitle: String,
        language: AppLanguage,
        stampLabel: String
    ): Bitmap {
        val w = 1080
        val h = 1440
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bgCream = 0xFFE8D5A3.toInt()
        val stain = 0xFFCDB57A.toInt()
        val redInk = 0xFFD8452B.toInt()
        val redThin = 0xFFE67A55.toInt()
        val darkInk = 0xFF1E2A2B.toInt()
        val tealBar = 0xFF3E6B6C.toInt()
        val appBg = 0xFFEFE2C6.toInt()

        c.drawColor(appBg)

        // Hard offset shadow
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = darkInk
        c.drawRect(56f, 96f, w - 34f, h - 44f, p)

        // Teal metal hanging bar
        p.color = tealBar
        c.drawRect(44f, 44f, w - 44f, 128f, p)
        p.color = darkInk
        p.style = Paint.Style.STROKE
        p.strokeWidth = 8f
        c.drawRect(44f, 44f, w - 44f, 128f, p)

        p.style = Paint.Style.FILL
        p.color = appBg
        c.drawCircle(w * 0.25f, 86f, 16f, p)
        c.drawCircle(w * 0.75f, 86f, 16f, p)
        p.color = darkInk
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        c.drawCircle(w * 0.25f, 86f, 16f, p)
        c.drawCircle(w * 0.75f, 86f, 16f, p)

        // Main cream sheet
        p.style = Paint.Style.FILL
        p.color = bgCream
        c.drawRect(44f, 128f, w - 44f, h - 56f, p)

        // Tea stains
        p.color = (0x66FFFFFF and stain) or 0x55000000
        c.drawCircle(140f, h - 180f, 130f, p)
        c.drawCircle(w - 130f, h - 220f, 100f, p)

        // Sheet outline
        p.style = Paint.Style.STROKE
        p.strokeWidth = 8f
        p.color = darkInk
        c.drawRect(44f, 128f, w - 44f, h - 56f, p)

        // Rough Red-Orange top ink block (~46% height, misregistered +6px)
        p.style = Paint.Style.FILL
        p.color = redInk
        val blockRect = RectF(96f, 180f, w - 88f, 760f)
        c.drawRect(blockRect, p)
        p.color = redThin
        for (i in 0..4) {
            val y = 240f + i * 105f
            c.drawRect(108f, y, w - 102f, y + 18f, p)
        }

        // Cream linocut medallion & dark ink star/emblem
        p.color = bgCream
        c.drawCircle(w / 2f, 470f, 185f, p)
        p.color = darkInk
        p.style = Paint.Style.STROKE
        p.strokeWidth = 14f
        c.drawCircle(w / 2f, 470f, 160f, p)

        // Tilted rubber stamp badge
        c.save()
        c.rotate(-6f, 220f, 240f)
        p.style = Paint.Style.FILL
        p.color = bgCream
        c.drawRect(116f, 198f, 344f, 260f, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        p.color = darkInk
        c.drawRect(116f, 198f, 344f, 260f, p)
        p.style = Paint.Style.FILL
        p.textSize = 28f
        p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        p.textAlign = Paint.Align.CENTER
        c.drawText(stampLabel.uppercase().take(12), 230f, 239f, p)
        c.restore()

        // Custom Title inside/below medallion
        p.color = darkInk
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        p.textSize = if (customTitle.length > 18) 42f else 54f
        c.drawText(customTitle.take(32), w / 2f, 845f, p)

        p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        p.textSize = 26f
        p.color = redInk
        c.drawText(subtitle.uppercase().take(40), w / 2f, 895f, p)

        // Huge worn day numeral
        p.color = darkInk
        p.textSize = 290f
        p.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c.drawText(date.dayOfMonth.toString(), w / 2f, 1210f, p)

        // Speckled stencil wear flecks over big numeral
        val rng = Random(date.dayOfYear * 31)
        p.color = bgCream
        repeat(110) {
            val sx = 350f + rng.nextFloat() * 380f
            val sy = 960f + rng.nextFloat() * 270f
            c.drawCircle(sx, sy, 3f + rng.nextFloat() * 6f, p)
        }

        // Flanking metadata
        val lunar = VietnameseLunarCalendar.solarToLunar(date)
        val (weekday, monthYear) = LunarLocalization.formatWeekdayAndMonth(date, language)
        p.color = darkInk
        p.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        p.textSize = 24f
        p.textAlign = Paint.Align.LEFT
        c.drawText(weekday.take(12), 92f, 1080f, p)
        c.drawText(monthYear.take(14), 92f, 1125f, p)

        p.textAlign = Paint.Align.RIGHT
        p.color = redInk
        c.drawText(LunarLocalization.lunarShort(lunar, language), w - 92f, 1080f, p)
        p.color = darkInk
        c.drawText(LunarLocalization.dayCanChi(lunar.julianDay, language), w - 92f, 1125f, p)

        // Footer watermark
        p.textAlign = Paint.Align.CENTER
        p.textSize = 20f
        p.color = darkInk
        c.drawText("MỐC · ${LunarLocalization.formatDateByLanguage(date, language)}", w / 2f, h - 92f, p)

        return bmp
    }

    fun shareBitmapPng(context: Context, bitmap: Bitmap, shareTitle: String): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "shared_sheets").apply { mkdirs() }
            val outFile = File(dir, "moc_sheet_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, shareTitle)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, shareTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
    }
}
