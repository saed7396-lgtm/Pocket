package com.mikazuki.pocketfamiliar.ui.screens

import android.content.Intent
import android.content.ComponentName
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.sin
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mikazuki.pocketfamiliar.R
import com.mikazuki.pocketfamiliar.model.BatteryMood
import com.mikazuki.pocketfamiliar.model.PetRegistry
import com.mikazuki.pocketfamiliar.ui.components.GlassCard
import com.mikazuki.pocketfamiliar.ui.components.ProvidePocketGlass
import com.mikazuki.pocketfamiliar.ui.components.pocketGlassBackdrop
import com.mikazuki.pocketfamiliar.ui.components.rememberPocketGlassStyle
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch

private enum class PocketTab(val label: String) {
    HOME("Home"), CHARACTERS("Characters"), COLLECTION("Collection"), SETTINGS("Settings")
}

@Composable
fun HomeScreen(vm: HomeViewModel = viewModel()) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val battery by vm.batteryState.collectAsStateWithLifecycle()
    val hasOverlayPermission by vm.hasOverlayPermission.collectAsStateWithLifecycle()
    val tabPagerState = rememberPagerState(initialPage = 0, pageCount = { PocketTab.values().size })
    val tabScope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refreshPermissionsAndProgress()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hazeState = rememberHazeState()
    val glassStyle = rememberPocketGlassStyle()
    val selectedTab = PocketTab.values().getOrElse(tabPagerState.currentPage) { PocketTab.HOME }
    BackHandler(enabled = selectedTab != PocketTab.HOME) {
        tabScope.launch { tabPagerState.animateScrollToPage(PocketTab.HOME.ordinal) }
    }
    val profile = PetRegistry.getById(settings.selectedPetId)
    val runtimeProfile = PetRegistry.getRuntimeProfile(settings.selectedPetId)

    ProvidePocketGlass(state = hazeState) {
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().pocketGlassBackdrop(hazeState))
        AmbientCondensation(Modifier.fillMaxSize())
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            NavigationBar(
                modifier = Modifier.hazeEffect(state = hazeState, style = glassStyle),
                containerColor = Color.Transparent,
            ) {
                PocketTab.values().forEach { item ->
                    NavigationBarItem(
                        selected = selectedTab == item,
                        onClick = { tabScope.launch { tabPagerState.animateScrollToPage(item.ordinal) } },
                        icon = {
                            Icon(
                                imageVector = when (item) {
                                    PocketTab.HOME -> Icons.Default.Home
                                    PocketTab.CHARACTERS -> Icons.Default.People
                                    PocketTab.COLLECTION -> Icons.Default.CollectionsBookmark
                                    PocketTab.SETTINGS -> Icons.Default.Settings
                                },
                                contentDescription = item.label,
                            )
                        },
                        label = { Text(item.label) },
                        colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onSurface,
                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = tabPagerState,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            beyondViewportPageCount = 1,
        ) { page ->
            when (PocketTab.values()[page]) {
                PocketTab.HOME -> HomeDashboard(
                    modifier = Modifier.fillMaxSize(),
                    hazeState = hazeState,
                    glassStyle = glassStyle,
                    profileName = profile.displayName,
                    previewProfile = runtimeProfile,
                    buttonScale = settings.buttonScale,
                    lifetimeSteps = progress.lifetimeSteps,
                    bestJuggle = progress.bestJuggleCombo,
                    batteryPercent = battery.levelPercent,
                    batteryMood = battery.mood,
                    charging = battery.isCharging,
                    hasOverlayPermission = hasOverlayPermission,
                    onOpenCharacters = { tabScope.launch { tabPagerState.animateScrollToPage(PocketTab.CHARACTERS.ordinal) } },
                    onOpenCollection = { tabScope.launch { tabPagerState.animateScrollToPage(PocketTab.COLLECTION.ordinal) } },
                    onOpenSettings = { tabScope.launch { tabPagerState.animateScrollToPage(PocketTab.SETTINGS.ordinal) } },
                    onStart = vm::startPet,
                    onStop = vm::stopPet,
                )
                PocketTab.CHARACTERS -> CharacterGalleryScreen(vm, Modifier.fillMaxSize())
                PocketTab.COLLECTION -> CollectionScreen(vm, Modifier.fillMaxSize())
                PocketTab.SETTINGS -> SettingsScreen(vm, Modifier.fillMaxSize())
            }
        }
    }
    }
    }
    }
}

