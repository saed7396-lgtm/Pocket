package com.mikazuki.pocketfamiliar.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.mikazuki.pocketfamiliar.model.PetProfile
import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import kotlin.math.sin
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

    /** Add the swing before the familiar window so it stays visually behind the character. */
    fun prepareSwing() {
        if (swingView != null) return
        val view = SwingView(context).apply { visibility = View.INVISIBLE }
        val params = overlayParams(dp(104), dp(76), 0, 0, touchable = false)
        if (runCatching { windows.addView(view, params) }.isSuccess) {
            swingView = view
            swingParams = params
        }
    }

    fun showSwing(centerX: Int, screenWidth: Int) {
        if (swingView == null) prepareSwing()
        val view = swingView ?: return
        val params = swingParams ?: return
        params.x = (centerX - dp(52)).coerceIn(0, (screenWidth - dp(104)).coerceAtLeast(0))
        runCatching {
            windows.updateViewLayout(view, params)
            view.visibility = View.VISIBLE
            view.invalidate()
        }
    }

    fun hideSwing() {
        swingView?.visibility = View.INVISIBLE
    }

    fun showVisitor(profile: PetProfile, fromLeft: Boolean, sizePx: Int, screenWidth: Int): Boolean {
        hideVisitor()
        val view = PetView(context).apply {
            setProfile(profile)
            applyState(if (fromLeft) PetState.WalkRight else PetState.WalkLeft)
        }
        val x = if (fromLeft) -sizePx else screenWidth
        val params = overlayParams(sizePx, sizePx, x, dp(8), touchable = false)
        return runCatching { windows.addView(view, params) }.onSuccess {
            visitorView = view
            visitorParams = params
        }.isSuccess
    }

    fun updateVisitorSize(sizePx: Int) {
        val view = visitorView ?: return
        val params = visitorParams ?: return
        params.width = sizePx.coerceAtLeast(dp(24))
        params.height = params.width
        runCatching { windows.updateViewLayout(view, params) }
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
        swingView?.let { runCatching { windows.removeView(it) } }
        swingView = null
        swingParams = null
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
            val angle = sin(SystemClock.uptimeMillis() / 1000f * 2.8f) * 9f
            canvas.save()
            canvas.rotate(angle, cx, 0f)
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
            canvas.restore()
            if (visibility == View.VISIBLE) postInvalidateOnAnimation()
        }
    }
}
