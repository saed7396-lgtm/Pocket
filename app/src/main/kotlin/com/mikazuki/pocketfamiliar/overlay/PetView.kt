package com.mikazuki.pocketfamiliar.overlay

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.util.Log
import android.view.View
import androidx.core.content.ContextCompat
import com.mikazuki.pocketfamiliar.model.PetProfile
import com.mikazuki.pocketfamiliar.model.PetRegistry
import com.mikazuki.pocketfamiliar.model.SpecialCharacterAnimationController
import com.mikazuki.pocketfamiliar.model.SpecialCharacterPlaybackEngine
import com.mikazuki.pocketfamiliar.model.SpecialCharacterProfile
import com.mikazuki.pocketfamiliar.pet.animation.PetAnimation
import com.mikazuki.pocketfamiliar.pet.animation.PetFrame
import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import kotlin.math.abs
import kotlin.math.sin
import java.util.WeakHashMap

private const val TAG = "PetView"

/** Renders atlas sprites plus procedural motion for single-frame familiar forms. */
class PetView(context: Context) : View(context) {

    private var profile: PetProfile = PetRegistry.all.first()
    private var specialCharacterProfile: SpecialCharacterProfile? = null
    private var specialAnimationController: SpecialCharacterAnimationController? = null
    private var specialPlaybackEngine: SpecialCharacterPlaybackEngine? = SpecialCharacterPlaybackEngine(profile)
    private var playingPlaylistCategory: Boolean = false
    private var specialOverrideAnimation: PetAnimation? = null
    private var specialOverrideCategory: String? = null
    private var currentAnimation: PetAnimation? = null
    private var currentState: PetState = PetState.Idle
    private var currentFrameIndex: Int = 0
    private var lastFrameTimeMs: Long = 0L
    private var frameSpeedMultiplier: Float = 1.0f
    private var playlistPauseUntilMs: Long = 0L
    private var edgeOffsetX: Float = 0f
    private var edgeOffsetY: Float = 0f
    private val visibleBoundsCache = WeakHashMap<Bitmap, MutableMap<Long, Rect>>()
    private var currentDrawable: Drawable? = null
    private var currentAtlasFrame: PetFrame.Atlas? = null
    private var currentAtlasBitmap: Bitmap? = null
    private var flipped: Boolean = false
    private var usingAtlasFallback: Boolean = false
    private var visualColorFilter: ColorFilter? = null
    private var cleanMode: Boolean = true

