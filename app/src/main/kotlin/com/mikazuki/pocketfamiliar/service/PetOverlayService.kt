package com.mikazuki.pocketfamiliar.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.ComponentName
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.core.app.NotificationCompat
import com.mikazuki.pocketfamiliar.MainActivity
import com.mikazuki.pocketfamiliar.R
import com.mikazuki.pocketfamiliar.data.FamiliarGameplayRepository
import com.mikazuki.pocketfamiliar.data.FamiliarMemoryRepository
import com.mikazuki.pocketfamiliar.data.FamiliarProgressRepository
import com.mikazuki.pocketfamiliar.data.PetSettingsRepository
import com.mikazuki.pocketfamiliar.model.FamiliarAchievement
import com.mikazuki.pocketfamiliar.model.FamiliarAchievements
import com.mikazuki.pocketfamiliar.model.FamiliarReward
import com.mikazuki.pocketfamiliar.model.FamiliarRewardEngine
import com.mikazuki.pocketfamiliar.model.PetRegistry
import com.mikazuki.pocketfamiliar.model.PetSettings
import com.mikazuki.pocketfamiliar.model.SpecialCharacterRepository
import com.mikazuki.pocketfamiliar.model.SpecialCharacterInteractionCategories
import com.mikazuki.pocketfamiliar.model.TouchInteraction
import com.mikazuki.pocketfamiliar.overlay.PetOverlayManager
import com.mikazuki.pocketfamiliar.overlay.CharacterRestingSpots
import com.mikazuki.pocketfamiliar.overlay.TopHangoutOverlay
import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import com.mikazuki.pocketfamiliar.pet.behavior.PetStateMachine
import com.mikazuki.pocketfamiliar.pet.behavior.isAirborne
import com.mikazuki.pocketfamiliar.pet.behavior.isClimbing
import com.mikazuki.pocketfamiliar.pet.behavior.isWalking
import com.mikazuki.pocketfamiliar.pet.behavior.isRunning
import com.mikazuki.pocketfamiliar.pet.physics.ForcedTransition
import com.mikazuki.pocketfamiliar.pet.physics.ImpactSeverity
import com.mikazuki.pocketfamiliar.pet.physics.PetPhysicsEngine
import com.mikazuki.pocketfamiliar.util.BatteryMonitor
import com.mikazuki.pocketfamiliar.util.MusicPlaybackDebouncer
import com.mikazuki.pocketfamiliar.model.MusicAnimationDirector
import com.mikazuki.pocketfamiliar.model.MusicAnimationPlaylistFactory
import com.mikazuki.pocketfamiliar.util.StepTracker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random
import kotlin.math.hypot

private const val TAG = "PetOverlayService"
private const val NOTIFICATION_ID = 1001
private const val CHANNEL_ID = "pocket_familiar_overlay"
private const val THROW_THRESHOLD_PX_S = 550f
private const val SOFT_CATCH_SPEED_PX_S = 650f
private const val STEP_REWARD_CHUNK = 250
private const val AIR_TIME_REWARD_SECONDS = 3f
private const val ORBIT_ACHIEVEMENT_SECONDS = 5f

const val ACTION_STOP_SERVICE = "com.mikazuki.pocketfamiliar.STOP"
const val ACTION_TOGGLE_CHARACTER = "com.mikazuki.pocketfamiliar.TOGGLE_CHARACTER"
const val ACTION_DEBUG_STATE = "com.mikazuki.pocketfamiliar.DEBUG_STATE"
const val EXTRA_DEBUG_STATE = "debug_state"

