package com.example.projectmobile

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import kotlin.math.max
import kotlin.math.min

/**
 * Lightweight frosted-glass container that renders a real downsampled backdrop blur
 * of a sibling source view (e.g. the scrollable fragment container) behind its children.
 * Works reliably on API 24–37 including emulators without extra libraries.
 */
class FrostedGlassContainer @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var blurSource: View? = null
    private var cornerRadiusPx = 22f * resources.displayMetrics.density
    private val downsampleFactor = 6f
    private val blurRadius = 10

    private var blurredBitmap: Bitmap? = null
    private var blurCanvas: Canvas? = null
    private val clipPath = Path()
    private val boundsRect = RectF()
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * resources.displayMetrics.density
    }

    private val srcLoc = IntArray(2)
    private val selfLoc = IntArray(2)
    private var isCapturing = false

    private val scrollListener = ViewTreeObserver.OnScrollChangedListener {
        if (!isCapturing && isShown && blurSource != null) {
            invalidate()
        }
    }

    private val layoutListener = ViewTreeObserver.OnGlobalLayoutListener {
        if (!isCapturing && isShown && blurSource != null) {
            invalidate()
        }
    }

    init {
        setWillNotDraw(false)
        clipChildren = true
        clipToPadding = true
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, cornerRadiusPx)
            }
        }
        applyThemeColors()
    }

    private fun applyThemeColors() {
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        if (isNight) {
            tintPaint.color = Color.argb(170, 30, 25, 22) // ~67% dark espresso frost
            borderPaint.color = Color.argb(95, 245, 239, 232) // subtle warm rim
        } else {
            tintPaint.color = Color.argb(178, 255, 253, 249) // ~70% warm cream frost
            borderPaint.color = Color.argb(145, 255, 255, 255) // crisp specular rim
        }
    }

    fun setBlurSource(source: View) {
        blurSource?.viewTreeObserver?.takeIf { it.isAlive }?.let {
            it.removeOnScrollChangedListener(scrollListener)
            it.removeOnGlobalLayoutListener(layoutListener)
        }
        blurSource = source
        source.viewTreeObserver.addOnScrollChangedListener(scrollListener)
        source.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
        invalidate()
    }

    override fun onDetachedFromWindow() {
        blurSource?.viewTreeObserver?.takeIf { it.isAlive }?.let {
            it.removeOnScrollChangedListener(scrollListener)
            it.removeOnGlobalLayoutListener(layoutListener)
        }
        blurredBitmap?.recycle()
        blurredBitmap = null
        blurCanvas = null
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        boundsRect.set(0f, 0f, w.toFloat(), h.toFloat())
        clipPath.reset()
        clipPath.addRoundRect(boundsRect, cornerRadiusPx, cornerRadiusPx, Path.Direction.CW)
        applyThemeColors()
        invalidateOutline()

        if (w > 0 && h > 0) {
            val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            borderPaint.shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                if (isNight) Color.argb(115, 255, 248, 240) else Color.argb(210, 255, 255, 255),
                if (isNight) Color.argb(45, 224, 109, 68) else Color.argb(85, 184, 66, 27),
                Shader.TileMode.CLAMP
            )
            val bw = max(1, (w / downsampleFactor).toInt())
            val bh = max(1, (h / downsampleFactor).toInt())
            if (blurredBitmap?.width != bw || blurredBitmap?.height != bh) {
                blurredBitmap?.recycle()
                blurredBitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                blurCanvas = Canvas(blurredBitmap!!)
            }
        }
    }

    override fun dispatchDraw(canvas: Canvas) {
        val save = canvas.save()
        canvas.clipPath(clipPath)

        // 1. Capture and blur the pixels behind this glass bar
        val source = blurSource
        val bmp = blurredBitmap
        val bCanvas = blurCanvas
        if (source != null && bmp != null && bCanvas != null && width > 0 && height > 0) {
            captureBackdrop(source, bmp, bCanvas)
            canvas.drawBitmap(bmp, null, boundsRect, bitmapPaint)
        }

        // 2. Frosted translucent tint
        canvas.drawRoundRect(boundsRect, cornerRadiusPx, cornerRadiusPx, tintPaint)

        // 3. Draw sharp children (icons & labels) clipped to rounded pill
        super.dispatchDraw(canvas)

        // 4. Specular glass rim highlight
        val inset = borderPaint.strokeWidth / 2f
        val rimRect = RectF(inset, inset, width - inset, height - inset)
        canvas.drawRoundRect(rimRect, cornerRadiusPx - inset, cornerRadiusPx - inset, borderPaint)

        canvas.restoreToCount(save)
    }

    private fun captureBackdrop(source: View, bmp: Bitmap, bCanvas: Canvas) {
        if (isCapturing) return
        isCapturing = true
        try {
            source.getLocationOnScreen(srcLoc)
            getLocationOnScreen(selfLoc)
            val dx = (selfLoc[0] - srcLoc[0]).toFloat()
            val dy = (selfLoc[1] - srcLoc[1]).toFloat()

            val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            bCanvas.drawColor(if (isNight) 0xFF171412.toInt() else 0xFFF7F3EC.toInt())

            val save = bCanvas.save()
            bCanvas.scale(1f / downsampleFactor, 1f / downsampleFactor)
            bCanvas.translate(-dx, -dy)
            source.draw(bCanvas)
            bCanvas.restoreToCount(save)

            fastBoxBlur(bmp, blurRadius)
        } finally {
            isCapturing = false
        }
    }

    /** Two-pass fast stack/box blur on a tiny downsampled bitmap (~20-35px tall). */
    private fun fastBoxBlur(bitmap: Bitmap, radius: Int) {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 2 || h <= 2 || radius < 1) return

        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        repeat(2) {
            // Horizontal pass
            for (y in 0 until h) {
                val rowOffset = y * w
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                for (x in 0..min(radius, w - 1)) {
                    val c = pixels[rowOffset + x]
                    rSum += (c shr 16) and 0xFF
                    gSum += (c shr 8) and 0xFF
                    bSum += c and 0xFF
                    count++
                }
                for (x in 0 until w) {
                    val r = rSum / count
                    val g = gSum / count
                    val b = bSum / count
                    temp[rowOffset + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

                    val removeX = x - radius
                    if (removeX >= 0) {
                        val c = pixels[rowOffset + removeX]
                        rSum -= (c shr 16) and 0xFF
                        gSum -= (c shr 8) and 0xFF
                        bSum -= c and 0xFF
                        count--
                    }
                    val addX = x + radius + 1
                    if (addX < w) {
                        val c = pixels[rowOffset + addX]
                        rSum += (c shr 16) and 0xFF
                        gSum += (c shr 8) and 0xFF
                        bSum += c and 0xFF
                        count++
                    }
                }
            }
            // Vertical pass
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                for (y in 0..min(radius, h - 1)) {
                    val c = temp[y * w + x]
                    rSum += (c shr 16) and 0xFF
                    gSum += (c shr 8) and 0xFF
                    bSum += c and 0xFF
                    count++
                }
                for (y in 0 until h) {
                    val r = rSum / count
                    val g = gSum / count
                    val b = bSum / count
                    pixels[y * w + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b

                    val removeY = y - radius
                    if (removeY >= 0) {
                        val c = temp[removeY * w + x]
                        rSum -= (c shr 16) and 0xFF
                        gSum -= (c shr 8) and 0xFF
                        bSum -= c and 0xFF
                        count--
                    }
                    val addY = y + radius + 1
                    if (addY < h) {
                        val c = temp[addY * w + x]
                        rSum += (c shr 16) and 0xFF
                        gSum += (c shr 8) and 0xFF
                        bSum += c and 0xFF
                        count++
                    }
                }
            }
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }
}
