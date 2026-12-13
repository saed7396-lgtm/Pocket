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
    private var specialOverrideAnimation: PetAnimation? = null
    private var specialOverrideCategory: String? = null
    private var musicOverrideActive: Boolean = false
    private var activeSwingProfile: SwingMotion.Profile? = null
    private var currentAnimation: PetAnimation? = null
    private var currentState: PetState = PetState.Idle
    private var currentFrameIndex: Int = 0
    private var lastFrameTimeMs: Long = 0L
    private var frameSpeedMultiplier: Float = 1.0f
    private var edgeOffsetX: Float = 0f
    private var edgeOffsetY: Float = 0f
    private val visibleBoundsCache = WeakHashMap<Bitmap, MutableMap<Long, Rect>>()
    private val frameAlphaBoundsCache = WeakHashMap<Bitmap, MutableMap<Long, Rect>>()
    private var currentDrawable: Drawable? = null
    private var currentAtlasFrame: PetFrame.Atlas? = null
    private var currentAtlasBitmap: Bitmap? = null
    private var flipped: Boolean = false
    private var usingAtlasFallback: Boolean = false
    private var visualColorFilter: ColorFilter? = null

    private val atlasCache = mutableMapOf<Int, Bitmap>()
    private val assetStripCache = mutableMapOf<String, Bitmap>()
    private val failedAtlasResources = mutableSetOf<Int>()
    private val pixelPaint = Paint().apply {
        isAntiAlias = false
        isFilterBitmap = false
        isDither = false
    }
    private val accessoryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    fun setProfile(newProfile: PetProfile) {
        if (newProfile == profile && specialCharacterProfile == null && currentAnimation != null) return
        profile = newProfile
        specialCharacterProfile = null
        specialAnimationController = null
        specialOverrideAnimation = null
        specialOverrideCategory = null
        musicOverrideActive = false
        activeSwingProfile = null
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
        if (profile.usesSpecialCharacterRuntime && newProfile == null) {
            Log.e(TAG, "Special-character pack unavailable for ${profile.id}; unrelated fallback artwork is disabled")
        }
        specialCharacterProfile = newProfile
        specialAnimationController = newProfile?.let(::SpecialCharacterAnimationController)
        specialOverrideAnimation = null
        specialOverrideCategory = null
        musicOverrideActive = false
        activeSwingProfile = null
        assetStripCache.clear()
        currentAnimation = null
        currentFrameIndex = 0
        loadAnimationForCurrentState()
    }

    fun hasSpecialAnimation(category: String): Boolean =
        specialCharacterProfile?.animations?.containsKey(category) == true

    /** Plays a manifest category using its authored loop flag unless explicitly overridden. */
    fun playSpecialAnimation(
        category: String,
        loop: Boolean? = null,
        forceRestart: Boolean = false,
    ): Boolean {
        // A fresh touch may interrupt music or a looping environmental pose,
        // but it must not cut off another one-shot emotional/physical reaction.
        if (specialOverrideAnimation != null && !musicOverrideActive &&
            specialOverrideAnimation?.loop == false && !forceRestart
        ) return false
        val swingProfile = if (category == "swing") {
            if (!hasSpecialAnimation("swing")) return false
            SwingMotion.profileFor(specialCharacterProfile?.id.orEmpty()) ?: return false
        } else null
        val animation = if (specialAnimationController != null) {
            specialAnimationController?.animationForPlayback(category, loop)
        } else {
            animationForCategory(category)?.let { candidate ->
                if (loop == null) candidate else candidate.copy(loop = loop)
            }
        } ?: return false
        activeSwingProfile = swingProfile
        specialOverrideCategory = category
        specialOverrideAnimation = animation
        musicOverrideActive = false
        currentAnimation = null
        loadAnimationForCurrentState()
        return true
    }

    /**
     * Music-owned one-shots can be interrupted immediately by touch and physics.
     * Other authored one-shots, such as landing and throwing, retain their behavior.
     */
    fun playMusicAnimation(category: String): Boolean {
        // Never replace a higher-priority non-music one-shot (landing, throw, etc.).
        if (specialOverrideAnimation != null && !musicOverrideActive) return false
        val animation = animationForCategory(category) ?: return false
        specialOverrideCategory = category
        specialOverrideAnimation = animation.copy(loop = false)
        musicOverrideActive = true
        currentAnimation = null
        loadAnimationForCurrentState()
        return true
    }

    /** Holds a quiet idle pose during the natural breath between music phrases. */
    fun playMusicRest(): Boolean {
        if (specialOverrideAnimation != null && !musicOverrideActive) return false
        val animation = specialAnimationController?.animation("idle")
            ?: (if (profile.usesSpecialCharacterRuntime) null else profile.idleAnim)
            ?: return false
        specialOverrideCategory = "idle"
        specialOverrideAnimation = animation.copy(loop = true)
        musicOverrideActive = true
        currentAnimation = null
        loadAnimationForCurrentState()
        return true
    }

    fun cancelMusicAnimation() {
        if (!musicOverrideActive) return
        musicOverrideActive = false
        specialOverrideAnimation = null
        specialOverrideCategory = null
        currentAnimation = null
        loadAnimationForCurrentState()
    }

    private fun animationForCategory(category: String): PetAnimation? =
        specialAnimationController?.animation(category)
            ?: if (profile.usesSpecialCharacterRuntime) null else legacyAnimationForCategory(category)

    /** Maps interaction categories onto the closest available built-in action strip. */
    private fun legacyAnimationForCategory(category: String): PetAnimation? = when (category) {
        "idle", "idle_variation" -> profile.idleAnim
        "sleep" -> profile.sleepAnim
        "eat", "drink" -> profile.eatAnim
        "groom" -> profile.groomAnim
        // Standard packs have one authored reaction strip. Use it as the
        // neutral closest fallback for social/emotional triggers, not idle.
        "curious", "shy", "confused", "happy", "wave", "surprise", "laugh", "angry", "interact" -> profile.happyAnim
        "sad" -> profile.lowBatteryAnim
        "dance", "play" -> profile.musicAnim
        "sit" -> profile.chargingAnim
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
        val wasMusic = currentState is PetState.Music
        currentState = state
        if (wasMusic && state !is PetState.Music && musicOverrideActive) {
            musicOverrideActive = false
            specialOverrideAnimation = null
            specialOverrideCategory = null
        }
        // Wake-up is a grounded idle transition, not a visual override for
        // walking, climbing, falling, being thrown, or other physics-owned states.
        val wakeAnimation = if (wasSleeping && state is PetState.Idle) {
            specialAnimationController?.animation("wake_up")
        } else null

        // A one-shot touch/action animation must finish even if the behavior
        // state machine changes. The current state becomes its return target.
        if (wakeAnimation != null) {
            // Waking is a deliberate transition and must replace a looping
            // ambient prop animation such as swing or ceiling crawl.
            specialOverrideCategory = "wake_up"
            specialOverrideAnimation = wakeAnimation.copy(loop = false)
            activeSwingProfile = null
            musicOverrideActive = false
        } else if (specialOverrideAnimation != null && specialOverrideAnimation?.loop == true) {
            // Looping locomotion/prop animations belong to their current phase only.
            // Leaving the state must release them, otherwise ceiling_crawl can
            // remain stuck over sleep, falling, and landing animations.
            specialOverrideAnimation = null
            specialOverrideCategory = null
            activeSwingProfile = null
        } else if (specialOverrideAnimation != null) {
            // Keep the action visible; the current state is restored automatically
            // when its final frame completes.
        } else {
            specialOverrideAnimation = null
        }
        loadAnimationForCurrentState()
    }

    /** Physics-owned states drive locomotion; idle reactions remain character-profile controlled. */
    private fun loadAnimationForCurrentState() {
        if (profile.usesSpecialCharacterRuntime && specialAnimationController == null) {
            currentAnimation = null
            currentDrawable = null
            currentAtlasFrame = null
            currentAtlasBitmap = null
            usingAtlasFallback = false
            invalidate()
            return
        }
        val newAnim = specialOverrideAnimation
            ?: specialAnimationController?.animationForState(currentState)
            ?: profile.animationForState(currentState)
        // Manifest-driven special characters use the same directional convention.
        // Flip leftward locomotion consistently instead of hard-coding individual IDs.
        val specialDirectionalFlip = specialCharacterProfile != null &&
            !specialCharacterProfile!!.id.equals("red_bouncer", ignoreCase = true) &&
            (currentState is PetState.WalkLeft || currentState is PetState.RunLeft ||
                currentState is PetState.ClimbLeft || currentState is PetState.CeilingCrawlLeft)
        val newFlip = if (specialDirectionalFlip) true else profile.isFlippedForState(currentState)
        if (newAnim != currentAnimation || newFlip != flipped) {
            currentAnimation = newAnim
            currentFrameIndex = 0
            lastFrameTimeMs = SystemClock.uptimeMillis()
            flipped = newFlip
            loadCurrentFrame()
        }
        invalidate()
    }

    fun tick() {
        val anim = currentAnimation
        if (anim == null) return
        val now = SystemClock.uptimeMillis()
        if (now - lastFrameTimeMs >= effectiveFrameDurationMs(anim)) {
            // Advance at most one frame per render tick. Catch-up loops made
            // animations skip through several frames after a delayed UI frame,
            // which looked like random bursts of playback speed.
            if (specialOverrideAnimation != null && !anim.loop && currentFrameIndex >= anim.frames.lastIndex) {
                val completedCategory = specialOverrideCategory
                specialOverrideAnimation = null
                specialOverrideCategory = null
                activeSwingProfile = null
                musicOverrideActive = false
                currentAnimation = null
                currentFrameIndex = 0
                lastFrameTimeMs = now
                // A natural sleep exit plays wake_up first, then settles into
                // Abby's authored looping sit pose. The loop is released by
                // the next real state transition or interaction.
                val postWakeSit = if (
                    completedCategory == "wake_up" &&
                    currentState is PetState.Idle &&
                    specialCharacterProfile?.id.equals("Abby", ignoreCase = true)
                ) {
                    specialAnimationController?.animationForPlayback("sit", loopOverride = true)
                } else null
                if (postWakeSit != null) {
                    specialOverrideCategory = "sit"
                    specialOverrideAnimation = postWakeSit
                }
                loadAnimationForCurrentState()
            } else {
                currentFrameIndex = if (anim.loop) {
                    if (currentFrameIndex >= anim.frames.lastIndex) anim.loopStartFrame else currentFrameIndex + 1
                } else {
                    (currentFrameIndex + 1).coerceAtMost(anim.frames.lastIndex)
                }
                lastFrameTimeMs = now
                loadCurrentFrame()
            }
            invalidate()
        }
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
        activeSwingProfile?.let { swing ->
            canvas.rotate(SwingMotion.angleDegrees(swing), w / 2f, 0f)
            canvas.translate(0f, SwingMotion.characterVerticalOffsetPx(h, resources.displayMetrics.density, swing))
        }
        if (flipped) canvas.scale(-1f, 1f, w / 2f, h / 2f)
        canvas.translate(if (flipped) -edgeOffsetX else edgeOffsetX, edgeOffsetY)
        if (profile.proceduralMotion || usingAtlasFallback) {
            applyProceduralMotion(canvas, w.toFloat(), h.toFloat())
        }

        when (val frame = currentAtlasFrame) {
            null -> currentDrawable?.let { drawable ->
                drawable.colorFilter = visualColorFilter
                drawable.setBounds(0, 0, w, h)
                drawable.draw(canvas)
            }
            else -> currentAtlasBitmap?.let { bitmap ->
                if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0 ||
                    frame.columns <= 0 || frame.rows <= 0
                ) {
                    Log.e(TAG, "Skipping invalid atlas frame for ${profile.id}: bitmap=${bitmap.width}x${bitmap.height}, grid=${frame.columns}x${frame.rows}")
                    return@let
                }
                val cellWidth = bitmap.width / frame.columns
                val cellHeight = bitmap.height / frame.rows
                if (cellWidth <= 0 || cellHeight <= 0) {
                    Log.e(TAG, "Skipping atlas with empty cells for ${profile.id}: bitmap=${bitmap.width}x${bitmap.height}, grid=${frame.columns}x${frame.rows}")
                    return@let
                }
                val maxFrames = frame.columns.toLong() * frame.rows.toLong()
                val safeIndex = if (frame.frameIndex.toLong() in 0 until maxFrames) {
                    frame.frameIndex
                } else {
                    Log.e(TAG, "Atlas frame index ${frame.frameIndex} outside ${frame.columns}x${frame.rows} grid for ${profile.id}; using first frame")
                    0
                }
                val column = safeIndex % frame.columns
                val row = safeIndex / frame.columns
                val left = (column * cellWidth).coerceIn(0, bitmap.width - 1)
                val top = (row * cellHeight).coerceIn(0, bitmap.height - 1)
                val right = ((column + 1) * cellWidth).coerceIn(left + 1, bitmap.width)
                val bottom = ((row + 1) * cellHeight).coerceIn(top + 1, bitmap.height)
                val source = Rect(left, top, right, bottom)
                if (profile.usesSpecialCharacterRuntime && specialCharacterProfile != null) {
                    drawNormalizedSpecialFrame(canvas, bitmap, source, w, h)
                } else {
                    canvas.drawBitmap(bitmap, source, Rect(0, 0, w, h), pixelPaint)
                }
            }
        }
        drawCustomAccessory(canvas, w.toFloat(), h.toFloat())
        canvas.restore()
    }

    /**
     * Normalize the opaque character silhouette to the idle pose's visual footprint.
     * Sprite sheets often have inconsistent transparent margins between actions;
     * rendering each complete cell stretched to the view makes the character
     * appear to shrink/grow. Crop to opaque pixels and fit against an idle-derived
     * target box, preserving aspect ratio and a shared horizontal/bottom anchor.
     */
    private fun drawNormalizedSpecialFrame(
        canvas: Canvas,
        bitmap: Bitmap,
        cell: Rect,
        viewWidth: Int,
        viewHeight: Int,
    ) {
        val profile = specialCharacterProfile ?: run {
            canvas.drawBitmap(bitmap, cell, Rect(0, 0, viewWidth, viewHeight), pixelPaint)
            return
        }
        val frameBounds = alphaBoundsForFrame(bitmap, cell)
        val idleFrame = profile.animations["idle"]?.frames?.firstOrNull() as? PetFrame.AssetStrip
        val idleBitmap = idleFrame?.let { strip ->
            runCatching {
                assetStripCache.getOrPut(strip.assetPath) {
                    context.assets.open(strip.assetPath).use { stream ->
                        BitmapFactory.decodeStream(stream)
                            ?: throw IllegalArgumentException("Unable to decode ${strip.assetPath}")
                    }
                }
            }.getOrNull()
        }
        val idleBounds = if (idleBitmap != null && idleFrame != null) {
            val idleCellWidth = (idleBitmap.width / idleFrame.columns).coerceAtLeast(1)
            val idleCellHeight = (idleBitmap.height / idleFrame.rows).coerceAtLeast(1)
            alphaBoundsForFrame(idleBitmap, Rect(0, 0, idleCellWidth, idleCellHeight))
        } else {
            Rect(0, 0, profile.frameWidth, profile.frameHeight)
        }

        val sourceWidth = frameBounds.width().coerceAtLeast(1)
        val sourceHeight = frameBounds.height().coerceAtLeast(1)
        val targetWidth = viewWidth * idleBounds.width().coerceAtLeast(1).toFloat() / profile.frameWidth
        val targetHeight = viewHeight * idleBounds.height().coerceAtLeast(1).toFloat() / profile.frameHeight
        val scale = minOf(targetWidth / sourceWidth, targetHeight / sourceHeight)
            .takeIf { it.isFinite() && it > 0f } ?: 1f
        val drawWidth = sourceWidth * scale
        val drawHeight = sourceHeight * scale
        val targetCenterX = viewWidth / 2f
        val idleBottom = viewHeight * idleBounds.bottom.toFloat() / profile.frameHeight
        val destination = RectF(
            targetCenterX - drawWidth / 2f,
            idleBottom - drawHeight,
            targetCenterX + drawWidth / 2f,
            idleBottom,
        )
        canvas.drawBitmap(bitmap, frameBounds, destination, pixelPaint)
    }

    /** Alpha bounds for one atlas cell, including its row and column offset. */
    private fun alphaBoundsForFrame(bitmap: Bitmap, cell: Rect): Rect {
        val cacheKey = (cell.top.toLong() shl 32) or (cell.left.toLong() and 0xFFFFFFFFL)
        frameAlphaBoundsCache[bitmap]?.get(cacheKey)?.let { return it }

        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) {
            return Rect(0, 0, 1, 1)
        }
        // A malformed/out-of-grid frame can start exactly at bitmap.width/height.
        // coerceAtLeast(1) alone would then ask getPixels() to read past the edge.
        // Clamp the origin to the final valid pixel and guarantee a non-empty,
        // fully in-bounds rectangle before touching the bitmap.
        val left = cell.left.coerceIn(0, bitmap.width - 1)
        val top = cell.top.coerceIn(0, bitmap.height - 1)
        val right = cell.right.coerceIn(left + 1, bitmap.width)
        val bottom = cell.bottom.coerceIn(top + 1, bitmap.height)
        if (left != cell.left || top != cell.top || right != cell.right || bottom != cell.bottom) {
            Log.e(TAG, "Clamped invalid sprite cell $cell to Rect($left, $top, $right, $bottom) for bitmap ${bitmap.width}x${bitmap.height}")
        }
        val cellWidth = right - left
        val cellHeight = bottom - top
        val pixels = IntArray(cellWidth * cellHeight)
        bitmap.getPixels(pixels, 0, cellWidth, left, top, cellWidth, cellHeight)

        var minX = cellWidth
        var minY = cellHeight
        var maxX = -1
        var maxY = -1
        for (y in 0 until cellHeight) {
            val rowOffset = y * cellWidth
            for (x in 0 until cellWidth) {
                if ((pixels[rowOffset + x] ushr 24) > 16) {
                    minX = minOf(minX, x)
                    minY = minOf(minY, y)
                    maxX = maxOf(maxX, x)
                    maxY = maxOf(maxY, y)
                }
            }
        }
        val bounds = if (maxX < minX || maxY < minY) Rect(left, top, right, bottom)
            else Rect(left + minX, top + minY, left + maxX + 1, top + maxY + 1)
        frameAlphaBoundsCache.getOrPut(bitmap) { mutableMapOf() }[cacheKey] = bounds
        return bounds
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
            is PetState.WalkLeft, is PetState.WalkRight, is PetState.ClimbLeft, is PetState.ClimbRight,
            is PetState.CeilingCrawlLeft, is PetState.CeilingCrawlRight -> {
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
                    val bitmap = assetStripCache.getOrPut(frame.assetPath) {
                        context.assets.open(frame.assetPath).use { stream ->
                            BitmapFactory.decodeStream(stream)
                                ?: throw IllegalArgumentException("Unable to decode ${frame.assetPath}")
                        }
                    }
                    if (profile.usesSpecialCharacterRuntime) {
                        val manifest = specialCharacterProfile
                            ?: throw IllegalStateException("Missing special-character manifest for ${profile.id}")
                        require(frame.frameCount > 0 && frame.frameIndex in 0 until frame.frameCount)
                        require(frame.columns > 0 && frame.rows > 0 && frame.frameCount <= frame.columns * frame.rows)
                        require(bitmap.width == frame.columns * manifest.frameWidth && bitmap.height == frame.rows * manifest.frameHeight) {
                            "Invalid sprite-sheet dimensions for ${frame.assetPath}: ${bitmap.width}x${bitmap.height}; expected ${frame.columns * manifest.frameWidth}x${frame.rows * manifest.frameHeight}"
                        }
                    }
                    bitmap
                }.onFailure { error ->
                    Log.e(TAG, "Special sprite strip validation/decode failed for ${profile.id}: ${frame.assetPath}", error)
                }.getOrNull()

                if (decoded == null) {
                    usePreviewFallback(0)
                } else {
                    usingAtlasFallback = false
                    currentDrawable = null
                    currentAtlasFrame = PetFrame.Atlas(
                        resId = 0,
                        frameIndex = frame.frameIndex,
                        columns = frame.columns,
                        rows = frame.rows,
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
        if (profile.usesSpecialCharacterRuntime) {
            usingAtlasFallback = false
            currentAtlasFrame = null
            currentAtlasBitmap = null
            currentDrawable = null
            currentAnimation = null
            Log.e(TAG, "Special-character asset failed for ${profile.id}; refusing unrelated preview fallback (resource=$failedResId)")
            invalidate()
            return
        }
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