@Composable
private fun HomeDashboard(
    modifier: Modifier,
    hazeState: dev.chrisbanes.haze.HazeState,
    glassStyle: dev.chrisbanes.haze.HazeStyle,
    profileName: String,
    previewProfile: com.mikazuki.pocketfamiliar.model.PetProfile,
    buttonScale: Float,
    lifetimeSteps: Int,
    bestJuggle: Int,
    batteryPercent: Int,
    batteryMood: BatteryMood,
    charging: Boolean,
    hasOverlayPermission: Boolean,
    onOpenCharacters: () -> Unit,
    onOpenCollection: () -> Unit,
    onOpenSettings: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Pocket Familiar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text("Your little companion, wherever you go.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Swipe left or right to explore the app.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.18f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier.size(124.dp).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.42f)),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedFamiliarPreview(previewProfile, Modifier.size(112.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ACTIVE COMPANION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(profileName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text("$lifetimeSteps steps together", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("Best juggle ×$bestJuggle", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    OutlinedButton(onClick = onOpenCharacters, modifier = Modifier.heightIn(min = 48.dp * buttonScale), colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text("Change companion") }
                }
            }
        }
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("QUICK ACCESS", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            listOf("Characters" to onOpenCharacters, "Collection" to onOpenCollection, "Settings" to onOpenSettings).forEach { (label, action) ->
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = action).padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        if (hasOverlayPermission) Icons.Default.Home else Icons.Default.Error,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (hasOverlayPermission) "Overlay permission ready" else "Permission required", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            if (hasOverlayPermission) "Your companion can appear over other apps."
                            else "Allow display over other apps before starting your companion.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!hasOverlayPermission) {
                        FilledTonalButton(
                            onClick = { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))) },
                            modifier = Modifier.heightIn(min = 48.dp * buttonScale),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) { Text("Allow") }
                    }
                }
                var companionRunning by rememberSaveable { mutableStateOf(false) }
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    GlassWaterToggle(
                        isOn = companionRunning,
                        enabled = hasOverlayPermission,
                        hazeState = hazeState,
                        glassStyle = glassStyle,
                        onClick = {
                            if (companionRunning) onStop() else onStart()
                            companionRunning = !companionRunning
                        },
                    )
                }
                Text(
                    if (!hasOverlayPermission) "Allow overlay access to start"
                    else if (companionRunning) "COMPANION ON · TAP TO STOP" else "COMPANION OFF · TAP TO START",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(if (charging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull, contentDescription = null, tint = batteryIconTint(batteryMood))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Phone status", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    val chargingLabel = if (charging) " · Charging" else ""
                    Text("$batteryPercent% battery · ${batteryMoodLabel(batteryMood)}$chargingLabel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun AmbientCondensation(modifier: Modifier) {
    val motion = rememberInfiniteTransition(label = "ambient-condensation")
    val phaseA by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(11800, easing = LinearEasing), RepeatMode.Restart), label = "condensation-a")
    val phaseB by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(15300, delayMillis = 1700, easing = LinearEasing), RepeatMode.Restart), label = "condensation-b")
    val phaseC by motion.animateFloat(0f, 1f, infiniteRepeatable(tween(13200, delayMillis = 3900, easing = LinearEasing), RepeatMode.Restart), label = "condensation-c")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun waterDrop(xBase: Float, phase: Float, scale: Float, drift: Float) {
            val x = w * (xBase + sin(phase * (Math.PI * 2.0).toFloat()) * drift)
            val y = h * (-0.12f + phase * 1.24f)
            val rw = w * 0.009f * scale
            val rh = rw * 1.85f
            val center = Offset(x, y)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.035f), Color.Transparent),
                    center = center,
                    radius = rw * 5.5f,
                ),
                radius = rw * 5.5f,
                center = center,
            )
            drawOval(
                brush = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.018f), Color.Transparent, Color.White.copy(alpha = 0.025f)),
                    start = Offset(x - rw, y - rh),
                    end = Offset(x + rw, y + rh),
                ),
                topLeft = Offset(x - rw, y - rh),
                size = Size(rw * 2f, rh * 2f),
            )
            drawOval(
                color = Color.White.copy(alpha = 0.15f),
                topLeft = Offset(x - rw, y - rh),
                size = Size(rw * 2f, rh * 2f),
                style = Stroke(width = 0.7.dp.toPx()),
            )
            drawCircle(
                Color.White.copy(alpha = 0.19f),
                radius = rw * 0.16f,
                center = Offset(x - rw * 0.30f, y - rh * 0.48f),
            )
        }
        waterDrop(0.17f, phaseA, 1.0f, 0.010f)
        waterDrop(0.73f, phaseB, 0.72f, 0.008f)
        waterDrop(0.48f, phaseC, 0.58f, 0.006f)
    }
}

