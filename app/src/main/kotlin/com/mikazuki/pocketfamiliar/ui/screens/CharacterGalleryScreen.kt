package com.mikazuki.pocketfamiliar.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import com.mikazuki.pocketfamiliar.ui.components.GlassCard
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mikazuki.pocketfamiliar.data.FamiliarGameplayRepository
import com.mikazuki.pocketfamiliar.data.FamiliarMemoryRepository
import com.mikazuki.pocketfamiliar.data.FamiliarProgressRepository
import com.mikazuki.pocketfamiliar.model.FamiliarAchievements
import com.mikazuki.pocketfamiliar.model.FamiliarGalleryCategory
import com.mikazuki.pocketfamiliar.model.PetProfile
import com.mikazuki.pocketfamiliar.model.PetRegistry
import com.mikazuki.pocketfamiliar.model.SpecialCharacterRepository
import com.mikazuki.pocketfamiliar.overlay.PetView
import com.mikazuki.pocketfamiliar.pet.behavior.PetState
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

private data class GalleryCategory(val title: String, val subtitle: String, val category: FamiliarGalleryCategory, val profiles: List<PetProfile>)

@Composable
fun CharacterGalleryScreen(vm: HomeViewModel, modifier: Modifier = Modifier) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val profiles = remember(settings.selectedPetId) { PetRegistry.all }
    var openedCharacterId by rememberSaveable { mutableStateOf<String?>(null) }

    val categories = remember(profiles) {
        listOf(
            GalleryCategory("Companions", "The everyday companion roster.", FamiliarGalleryCategory.COMPANION, profiles.filter { it.galleryCategory == FamiliarGalleryCategory.COMPANION }),
            GalleryCategory("Special Companions", "Distinctive characters with dedicated animation packs.", FamiliarGalleryCategory.SPECIAL_COMPANION, profiles.filter { it.galleryCategory == FamiliarGalleryCategory.SPECIAL_COMPANION }),
            GalleryCategory("Experimental", "Prototype characters and animation tests.", FamiliarGalleryCategory.EXPERIMENTAL, profiles.filter { it.galleryCategory == FamiliarGalleryCategory.EXPERIMENTAL }),
            GalleryCategory("My Creation", "Your custom familiar.", FamiliarGalleryCategory.MY_CREATION, profiles.filter { it.galleryCategory == FamiliarGalleryCategory.MY_CREATION }),
        ).filter { it.profiles.isNotEmpty() }
    }

    val opened = profiles.firstOrNull { it.id == openedCharacterId }
    BackHandler(enabled = opened != null) { openedCharacterId = null }
    if (opened != null) {
        CharacterProfilePage(
            modifier = modifier,
            profile = opened,
            isSelected = settings.selectedPetId == opened.id,
            playbackSpeed = settings.galleryPlaybackSpeed,
            buttonScale = settings.buttonScale,
            onBack = { openedCharacterId = null },
            onSelect = { vm.setSelectedPetId(opened.id) },
            onStart = { characterId -> vm.startPet(characterId) },
            onStop = vm::stopPet,
        )
    } else {
        Column(
            modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Character Gallery", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Watch each companion in motion. Open a profile to see its personal history.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            categories.forEach { category ->
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(category.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text(category.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        category.profiles.forEach { profile ->
                            GalleryCharacterCard(
                                profile = profile,
                                selected = settings.selectedPetId == profile.id,
                                playbackSpeed = settings.galleryPlaybackSpeed,
                                buttonScale = settings.buttonScale,
                                onClick = { openedCharacterId = profile.id },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun GalleryCharacterCard(profile: PetProfile, selected: Boolean, playbackSpeed: Float, buttonScale: Float, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier.width(158.dp).heightIn(min = 210.dp * buttonScale).semantics { this.selected = selected }.clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        border = androidx.compose.foundation.BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.18f),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(122.dp).clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.14f)), 
                contentAlignment = Alignment.Center,
            ) {
                AnimatedFamiliarPreview(PetRegistry.getRuntimeProfile(profile.id), Modifier.size(112.dp), playbackSpeed)
            }
            Text(profile.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            Text(if (selected) "ACTIVE · VIEW PROFILE" else "VIEW PROFILE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun AnimatedFamiliarPreview(profile: PetProfile, modifier: Modifier = Modifier, playbackSpeed: Float = 1f) {
    val context = LocalContext.current
    val runtimeProfile = remember(profile) { PetRegistry.getRuntimeProfile(profile.id) }
    val specialProfile = remember(profile.id) {
        if (profile.usesSpecialCharacterRuntime) SpecialCharacterRepository.load(context, profile.id) else null
    }
    // AndroidView's factory runs only when its node is created. Key the node by
    // character ID so a selection change cannot leave the previous character's
    // PetView attached to the new name/preview.
    key(profile.id) {
        var petView by remember { mutableStateOf<PetView?>(null) }

        AndroidView(
            modifier = modifier,
            factory = { viewContext ->
                PetView(viewContext).apply {
                    setProfile(runtimeProfile)
                    if (specialProfile != null) setSpecialCharacterProfile(specialProfile)
                    applyState(PetState.Idle)
                }.also { petView = it }
            },
        )

        LaunchedEffect(petView, playbackSpeed) {
            val view = petView ?: return@LaunchedEffect
            view.setAnimationSpeed(playbackSpeed)
            val states = listOf(PetState.Idle, PetState.WalkRight, PetState.Happy, PetState.Jumping, PetState.Sleep)
            var index = 0
            while (isActive) {
                view.applyState(states[index])
                repeat(82) {
                    delay(16L)
                    view.tick()
                }
                index = (index + 1) % states.size
            }
        }
    }
}

@Composable
private fun CharacterProfilePage(
    modifier: Modifier,
    profile: PetProfile,
    isSelected: Boolean,
    playbackSpeed: Float,
    buttonScale: Float,
    onBack: () -> Unit,
    onSelect: () -> Unit,
    onStart: (String) -> Unit,
    onStop: () -> Unit,
) {
    val context = LocalContext.current
    val progressRepository = remember(context) { FamiliarProgressRepository(context) }
    val memoryRepository = remember(context) { FamiliarMemoryRepository(context) }
    val gameplayRepository = remember(context) { FamiliarGameplayRepository(context) }
    var progress by remember(profile.id) { mutableStateOf(progressRepository.load(profile.id)) }
    var memories by remember(profile.id) { mutableStateOf(memoryRepository.memoryEntries(profile.id)) }
    var achievements by remember(profile.id) { mutableStateOf(gameplayRepository.achievementIds(profile.id)) }

    // The overlay/gameplay service can update SharedPreferences while this page
    // remains visible. Refresh these snapshots periodically so the profile is live.
    LaunchedEffect(profile.id) {
        while (isActive) {
            progress = progressRepository.load(profile.id)
            memories = memoryRepository.memoryEntries(profile.id)
            achievements = gameplayRepository.achievementIds(profile.id)
            delay(1_500)
        }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.heightIn(min = 48.dp * buttonScale),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) { Text("← Gallery") }
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.18f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier.size(190.dp).clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.20f)), 
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedFamiliarPreview(PetRegistry.getRuntimeProfile(profile.id), Modifier.size(176.dp), playbackSpeed)
                }
                Text(profile.displayName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(profile.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilledTonalButton(
                    onClick = onSelect,
                    enabled = !isSelected,
                    modifier = Modifier.heightIn(min = 48.dp * buttonScale),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.07f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        disabledContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.06f),
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                ) { Text(if (isSelected) "Currently active" else "Make active companion") }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { onStart(profile.id) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp * buttonScale),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.06f), contentColor = MaterialTheme.colorScheme.onSurface),
                    ) { Text("Start") }
                    OutlinedButton(onClick = onStop, modifier = Modifier.weight(1f).heightIn(min = 48.dp * buttonScale),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.06f), contentColor = MaterialTheme.colorScheme.onSurface),
                    ) { Text("Stop") }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Personal record", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text("Progress belongs to this character and stays separate from the others.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ProfileStat("Steps", progress.lifetimeSteps.toString(), Modifier.weight(1f))
            ProfileStat("Best combo", "×${progress.bestJuggleCombo}", Modifier.weight(1f))
            ProfileStat("Charms", progress.charms.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ProfileStat("Achievements", "${achievements.size}/${FamiliarAchievements.all.size}", Modifier.weight(1f))
            ProfileStat("Memories", memories.size.toString(), Modifier.weight(1f))
        }

        GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Memories & discoveries", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                if (memories.isEmpty()) {
                    Text("No memories yet. Play, explore, and spend time together to build this character's story.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    memories.forEachIndexed { index, memory ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(memory.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                            Text(memory.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (memory.discoveredAt > 0L) {
                                Text(java.text.DateFormat.getDateInstance().format(java.util.Date(memory.discoveredAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (index < memories.lastIndex) HorizontalDivider()
                    }
                }
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Achievement record", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                Text("${achievements.size} achievements earned. Open Collection to view every achievement and its requirements.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
