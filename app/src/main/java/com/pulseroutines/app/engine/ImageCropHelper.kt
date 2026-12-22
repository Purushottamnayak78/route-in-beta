package com.pulseroutines.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Loads user-selected photos with full EXIF orientation correction (fixes Galaxy S24 Ultra
 * portrait photos showing rotated to landscape!) and renders edited square avatars.
 */
object ImageCropHelper {

    fun loadUprightBitmap(context: Context, uri: Uri, maxDimPx: Int = 1280): Bitmap? {
        return runCatching {
            // 1. Read EXIF orientation
            val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            // 2. Decode bounds first to keep memory tiny
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > maxDimPx * 2 || bounds.outHeight / sample > maxDimPx * 2) {
                sample *= 2
            }

            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f); matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f); matrix.postScale(-1f, 1f)
                }
            }

            if (matrix.isIdentity) raw
            else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        }.getOrNull()
    }

    /**
     * Renders a crisp 512x512 square upright avatar applying rotation, zoom, pan, and brightness.
     */
    fun renderEditedAvatar(
        source: Bitmap,
        rotationDegrees: Float,
        zoom: Float,
        panXFraction: Float,
        panYFraction: Float,
        brightness: Float,
        outputSizePx: Int = 512
    ): Bitmap {
        val rotMatrix = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, rotMatrix, true)

        val output = Bitmap.createBitmap(outputSizePx, outputSizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val baseScale = maxOf(
            outputSizePx.toFloat() / rotated.width.toFloat(),
            outputSizePx.toFloat() / rotated.height.toFloat()
        )
        val finalScale = baseScale * zoom.coerceIn(1f, 3f)
        val drawW = rotated.width * finalScale
        val drawH = rotated.height * finalScale
        val left = (outputSizePx - drawW) / 2f + (panXFraction * outputSizePx * 0.45f)
        val top = (outputSizePx - drawH) / 2f + (panYFraction * outputSizePx * 0.45f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val b = brightness.coerceIn(-40f, 40f)
        if (b != 0f) {
            paint.colorFilter = ColorMatrixColorFilter(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, b,
                        0f, 1f, 0f, 0f, b,
                        0f, 0f, 1f, 0f, b,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }

        val drawMatrix = Matrix().apply {
            postScale(finalScale, finalScale)
            postTranslate(left, top)
        }
        canvas.drawBitmap(rotated, drawMatrix, paint)
        return output
    }

    fun saveAvatar(context: Context, bitmap: Bitmap): String {
        val file = File(context.filesDir, "profile_photo.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        return file.absolutePath
    }
}
