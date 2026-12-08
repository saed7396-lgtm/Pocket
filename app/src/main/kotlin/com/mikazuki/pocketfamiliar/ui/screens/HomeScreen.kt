package com.mikazuki.pocketfamiliar.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mikazuki.pocketfamiliar.R
import com.mikazuki.pocketfamiliar.data.FamiliarProgressRepository
import com.mikazuki.pocketfamiliar.model.BatteryMood
import com.mikazuki.pocketfamiliar.model.FamiliarFormMode
import com.mikazuki.pocketfamiliar.model.FamiliarProgress
import com.mikazuki.pocketfamiliar.model.PetRegistry
import java.util.Calendar
import kotlinx.coroutines.delay

private enum class PocketTab(val label: String) {
    HOME("Home"), PROGRESS("Progress"), COLLECTION("Collection"), SETTINGS("Settings")
}

@Composable
fun HomeScreen(
    vm: HomeViewModel = viewModel(),
    onReplaySignal: (() -> Unit)? = null,
    onReplayRestored: (() -> Unit)? = null,
    signalLabel: String = "Story · The Signal",
    restoredLabel: String = "Seraphi · Final Chapter",
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val familiarProgress by vm.progress.collectAsStateWithLifecycle()
    val battery by vm.batteryState.collectAsStateWithLifecycle()
    val hasPermission by vm.hasOverlayPermission.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableStateOf(PocketTab.HOME.name) }
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var showDeveloperTools by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            delay(60_000L)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refreshPermissionsAndProgress()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tab = runCatching { PocketTab.valueOf(selectedTab) }.getOrDefault(PocketTab.HOME)
    val supportsForms = settings.selectedPetId in setOf("emi", "kaelani", "mira", "custom_familiar")
    val isNightForm = FamiliarFormMode.isNight(settings.formMode, currentHour)
    val runtimeProfile = PetRegistry.getRuntimeProfile(settings.selectedPetId, supportsForms && isNightForm)
    val profile = PetRegistry.getById(settings.selectedPetId)
    val progressRepository = remember(context) { FamiliarProgressRepository(context) }
    val rosterProgress = remember(familiarProgress) {
        PetRegistry.all.associate { it.id to progressRepository.load(it.id) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                PocketTab.values().forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { selectedTab = item.name },
                        icon = {
                            Icon(
                                imageVector = when (item) {
                                    PocketTab.HOME -> Icons.Default.Home
                                    PocketTab.PROGRESS -> Icons.Default.BarChart
                                    PocketTab.COLLECTION -> Icons.Default.CollectionsBookmark
                                    PocketTab.SETTINGS -> Icons.Default.Settings
                                },
                                contentDescription = item.label,
                            )
                        },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (tab) {
                PocketTab.HOME -> {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Pocket Familiar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("A little world for your companions.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(112.dp).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(painter = painterResource(runtimeProfile.previewResId), contentDescription = runtimeProfile.displayName, modifier = Modifier.size(96.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text("YOUR COMPANION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(profile.displayName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(if (supportsForms && isNightForm) "Night spirit form" else if (supportsForms) "Day attendant form" else "Spirit form", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text("${familiarProgress.lifetimeSteps} steps · Best juggle ×${familiarProgress.bestJuggleCombo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Your companions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Every character keeps a separate discovery history.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PetRegistry.all.forEach { companion ->
                            val isSelected = settings.selectedPetId == companion.id
                            val p = if (isSelected) familiarProgress else rosterProgress[companion.id] ?: FamiliarProgress(companion.id)
                            OutlinedCard(
                                modifier = Modifier.width(148.dp).clickable { vm.setSelectedPetId(companion.id) },
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                                colors = CardDefaults.outlinedCardColors(containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(20.dp),
                            ) {
                                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Image(painter = painterResource(companion.previewResId), contentDescription = companion.displayName, modifier = Modifier.size(66.dp))
                                    Text(companion.displayName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Text("${p.lifetimeSteps} steps", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("Best juggle ×${p.bestJuggleCombo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (isSelected) Text("SELECTED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(if (hasPermission) Icons.Default.Home else Icons.Default.Error, contentDescription = null, tint = if (hasPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(if (hasPermission) "Overlay permission ready" else "One permission needed", fontWeight = FontWeight.SemiBold)
                                    Text(if (hasPermission) "Your companion can appear over other apps." else "Allow display over other apps to start your companion.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!hasPermission) FilledTonalButton(onClick = { context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))) }) { Text("Allow") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(onClick = vm::startPet, enabled = hasPermission, modifier = Modifier.weight(1f)) { Text("Start companion") }
                                OutlinedButton(onClick = vm::stopPet, modifier = Modifier.weight(1f)) { Text("Stop") }
                            }
                        }
                    }

                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(if (battery.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull, contentDescription = null, tint = batteryIconTint(battery.mood))
                            Column {
                                Text("Phone status", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                val charging = if (battery.isCharging) " · Charging" else ""
                                Text("${battery.levelPercent}% battery · ${batteryMoodLabel(battery.mood)}$charging", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (onReplaySignal != null || onReplayRestored != null) {
                        SettingsGroup("Stories", "Continue your companion's story.") {
                            if (onReplaySignal != null) OutlinedButton(onClick = onReplaySignal, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.CollectionsBookmark, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(signalLabel)
                            }
                            if (onReplayRestored != null) OutlinedButton(onClick = onReplayRestored, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.CollectionsBookmark, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(restoredLabel)
                            }
                        }
                    }
                }

                PocketTab.PROGRESS -> {
                    PageHeading("Progress", "Discoveries, interactions and memorable moments.")
                    FamiliarProgressPanel(vm)
                }

                PocketTab.COLLECTION -> {
                    PageHeading("Collection", "Memories, character creation and backup.")
                    RoadmapFeaturesPanel(vm)
                }

                PocketTab.SETTINGS -> {
                    PageHeading("Settings", "Controls are grouped by what they change.")

                    SettingsGroup("Top hangouts", "Let your familiars find favorite perches and occasionally visit one another.") {
                        SettingToggle("Favorite resting places", settings.topRestingEnabled, vm::setTopRestingEnabled)
                        Text(if (settings.topRestingEnabled) "ON by default · Your active familiar chooses a personal favorite spot and sometimes rests elsewhere along the top edge." else "OFF · Familiar stays with its normal movement routine.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingToggle("Surprise visitors", settings.surpriseVisitorsEnabled, vm::setSurpriseVisitorsEnabled)
                        Text(if (settings.surpriseVisitorsEnabled) "ON by default · Other familiars may peek in from the top corners now and then." else "OFF · No extra visitors appear.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (settings.surpriseVisitorsEnabled) {
                            HorizontalDivider()
                            SettingSlider("Visitor size · relative to main", settings.visitorSizeMultiplier, 0.5f..2f, { "${"%.1f".format(it)}× main" }, vm::setVisitorSizeMultiplier)
                            Text("1.0× matches your active character exactly. Changing the main character's size also changes the default visitor size.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            HorizontalDivider()
                            SettingSlider("Visitor frequency", settings.visitorIntervalSeconds, 15f..300f, {
                                if (it < 60f) "${it.toInt()} sec" else "${(it / 60f).toInt()} min"
                            }, vm::setVisitorIntervalSeconds)
                        }
                    }

                    SettingsGroup("Movement", "Control how your companion explores.") {
                        SettingToggle("Keyboard climbing loop", settings.keyboardClimbingLoopEnabled, vm::setKeyboardClimbingLoopEnabled)
                        Text(if (settings.keyboardClimbingLoopEnabled) "ON by default · Your companion loops around the keyboard while it is open, then jumps down when it closes." else "OFF · Uses the original keyboard climbing behavior.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingSlider(stringResource(R.string.label_movement_speed), settings.movementSpeed, 30f..200f, { "${it.toInt()} px/s" }, vm::setMovementSpeed)
                        Text("Controls walking, running, climbing and top-edge travel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingSlider("Animation frame speed", settings.animationSpeed, 0.1f..2.0f, { "${"%.1f".format(it)}×" }, vm::setAnimationSpeed)
                        Text("0.1× is ten times slower, 1.0× is the original sprite timing, 2.0× is faster. Applies immediately to every character.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        HorizontalDivider()
                        SettingToggle("Gyroscope steering", settings.gyroscopeEnabled, vm::setGyroscopeEnabled)
                        Text(
                            if (settings.gyroscopeEnabled) "ON · Tilt left or right to steer. Turn the phone upside down to reverse gravity and make your companion fall toward the top."
                            else "OFF · Enable this to steer your active companion by tilting the phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (settings.gyroscopeEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    SettingsGroup("Character form", "Choose how your companion changes between day and night.") {
                        Text("Current form: ${if (supportsForms && isNightForm) "Night spirit" else if (supportsForms) "Day attendant" else "Single form"}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        if (supportsForms) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("auto" to "Auto", "day" to "Day", "night" to "Night").forEach { (mode, label) ->
                                    if (settings.formMode == mode) Button(onClick = { vm.setFormMode(mode) }, modifier = Modifier.weight(1f)) { Text(label) }
                                    else OutlinedButton(onClick = { vm.setFormMode(mode) }, modifier = Modifier.weight(1f)) { Text(label) }
                                }
                            }
                            Text("Automatic follows local time: day 06:00–17:59, night 18:00–05:59.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else Text("This companion currently has one form.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    SettingsGroup("Display", "Adjust the floating character and keep the screen uncluttered.") {
                        SettingSlider(stringResource(R.string.label_pet_size), settings.petSize, 0.35f..3f, { "${"%.1f".format(it)}×" }, vm::setPetSize)
                        HorizontalDivider()
                        SettingToggle("Clean mode · character only", settings.cleanMode, vm::setCleanMode)
                    }

                    SettingsGroup("Behavior", "Small preferences for your companion's daily routine.") {
                        SettingToggle(stringResource(R.string.label_sleep_behavior), settings.sleepEnabled, vm::setSleepEnabled)
                        HorizontalDivider()
                        SettingToggle(stringResource(R.string.label_auto_start), settings.autoStartOnBoot, vm::setAutoStartOnBoot)
                    }

                    SettingsGroup("Developer tools", "Testing controls. Safe to ignore during normal use.") {
                        SettingToggle("Show developer tools", showDeveloperTools, { showDeveloperTools = it })
                        if (showDeveloperTools) {
                            Text("Force an animation state to check the selected character.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("IDLE", "WALK", "RUN", "JUMP", "FALL", "HELD", "SLEEP", "HAPPY", "SPECIAL", "GROOM", "EAT").forEach { state ->
                                    OutlinedButton(onClick = { vm.debugState(state) }, enabled = hasPermission) { Text(state.lowercase().replaceFirstChar { it.uppercase() }) }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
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
private fun SettingsGroup(title: String, description: String, content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(displayText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = sliderPos, onValueChange = { sliderPos = it }, valueRange = valueRange, onValueChangeFinished = { onValueChangeFinished(sliderPos) }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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
private fun batteryIconTint(mood: BatteryMood) = when (mood) {
    BatteryMood.HAPPY -> MaterialTheme.colorScheme.primary
    BatteryMood.CHARGING -> MaterialTheme.colorScheme.tertiary
    BatteryMood.TIRED, BatteryMood.SLEEPY -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurface
}