    private val atlasCache = mutableMapOf<Int, Bitmap>()
    private val assetStripCache = mutableMapOf<String, Bitmap>()
    private val failedAtlasResources = mutableSetOf<Int>()
    private val pixelPaint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        isDither = false
    }
    private val celestialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
    }
    private val celestialParticlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val spiritAuraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f
    }
    private val spiritParticlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val accessoryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    fun setProfile(newProfile: PetProfile) {
        if (newProfile == profile && specialCharacterProfile == null) return
        profile = newProfile
        specialCharacterProfile = null
        specialAnimationController = null
        specialPlaybackEngine = SpecialCharacterPlaybackEngine(newProfile)
        playingPlaylistCategory = false
        specialOverrideAnimation = null
        specialOverrideCategory = null
        playlistPauseUntilMs = 0L
        assetStripCache.clear()
        visualColorFilter = newProfile.visualTint?.let { PorterDuffColorFilter(it, PorterDuff.Mode.SRC_ATOP) }
        pixelPaint.colorFilter = visualColorFilter
        currentAnimation = null
        currentDrawable = null
        currentAtlasFrame = null
        currentAtlasBitmap = null
        currentFrameIndex = 0
        usingAtlasFallback = false
        loadAnimationForCurrentState()
        invalidate()
    }

    fun setCleanMode(enabled: Boolean) {
        if (cleanMode == enabled) return
        cleanMode = enabled
        invalidate()
    }

    fun setAnimationSpeed(multiplier: Float) {
        frameSpeedMultiplier = multiplier.coerceIn(0.1f, 2.0f)
    }

    /** Align visible opaque pixels to an edge, compensating for transparent sprite-sheet padding. */
    fun setScreenEdgeAlignment(atLeft: Boolean, atRight: Boolean, atTop: Boolean, atBottom: Boolean) {
        val bitmap = currentAtlasBitmap
        val frame = currentAtlasFrame
        if (bitmap == null || frame == null || width <= 0 || height <= 0) {
            edgeOffsetX = 0f
            edgeOffsetY = 0f
            return
        }
        val bounds = visibleBounds(bitmap, frame.columns, frame.rows)
        val cellWidth = (bitmap.width / frame.columns).coerceAtLeast(1)
        val cellHeight = (bitmap.height / frame.rows).coerceAtLeast(1)
        val leftInset = bounds.left * width.toFloat() / cellWidth
        val rightInset = (cellWidth - bounds.right) * width.toFloat() / cellWidth
        val topInset = bounds.top * height.toFloat() / cellHeight
        val bottomInset = (cellHeight - bounds.bottom) * height.toFloat() / cellHeight
        edgeOffsetX = when { atLeft -> -leftInset; atRight -> rightInset; else -> 0f }
        edgeOffsetY = when { atTop -> -topInset; atBottom -> bottomInset; else -> 0f }
        invalidate()
    }

    private fun visibleBounds(bitmap: Bitmap, columns: Int, rows: Int): Rect {
        val cacheKey = (columns.toLong() shl 32) or rows.toLong()
        visibleBoundsCache[bitmap]?.get(cacheKey)?.let { return it }

        val cellWidth = (bitmap.width / columns).coerceAtLeast(1)
        val cellHeight = (bitmap.height / rows).coerceAtLeast(1)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        var minX = cellWidth
        var minY = cellHeight
        var maxX = -1
        var maxY = -1
        for (row in 0 until rows) for (column in 0 until columns) {
            val originX = column * cellWidth
            val originY = row * cellHeight
            for (y in 0 until cellHeight) {
                val offset = (originY + y) * bitmap.width + originX
                for (x in 0 until cellWidth) {
                    if ((pixels[offset + x] ushr 24) > 16) {
                        minX = minOf(minX, x)
                        minY = minOf(minY, y)
                        maxX = maxOf(maxX, x)
                        maxY = maxOf(maxY, y)
                    }
                }
            }
        }
        val bounds = if (maxX < minX || maxY < minY) Rect(0, 0, cellWidth, cellHeight)
            else Rect(minX, minY, maxX + 1, maxY + 1)
        visibleBoundsCache.getOrPut(bitmap) { mutableMapOf() }[cacheKey] = bounds
        return bounds
    }

    fun setSpecialCharacterProfile(newProfile: SpecialCharacterProfile?) {
        specialCharacterProfile = newProfile
        specialAnimationController = newProfile?.let(::SpecialCharacterAnimationController)
        specialPlaybackEngine = newProfile?.let(::SpecialCharacterPlaybackEngine)
            ?: SpecialCharacterPlaybackEngine(profile)
        playingPlaylistCategory = false
        playlistPauseUntilMs = 0L
        specialOverrideAnimation = null
        specialOverrideCategory = null
        assetStripCache.clear()
        currentAnimation = null
        currentFrameIndex = 0
        loadAnimationForCurrentState()
    }

    /** Plays a manifest category as a one-shot action, then returns to the current state. */
    fun playSpecialAnimation(
        category: String,
        loop: Boolean = false,
        forceRestart: Boolean = false,
    ): Boolean {
        // Explicit interactions may interrupt and replay the same action.
        if (specialOverrideAnimation != null && !forceRestart) return false
        val animation = specialAnimationController?.animation(category)
            ?: legacyAnimationForCategory(category)
            ?: return false
        playingPlaylistCategory = false
        playlistPauseUntilMs = 0L
        specialOverrideCategory = category
        specialOverrideAnimation = animation.copy(loop = loop)
        currentAnimation = null
        loadAnimationForCurrentState()
        return true
    }

    /** Maps interaction categories onto the closest available built-in action strip. */
    private fun legacyAnimationForCategory(category: String): PetAnimation? = when (category) {
        "idle", "idle_variation" -> profile.idleAnim
        "sleep" -> profile.sleepAnim
        "eat", "drink" -> profile.eatAnim
        "groom", "curious", "shy" -> profile.groomAnim
        "happy", "wave", "surprise", "laugh", "angry" -> profile.happyAnim
        "sad" -> profile.lowBatteryAnim
        "dance", "play" -> profile.musicAnim
        "sit" -> profile.chargingAnim
        "interact", "push" -> profile.holdAnim
        "special_ability", "dash" -> profile.throwAnim
        "hurt", "land" -> profile.hardLandAnim
        "wake_up" -> profile.recoverAnim
        else -> null
    }

    fun applyState(state: PetState) {
        // State updates arrive from several service loops. Re-applying an
        // unchanged state must not select a fresh random idle animation or reset
        // the current strip on every update.
        if (state == currentState) return
        val wasSleeping = currentState is PetState.Sleep || currentState is PetState.DeepSleep
        currentState = state
        val wakeAnimation = if (wasSleeping && state !is PetState.Sleep && state !is PetState.DeepSleep) {
            specialAnimationController?.animation("wake_up")
        } else null

        // A one-shot touch/action animation must finish even if the behavior
        // state machine changes (for example Walk -> Held -> Happy -> Idle).
        // Update its return target instead of cancelling the visible action.
        if (specialOverrideAnimation != null && specialOverrideAnimation?.loop == true) {
            // Looping locomotion/prop animations belong to their current phase only.
            // Leaving the state must release them, otherwise ceiling_crawl can
            // remain stuck over sleep, falling, and landing animations.
            specialOverrideAnimation = null
            specialOverrideCategory = null
            } else if (specialOverrideAnimation != null) {
            // Keep the action visible; the current state or playlist is restored
            // automatically when its final frame completes.
        } else if (wakeAnimation != null) {
            specialOverrideAnimation = wakeAnimation.copy(loop = false)
        } else {
            specialOverrideAnimation = null
            }
        loadAnimationForCurrentState()
    }

    /** Physics-owned states always win; stationary and reaction states keep the playlist moving. */
    private fun canRunAutoplayPlaylist(state: PetState): Boolean =
        state !is PetState.WalkLeft &&
            state !is PetState.WalkRight &&
            state !is PetState.RunLeft &&
            state !is PetState.RunRight &&
            state !is PetState.ClimbLeft &&
            state !is PetState.ClimbRight &&
            state !is PetState.Jumping &&
            state !is PetState.Held &&
            state !is PetState.Thrown &&
            state !is PetState.Falling &&
            state !is PetState.HardLanding

    private fun playlistPauseDurationMs(): Long =
        if (specialCharacterProfile?.id?.equals("Abby", ignoreCase = true) == true) 3_000L else 2_000L

    private fun loadAnimationForCurrentState() {
        val playlistPaused = specialOverrideAnimation == null &&
            canRunAutoplayPlaylist(currentState) && System.currentTimeMillis() < playlistPauseUntilMs
        val playlistAnimation = if (!playlistPaused && specialOverrideAnimation == null && canRunAutoplayPlaylist(currentState)) {
            specialPlaybackEngine?.currentAnimation()
        } else null
        playingPlaylistCategory = playlistAnimation != null
        if (specialOverrideAnimation == null) {
            specialOverrideCategory = if (playingPlaylistCategory) specialPlaybackEngine?.currentCategory() else null
        }
        val newAnim = specialOverrideAnimation
            ?: if (playlistPaused) null else playlistAnimation?.copy(loop = false)
                ?: specialAnimationController?.animationForState(currentState)
                ?: profile.animationForState(currentState)
        // Abby's directional strips face right by default. Mirror them when
        // travelling left so the feet and body face the direction of movement.
        val specialDirectionalFlip = specialCharacterProfile?.id?.equals("Abby", ignoreCase = true) == true &&
            (currentState is PetState.WalkLeft || currentState is PetState.RunLeft ||
                currentState is PetState.ClimbLeft)
        val newFlip = if (specialDirectionalFlip) true else profile.isFlippedForState(currentState)
        if (newAnim != currentAnimation || newFlip != flipped) {
            currentAnimation = newAnim
            currentFrameIndex = 0
            lastFrameTimeMs = System.currentTimeMillis()
            flipped = newFlip
            loadCurrentFrame()
        }
        invalidate()
    }

    fun tick() {
        val now = System.currentTimeMillis()
        if (currentAnimation == null) {
            if (playlistPauseUntilMs > 0L && now >= playlistPauseUntilMs &&
                specialOverrideAnimation == null && canRunAutoplayPlaylist(currentState)
            ) {
                playlistPauseUntilMs = 0L
                loadAnimationForCurrentState()
            }
            return
        }
        var advanced = false
        // Catch up elapsed frames instead of dropping animation time when the
        // main thread is briefly busy. This keeps imported cycles steady.
        while (currentAnimation != null &&
            now - lastFrameTimeMs >= effectiveFrameDurationMs(currentAnimation!!)
        ) {
            val anim = currentAnimation ?: break
            if (specialOverrideAnimation != null && !anim.loop && currentFrameIndex >= anim.frames.lastIndex) {
                specialOverrideAnimation = null
                specialOverrideCategory = null
                currentAnimation = null
                currentFrameIndex = 0
                playlistPauseUntilMs = if (canRunAutoplayPlaylist(currentState)) now + playlistPauseDurationMs() else 0L
                lastFrameTimeMs = now
                loadAnimationForCurrentState()
                advanced = true
                break
            } else if (playingPlaylistCategory && !anim.loop && currentFrameIndex >= anim.frames.lastIndex) {
                specialPlaybackEngine?.advance()
                playingPlaylistCategory = false
                currentAnimation = null
                currentFrameIndex = 0
                playlistPauseUntilMs = now + playlistPauseDurationMs()
                lastFrameTimeMs = now
                loadAnimationForCurrentState()
                advanced = true
                break
            } else {
                lastFrameTimeMs += effectiveFrameDurationMs(anim)
                currentFrameIndex = if (anim.loop) {
                    (currentFrameIndex + 1) % anim.frames.size
                } else {
                    (currentFrameIndex + 1).coerceAtMost(anim.frames.lastIndex)
                }
                loadCurrentFrame()
                advanced = true
            }
        }
        if (advanced) invalidate()
        if (profile.proceduralMotion || usingAtlasFallback) invalidate()
    }

    private fun effectiveFrameDurationMs(animation: PetAnimation): Long =
        (animation.frameDurationMs / frameSpeedMultiplier).toLong().coerceAtLeast(16L)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width
        val h = height
        if (w <= 0 || h <= 0) return

        canvas.save()
        if (specialOverrideCategory == "swing") {
            val swingAngle = sin(SystemClock.uptimeMillis() / 1000f * 2.8f) * 9f
            canvas.rotate(swingAngle, w / 2f, h * 0.18f)
        }
        if (flipped) canvas.scale(-1f, 1f, w / 2f, h / 2f)
        canvas.translate(if (flipped) -edgeOffsetX else edgeOffsetX, edgeOffsetY)
        if (profile.proceduralMotion || usingAtlasFallback) {
            applyProceduralMotion(canvas, w.toFloat(), h.toFloat())
        }

        if (!cleanMode) {
            drawSeraphiCelestialEffects(canvas, w.toFloat(), h.toFloat())
            drawNightSpiritEffects(canvas, w.toFloat(), h.toFloat())
        }
        when (val frame = currentAtlasFrame) {
            null -> currentDrawable?.let { drawable ->
                drawable.colorFilter = visualColorFilter
                drawable.setBounds(0, 0, w, h)
                drawable.draw(canvas)
            }
            else -> currentAtlasBitmap?.let { bitmap ->
                val cellWidth = bitmap.width / frame.columns
                val cellHeight = bitmap.height / frame.rows
                val column = frame.frameIndex % frame.columns
                val row = frame.frameIndex / frame.columns
                val source = Rect(
                    column * cellWidth,
                    row * cellHeight,
                    (column + 1) * cellWidth,
                    (row + 1) * cellHeight,
                )
                canvas.drawBitmap(bitmap, source, Rect(0, 0, w, h), pixelPaint)
            }
        }
        drawCustomAccessory(canvas, w.toFloat(), h.toFloat())
        canvas.restore()
    }

    private fun drawCustomAccessory(canvas: Canvas, w: Float, h: Float) {
        if (profile.id != "custom_familiar") return
        val cx = w * 0.5f
        val top = h * 0.16f
        val accent = profile.visualTint ?: 0xFFFFD98A.toInt()
        accessoryPaint.color = accent
        accessoryPaint.alpha = 245
        accessoryPaint.strokeWidth = (w * 0.025f).coerceAtLeast(2f)
        when (profile.visualAccessory) {
            "halo" -> {
                accessoryPaint.style = Paint.Style.STROKE
                canvas.drawOval(RectF(w * 0.30f, h * 0.08f, w * 0.70f, h * 0.25f), accessoryPaint)
            }
            "crown" -> {
                accessoryPaint.style = Paint.Style.FILL
                val crown = android.graphics.Path().apply {
                    moveTo(w * 0.30f, h * 0.22f); lineTo(w * 0.27f, h * 0.08f)
                    lineTo(w * 0.42f, h * 0.17f); lineTo(cx, h * 0.045f)
                    lineTo(w * 0.58f, h * 0.17f); lineTo(w * 0.73f, h * 0.08f)
                    lineTo(w * 0.70f, h * 0.22f); close()
                }
                canvas.drawPath(crown, accessoryPaint)
            }
            "star" -> {
                accessoryPaint.style = Paint.Style.FILL
                canvas.drawCircle(cx, top, w * 0.075f, accessoryPaint)
                accessoryPaint.color = android.graphics.Color.WHITE
                canvas.drawCircle(cx, top, w * 0.025f, accessoryPaint)
            }
            "bow" -> {
                accessoryPaint.style = Paint.Style.FILL
                canvas.drawCircle(w * 0.34f, h * 0.20f, w * 0.075f, accessoryPaint)
                canvas.drawCircle(w * 0.48f, h * 0.20f, w * 0.075f, accessoryPaint)
                canvas.drawCircle(w * 0.41f, h * 0.20f, w * 0.035f, accessoryPaint)
            }
        }
        accessoryPaint.style = Paint.Style.STROKE
    }

    /** Procedural night-form aura and floating spirit motes complement the single-image art. */
    private fun drawNightSpiritEffects(canvas: Canvas, w: Float, h: Float) {
        val form = when {
            profile.displayName.endsWith("Sparkborn Trickster") -> 0
            profile.displayName.endsWith("Bloom Spirit") -> 1
            profile.displayName.endsWith("Dreamwatch Scholar") -> 2
            else -> return
        }
        val t = SystemClock.uptimeMillis() / 1000f
        val colors = intArrayOf(0xFFFFD84D.toInt(), 0xFFB9F3C8.toInt(), 0xFF8BC9FF.toInt())
        val accent = colors[form]
        spiritAuraPaint.color = accent
        spiritAuraPaint.alpha = (105 + 45 * (sin(t * 2f) + 1f)).toInt().coerceIn(0, 195)
        spiritAuraPaint.strokeWidth = (w * 0.012f).coerceAtLeast(1.5f)
        canvas.drawOval(RectF(w * 0.16f, h * 0.12f, w * 0.84f, h * 0.84f), spiritAuraPaint)
        spiritParticlePaint.color = accent
        for (index in 0 until 5) {
            val angle = t * (0.45f + index * 0.09f) + index * (Math.PI.toFloat() * 2f / 5f)
            val x = w * 0.5f + kotlin.math.cos(angle) * w * 0.37f
            val y = h * 0.5f + kotlin.math.sin(angle) * h * 0.34f
            val radius = (w * (0.012f + 0.006f * (sin(t * 2.5f + index) + 1f))).coerceAtLeast(1.5f)
            canvas.drawCircle(x, y, radius, spiritParticlePaint)
        }
    }

    /** Gives Seraphi's forms a distinct, state-reactive celestial signature. */
    private fun drawSeraphiCelestialEffects(canvas: Canvas, w: Float, h: Float) {
        if (profile.id != "seraphi_astrea" && profile.id != "seraphi_ascended" && profile.id != "seraphi_restored_human") return
        val t = SystemClock.uptimeMillis() / 1000f
        val ascended = profile.id == "seraphi_ascended"
        val restoredHuman = profile.id == "seraphi_restored_human"
        val primary = when { ascended -> 0xFFFFD98A.toInt(); restoredHuman -> 0xFFE7D6FF.toInt(); else -> 0xFFC6A7FF.toInt() }
        val secondary = when { ascended -> 0xFFFFF0C2.toInt(); restoredHuman -> 0xFFFFFFFF.toInt(); else -> 0xFF8E75D8.toInt() }
        val pulse = 0.88f + (sin(t * 2.2f) + 1f) * 0.06f
        celestialPaint.color = primary
        celestialPaint.alpha = (190 * pulse).toInt().coerceIn(0, 255)
        celestialPaint.strokeWidth = (w * 0.018f).coerceAtLeast(2f)
        val halo = RectF(w * 0.27f, h * 0.13f, w * 0.73f, h * 0.29f)
        canvas.drawOval(halo, celestialPaint)
        celestialParticlePaint.color = secondary
        for (index in 0 until 3) {
            val angle = t * (0.8f + index * 0.16f) + index * (Math.PI.toFloat() * 2f / 3f)
            val x = w * 0.5f + kotlin.math.cos(angle) * w * 0.31f
            val y = h * 0.21f + kotlin.math.sin(angle) * h * 0.10f
            val radius = (w * (0.018f + 0.004f * sin(t * 3f + index))).coerceAtLeast(2f)
            canvas.drawCircle(x, y, radius, celestialParticlePaint)
        }
    }

    /** Gives static art readable idle/walk/run/reaction animation. */
       private fun applyProceduralMotion(canvas: Canvas, w: Float, h: Float) {
        val t = SystemClock.uptimeMillis() / 1000f
        val cx = w / 2f
        val cy = h / 2f

        var bob = 0f
        var rotation = 0f
        var scaleX = 1f
        var scaleY = 1f

        when (currentState) {
            is PetState.Idle -> {
                bob = sin(t * 3.2f) * h * 0.018f
                scaleY = 1f + sin(t * 3.2f) * 0.018f
            }
            is PetState.WalkLeft, is PetState.WalkRight, is PetState.ClimbLeft, is PetState.ClimbRight -> {
                bob = -abs(sin(t * 8f)) * h * 0.045f
                rotation = sin(t * 8f) * 3.5f
            }
            is PetState.RunLeft, is PetState.RunRight, is PetState.StepActivity -> {
                bob = -abs(sin(t * 12f)) * h * 0.065f
                rotation = sin(t * 12f) * 6f
                scaleX = 1.035f
                scaleY = 0.975f
            }
            is PetState.Sleep, is PetState.DeepSleep, is PetState.Charging, is PetState.LowBattery -> {
                scaleX = 1.04f + sin(t * 2f) * 0.012f
                scaleY = 0.95f - sin(t * 2f) * 0.008f
                bob = h * 0.025f
            }
            is PetState.Happy, is PetState.Music, is PetState.Grooming, is PetState.Eating -> {
                bob = -abs(sin(t * 7f)) * h * 0.075f
                rotation = sin(t * 7f) * 5f
                scaleX = 1.03f
                scaleY = 1.03f
            }
            is PetState.Held -> rotation = sin(t * 4f) * 7f
            is PetState.Thrown, is PetState.Falling, is PetState.Jumping -> rotation = sin(t * 9f) * 11f
            is PetState.HardLanding -> {
                scaleX = 1.10f
                scaleY = 0.84f
                bob = h * 0.06f
            }
            is PetState.Recovering -> {
                scaleX = 1f + sin(t * 5f) * 0.025f
                scaleY = 1f - sin(t * 5f) * 0.025f
            }
        }

        canvas.translate(0f, bob)
        canvas.rotate(rotation, cx, cy)
        canvas.scale(scaleX, scaleY, cx, cy)
    }

    private fun loadCurrentFrame() {
        val anim = currentAnimation ?: return
        when (val frame = anim.frames[currentFrameIndex]) {
            is PetFrame.Resource -> {
                usingAtlasFallback = false
                currentAtlasFrame = null
                currentAtlasBitmap = null
                currentDrawable = ContextCompat.getDrawable(context, frame.resId)
            }
            is PetFrame.Atlas -> {
                if (frame.resId in failedAtlasResources) {
                    usePreviewFallback(frame.resId)
                    return
                }

                val decoded = runCatching {
                    atlasCache.getOrPut(frame.resId) { decodeAtlasBitmap(frame.resId) }
                }.onFailure { error ->
                    Log.e(TAG, "Atlas decode failed for ${profile.id} resource ${frame.resId}; using preview fallback", error)
                }.getOrNull()

                if (decoded == null) {
                    failedAtlasResources += frame.resId
                    usePreviewFallback(frame.resId)
                } else {
                    usingAtlasFallback = false
                    currentDrawable = null
                    currentAtlasFrame = frame
                    currentAtlasBitmap = decoded
                }
            }
            is PetFrame.AssetStrip -> {
                val decoded = runCatching {
                    assetStripCache.getOrPut(frame.assetPath) {
                        context.assets.open(frame.assetPath).use { stream ->
                            BitmapFactory.decodeStream(stream)
                                ?: throw IllegalArgumentException("Unable to decode ${frame.assetPath}")
                        }
                    }
                }.onFailure { error ->
                    Log.e(TAG, "Special sprite strip decode failed: ${frame.assetPath}", error)
                }.getOrNull()

                if (decoded == null) {
                    usePreviewFallback(0)
                } else {
                    usingAtlasFallback = false
                    currentDrawable = null
                    currentAtlasFrame = PetFrame.Atlas(
                        resId = 0,
                        frameIndex = frame.frameIndex,
                        columns = frame.frameCount,
                        rows = 1,
                    )
                    currentAtlasBitmap = decoded
                }
            }
        }
    }

    /**
     * A bad or truncated art asset must never take down the overlay service.
     * Fall back to the character preview and keep state-aware procedural motion
     * until a valid atlas is packaged in a later build.
     */
    private fun usePreviewFallback(failedResId: Int) {
        usingAtlasFallback = true
        currentAtlasFrame = null
        currentAtlasBitmap = null
        currentDrawable = ContextCompat.getDrawable(context, profile.previewResId)
            ?: ContextCompat.getDrawable(context, PetRegistry.all.first().previewResId)
        Log.w(TAG, "Using preview fallback for ${profile.id}; failed atlas resource=$failedResId")
    }

    private fun decodeAtlasBitmap(resId: Int): Bitmap {
        BitmapFactory.decodeResource(resources, resId)?.let { return it }
        runCatching {
            resources.openRawResource(resId).use { stream -> BitmapFactory.decodeStream(stream) }
        }.getOrNull()?.let { return it }

        val drawable = ContextCompat.getDrawable(context, resId)
            ?: throw IllegalArgumentException("Unable to load sprite atlas resource $resId")
        if (drawable is BitmapDrawable && drawable.bitmap != null) return drawable.bitmap

        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 1
        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bitmap ->
            val raster = Canvas(bitmap)
            drawable.setBounds(0, 0, width, height)
            drawable.draw(raster)
        }
    }
}
