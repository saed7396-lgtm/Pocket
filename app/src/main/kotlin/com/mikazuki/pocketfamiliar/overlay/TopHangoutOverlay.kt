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

/** Non-interactive top-edge decorations and temporary visitors. */
class TopHangoutOverlay(private val context: Context) {
    private val windows = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private var swingView: SwingView? = null
    private var swingParams: WindowManager.LayoutParams? = null
    private var visitorView: PetView? = null
    private var visitorParams: WindowManager.LayoutParams? = null

    internal fun prepareSwing(profile: SwingMotion.Profile) {
        if (swingView == null) {
            val view = SwingView(context, profile).apply { visibility = View.INVISIBLE }
            val params = overlayParams(dp(profile.widthDp), dp(profile.heightDp), 0, 0, false)
            if (runCatching { windows.addView(view, params) }.isSuccess) {
                swingView = view
                swingParams = params
            }
        }
        swingView?.setSwingProfile(profile)
    }

    fun showSwing(centerX: Int, screenWidth: Int, topY: Int, characterId: String, characterSizePx: Int) {
        val profile = SwingMotion.profileFor(characterId) ?: return
        prepareSwing(profile)
        val view = swingView ?: return
        val params = swingParams ?: return
        val scale = characterSizePx.toFloat() / dp(64).coerceAtLeast(1)
        val width = (dp(profile.widthDp) * scale).roundToInt().coerceAtMost(screenWidth)
        params.width = width
        params.height = (dp(profile.heightDp) * scale).roundToInt()
        params.x = (centerX - width / 2).coerceIn(0, (screenWidth - width).coerceAtLeast(0))
        params.y = topY.coerceAtLeast(0)
        runCatching {
            windows.updateViewLayout(view, params)
            view.visibility = View.VISIBLE
            view.invalidate()
        }
    }
    fun hideSwing() { swingView?.visibility = View.INVISIBLE }

    fun showVisitor(profile: PetProfile, fromLeft: Boolean, sizePx: Int, screenWidth: Int, safeTopY: Int = dp(8)): Boolean {
        hideVisitor()
        val view = PetView(context).apply {
            setProfile(profile)
            applyState(if (fromLeft) PetState.WalkRight else PetState.WalkLeft)
        }
        val x = if (fromLeft) -sizePx else screenWidth
        val params = overlayParams(sizePx, sizePx, x, safeTopY, false)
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
            width,height,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                (if (touchable) 0 else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE),
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.START; this.x=x; this.y=y }
    private fun dp(value: Int): Int = (value * context.resources.displayMetrics.density).roundToInt()

    private class SwingView(context: Context, initialProfile: SwingMotion.Profile) : View(context) {
        private var swingProfile = initialProfile
        private val rope = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color=0xFFB78B5B.toInt(); strokeWidth=3f*resources.displayMetrics.density
            style=Paint.Style.STROKE; strokeCap=Paint.Cap.ROUND
        }
        private val seat = Paint(Paint.ANTI_ALIAS_FLAG).apply { color=0xFF8B5E3C.toInt(); style=Paint.Style.FILL }
        private val highlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color=0xFFD8B18A.toInt(); strokeWidth=2f*resources.displayMetrics.density
            style=Paint.Style.STROKE; strokeCap=Paint.Cap.ROUND
        }
        fun setSwingProfile(profile: SwingMotion.Profile) { swingProfile=profile; invalidate() }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val unit = width.toFloat() / swingProfile.widthDp.coerceAtLeast(1)
            val cx=width/2f
            val seatY=height*swingProfile.seatRatio
            rope.strokeWidth = 3f * unit
            highlight.strokeWidth = 2f * unit
            canvas.save()
            canvas.rotate(SwingMotion.angleDegrees(swingProfile),cx,0f)
            canvas.drawLine(cx-25f*unit,0f,cx-18f*unit,seatY,rope)
            canvas.drawLine(cx+25f*unit,0f,cx+18f*unit,seatY,rope)
            val shape=Path().apply {
                moveTo(cx-23f*unit,seatY); quadTo(cx,seatY+8f*unit,cx+23f*unit,seatY)
                lineTo(cx+20f*unit,seatY+8f*unit); quadTo(cx,seatY+15f*unit,cx-20f*unit,seatY+8f*unit); close()
            }
            canvas.drawPath(shape,seat)
            canvas.drawLine(cx-18f*unit,seatY+2f*unit,cx+18f*unit,seatY+2f*unit,highlight)
            canvas.restore()
            if (visibility==View.VISIBLE) postInvalidateOnAnimation()
        }
    }
}