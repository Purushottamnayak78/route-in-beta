package com.pulseroutines.app.engine

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.pulseroutines.app.domain.model.LostModeProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Generates a high-contrast temporary Lost-Mode wallpaper displaying owner return details
 * and backs up the user's original wallpaper privately so it can be restored in one tap.
 */
object WallpaperHelper {

    private const val BACKUP_FILENAME = "original_wallpaper_backup.png"

    private fun backupFile(context: Context): File =
        File(context.filesDir, BACKUP_FILENAME)

    fun hasBackup(context: Context): Boolean = backupFile(context).exists()

    suspend fun applyLostModeWallpaper(
        context: Context,
        profile: LostModeProfile
    ): Boolean = withContext(Dispatchers.IO) {
        val wm = WallpaperManager.getInstance(context)
        try {
            // Backup current wallpaper if not already backed up
            if (!backupFile(context).exists()) {
                runCatching {
                    val currentDrawable = wm.drawable
                    if (currentDrawable is BitmapDrawable && currentDrawable.bitmap != null) {
                        FileOutputStream(backupFile(context)).use { out ->
                            currentDrawable.bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)
                        }
                    }
                }
            }

            val bitmap = renderLostWallpaper(profile)
            wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM)
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun restoreOriginalWallpaper(context: Context): Boolean = withContext(Dispatchers.IO) {
        val file = backupFile(context)
        if (!file.exists()) return@withContext false
        return@withContext try {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: return@withContext false
            val wm = WallpaperManager.getInstance(context)
            wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK or WallpaperManager.FLAG_SYSTEM)
            file.delete()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun renderLostWallpaper(profile: LostModeProfile): Bitmap {
        val width = 1080
        val height = 2400
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Deep obsidian emergency gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(
                    Color.parseColor("#1B0B14"),
                    Color.parseColor("#070A12"),
                    Color.parseColor("#0E1528")
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Accent top pill
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B1522")
        }
        val pillBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FB7185")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val pillRect = RectF(220f, 430f, 860f, 520f)
        canvas.drawRoundRect(pillRect, 45f, 45f, pillPaint)
        canvas.drawRoundRect(pillRect, 45f, 45f, pillBorder)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FB7185")
            textSize = 40f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        canvas.drawText("LOST PHONE", width / 2f, 490f, labelPaint)

        // Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 84f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Please Return", width / 2f, 680f, titlePaint)

        // Card container
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#11172A")
        }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2DD4BF")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val cardRect = RectF(90f, 780f, 990f, 1640f)
        canvas.drawRoundRect(cardRect, 54f, 54f, cardPaint)
        canvas.drawRoundRect(cardRect, 54f, 54f, cardBorder)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val ownerText = profile.ownerName.ifBlank { "Device Owner" }
        canvas.drawText("OWNER", width / 2f, 900f, subPaint)
        val ownerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 62f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(ownerText, width / 2f, 985f, ownerPaint)

        val phoneText = profile.contactPhone.ifBlank { "Contact Owner" }
        canvas.drawText("CALL TO RETURN", width / 2f, 1110f, subPaint)
        val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2DD4BF")
            textSize = 72f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(phoneText, width / 2f, 1205f, phonePaint)

        val msgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 44f
        }
        val layout = StaticLayout.Builder
            .obtain(profile.message, 0, profile.message.length, msgPaint, 780)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(12f, 1f)
            .build()
        canvas.save()
        canvas.translate(150f, 1300f)
        layout.draw(canvas)
        canvas.restore()

        if (profile.rewardNote.isNotBlank()) {
            val rewardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FBBF24")
                textSize = 42f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(profile.rewardNote, width / 2f, 1780f, rewardPaint)
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 34f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Protected by PulseRoutines", width / 2f, 2120f, footerPaint)
        return bitmap
    }
}
