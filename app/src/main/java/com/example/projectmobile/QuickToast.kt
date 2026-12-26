package com.example.projectmobile

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat

object QuickToast {

    enum class Type(val accentHex: Int, val borderHex: Int) {
        SUCCESS(0xFF2E6A41.toInt(), 0xCC7EC493.toInt()),
        INFO(0xFFB8421B.toInt(), 0xCCE06D44.toInt()),
        ERROR(0xFF9B2C2C.toInt(), 0xCCE57A7A.toInt())
    }

    private const val TAG = "QuickBiteFloatingToast"
    private val mainHandler = Handler(Looper.getMainLooper())
    private var dismissRunnable: Runnable? = null

    fun show(
        context: Context,
        message: String,
        type: Type = inferType(message),
        longDuration: Boolean = false
    ) {
        val activity = findActivity(context)
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            Toast.makeText(context, message, if (longDuration) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
            return
        }

        val rootContent = activity.findViewById<FrameLayout>(android.R.id.content) ?: return
        rootContent.post {
            // Remove any existing floating banner first so messages never stack awkwardly
            dismissRunnable?.let { mainHandler.removeCallbacks(it) }
            val existing = rootContent.findViewWithTag<View>(TAG)
            if (existing != null) {
                rootContent.removeView(existing)
            }

            val banner = LayoutInflater.from(activity)
                .inflate(R.layout.view_quick_toast, rootContent, false)
            banner.tag = TAG

            val icon = banner.findViewById<ImageView>(R.id.quickToastIcon)
            val text = banner.findViewById<TextView>(R.id.quickToastMessage)
            text.text = message

            // Crisp dark-espresso surface with semantic colored border & icon badge
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 14f * activity.resources.displayMetrics.density
                setColor(0xF51F1A17.toInt())
                setStroke((1.3f * activity.resources.displayMetrics.density).toInt(), type.borderHex)
            }
            banner.background = bg
            ViewCompat.setBackgroundTintList(icon, ColorStateList.valueOf(type.accentHex))
            icon.setImageResource(
                when (type) {
                    Type.ERROR -> R.drawable.ic_qb_delete
                    Type.INFO -> R.drawable.ic_qb_dish
                    Type.SUCCESS -> R.drawable.ic_toast_check
                }
            )

            val params = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                val hMargin = (18 * activity.resources.displayMetrics.density).toInt()
                val topMargin = (20 * activity.resources.displayMetrics.density).toInt()
                setMargins(hMargin, topMargin, hMargin, 0)
            }

            banner.alpha = 0f
            banner.translationY = -72f
            rootContent.addView(banner, params)

            banner.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(220L)
                .setInterpolator(DecelerateInterpolator())
                .start()

            fun removeBanner() {
                if (banner.parent == null) return
                banner.animate()
                    .alpha(0f)
                    .translationY(-56f)
                    .setDuration(180L)
                    .withEndAction { rootContent.removeView(banner) }
                    .start()
            }

            banner.setOnClickListener {
                dismissRunnable?.let { mainHandler.removeCallbacks(it) }
                removeBanner()
            }

            val runnable = Runnable { removeBanner() }
            dismissRunnable = runnable
            mainHandler.postDelayed(runnable, if (longDuration) 3200L else 2200L)
        }
    }

    private fun inferType(message: String): Type {
        val lower = message.lowercase()
        return when {
            lower.contains("delete") || lower.contains("removed") || lower.contains("error") ||
                lower.contains("cannot") || lower.contains("sign in") || lower.contains("no longer") ||
                lower.contains("enter ") || lower.contains("no saved") -> Type.ERROR
            lower.contains("added") || lower.contains("updated") || lower.contains("saved") ||
                lower.contains("placed") || lower.contains("created") || lower.contains("welcome") -> Type.SUCCESS
            else -> Type.INFO
        }
    }

    private fun findActivity(context: Context): Activity? {
        var ctx: Context? = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }
}
