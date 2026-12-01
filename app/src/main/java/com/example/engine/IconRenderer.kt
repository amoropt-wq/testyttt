package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.min

/**
 * Renders adaptive app icons with photo-editor style masks, gradients, padding, and badges
 * into real PNG bitmaps for live preview and APK packaging.
 */
object IconRenderer {

    fun saveBitmapToFile(bitmap: Bitmap, destFile: File): String {
        destFile.parentFile?.mkdirs()
        FileOutputStream(destFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return destFile.absolutePath
    }

    fun decodeUriToInternalFile(context: Context, uri: Uri, destFile: File): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bmp = BitmapFactory.decodeStream(stream) ?: return null
                val scaled = Bitmap.createScaledBitmap(bmp, 512, 512, true)
                saveBitmapToFile(scaled, destFile)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun renderProjectIconBitmap(
        snapshot: ApkProjectSnapshot,
        fallbackIconPath: String?,
        sizePx: Int = 256
    ): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val s = sizePx.toFloat()

        // Create mask path
        val maskPath = createMaskPath(snapshot.iconMaskShape, s)

        // Draw masked layer
        val layerBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val layerCanvas = Canvas(layerBitmap)

        // Background gradient from iconBgColor & secondaryColor
        val bgTop = snapshot.iconBgColor.toInt()
        val bgBottom = shiftLuminance(snapshot.primaryColor.toInt(), 0.72f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, s, s,
                intArrayOf(bgTop, bgBottom),
                null,
                Shader.TileMode.CLAMP
            )
        }
        layerCanvas.drawRect(0f, 0f, s, s, bgPaint)

        // Foreground image or stylized monogram prism
        val sourcePath = snapshot.customIconPath ?: fallbackIconPath
        val fgBitmap = sourcePath?.let { path ->
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(path) else null
        }

        val paddingFraction = (snapshot.iconPaddingDp / 48f).coerceIn(0f, 0.35f)
        val scale = snapshot.iconScale.coerceIn(0.5f, 1.35f)
        val inset = s * paddingFraction
        val drawSpan = (s - inset * 2f) * scale
        val left = (s - drawSpan) / 2f
        val top = (s - drawSpan) / 2f
        val destRect = RectF(left, top, left + drawSpan, top + drawSpan)

        if (fgBitmap != null) {
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            layerCanvas.drawBitmap(fgBitmap, null, destRect, bmpPaint)
        } else {
            // Synthesize crisp geometric emblem with app initial
            val emblemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(48, 255, 255, 255)
                style = Paint.Style.FILL
            }
            val cx = s / 2f
            val cy = s / 2f
            layerCanvas.drawCircle(cx, cy, drawSpan * 0.38f, emblemPaint)

            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = snapshot.accentColor.toInt()
                style = Paint.Style.STROKE
                strokeWidth = s * 0.03f
            }
            layerCanvas.drawCircle(cx, cy, drawSpan * 0.38f, ringPaint)

            val letter = snapshot.appName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = drawSpan * 0.44f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val textY = cy - (textPaint.descent() + textPaint.ascent()) / 2f
            layerCanvas.drawText(letter, cx, textY, textPaint)
        }

        // Apply mask using SRC_IN
        val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        canvas.drawPath(maskPath, maskPaint)
        val xferPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        }
        canvas.drawBitmap(layerBitmap, 0f, 0f, xferPaint)

        // Optional corner badge overlay
        if (snapshot.iconBadge != IconOverlayBadge.NONE) {
            val badgeText = snapshot.iconBadge.label
            val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = snapshot.secondaryColor.toInt()
            }
            val badgeRect = RectF(s * 0.48f, s * 0.68f, s * 0.94f, s * 0.92f)
            canvas.drawRoundRect(badgeRect, s * 0.08f, s * 0.08f, badgeBg)

            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = s * 0.125f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val bx = badgeRect.centerX()
            val by = badgeRect.centerY() - (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f
            canvas.drawText(badgeText, bx, by, badgeTextPaint)
        }

        layerBitmap.recycle()
        return output
    }

    fun toPngBytes(bitmap: Bitmap): ByteArray {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        return stream.toByteArray()
    }

    private fun createMaskPath(shape: IconMaskShape, size: Float): Path {
        val path = Path()
        val rect = RectF(0f, 0f, size, size)
        when (shape) {
            IconMaskShape.CIRCLE -> {
                path.addOval(rect, Path.Direction.CW)
            }
            IconMaskShape.ROUNDED_SQUARE -> {
                val r = size * 0.22f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            IconMaskShape.SQUIRCLE -> {
                val r = size * 0.34f
                path.addRoundRect(rect, r, r, Path.Direction.CW)
            }
            IconMaskShape.TEARDROP -> {
                val r = size * 0.48f
                val corner = size * 0.10f
                val radii = floatArrayOf(r, r, r, r, corner, corner, r, r)
                path.addRoundRect(rect, radii, Path.Direction.CW)
            }
        }
        return path
    }

    private fun shiftLuminance(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = min(255, (Color.red(color) * factor).toInt())
        val g = min(255, (Color.green(color) * factor).toInt())
        val b = min(255, (Color.blue(color) * factor).toInt())
        return Color.argb(a, r, g, b)
    }
}