class PetOverlayService : Service() {
    companion object {
        @Volatile
        var characterRunning: Boolean = false
            private set
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var overlayManager: PetOverlayManager
    private lateinit var hangoutOverlay: TopHangoutOverlay
    private lateinit var physics: PetPhysicsEngine
    private lateinit var stateMachine: PetStateMachine
    private lateinit var batteryMonitor: BatteryMonitor
    private lateinit var stepTracker: StepTracker
    private lateinit var settingsRepository: PetSettingsRepository
    private lateinit var progressRepository: FamiliarProgressRepository
    private lateinit var gameplayRepository: FamiliarGameplayRepository
    private lateinit var memoryRepository: FamiliarMemoryRepository
    private lateinit var displayManager: DisplayManager
    private lateinit var powerManager: PowerManager

    private var settings: PetSettings = PetSettings()
    private var tickJob: Job? = null
    private var musicWatchJob: Job? = null
    private var musicAnimationJob: Job? = null
    private val musicAnimationDirector = MusicAnimationDirector()
    private var batteryWatchJob: Job? = null
    private var musicPlaybackActive = false
    private val musicPlaybackDebouncer = MusicPlaybackDebouncer()
    private var stateBeforeMusic: PetState? = null
    private var isOverlayRunning = false
    private var startupInProgress = false
    private var settingsLoaded = false
    private var displayListenerRegistered = false
    private var currentJuggleCombo = 0
    private var touchGestureConsumed = false
    private var lastHapticImpactCount = 0
    private var lastHapticAtMs = 0L
    private var nextTouchReactionAllowedAtMs = 0L
    private var pendingRewardSteps = 0
    private lateinit var sensorManager: SensorManager
    private var rotationSensor: Sensor? = null
    private var gravitySensor: Sensor? = null
    private var gyroRegistered = false
    private var gravityRegistered = false
    private var tiltRoll = 0f
    private var gravityInverted = false
    private var keyboardWasVisible = false
    private var keyboardLoopStage = 0
    private var keyboardLoopStartsLeft = true
    private var restActive = false
    private var restTargetX = 0f
    private var restTimerMs = Random.nextLong(18_000L, 30_001L).toFloat()
    private var restDurationMs = 0f
    private var restUseSwing = false
    private var restStage = 0
    private var restWallLeft = true
    private var visitorTimerMs = 60_000f
    private var visitorActive = false
    private var visitorX = 0f
    private var visitorDirection = 1f
    private var autoHighJumpCooldownMs = Random.nextLong(18_000L, 32_001L).toFloat()
    private var pendingAutomaticHighJump = false
    private var autonomousHighJumpEnabled = false
    private var redBouncerThrowPending = false
    private var redBouncerFallBounceUntilMs = 0L

    private val rotationListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return
            val matrix = FloatArray(9)
            val orientation = FloatArray(3)
            SensorManager.getRotationMatrixFromVector(matrix, event.values)
            SensorManager.getOrientation(matrix, orientation)
            tiltRoll = orientation[2]
            // Roll remains the steering input. Gravity direction comes from the accelerometer,
            // whose Y axis changes sign when the handset is turned upside down in portrait.

        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val gravityListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type != Sensor.TYPE_ACCELEROMETER || event.values.size < 2) return
            val verticalAcceleration = event.values[1]
            val invertedNow = when {
                verticalAcceleration < -5.5f -> true
                verticalAcceleration > 5.5f -> false
                else -> gravityInverted
            }
            physics.gravityDirection = if (invertedNow) -1f else 1f
            if (invertedNow != gravityInverted) {
                gravityInverted = invertedNow
                val state = stateMachine.currentState
                if (isOverlayRunning && !keyboardWasVisible &&
                    !stateMachine.holdSleep &&
                    state !is PetState.Held && !state.isAirborne &&
                    !state.isClimbing
                ) {
                    physics.velocityX = 0f
                    physics.velocityY = if (invertedNow) -90f else 90f
                    stateMachine.forceState(PetState.Falling)
                }
            }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayChanged(displayId: Int) {
            if (isOverlayRunning) {
                updateScreenDimensions()
                updateGyroscopeRegistration()
            }
        }
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
    }

    override fun onCreate() {
        super.onCreate()
        settingsRepository = PetSettingsRepository(applicationContext)
        progressRepository = FamiliarProgressRepository(applicationContext)
        gameplayRepository = FamiliarGameplayRepository(applicationContext)
        memoryRepository = FamiliarMemoryRepository(applicationContext)
        batteryMonitor = BatteryMonitor(applicationContext)
        stepTracker = StepTracker(applicationContext, ::onSteps)
        displayManager = getSystemService(DisplayManager::class.java)
        powerManager = getSystemService(PowerManager::class.java)
        sensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        gravitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        physics = PetPhysicsEngine()
        hangoutOverlay = TopHangoutOverlay(applicationContext)

        stateMachine = PetStateMachine(
            scope = serviceScope,
            onStateChanged = ::onPetStateChanged,
            isSleepEnabled = { settings.sleepEnabled },
            behaviorProfile = { activeProfile().behavior },
        )

        overlayManager = PetOverlayManager(
            context = applicationContext,
            onDragStarted = ::onDragStarted,
            onDragMoved = ::onDragMoved,
            onDragReleased = ::onDragReleased,
            onTouchInteraction = ::onTouchInteraction,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_SERVICE) {
            if (isOverlayRunning) pauseCharacter()
            return START_STICKY
        }
        val requestedDebugState = intent?.takeIf { it.action == ACTION_DEBUG_STATE }
            ?.getStringExtra(EXTRA_DEBUG_STATE)

        createNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, buildNotification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }

        if (!Settings.canDrawOverlays(this)) {
            Log.e(TAG, "Overlay permission not granted")
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_TOGGLE_CHARACTER) {
            if (isOverlayRunning) {
                pauseCharacter()
                return START_STICKY
            }
            // If preferences are loaded, resume directly. Otherwise use the normal
            // startup path so the first tile tap uses the saved familiar settings.
            if (settingsLoaded && !startupInProgress) {
                resumeCharacter()
                return START_STICKY
            }
            if (startupInProgress) return START_STICKY
        }

        if (isOverlayRunning) {
            requestedDebugState?.let(::forceDebugState)
            return START_STICKY
        }
        if (settingsLoaded && !startupInProgress) {
            resumeCharacter()
            return START_STICKY
        }
        // Guard startup itself: repeated start commands may arrive while the first settings read is suspended.
        if (startupInProgress) return START_STICKY
        startupInProgress = true

        batteryMonitor.register()
        stepTracker.register()
        if (!displayListenerRegistered) {
            displayManager.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
            displayListenerRegistered = true
        }

        serviceScope.launch {
            try {
                settings = settingsRepository.settingsFlow.first()
                settingsLoaded = true
                startOverlay()
                startupInProgress = false
                startBatteryReactionWatcher()
                updateForegroundNotification()
                requestedDebugState?.let(::forceDebugState)

                settingsRepository.settingsFlow.collect { newSettings ->
                    applySettings(newSettings)
                }
            } catch (cancelled: CancellationException) {
                startupInProgress = false
                throw cancelled
            } catch (error: Throwable) {
                startupInProgress = false
                Log.e(TAG, "Overlay startup or settings collection failed", error)
                stopSelf()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        startupInProgress = false
        tickJob?.cancel()
        musicWatchJob?.cancel()
        musicAnimationJob?.cancel()
        batteryWatchJob?.cancel()
        stateBeforeMusic = null
        stateMachine.stop()
        batteryMonitor.unregister()
        stepTracker.unregister()
        if (displayListenerRegistered) {
            displayManager.unregisterDisplayListener(displayListener)
            displayListenerRegistered = false
        }
        unregisterGyroscope()
        overlayManager.remove()
        hangoutOverlay.remove()
        serviceScope.cancel()
        isOverlayRunning = false
        characterRunning = false
        requestQuickSettingsTileUpdate()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startOverlay() {
        val sw = overlayManager.getScreenWidth()
        val sh = overlayManager.getScreenHeight()
        val nb = overlayManager.getNavBarHeightPx()
        val profile = activeProfile()

        hangoutOverlay.prepareSwing()
        visitorTimerMs = nextVisitorDelayMs()
        overlayManager.create(settings.petSize, sw / 2, sh / 4)
        overlayManager.setProfile(profile)
        overlayManager.setCleanMode(settings.cleanMode)
        val specialCharacter = loadActiveSpecialCharacter()
        autonomousHighJumpEnabled = specialCharacter?.autonomousHighJumpEnabled == true
        overlayManager.setSpecialCharacterProfile(specialCharacter)
        overlayManager.setAnimationSpeed(settings.animationSpeed)

        physics.apply {
            this.profile = profile.physics
            screenWidth = sw
            screenHeight = sh
            bottomInsetPx = nb
            petWidth = overlayManager.petSizePx
            petHeight = overlayManager.petSizePx
            x = (sw / 2 - petWidth / 2).toFloat()
            y = (sh / 4).toFloat()
        }

        isOverlayRunning = true
        characterRunning = true
        requestQuickSettingsTileUpdate()
        stateMachine.start()
        startTickLoop()
        updateGyroscopeRegistration()
        startMusicPlaybackWatcher()
    }

    private fun pauseCharacter() {
        if (!isOverlayRunning) return

        tickJob?.cancel()
        tickJob = null
        musicWatchJob?.cancel()
        musicWatchJob = null
        musicAnimationJob?.cancel()
        musicAnimationJob = null
        batteryWatchJob?.cancel()
        batteryWatchJob = null
        musicPlaybackActive = false
        stateBeforeMusic = null

        stateMachine.forceState(PetState.Idle)
        stateMachine.stop()
        unregisterGyroscope()
        batteryMonitor.unregister()
        stepTracker.unregister()
        overlayManager.remove()
        hangoutOverlay.remove()

        restActive = false
        restStage = 0
        restDurationMs = 0f
        visitorActive = false
        isOverlayRunning = false
        characterRunning = false
        requestQuickSettingsTileUpdate()
        updateForegroundNotification()
    }

    private fun resumeCharacter() {
        if (isOverlayRunning || !Settings.canDrawOverlays(this)) return

        batteryMonitor.register()
        stepTracker.register()
        startOverlay()
        startBatteryReactionWatcher()
        updateForegroundNotification()
    }

    private fun requestQuickSettingsTileUpdate() {
        PocketFamiliarTileService.requestTileUpdate(this)
    }

    private fun updateForegroundNotification() {
        // Update the existing foreground-service notification through the service API.
        // This avoids posting a separate notification that would require POST_NOTIFICATIONS.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                buildNotification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
    }

    /**
     * Battery reactions are short ambient responses, never movement overrides.
     * They wait for idle rather than freezing a walk mid-stride, then return
     * through the state machine's normal reaction timer.
     */
    private fun startBatteryReactionWatcher() {
        batteryWatchJob?.cancel()
        batteryWatchJob = serviceScope.launch {
            var previousReaction: PetState? = null
            batteryMonitor.batteryState.collect { battery ->
                val reaction = when {
                    battery.isCharging -> PetState.Charging
                    battery.isLow -> PetState.LowBattery
                    else -> null
                }
                if (reaction == previousReaction) return@collect
                previousReaction = reaction

                val state = stateMachine.currentState
                val canReact = !stateMachine.holdSleep && !keyboardWasVisible && !restActive &&
                    !visitorActive && state is PetState.Idle
                if (canReact && reaction != null) {
                    stateMachine.forceState(reaction)
                } else if (reaction == null &&
                    (state is PetState.Charging || state is PetState.LowBattery)
                ) {
                    stateMachine.forceState(PetState.Idle)
                }
            }
        }
    }

    /**
     * Prefer Android media-session playback state when Notification Access is enabled.
     * AudioManager remains a no-permission fallback for apps that do not publish sessions.
     * The debouncer filters short focus changes and noisy OEM playback transitions.
     */
    private fun startMusicPlaybackWatcher() {
        musicWatchJob?.cancel()
        musicWatchJob = serviceScope.launch {
            val audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
            val mediaSessionManager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            val listenerComponent = ComponentName(this@PetOverlayService, MusicSessionNotificationListener::class.java)

            while (true) {
                val sessionPlaying = try {
                    mediaSessionManager.getActiveSessions(listenerComponent).any { controller ->
                        val state = controller.playbackState?.state
                        state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING
                    }
                } catch (securityError: SecurityException) {
                    false
                } catch (error: RuntimeException) {
                    Log.w(TAG, "Media-session query failed; using AudioManager fallback", error)
                    false
                }

                val audioActive = runCatching { audioManager.isMusicActive }.getOrDefault(false)
                val rawPlaying = sessionPlaying || audioActive
                musicPlaybackDebouncer.update(rawPlaying, SystemClock.elapsedRealtime())?.let { playing ->
                    musicPlaybackActive = playing
                    Log.d(TAG, "music playback " + (if (playing) "started" else "stopped") + " (session=" + sessionPlaying + ", audio=" + audioActive + ")")
                    if (playing) {
                        val special = loadActiveSpecialCharacter()
                        val discoveryId = if (special != null) settings.selectedPetId else activeProfile().id
                        memoryRepository.discover(discoveryId, "music_first")
                    }
                }

                reconcileMusicAnimationState()
                delay(500L)
            }
        }
    }

    /**
     * Music may replace only calm states. Walking, climbing, interaction, and
     * all physics states retain control; music mode can begin once the familiar
     * naturally returns to idle. This avoids music freezing movement.
     */
    /**
     * Each familiar owns an independent ordered playlist cursor. The playlist
     * pauses whenever another state takes control and resumes at its next cue.
     */
    private fun startMusicAnimationPlaylist() {
        musicAnimationJob?.cancel()
        val profile = activeProfile()
        val special = loadActiveSpecialCharacter()
        val playlist = MusicAnimationPlaylistFactory.create(profile, special)
        val style = special?.musicPerformanceStyle ?: profile.musicPerformanceStyle
        // Manifest characters use their own manifest ID even when their shared
        // fallback physics profile is the base Pet profile.
        val characterId = if (special != null) settings.selectedPetId.lowercase() else profile.id
        musicAnimationJob = serviceScope.launch {
            while (musicPlaybackActive && stateMachine.currentState is PetState.Music) {
                val cue = musicAnimationDirector.peek(characterId, playlist, style)
                if (cue == null) {
                    delay(1_000L)
                    continue
                }
                if (overlayManager.playMusicAnimation(cue.category)) {
                    musicAnimationDirector.advance(characterId, playlist)
                    delay(cue.durationMs)
                    if (cue.pauseAfterMs > 0L && musicPlaybackActive && stateMachine.currentState is PetState.Music) {
                        overlayManager.playMusicRest()
                        delay(cue.pauseAfterMs)
                    }
                } else {
                    // A higher-priority one-shot is still finishing. Retry this
                    // same cue instead of skipping it or cutting that animation short.
                    delay(250L)
                }
            }
        }
    }

    private fun reconcileMusicAnimationState() {
        val state = stateMachine.currentState
        if (musicPlaybackActive) {
            val canEnterMusic = !stateMachine.holdSleep && !keyboardWasVisible &&
                (state is PetState.Idle || state is PetState.Sleep || state is PetState.DeepSleep)
            if (canEnterMusic && state !is PetState.Music) {
                if (stateBeforeMusic == null) stateBeforeMusic = state
                stateMachine.forceState(PetState.Music)
            }
        } else {
            if (state is PetState.Music) {
                stateMachine.forceState(stateBeforeMusic ?: PetState.Idle)
            }
            stateBeforeMusic = null
        }
    }

    /**
     * Match the simulation rate to the work currently visible on screen.
     * Physics and direct interaction retain a 60 Hz cadence; ambient states
     * use fewer wakeups, and Android Battery Saver reduces the rate further.
     * When the display is off, the overlay is invisible, so its frame loop sleeps.
     */
    private fun nextTickDelayMs(): Long {
        val state = stateMachine.currentState
        val batterySaver = powerManager.isPowerSaveMode
        return when {
            keyboardWasVisible || visitorActive || state.isAirborne || state.isClimbing ||
                state.isWalking || state.isRunning || state is PetState.Held ->
                if (batterySaver) 33L else 16L
            state is PetState.Music || state is PetState.Happy ||
                state is PetState.Grooming || state is PetState.Eating ->
                if (batterySaver) 66L else 33L
            state is PetState.Sleep || state is PetState.DeepSleep ||
                state is PetState.Charging || state is PetState.LowBattery -> 100L
            else -> if (batterySaver) 66L else 33L
        }
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            var lastMs = SystemClock.elapsedRealtime()
            while (true) {
                delay(if (powerManager.isInteractive) nextTickDelayMs() else 1_000L)
                val now = SystemClock.elapsedRealtime()
                if (!powerManager.isInteractive) {
                    // Do not accumulate a giant physics delta while the screen is off.
                    lastMs = now
                    continue
                }
                val delta = ((now - lastMs) / 1000f).coerceAtMost(0.1f)
                lastMs = now
                tick(delta)
            }
        }
    }

    private fun tick(delta: Float) {
        val imeInset = overlayManager.getImeInsetPx()
        val keyboardVisible = imeInset > 0
        if (keyboardVisible != keyboardWasVisible) {
            keyboardWasVisible = keyboardVisible
            if (keyboardVisible) {
                val clearancePx = (12f * resources.displayMetrics.density).toInt()
                physics.keyboardInsetPx = imeInset + clearancePx
                keyboardLoopStartsLeft = physics.x + physics.petWidth / 2f < physics.screenWidth / 2f
                keyboardLoopStage = 0
                stateMachine.holdClimb = true
                if (settings.keyboardClimbingLoopEnabled) {
                    // Start exactly at the keyboard's upper edge, never behind the IME.
                    physics.x = if (keyboardLoopStartsLeft) 0f else (physics.screenWidth - physics.petWidth).coerceAtLeast(0).toFloat()
                    physics.y = keyboardTopY()
                    setKeyboardLoopState(if (keyboardLoopStartsLeft) PetState.ClimbLeft else PetState.ClimbRight)
                } else {
                    stateMachine.forceState(if (keyboardLoopStartsLeft) PetState.ClimbLeft else PetState.ClimbRight)
                }
            } else {
                physics.keyboardInsetPx = 0
                stateMachine.holdClimb = false
                if (settings.keyboardClimbingLoopEnabled) {
                    // A small upward impulse followed by gravity creates a natural hop down,
                    // even if the keyboard disappears halfway through a climb.
                    physics.velocityX = if (physics.x < physics.screenWidth / 2f) 170f else -170f
                    physics.velocityY = -260f * physics.gravityDirection
                    stateMachine.forceState(PetState.Falling)
                } else if (stateMachine.currentState.isClimbing) {
                    // In non-loop mode the familiar can be partway up the
                    // keyboard edge. When the IME disappears, release the
                    // climb state into gravity instead of leaving it hovering.
                    physics.velocityX = 0f
                    physics.velocityY = 100f * physics.gravityDirection
                    stateMachine.forceState(PetState.Falling)
                }
                keyboardLoopStage = 0
            }
        }
        if (keyboardVisible) {
            val clearancePx = (12f * resources.displayMetrics.density).toInt()
            physics.keyboardInsetPx = imeInset + clearancePx
        }
        if (keyboardVisible) {
            val wasResting = restActive
            restActive = false
            if (wasResting) {
                stateMachine.holdSleep = false
                if (stateMachine.currentState == PetState.Sleep) stateMachine.forceState(PetState.Idle)
            }
            hangoutOverlay.hideSwing()
            if (visitorActive) finishVisitor()
        }
        val loopingKeyboard = keyboardVisible && settings.keyboardClimbingLoopEnabled
        if (loopingKeyboard) {
            updateKeyboardClimbingLoop(delta)
        } else {
            val hangoutOwnsMovement = updateHangouts(delta, keyboardVisible)
            if (!hangoutOwnsMovement) {
                applyGyroscopeSteering()
                val state = stateMachine.currentState
                updateAutomaticHighJump(state, delta)
                val activeState = stateMachine.currentState
                if (activeState is PetState.Sleep || activeState is PetState.DeepSleep) {
                    // Sleep is a hard stationary state. Clear stale momentum so
                    // a previous walk/throw cannot drift the familiar while asleep.
                    physics.velocityX = 0f
                    physics.velocityY = 0f
                } else if (activeState !is PetState.Held) {
                    val transition = physics.update(activeState, delta, settings.movementSpeed)
                    triggerImpactHapticIfNeeded()
                    transition?.let(::handleForcedTransition)
                }
                overlayManager.updatePosition(physics.x, physics.y)
            }
        }
        overlayManager.tick(delta)
    }

    /** Personal top-edge routines plus occasional non-interactive corner visitors. */
    private fun updateHangouts(delta: Float, keyboardVisible: Boolean): Boolean {
        val deltaMs = delta * 1000f
        if (settings.surpriseVisitorsEnabled && !keyboardVisible) {
            if (visitorActive) {
                visitorX += visitorDirection * 105f * delta
                hangoutOverlay.moveVisitor(visitorX.toInt(), physics.screenWidth)
                val passed = if (visitorDirection > 0f) visitorX > physics.screenWidth else visitorX < -dp(72)
                if (passed) finishVisitor()
            } else {
                visitorTimerMs -= deltaMs
                if (visitorTimerMs <= 0f) {
                    val candidates = listOf("pimon", "hsin", "pet").filter { it != settings.selectedPetId }
                    if (candidates.isNotEmpty() && Random.nextFloat() < 0.90f) {
                        val id = candidates.random()
                        val fromLeft = Random.nextBoolean()
                        val size = (physics.petWidth * settings.visitorSizeMultiplier).toInt().coerceAtLeast(dp(24))
                        val shown = hangoutOverlay.showVisitor(PetRegistry.getById(id), fromLeft, size, physics.screenWidth, physics.topInsetPx)
                        if (shown) {
                            visitorDirection = if (fromLeft) 1f else -1f
                            visitorX = if (fromLeft) -size.toFloat() else physics.screenWidth.toFloat()
                            visitorActive = true
                        }
                    }
                    visitorTimerMs = nextVisitorDelayMs()
                }
            }
        } else if (visitorActive) {
            finishVisitor()
        }

        if (!settings.topRestingEnabled || keyboardVisible) {
            if (restActive) {
                restActive = false
                hangoutOverlay.hideSwing()
            }
            return false
        }

        val state = stateMachine.currentState
        if (!restActive) {
            restTimerMs -= deltaMs
            if (restTimerMs <= 0f && state !is PetState.Held && !state.isAirborne &&
                !state.isClimbing
            ) {
                val maxX = (physics.screenWidth - physics.petWidth).coerceAtLeast(0).toFloat()
                val favorite = CharacterRestingSpots.preferredX(settings.selectedPetId, maxX)
                restTargetX = (if (Random.nextFloat() < 0.62f) favorite else Random.nextFloat() * maxX).coerceIn(0f, maxX)
                restActive = true
                restStage = 0
                restWallLeft = physics.x + physics.petWidth / 2f < physics.screenWidth / 2f
                restDurationMs = 0f
                restUseSwing = Random.nextFloat() < 0.78f && overlayManager.supportsSwing()
            }
            return false
        }

        val topY = physics.topInsetPx.toFloat()
        val leftX = 0f
        val rightX = (physics.screenWidth - physics.petWidth).coerceAtLeast(0).toFloat()
        val wallX = if (restWallLeft) leftX else rightX
        val movementScale = (settings.movementSpeed / 80f).coerceIn(0.375f, 2.5f)
        val topWalkSpeed = 95f * movementScale
        val topClimbSpeed = 120f * movementScale
        when (restStage) {
            0 -> {
                // First walk to the nearest wall without changing vertical position.
                val dx = wallX - physics.x
                if (kotlin.math.abs(dx) > 5f) {
                    val walking = if (dx > 0f) PetState.WalkRight else PetState.WalkLeft
                    if (stateMachine.currentState != walking) stateMachine.forceState(walking)
                    physics.x = (physics.x + dx.coerceIn(-topWalkSpeed * delta, topWalkSpeed * delta)).coerceIn(leftX, rightX)
                } else {
                    physics.x = wallX
                    restStage = 1
                    stateMachine.forceState(if (restWallLeft) PetState.ClimbLeft else PetState.ClimbRight)
                }
            }
            1 -> {
                // Climb the wall at the normal climb speed. No position snapping.
                physics.x = wallX
                if (stateMachine.currentState != (if (restWallLeft) PetState.ClimbLeft else PetState.ClimbRight)) {
                    stateMachine.forceState(if (restWallLeft) PetState.ClimbLeft else PetState.ClimbRight)
                }
                physics.y = (physics.y - topClimbSpeed * delta).coerceAtLeast(topY)
                if (physics.y <= topY) {
                    physics.y = topY
                    // Keep Abby in a wall-attached locomotion state while the
                    // ceiling-crawl strip owns the visuals. A Walk state here
                    // lets unrelated state updates replace the crawl animation.
                    val dx = restTargetX - physics.x
                    val crawlState = if (dx >= 0f) PetState.ClimbRight else PetState.ClimbLeft
                    stateMachine.forceState(crawlState)
                    overlayManager.playSpecialAnimation("ceiling_crawl", loop = true, forceRestart = true)
                    restStage = 2
                }
            }
            2 -> {
                // Once at the top, travel horizontally to the familiar's favorite perch.
                val dx = restTargetX - physics.x
                if (kotlin.math.abs(dx) > 5f) {
                    val crawlState = if (dx > 0f) PetState.ClimbRight else PetState.ClimbLeft
                    if (stateMachine.currentState != crawlState) {
                        stateMachine.forceState(crawlState)
                        overlayManager.playSpecialAnimation("ceiling_crawl", loop = true, forceRestart = true)
                    }
                    physics.x = (physics.x + dx.coerceIn(-topWalkSpeed * delta, topWalkSpeed * delta)).coerceIn(leftX, rightX)
                    physics.y = topY
                } else {
                    physics.x = restTargetX
                    physics.y = topY
                    restStage = 3
                    stateMachine.holdSleep = true
                    stateMachine.forceState(PetState.Sleep)
                    if (restUseSwing) {
                        // Do not show an empty swing if a higher-priority one-shot
                        // is still finishing. Fall back to the character's natural rest.
                        restUseSwing = overlayManager.playSpecialAnimation("swing", loop = true)
                    }
                    if (!restUseSwing) {
                        overlayManager.playSpecialAnimation("climb_idle", loop = true)
                    }
                }
            }
            else -> {
                physics.x = restTargetX
                physics.y = topY
                if (stateMachine.currentState != PetState.Sleep) stateMachine.forceState(PetState.Sleep)
                if (restUseSwing) {
                    hangoutOverlay.showSwing(
                        centerX = (physics.x + physics.petWidth / 2f).toInt(),
                        screenWidth = physics.screenWidth,
                        topY = physics.y.toInt(),
                        characterId = settings.selectedPetId,
                        characterSizePx = physics.petWidth,
                    )
                } else {
                    hangoutOverlay.hideSwing()
                }
                restDurationMs += deltaMs
                if (restDurationMs >= 7_000f) {
                    restActive = false
                    restStage = 0
                    restDurationMs = 0f
                    stateMachine.holdSleep = false
                    hangoutOverlay.hideSwing()
                    physics.velocityX = if (physics.x < physics.screenWidth / 2f) 65f else -65f
                    physics.velocityY = 35f
                    stateMachine.forceState(PetState.Falling)
                    restTimerMs = Random.nextLong(40_000L, 65_001L).toFloat()
                }
            }
        }
        overlayManager.updatePosition(physics.x, physics.y)
        return true
    }

    private fun finishVisitor() {
        hangoutOverlay.hideVisitor()
        visitorActive = false
    }

    private fun nextVisitorDelayMs(): Float {
        val base = settings.visitorIntervalSeconds.coerceIn(15f, 300f)
        return (base * Random.nextFloat().coerceIn(0.85f, 1.15f) * 1_000f)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun setKeyboardLoopState(state: PetState) {
        if (stateMachine.currentState != state) stateMachine.forceState(state)
    }

    /** Four-stage loop entirely above the keyboard: climb, cross the top, descend, return along the keyboard edge. */
    private fun keyboardTopY(): Float =
        (physics.screenHeight - physics.keyboardInsetPx - physics.petHeight).coerceAtLeast(0).toFloat()

    private fun updateKeyboardClimbingLoop(delta: Float) {
        val leftX = 0f
        val rightX = (physics.screenWidth - physics.petWidth).toFloat().coerceAtLeast(0f)
        val keyboardEdgeY = keyboardTopY()
        val screenTopY = physics.topInsetPx.toFloat()
        val horizontalSpeed = settings.movementSpeed
        val verticalSpeed = settings.movementSpeed * 1.5f

        when (keyboardLoopStage) {
            0 -> {
                // Climb from the keyboard's top corner to the top of the display.
                val onLeft = keyboardLoopStartsLeft
                physics.x = if (onLeft) leftX else rightX
                setKeyboardLoopState(if (onLeft) PetState.ClimbLeft else PetState.ClimbRight)
                physics.y = (physics.y - verticalSpeed * delta).coerceAtLeast(screenTopY)
                if (physics.y <= screenTopY) keyboardLoopStage = 1
            }
            1 -> {
                // Cross the full screen width along the top edge.
                // At the top edge, extended packs must crawl rather than use
                // their ordinary ground-walking animation. Seven-action packs
                // safely fall back to their available walk strip.
                setKeyboardLoopState(
                    if (keyboardLoopStartsLeft) PetState.CeilingCrawlRight else PetState.CeilingCrawlLeft,
                )
                physics.y = screenTopY
                physics.x += (if (keyboardLoopStartsLeft) 1f else -1f) * horizontalSpeed * delta
                val reachedOppositeWall = if (keyboardLoopStartsLeft) physics.x >= rightX else physics.x <= leftX
                if (reachedOppositeWall) {
                    physics.x = if (keyboardLoopStartsLeft) rightX else leftX
                    keyboardLoopStage = 2
                }
            }
            2 -> {
                // Descend only as far as the keyboard's upper edge.
                val onLeft = !keyboardLoopStartsLeft
                physics.x = if (onLeft) leftX else rightX
                setKeyboardLoopState(if (onLeft) PetState.ClimbLeft else PetState.ClimbRight)
                physics.y = (physics.y + verticalSpeed * delta).coerceAtMost(keyboardEdgeY)
                if (physics.y >= keyboardEdgeY) {
                    physics.y = keyboardEdgeY
                    keyboardLoopStage = 3
                }
            }
            else -> {
                // Return along the safe strip immediately above the keyboard.
                setKeyboardLoopState(if (keyboardLoopStartsLeft) PetState.WalkLeft else PetState.WalkRight)
                physics.y = keyboardEdgeY
                physics.x += (if (keyboardLoopStartsLeft) -1f else 1f) * horizontalSpeed * delta
                val returnedToStart = if (keyboardLoopStartsLeft) physics.x <= leftX else physics.x >= rightX
                if (returnedToStart) {
                    physics.x = if (keyboardLoopStartsLeft) leftX else rightX
                    keyboardLoopStage = 0
                }
            }
        }
        overlayManager.updatePosition(physics.x, physics.y)
    }

    private fun applyGyroscopeSteering() {
        if (!settings.gyroscopeEnabled || !gyroRegistered || keyboardWasVisible) return
        val state = stateMachine.currentState
        if (state is PetState.Held || state.isAirborne || state.isClimbing) return
        when {
            tiltRoll > 0.08f && state !is PetState.WalkRight -> stateMachine.forceState(PetState.WalkRight)
            tiltRoll < -0.08f && state !is PetState.WalkLeft -> stateMachine.forceState(PetState.WalkLeft)
            kotlin.math.abs(tiltRoll) < 0.045f && (state is PetState.WalkLeft || state is PetState.WalkRight) ->
                stateMachine.forceState(PetState.Idle)
        }
    }

    private fun updateGyroscopeRegistration() {
        if (settings.gyroscopeEnabled && powerManager.isInteractive) {
            if (rotationSensor != null && !gyroRegistered) {
                gyroRegistered = sensorManager.registerListener(rotationListener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
            }
            if (gravitySensor != null && !gravityRegistered) {
                gravityRegistered = sensorManager.registerListener(gravityListener, gravitySensor, SensorManager.SENSOR_DELAY_GAME)
            }
        } else if (gyroRegistered || gravityRegistered) {
            unregisterGyroscope()
        }
    }

    private fun unregisterGyroscope() {
        if (gyroRegistered) sensorManager.unregisterListener(rotationListener)
        if (gravityRegistered) sensorManager.unregisterListener(gravityListener)
        gyroRegistered = false
        gravityRegistered = false
        tiltRoll = 0f
        gravityInverted = false
        physics.gravityDirection = 1f
    }

    private fun onPetStateChanged(state: PetState) {
        // If touch or physics interrupts music, discard the old pre-music state.
        // Otherwise a pet woken from sleep could incorrectly return to sleep
        // when playback later stops.
        if (state !is PetState.Music && musicPlaybackActive) stateBeforeMusic = null
        val isRedBouncer = activeProfile().id == "red_bouncer"
        if (isRedBouncer && state !is PetState.Thrown && state !is PetState.Falling) {
            redBouncerThrowPending = false
        }
        val startRedBouncerFallChain = isRedBouncer && state is PetState.Falling && redBouncerThrowPending
        if (startRedBouncerFallChain) {
            redBouncerThrowPending = false
            redBouncerFallBounceUntilMs = SystemClock.uptimeMillis() + 3_200L
        }
        overlayManager.applyState(state)
        if (startRedBouncerFallChain) {
            // This complete 72-frame sequence owns the fall, impact, and damped rebounds.
            // PetView preserves one-shot overrides across Falling -> HardLanding -> Recovering.
            overlayManager.playSpecialAnimation("fall_hit_bounce", loop = false, forceRestart = true)
        }
        if (state is PetState.Music) {
            startMusicAnimationPlaylist()
        } else {
            musicAnimationJob?.cancel()
            musicAnimationJob = null
            overlayManager.cancelMusicAnimation()
        }
        if (state is PetState.HardLanding) {
            if (isRedBouncer) {
                // A thrown Red Bouncer already owns the full fall/impact/rebound chain.
                // Ordinary impacts use the dedicated hit-and-bounce sequence.
                if (SystemClock.uptimeMillis() >= redBouncerFallBounceUntilMs) {
                    overlayManager.playSpecialAnimation("hit_bounce", loop = false, forceRestart = true)
                }
            } else {
                overlayManager.playSpecialAnimation("land", loop = false, forceRestart = true)
            }
        }
        if (state is PetState.Eating) {
            // Eating has a clear semantic preference. Use drink only when the
            // character has no authored eat category.
            listOf("eat", "drink").firstOrNull { category ->
                overlayManager.playSpecialAnimation(category, loop = false, forceRestart = true)
            }
        }
        if (state is PetState.Jumping) {
            if (pendingAutomaticHighJump) {
                pendingAutomaticHighJump = false
                // High jump is a physics behavior, not a separate animation.
                // The normal Jumping/Falling/Landing state animations remain in charge.
                val direction = if (Random.nextBoolean()) 150f else -150f
                physics.launchHighJump(horizontalVelocity = direction)
            } else {
                physics.launchFromEdge(fromLeftWall = physics.x <= 1f)
            }
        }
    }

    /** Starts occasional high jumps only from safe, grounded locomotion states. */
    private fun updateAutomaticHighJump(state: PetState, delta: Float) {
        val canJump = state is PetState.Idle || state.isWalking || state.isRunning
        if (!autonomousHighJumpEnabled || !canJump || stateMachine.holdSleep || musicPlaybackActive ||
            keyboardWasVisible || restActive || visitorActive ||
            physics.gravityDirection < 0f
        ) return

        val groundY = (physics.screenHeight - physics.petHeight - physics.bottomInsetPx)
            .coerceAtLeast(0).toFloat()
        val grounded = physics.y >= groundY - 3f && kotlin.math.abs(physics.velocityY) < 80f
        if (!grounded) return

        autoHighJumpCooldownMs -= delta * 1_000f
        if (autoHighJumpCooldownMs > 0f) return

        autoHighJumpCooldownMs = Random.nextLong(22_000L, 40_001L).toFloat()
        pendingAutomaticHighJump = true
        physics.velocityX = 0f
        stateMachine.forceState(PetState.Jumping)
    }

    private fun onDragStarted(startX: Float, startY: Float) {
        val wasResting = restActive
        restActive = false
        restStage = 0
        if (wasResting) stateMachine.holdSleep = false
        hangoutOverlay.hideSwing()
        touchGestureConsumed = false
        val previousState = stateMachine.currentState
        val catchSpeed = hypot(physics.velocityX, physics.velocityY)
        val airTimeSeconds = physics.currentAirTimeSeconds
        val wallBounces = physics.wallBouncesThisFlight

        if (previousState.isAirborne) {
            currentJuggleCombo += 1
            rewardTouch(TouchInteraction.CATCH, currentJuggleCombo)
            rewardTouch(TouchInteraction.JUGGLE, currentJuggleCombo)
            unlockAchievement(FamiliarAchievements.NICE_CATCH)

            if (catchSpeed <= SOFT_CATCH_SPEED_PX_S) {
                rewardTouch(TouchInteraction.SOFT_CATCH, currentJuggleCombo)
                gameplayRepository.incrementCounter(activeProfile().id, "soft_catches")
            }
            if (airTimeSeconds >= AIR_TIME_REWARD_SECONDS) rewardTouch(TouchInteraction.AIR_TIME, currentJuggleCombo)
            if (airTimeSeconds >= ORBIT_ACHIEVEMENT_SECONDS) unlockAchievement(FamiliarAchievements.ORBIT_ACHIEVED)
            if (wallBounces >= 2) {
                rewardTouch(TouchInteraction.TRICK_THROW, currentJuggleCombo)
                unlockAchievement(FamiliarAchievements.DOUBLE_BOUNCE)
                gameplayRepository.incrementCounter(activeProfile().id, "trick_catches")
            }

            gameplayRepository.incrementCounter(activeProfile().id, "catches")
            progressRepository.recordJuggle(activeProfile().id, currentJuggleCombo)
            if (currentJuggleCombo >= 5) unlockAchievement(FamiliarAchievements.COMBO_FIVE)
            if (currentJuggleCombo >= 10) unlockAchievement(FamiliarAchievements.COMBO_TEN)
        } else {
            currentJuggleCombo = 0
        }

        physics.x = startX
        physics.y = startY
        physics.velocityX = 0f
        physics.velocityY = 0f
        stateMachine.forceState(PetState.Held)
    }

    private fun onDragMoved(x: Float, y: Float) {
        physics.x = x
        physics.y = y
    }

    private fun onTouchInteraction(interaction: TouchInteraction) {
        val wasSleeping = stateMachine.currentState is PetState.Sleep || stateMachine.currentState is PetState.DeepSleep
        stateMachine.holdSleep = false
        restActive = false
        restStage = 0
        hangoutOverlay.hideSwing()
        touchGestureConsumed = true
        memoryRepository.discover(activeProfile().id, "touch_${interaction.name.lowercase()}")
        rewardTouch(interaction, currentJuggleCombo.coerceAtLeast(1))

        if (interaction == TouchInteraction.BOOP) {
            val count = gameplayRepository.incrementCounter(activeProfile().id, "boops")
            if (count >= 25) unlockAchievement(FamiliarAchievements.BOOP_MASTER)
        }

        // Touch may interrupt ambient behavior, but never freezes a physical
        // transition. In particular, do not replace falling/climbing/landing
        // with Idle, because the physics engine would stop advancing.
        val stateBeforeTouch = stateMachine.currentState
        val canInterruptForTouch = !stateBeforeTouch.isAirborne &&
            !stateBeforeTouch.isClimbing &&
            stateBeforeTouch !is PetState.Held &&
            stateBeforeTouch !is PetState.HardLanding
        if (wasSleeping || canInterruptForTouch) {
            // Touch is an event, not a command to enter a generic happy mood.
            // Keep the base state neutral; the authored reaction owns the visual.
            stateMachine.forceState(PetState.Idle)
        }
        val now = SystemClock.uptimeMillis()
        if (!wasSleeping && canInterruptForTouch && now >= nextTouchReactionAllowedAtMs) {
            val special = loadActiveSpecialCharacter()
            val categories = special?.let {
                SpecialCharacterInteractionCategories.candidatesForInteraction(interaction, it)
            } ?: SpecialCharacterInteractionCategories.forInteraction(interaction)
            val played = categories.any { category ->
                overlayManager.playSpecialAnimation(category, loop = false)
            }
            val reactionPlayed = played || ("interact" !in categories &&
                overlayManager.playSpecialAnimation("interact", loop = false))
            if (reactionPlayed) {
                // Leave a short neutral beat between reactions. The renderer also
                // protects an active one-shot, so a long animation cannot be cut off.
                nextTouchReactionAllowedAtMs = now + 900L
            }
        }
    }

    private fun triggerImpactHapticIfNeeded() {
        val count = physics.impactCount
        if (count == lastHapticImpactCount) return
        lastHapticImpactCount = count
        val now = SystemClock.uptimeMillis()
        if (now - lastHapticAtMs < 90L) return
        lastHapticAtMs = now
        val duration = when (physics.lastImpactSeverity) {
            ImpactSeverity.SOFT -> 12L
            ImpactSeverity.NORMAL -> 20L
            ImpactSeverity.HARD -> 30L
            ImpactSeverity.CATASTROPHIC -> 42L
        }
        vibrate(duration)
    }

    private fun vibrate(durationMs: Long) {
        if (!settings.hapticFeedbackEnabled) return
        runCatching {
            val vibrator = getSystemService(Vibrator::class.java) ?: return
            if (vibrator.hasVibrator()) vibrator.vibrate(
                VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE),
            )
        }
    }

    private fun onDragReleased(releaseVelocityX: Float, releaseVelocityY: Float) {
        physics.x = overlayManager.currentX().toFloat()
        physics.y = overlayManager.currentY().toFloat()

        if (touchGestureConsumed) {
            touchGestureConsumed = false
            physics.velocityX = 0f
            physics.velocityY = 0f
            // Drag-start entered Held; a consumed gesture must still release
            // that state or the familiar remains frozen after the finger lifts.
            stateMachine.forceState(PetState.Idle)
            return
        }

        physics.onThrown(releaseVelocityX, releaseVelocityY)
        vibrate(24L)
        val releaseSpeed = hypot(releaseVelocityX, releaseVelocityY)
        if (releaseSpeed >= THROW_THRESHOLD_PX_S) {
            rewardTouch(TouchInteraction.THROW, currentJuggleCombo.coerceAtLeast(1))
            // Red Bouncer has a dedicated throw launch; other characters keep their special ability.
            if (activeProfile().id == "red_bouncer") {
                redBouncerThrowPending = true
                redBouncerFallBounceUntilMs = 0L
                overlayManager.playSpecialAnimation("throw", loop = false, forceRestart = true)
            } else {
                overlayManager.playSpecialAnimation("special_ability", loop = false, forceRestart = true)
            }
            stateMachine.forceState(PetState.Thrown)
            serviceScope.launch {
                // Let Red Bouncer's full 32-frame launch play before switching to its fall chain.
                delay(if (activeProfile().id == "red_bouncer") 1_334L else 260L)
                if (stateMachine.currentState is PetState.Thrown) {
                    stateMachine.forceState(PetState.Falling)
                }
            }
        } else {
            stateMachine.forceState(PetState.Falling)
        }
    }

    private fun onSteps(delta: Int) {
        val profile = activeProfile()
        progressRepository.addSteps(profile.id, delta)
        pendingRewardSteps += delta
        val chunks = pendingRewardSteps / STEP_REWARD_CHUNK
        if (chunks <= 0) return

        val rewardedSteps = chunks * STEP_REWARD_CHUNK
        pendingRewardSteps %= STEP_REWARD_CHUNK
        val reward = FamiliarRewardEngine.rewardForSteps(rewardedSteps, profile.preferences)
        val progress = progressRepository.addReward(profile.id, reward)

        if (stateMachine.currentState is PetState.Idle || stateMachine.currentState is PetState.WalkLeft || stateMachine.currentState is PetState.WalkRight) {
            stateMachine.forceState(PetState.StepActivity)
        }
        Log.d(TAG, "steps=$rewardedSteps charms=${progress.charms} bond=${progress.bondXp} bonus=${reward.preferenceBonusApplied}")
    }

    private fun rewardTouch(interaction: TouchInteraction, combo: Int) {
        val profile = activeProfile()
        val reward = FamiliarRewardEngine.rewardForInteraction(interaction, profile.preferences, combo)
        val progress = progressRepository.addReward(profile.id, reward)
        Log.d(TAG, "interaction=$interaction combo=$combo bond=${progress.bondXp} play=${progress.playXp} level=${progress.level} playLevel=${progress.playLevel} bonus=${reward.preferenceBonusApplied}")
    }

    private fun unlockAchievement(achievement: FamiliarAchievement) {
        val id = activeProfile().id
        if (!gameplayRepository.unlockAchievement(id, achievement.id)) return
        progressRepository.addReward(id, FamiliarReward(bondXp = achievement.bonusBondXp, playXp = achievement.bonusPlayXp))
        Log.d(TAG, "achievement=${achievement.title} familiar=$id")
    }

    private fun activeProfile() = PetRegistry.getRuntimeProfile(settings.selectedPetId)

    private fun loadActiveSpecialCharacter() = activeProfile().takeIf { it.usesSpecialCharacterRuntime }
        ?.let { SpecialCharacterRepository.load(applicationContext, it.id) }

    private fun applySettings(newSettings: PetSettings) {
        val sizeChanged = newSettings.petSize != settings.petSize
        val animationSpeedChanged = newSettings.animationSpeed != settings.animationSpeed
        val visitorSizeChanged = newSettings.visitorSizeMultiplier != settings.visitorSizeMultiplier
        val visitorToggleChanged = newSettings.surpriseVisitorsEnabled != settings.surpriseVisitorsEnabled
        val profileChanged = newSettings.selectedPetId != settings.selectedPetId
        val visitorIntervalChanged = newSettings.visitorIntervalSeconds != settings.visitorIntervalSeconds
        val keyboardLoopChanged = newSettings.keyboardClimbingLoopEnabled != settings.keyboardClimbingLoopEnabled
        val sleepDisabled = settings.sleepEnabled && !newSettings.sleepEnabled
        val restingWasEnabled = settings.topRestingEnabled
        settings = newSettings
        overlayManager.setCleanMode(newSettings.cleanMode)
        if (!newSettings.surpriseVisitorsEnabled && visitorActive) finishVisitor()
        if (visitorToggleChanged && newSettings.surpriseVisitorsEnabled) visitorTimerMs = nextVisitorDelayMs()

        if (keyboardLoopChanged && keyboardWasVisible) {
            // Re-anchor at the keyboard edge before switching modes. This avoids
            // leaving the familiar stranded halfway through the previous route.
            physics.keyboardInsetPx = overlayManager.getImeInsetPx() + dp(12)
            keyboardLoopStage = 0
            keyboardLoopStartsLeft = physics.x + physics.petWidth / 2f < physics.screenWidth / 2f
            stateMachine.holdClimb = true
            physics.x = if (keyboardLoopStartsLeft) 0f else (physics.screenWidth - physics.petWidth).coerceAtLeast(0).toFloat()
            physics.y = keyboardTopY()
            val edgeState = if (keyboardLoopStartsLeft) PetState.ClimbLeft else PetState.ClimbRight
            if (newSettings.keyboardClimbingLoopEnabled) setKeyboardLoopState(edgeState)
            else stateMachine.forceState(edgeState)
        }

        if (sleepDisabled && !stateMachine.holdSleep &&
            (stateMachine.currentState is PetState.Sleep || stateMachine.currentState is PetState.DeepSleep)
        ) {
            stateMachine.forceState(PetState.Idle)
        }

        if (!newSettings.topRestingEnabled) {
            val wasResting = restActive
            restActive = false
            restStage = 0
            restDurationMs = 0f
            if (wasResting) {
                stateMachine.holdSleep = false
                when {
                    stateMachine.currentState.isClimbing -> {
                        physics.velocityX = 0f
                        physics.velocityY = 100f * physics.gravityDirection
                        stateMachine.forceState(PetState.Falling)
                    }
                    stateMachine.currentState is PetState.Sleep ||
                        stateMachine.currentState is PetState.DeepSleep ||
                        stateMachine.currentState.isWalking ||
                        stateMachine.currentState.isRunning -> stateMachine.forceState(PetState.Idle)
                }
            }
            hangoutOverlay.hideSwing()
        }
        if (newSettings.topRestingEnabled && !restingWasEnabled) {
            restTimerMs = Random.nextLong(18_000L, 30_001L).toFloat()
        }
        if (visitorIntervalChanged) {
            visitorTimerMs = newSettings.visitorIntervalSeconds * 1_000f
        }
        updateGyroscopeRegistration()
        if (animationSpeedChanged) overlayManager.setAnimationSpeed(newSettings.animationSpeed)

        if (sizeChanged) {
            overlayManager.updatePetSize(newSettings.petSize)
            physics.petWidth = overlayManager.petSizePx
            physics.petHeight = overlayManager.petSizePx
        }
        if (visitorActive && (sizeChanged || visitorSizeChanged)) {
            hangoutOverlay.updateVisitorSize((physics.petWidth * newSettings.visitorSizeMultiplier).toInt())
        }
        if (profileChanged) {
            stateMachine.holdSleep = false
            restActive = false
            restStage = 0
            hangoutOverlay.hideSwing()
            val profile = PetRegistry.getRuntimeProfile(newSettings.selectedPetId)
            overlayManager.setProfile(profile)
            val specialCharacter = loadActiveSpecialCharacter()
            autonomousHighJumpEnabled = specialCharacter?.autonomousHighJumpEnabled == true
            pendingAutomaticHighJump = false
            overlayManager.setSpecialCharacterProfile(specialCharacter)
            physics.profile = profile.physics
            currentJuggleCombo = 0
            pendingRewardSteps = 0
            stateMachine.forceState(PetState.Idle)
        }
    }

    private fun forceDebugState(name: String) {
        val state = when (name.uppercase()) {
            "IDLE" -> PetState.Idle
            "WALK" -> PetState.WalkRight
            "RUN" -> PetState.RunRight
            "JUMP" -> PetState.Jumping
            "FALL" -> PetState.Falling
            "HELD" -> PetState.Held
            "SLEEP" -> PetState.Sleep
            "HAPPY" -> PetState.Happy
            "SPECIAL" -> PetState.Music
            "GROOM" -> PetState.Grooming
            "EAT" -> PetState.Eating
            else -> return
        }
        stateMachine.forceState(state)
    }

    private fun handleForcedTransition(t: ForcedTransition) {
        when (t) {
            ForcedTransition.TurnLeft -> {
                stateMachine.forceState(PetState.WalkLeft)
                if (!overlayManager.playSpecialAnimation("push", loop = false, forceRestart = true)) {
                    overlayManager.playSpecialAnimation("interact", loop = false, forceRestart = true)
                }
            }
            ForcedTransition.TurnRight -> {
                stateMachine.forceState(PetState.WalkRight)
                if (!overlayManager.playSpecialAnimation("push", loop = false, forceRestart = true)) {
                    overlayManager.playSpecialAnimation("interact", loop = false, forceRestart = true)
                }
            }
            ForcedTransition.ClimbLeft -> stateMachine.forceState(PetState.ClimbLeft)
            ForcedTransition.ClimbRight -> stateMachine.forceState(PetState.ClimbRight)
            ForcedTransition.CeilingCrawlLeft -> stateMachine.forceState(PetState.CeilingCrawlLeft)
            ForcedTransition.CeilingCrawlRight -> stateMachine.forceState(PetState.CeilingCrawlRight)
            ForcedTransition.JumpOff -> {
                // The synchronous Jumping state callback applies the edge impulse
                // using the current wall position. Keep launch initialization in
                // one place to avoid resetting flight twice for the same exit.
                stateMachine.forceState(PetState.Jumping)
            }
            ForcedTransition.BeginFalling -> stateMachine.forceState(PetState.Falling)
            ForcedTransition.Land -> {
                currentJuggleCombo = 0
                // Every impact gets Abby's dedicated land strip. The landing
                // animation then flows through the existing recovery state.
                stateMachine.forceState(PetState.HardLanding)
            }
        }
    }

    private fun updateScreenDimensions() {
        physics.onScreenSizeChanged(
            overlayManager.getScreenWidth(),
            overlayManager.getScreenHeight(),
            overlayManager.getNavBarHeightPx(),
            overlayManager.getSafeTopInsetPx(),
        )
    }

    private fun createNotificationChannel() {
        val ch = NotificationChannel(CHANNEL_ID, getString(R.string.notification_channel_name), NotificationManager.IMPORTANCE_LOW).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
            enableVibration(false)
            enableLights(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val active = isOverlayRunning
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(if (active) R.string.notification_title else R.string.notification_title_paused))
            .setContentText(getString(if (active) R.string.notification_text else R.string.notification_text_paused))
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}
