package com.mikazuki.pocketfamiliar.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.mikazuki.pocketfamiliar.model.PetProfile
import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import kotlin.math.roundToInt

/**
 * Small, non-interactive top-edge decorations and a temporary visitor.
 * The visitor window is explicitly NOT_TOUCHABLE, so it can never steal taps.
 */
class TopHangoutOverlay(private val context: Context) {
    private val windows = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var swingView: SwingView? = null
    private var swingParams: WindowManager.LayoutParams? = null
    private var visitorView: PetView? = null
    private var visitorParams: WindowManager.LayoutParams? = null

    fun showSwing(centerX: Int, screenWidth: Int) {
        val view = swingView ?: SwingView(context).also { created ->
            val params = overlayParams(dp(104), dp(76), centerX - dp(52), 0, touchable = false)
            if (runCatching { windows.addView(created, params) }.isSuccess) {
                swingView = created
                swingParams = params
            }
        }
        val params = swingParams ?: return
        params.x = (centerX - dp(52)).coerceIn(0, (screenWidth - dp(104)).coerceAtLeast(0))
        runCatching { windows.updateViewLayout(view, params) }
    }

    fun hideSwing() {
        swingView?.let { runCatching { windows.removeView(it) } }
        swingView = null
        swingParams = null
    }

    fun showVisitor(profile: PetProfile, fromLeft: Boolean, sizePx: Int, screenWidth: Int) {
        hideVisitor()
        val view = PetView(context).apply {
            setProfile(profile)
            applyState(if (fromLeft) PetState.WalkRight else PetState.WalkLeft)
        }
        val x = if (fromLeft) -sizePx else screenWidth
        val params = overlayParams(sizePx, sizePx, x, dp(8), touchable = false)
        runCatching { windows.addView(view, params) }.onSuccess {
            visitorView = view
            visitorParams = params
        }
    }

    fun moveVisitor(x: Int, screenWidth: Int) {
        val view = visitorView ?: return
        val params = visitorParams ?: return
        params.x = x.coerceIn(-params.width, screenWidth)
        runCatching { windows.updateViewLayout(view, params) }
        view.tick()
    }

    fun hideVisitor() {
        visitorView?.let { runCatching { windows.removeView(it) } }
        visitorView = null
        visitorParams = null
    }

    fun remove() {
        hideVisitor()
        hideSwing()
    }

    private fun overlayParams(width: Int, height: Int, x: Int, y: Int, touchable: Boolean) =
        WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                (if (touchable) 0 else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE),
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }

    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).roundToInt()

    private class SwingView(context: Context) : View(context) {
        private val rope = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFB78B5B.toInt()
            strokeWidth = 3f * resources.displayMetrics.density
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        private val seat = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF8B5E3C.toInt()
            style = Paint.Style.FILL
        }
        private val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD8B18A.toInt()
            strokeWidth = 2f * resources.displayMetrics.density
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val d = resources.displayMetrics.density
            val cx = width / 2f
            val seatY = height * 0.72f
            canvas.drawLine(cx - 25f * d, 0f, cx - 18f * d, seatY, rope)
            canvas.drawLine(cx + 25f * d, 0f, cx + 18f * d, seatY, rope)
            val shape = Path().apply {
                moveTo(cx - 23f * d, seatY)
                quadTo(cx, seatY + 8f * d, cx + 23f * d, seatY)
                lineTo(cx + 20f * d, seatY + 8f * d)
                quadTo(cx, seatY + 15f * d, cx - 20f * d, seatY + 8f * d)
                close()
            }
            canvas.drawPath(shape, seat)
            canvas.drawLine(cx - 18f * d, seatY + 2f * d, cx + 18f * d, seatY + 2f * d, highlight)
        }
    }
}
