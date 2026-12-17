package com.example.aplikasiaplikasiusulanmahasiswav.util

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.max
import kotlin.math.min

/**
 * Pratinjau crop persegi dengan masker lingkaran untuk foto profil,
 * mendukung geser (pan) dan cubit (pinch-to-zoom) tanpa library eksternal.
 */
class CircleCropImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var sourceBitmap: Bitmap? = null
    private val imageMatrix = Matrix()
    private val matrixValues = FloatArray(9)

    private var minScale = 1f
    private var maxScale = 5f

    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDragging = false

    private val cropCircleRect = RectF()
    private val overlayPath = Path()

    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(165, 9, 14, 26)
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2f * resources.displayMetrics.density
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                val bmp = sourceBitmap ?: return false
                val currentScale = getCurrentScale()
                var factor = detector.scaleFactor
                val targetScale = (currentScale * factor).coerceIn(minScale, maxScale)
                factor = targetScale / currentScale
                imageMatrix.postScale(factor, factor, detector.focusX, detector.focusY)
                clampMatrix(bmp)
                invalidate()
                return true
            }
        }
    )

    fun setImageBitmap(bitmap: Bitmap) {
        sourceBitmap = bitmap
        resetTransform()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val diameter = min(w, h) * 0.84f
        val left = (w - diameter) / 2f
        val top = (h - diameter) / 2f
        cropCircleRect.set(left, top, left + diameter, top + diameter)

        overlayPath.reset()
        overlayPath.addRect(0f, 0f, w.toFloat(), h.toFloat(), Path.Direction.CW)
        overlayPath.addOval(cropCircleRect, Path.Direction.CCW)

        resetTransform()
    }

    private fun resetTransform() {
        val bmp = sourceBitmap ?: return
        if (cropCircleRect.width() <= 0f) return

        val scaleX = cropCircleRect.width() / bmp.width.toFloat()
        val scaleY = cropCircleRect.height() / bmp.height.toFloat()
        // Center-crop: isi penuh lingkaran crop
        minScale = max(scaleX, scaleY)
        maxScale = max(minScale * 4f, 4f)

        val dx = cropCircleRect.centerX() - (bmp.width * minScale) / 2f
        val dy = cropCircleRect.centerY() - (bmp.height * minScale) / 2f

        imageMatrix.reset()
        imageMatrix.postScale(minScale, minScale)
        imageMatrix.postTranslate(dx, dy)
        clampMatrix(bmp)
    }

    private fun getCurrentScale(): Float {
        imageMatrix.getValues(matrixValues)
        return matrixValues[Matrix.MSCALE_X]
    }

    private fun clampMatrix(bmp: Bitmap) {
        imageMatrix.getValues(matrixValues)
        val scale = matrixValues[Matrix.MSCALE_X]
        val transX = matrixValues[Matrix.MTRANS_X]
        val transY = matrixValues[Matrix.MTRANS_Y]

        val scaledW = bmp.width * scale
        val scaledH = bmp.height * scale

        val minX = cropCircleRect.right - scaledW
        val maxX = cropCircleRect.left
        val minY = cropCircleRect.bottom - scaledH
        val maxY = cropCircleRect.top

        var fixX = 0f
        var fixY = 0f
        if (transX < minX) fixX = minX - transX
        if (transX > maxX) fixX = maxX - transX
        if (transY < minY) fixY = minY - transY
        if (transY > maxY) fixY = maxY - transY

        if (fixX != 0f || fixY != 0f) {
            imageMatrix.postTranslate(fixX, fixY)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val bmp = sourceBitmap ?: return false
        scaleDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                isDragging = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (isDragging && !scaleDetector.isInProgress && event.pointerCount == 1) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    imageMatrix.postTranslate(dx, dy)
                    clampMatrix(bmp)
                    lastTouchX = event.x
                    lastTouchY = event.y
                    invalidate()
                }
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val remainingIdx = if (event.actionIndex == 0) 1 else 0
                if (remainingIdx < event.pointerCount) {
                    lastTouchX = event.getX(remainingIdx)
                    lastTouchY = event.getY(remainingIdx)
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
            }
        }
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bmp = sourceBitmap
        if (bmp != null) {
            canvas.drawBitmap(bmp, imageMatrix, bitmapPaint)
        }
        canvas.drawPath(overlayPath, scrimPaint)
        canvas.drawOval(cropCircleRect, borderPaint)
    }

    /**
     * Menghasilkan bitmap persegi hasil crop dari area pratinjau lingkaran,
     * dibatasi maksimal [maxOutputPx] x [maxOutputPx].
     */
    fun cropSquareBitmap(maxOutputPx: Int = 512): Bitmap? {
        val bmp = sourceBitmap ?: return null
        if (cropCircleRect.width() <= 0f) return null

        val inverse = Matrix()
        if (!imageMatrix.invert(inverse)) return null

        val mapped = RectF(cropCircleRect)
        inverse.mapRect(mapped)

        val srcLeft = mapped.left.toInt().coerceIn(0, bmp.width - 1)
        val srcTop = mapped.top.toInt().coerceIn(0, bmp.height - 1)
        val srcSize = min(
            mapped.width().toInt().coerceAtLeast(1),
            min(bmp.width - srcLeft, bmp.height - srcTop)
        ).coerceAtLeast(1)

        val square = Bitmap.createBitmap(bmp, srcLeft, srcTop, srcSize, srcSize)
        if (square.width <= maxOutputPx) {
            return square
        }
        val scaled = Bitmap.createScaledBitmap(square, maxOutputPx, maxOutputPx, true)
        if (scaled !== square) {
            square.recycle()
        }
        return scaled
    }
}
