package com.foodmap.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import com.foodmap.util.ImageLoaderUtil
import android.net.Uri

class FoodClusterRenderer(
    private val context: Context,
    private var zoom: Float
) : ClusterRenderer<FoodClusterItem> {

    fun updateZoom(z: Float) { zoom = z }

    override fun getClusterBitmap(clusterSize: Int): Bitmap {
        val density = context.resources.displayMetrics.density
        val size = (56 * density).toInt()
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFF6F00.toInt()
            style = Paint.Style.FILL
            setShadowLayer(4 * density, 1f, 2f, 0x44000000.toInt())
        }
        val r = size / 2f
        canvas.drawCircle(r, r, r - 2 * density, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 2 * density
        }
        canvas.drawCircle(r, r, r - 2 * density, borderPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 18 * density
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        canvas.drawText(clusterSize.toString(), r, r + 6 * density, textPaint)

        return bitmap
    }

    override fun getClusterItemBitmap(item: FoodClusterItem): RenderedMarker {
        return createMarkerBitmap(context, item)
    }

    private fun createMarkerBitmap(context: Context, item: FoodClusterItem): RenderedMarker {
        val density = context.resources.displayMetrics.density
        val bgColor = when (item.entryRating) {
            "夯" -> 0xFFD32F2F.toInt()
            "顶级" -> 0xFFFF6F00.toInt()
            "人上人" -> 0xFFFFC107.toInt()
            "NPC" -> 0xFF78909C.toInt()
            "拉完了" -> 0xFF795548.toInt()
            else -> AndroidColor.GRAY
        }

        // Rating label
        val ratingLabel = item.entryRating

        // Sizing
        val photoSize = (40 * density).toInt()
        val photoRadius = photoSize / 2f
        val borderWidth = 2.5f * density
        val pointerHeight = 8 * density
        val pointerWidth = 6 * density
        val textSpacing = 4 * density

        // Text paint for name (used for measurement)
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11 * density
            isFakeBoldText = true
        }
        val ratingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9 * density
        }

        val maxTextWidth = (50 * density).toInt()
        val nameText = if (namePaint.measureText(item.entryName) > maxTextWidth) {
            var len = item.entryName.length
            while (len > 0 && namePaint.measureText(item.entryName, 0, len) + namePaint.measureText("…") > maxTextWidth) len--
            item.entryName.substring(0, len) + "…"
        } else {
            item.entryName
        }

        val nameWidth = namePaint.measureText(nameText)
        val ratingWidth = ratingPaint.measureText(ratingLabel)
        val textBlockWidth = maxOf(nameWidth, ratingWidth)

        val circleDiameter = photoSize + borderWidth * 2
        val textBlockHeight = 11 * density + 2 * density + 9 * density // name + gap + rating
        val horizontalPad = 4 * density
        val totalWidth = (circleDiameter + textSpacing + textBlockWidth + horizontalPad * 2).toInt().coerceAtLeast(circleDiameter.toInt())
        val totalHeight = (circleDiameter + pointerHeight + 4 * density).toInt()

        val bitmap = Bitmap.createBitmap(totalWidth, totalHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Circle center
        val circleCx = circleDiameter / 2
        val pointerTipY = totalHeight.toFloat()
        val pointerBaseY = pointerTipY - pointerHeight
        val circleCenterY = pointerBaseY - photoRadius - borderWidth

        // Shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x33000000
            style = Paint.Style.FILL
            maskFilter = android.graphics.BlurMaskFilter(3 * density, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(circleCx + 1f, circleCenterY + 1.5f, photoRadius + borderWidth, shadowPaint)

        // Border circle
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(circleCx, circleCenterY, photoRadius + borderWidth, borderPaint)

        // Food photo
        val foodBitmap = try {
            ImageLoaderUtil.loadBitmap(context, Uri.parse(item.photoPath), photoSize, photoSize)
        } catch (_: Exception) { null }

        if (foodBitmap != null) {
            val saveCount = canvas.saveLayer(
                circleCx - photoRadius, circleCenterY - photoRadius,
                circleCx + photoRadius, circleCenterY + photoRadius, null
            )
            val clipPath = Path().apply {
                addCircle(circleCx, circleCenterY, photoRadius, Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            val src = Rect(0, 0, foodBitmap.width, foodBitmap.height)
            val dst = RectF(
                circleCx - photoRadius, circleCenterY - photoRadius,
                circleCx + photoRadius, circleCenterY + photoRadius
            )
            canvas.drawBitmap(foodBitmap, src, dst, Paint(Paint.ANTI_ALIAS_FLAG))
            canvas.restoreToCount(saveCount)
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = bgColor
                style = Paint.Style.FILL
            }
            canvas.drawCircle(circleCx, circleCenterY, photoRadius, fallbackPaint)
            val circleText = when (item.entryRating) {
                "夯" -> "夯"; "顶级" -> "顶"; "人上人" -> "人"; "NPC" -> "N"; else -> "拉"
            }
            val fallbackTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = AndroidColor.WHITE
                textSize = 14 * density
                textAlign = Paint.Align.CENTER
                isFakeBoldText = true
            }
            canvas.drawText(circleText, circleCx, circleCenterY + 5 * density, fallbackTextPaint)
        }

        // Pointer
        val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        val pointerPath = Path().apply {
            moveTo(circleCx - pointerWidth / 2, pointerBaseY)
            lineTo(circleCx + pointerWidth / 2, pointerBaseY)
            lineTo(circleCx, pointerTipY)
            close()
        }
        canvas.drawPath(pointerPath, pointerPaint)

        // Store name + rating text (to the right of the circle)
        val textX = circleDiameter + textSpacing
        val nameBaseline = circleCenterY - 2 * density
        val ratingBaseline = nameBaseline + 11 * density + 2 * density

        namePaint.color = 0xFF222222.toInt()
        namePaint.isAntiAlias = true
        canvas.drawText(nameText, textX, nameBaseline, namePaint)

        ratingPaint.color = bgColor
        ratingPaint.isFakeBoldText = true
        ratingPaint.isAntiAlias = true
        canvas.drawText(ratingLabel, textX, ratingBaseline, ratingPaint)

        // Anchor: pointer tip position relative to bitmap
        val anchorX = circleCx / totalWidth
        val anchorY = 1.0f

        return RenderedMarker(bitmap, anchorX, anchorY)
    }
}