@Composable
private fun GlassWaterToggle(
    isOn: Boolean,
    enabled: Boolean,
    hazeState: dev.chrisbanes.haze.HazeState,
    glassStyle: dev.chrisbanes.haze.HazeStyle,
    onClick: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "glass-water-drops")
    val dropOne by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1550, easing = LinearEasing), RepeatMode.Restart),
        label = "drop-one",
    )
    val dropTwo by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1850, delayMillis = 520, easing = LinearEasing), RepeatMode.Restart),
        label = "drop-two",
    )
    val dropThree by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2100, delayMillis = 980, easing = LinearEasing), RepeatMode.Restart),
        label = "drop-three",
    )
    Box(
        modifier = Modifier.size(88.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .hazeEffect(state = hazeState, style = glassStyle)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.035f),
                        Color.White.copy(alpha = 0.085f),
                    )
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.42f), androidx.compose.foundation.shape.CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = if (isOn) "Stop companion" else "Start companion" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val diameter = size.minDimension
            val radius = diameter / 2f
            // A soft specular crescent and rim make the surface read as clear glass.
            drawCircle(Color.White.copy(alpha = 0.13f), radius = radius * 0.88f, center = center)
            drawCircle(Color.White.copy(alpha = 0.20f), radius = radius * 0.91f, center = center, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx()))
            fun drop(xFraction: Float, progress: Float, width: Float, height: Float, alpha: Float) {
                val x = diameter * xFraction
                val y = diameter * (0.12f + progress * 0.76f)
                drawOval(
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = alpha), Color.White.copy(alpha = alpha * 0.22f)),
                        start = androidx.compose.ui.geometry.Offset(x, y),
                        end = androidx.compose.ui.geometry.Offset(x + width, y + height),
                    ),
                    topLeft = androidx.compose.ui.geometry.Offset(x, y),
                    size = androidx.compose.ui.geometry.Size(width, height),
                )
                drawCircle(Color.White.copy(alpha = alpha * 0.72f), radius = width * 0.13f, center = androidx.compose.ui.geometry.Offset(x + width * 0.28f, y + height * 0.25f))
            }
            drop(0.25f, dropOne, diameter * 0.075f, diameter * 0.13f, 0.18f)
            drop(0.66f, dropTwo, diameter * 0.055f, diameter * 0.10f, 0.14f)
            drop(0.47f, dropThree, diameter * 0.045f, diameter * 0.085f, 0.11f)
        }
        // Keep the control legible while the water droplets pass behind it.
        Icon(
            imageVector = if (isOn) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(34.dp),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SettingsScreen(vm: HomeViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val hasOverlayPermission by vm.hasOverlayPermission.collectAsStateWithLifecycle()
    val hasActivityPermission by vm.hasActivityPermission.collectAsStateWithLifecycle()
    var hasMusicSessionAccess by remember { mutableStateOf(isMusicSessionAccessEnabled(context)) }
    val updateMessage by vm.updateCheckMessage.collectAsStateWithLifecycle()
    val latestReleaseUrl by vm.latestReleaseUrl.collectAsStateWithLifecycle()
    var showResetDialog by remember { mutableStateOf(false) }
    var showAboutPage by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) hasMusicSessionAccess = isMusicSessionAccessEnabled(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val activityPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.refreshPermissionsAndProgress()
    }
    val categories = listOf("Access", "Movement", "Display", "Behavior", "Visitors")
    val pagerState = rememberPagerState(pageCount = { categories.size })
    val scope = rememberCoroutineScope()

    if (showAboutPage) {
        BackHandler { showAboutPage = false }
        AboutScreen(
            buttonScale = settings.buttonScale,
            updateMessage = updateMessage,
            latestReleaseUrl = latestReleaseUrl,
            onBack = { showAboutPage = false },
            onCheckForUpdates = vm::checkForUpdates,
        )
        return
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset settings?") },
            text = { Text("All app preferences will return to their defaults. Character progress, memories, achievements, and custom characters will not be deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.resetSettings()
                        showResetDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp * settings.buttonScale),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) { Text("Reset settings") }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp * settings.buttonScale),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) { Text("Cancel") }
            },
        )
    }

    Column(modifier = modifier.padding(top = 18.dp, bottom = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Changes save automatically. Swipe between categories or tap a tab to jump directly.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = { showAboutPage = true },
                modifier = Modifier.heightIn(min = 44.dp * settings.buttonScale),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) { Text("About") }
            OutlinedButton(
                onClick = { showResetDialog = true },
                modifier = Modifier.heightIn(min = 44.dp * settings.buttonScale),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) { Text("Reset") }
        }
        ScrollableTabRow(
            selectedTabIndex = pagerState.currentPage,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            edgePadding = 18.dp,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            categories.forEachIndexed { index, label ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    selectedContentColor = MaterialTheme.colorScheme.onSurface,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = {
                        Text(
                            label,
                            maxLines = 1,
                            fontWeight = if (pagerState.currentPage == index) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    },
                )
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().weight(1f),
            beyondViewportPageCount = 1,
        ) { page ->
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (page) {
                    0 -> SettingsGroup("Permissions & access", "Android controls required by Pocket Familiar.") {
                        PermissionRow(
                            title = "Display over other apps",
                            description = if (hasOverlayPermission) "Allowed · the floating companion can appear above other apps."
                            else "Required to show the floating companion.",
                            allowed = hasOverlayPermission,
                            buttonScale = settings.buttonScale,
                            actionLabel = if (hasOverlayPermission) "Manage" else "Allow",
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
                            },
                        )
                        HorizontalDivider()
                        PermissionRow(
                            title = "Music playback detection",
                            description = if (hasMusicSessionAccess)
                                "Enabled · reads active media-session playback states. Audio fallback remains available."
                            else
                                "Optional · improves detection for music apps. Audio fallback works without it.",
                            allowed = hasMusicSessionAccess,
                            buttonScale = settings.buttonScale,
                            actionLabel = if (hasMusicSessionAccess) "Manage" else "Enable",
                            onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                        )
                        HorizontalDivider()
                        PermissionRow(
                            title = "Physical activity",
                            description = if (hasActivityPermission) "Allowed · walking activity can be recorded."
                            else "Optional · enables step tracking and walking discoveries.",
                            allowed = hasActivityPermission,
                            buttonScale = settings.buttonScale,
                            actionLabel = if (hasActivityPermission) "Manage" else "Allow",
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && !hasActivityPermission) {
                                    activityPermissionLauncher.launch(android.Manifest.permission.ACTIVITY_RECOGNITION)
                                } else {
                                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                                }
                            },
                        )
                        HorizontalDivider()
                        OutlinedButton(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")))
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp * settings.buttonScale),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                        ) { Text("Open Android app permissions") }
                    }
                    1 -> SettingsGroup("Movement", "Control how your companion explores.") {
                        SettingToggle("Keyboard climbing loop", settings.keyboardClimbingLoopEnabled, vm::setKeyboardClimbingLoopEnabled)
                        Text(
                            if (settings.keyboardClimbingLoopEnabled) "The companion completes a four-stage route above the keyboard."
                            else "The companion climbs to the keyboard edge and stays there until the keyboard closes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider()
                        SettingSlider(stringResource(R.string.label_movement_speed), settings.movementSpeed, 30f..200f, { "${it.toInt()} px/s" }, vm::setMovementSpeed)
                        Text("Affects walking, running, climbing, keyboard routes and favorite-perch travel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingSlider("Animation speed", settings.animationSpeed, 0.1f..2.0f, { "${"%.1f".format(it)}×" }, vm::setAnimationSpeed)
                        Text("Changes the floating companion's animation playback, not gallery previews.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingToggle("Gyroscope steering", settings.gyroscopeEnabled, vm::setGyroscopeEnabled)
                        Text(
                            if (settings.gyroscopeEnabled) "Tilt to steer. Flipping the phone can reverse gravity."
                            else "Use device tilt to steer the active companion and enable gravity inversion.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    2 -> SettingsGroup("Display", "Adjust the floating character.") {
                        SettingSlider(stringResource(R.string.label_pet_size), settings.petSize, 0.5f..2.0f, { "${(it * 100).toInt()}%" }, vm::setPetSize)
                        Text("Floating companion size, from 50% to 200%.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingToggle("Hide decorative theme overlay", settings.cleanMode, vm::setCleanMode)
                        Text("When enabled, the companion stays visible while decorative screen effects are hidden.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingSlider("Gallery playback speed", settings.galleryPlaybackSpeed, 0.5f..2.0f, { "${"%.1f".format(it)}×" }, vm::setGalleryPlaybackSpeed)
                        Text("Controls how quickly animated character previews play in the gallery.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingSlider("Button size", settings.buttonScale, 0.85f..1.25f, { "${(it * 100).toInt()}%" }, vm::setButtonScale)
                        Text("Adjusts button height across Home, Gallery, Collection, Settings and Workshop.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    3 -> SettingsGroup("Behavior", "Small preferences for your companion's routine.") {
                        SettingToggle("Haptic feedback", settings.hapticFeedbackEnabled, vm::setHapticFeedbackEnabled)
                        Text(
                            if (settings.hapticFeedbackEnabled) "Vibrates on wall/floor impacts and throws."
                            else "Impact and throw vibrations are disabled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider()
                        SettingToggle("Spontaneous naps", settings.sleepEnabled, vm::setSleepEnabled)
                        Text("Allows naps during normal idle behavior. It does not disable deliberate resting-place visits.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingToggle("Start after device reboot", settings.autoStartOnBoot, vm::setAutoStartOnBoot)
                        Text("Requests a restart after Android reports a reboot. Some phone manufacturers also require their own background-autostart permission.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    4 -> SettingsGroup("Visitors & hangouts", "Choose whether other companions appear and where yours rests.") {
                        SettingToggle("Favorite resting places", settings.topRestingEnabled, vm::setTopRestingEnabled)
                        Text("Allows the active companion to climb to a preferred perch, pause, and return to normal movement.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingToggle("Surprise visitors", settings.surpriseVisitorsEnabled, vm::setSurpriseVisitorsEnabled)
                        Text("Occasionally brings another unlocked familiar across the screen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (settings.surpriseVisitorsEnabled) {
                            HorizontalDivider()
                            SettingSlider("Visitor size", settings.visitorSizeMultiplier, 0.5f..2f, { "${"%.1f".format(it)}× main" }, vm::setVisitorSizeMultiplier)
                            Text("Relative to your active companion. 1.0× keeps both the same size.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider()
                            SettingSlider("Visitor frequency", settings.visitorIntervalSeconds, 15f..300f, {
                                if (it < 60f) "${it.toInt()} sec" else "${(it / 60f).toInt()} min"
                            }, vm::setVisitorIntervalSeconds)
                            Text("Average interval between appearances. Actual arrival time varies slightly.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    description: String,
    allowed: Boolean,
    buttonScale: Float,
    actionLabel: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(if (allowed) Icons.Default.CheckCircle else Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.heightIn(min = 48.dp * buttonScale),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) { Text(actionLabel) }
    }
}

@Composable
private fun PageHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AboutScreen(
    buttonScale: Float,
    updateMessage: String?,
    latestReleaseUrl: String?,
    onBack: () -> Unit,
    onCheckForUpdates: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 18.dp, bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("About", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Project information, support and updates.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = 44.dp * buttonScale),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
            ) { Text("Back") }
        }
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SettingsGroup("About Pocket Familiar", "A small companion that lives on your screen.") {
                Text("Pocket Familiar brings animated companions, personal routines, discoveries, and playful interactions to Android. The project is built to stay lightweight and let each familiar feel a little different.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("Version ${com.mikazuki.pocketfamiliar.BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/saed7396-lgtm/Pocket"))) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp * buttonScale),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f), contentColor = MaterialTheme.colorScheme.onSurface),
                ) { Text("Project website · GitHub") }
                OutlinedButton(
                    onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/oozumoo"))) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp * buttonScale),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f), contentColor = MaterialTheme.colorScheme.onSurface),
                ) { Text("Support the Developer · Telegram") }
            }
            SettingsGroup("Updates", "Check the latest stable version published on GitHub.") {
                OutlinedButton(
                    onClick = onCheckForUpdates,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp * buttonScale),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f), contentColor = MaterialTheme.colorScheme.onSurface),
                ) { Text("Check for updates") }
                if (updateMessage != null) {
                    Text(updateMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (latestReleaseUrl != null && updateMessage?.startsWith("Update available") == true) {
                    FilledTonalButton(
                        onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(latestReleaseUrl))) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp * buttonScale),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.16f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                    ) { Text("Open latest release") }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, description: String, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.22f),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            content()
        }
    }
}

@Composable
private fun SettingSlider(label: String, value: Float, valueRange: ClosedFloatingPointRange<Float>, formatLabel: (Float) -> String, onValueChangeFinished: (Float) -> Unit) {
    var sliderPos by rememberSaveable { mutableFloatStateOf(value) }
    val displayText = remember(sliderPos) { formatLabel(sliderPos) }
    val previousValue = remember { mutableFloatStateOf(value) }
    if (previousValue.floatValue != value) {
        previousValue.floatValue = value
        sliderPos = value
    }
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(displayText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        }
        Slider(value = sliderPos, onValueChange = { sliderPos = it }, valueRange = valueRange, onValueChangeFinished = { onValueChangeFinished(sliderPos) }, modifier = Modifier.fillMaxWidth().semantics { contentDescription = label; stateDescription = displayText })
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

private fun batteryMoodLabel(mood: BatteryMood) = when (mood) {
    BatteryMood.HAPPY -> "Happy"
    BatteryMood.NORMAL -> "Normal"
    BatteryMood.TIRED -> "Tired"
    BatteryMood.SLEEPY -> "Sleepy"
    BatteryMood.CHARGING -> "Charging"
}

@Composable
private fun batteryIconTint(mood: BatteryMood) = MaterialTheme.colorScheme.onSurfaceVariant


private fun isMusicSessionAccessEnabled(context: android.content.Context): Boolean {
    val enabledListeners = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners",
    ).orEmpty()
    return enabledListeners.split(':').any { flattened ->
        ComponentName.unflattenFromString(flattened)?.packageName == context.packageName
    }
}
