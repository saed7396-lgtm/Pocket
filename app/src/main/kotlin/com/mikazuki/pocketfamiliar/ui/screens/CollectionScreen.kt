package com.mikazuki.pocketfamiliar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TouchApp
import com.mikazuki.pocketfamiliar.ui.components.GlassCard
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mikazuki.pocketfamiliar.data.FamiliarGameplayRepository
import com.mikazuki.pocketfamiliar.model.FamiliarAchievement
import com.mikazuki.pocketfamiliar.model.FamiliarAchievements
import com.mikazuki.pocketfamiliar.model.PetRegistry

@Composable
fun CollectionScreen(vm: HomeViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val gameplay = FamiliarGameplayRepository(context)
    val characters = remember(settings.selectedPetId) { PetRegistry.all }
    var selectedCharacter by rememberSaveable { mutableStateOf("all") }
    if (selectedCharacter != "all" && characters.none { it.id == selectedCharacter }) selectedCharacter = "all"
    val selectedProfiles = if (selectedCharacter == "all") characters else characters.filter { it.id == selectedCharacter }
    val totalEarned = selectedProfiles.sumOf { gameplay.achievementIds(it.id).size }
    val totalPossible = selectedProfiles.size * FamiliarAchievements.all.size

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Collection", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text("Achievements earned through play, movement and interaction.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.30f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("ACHIEVEMENTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$totalEarned / $totalPossible", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Collected across ${selectedProfiles.size} companion${if (selectedProfiles.size == 1) "" else "s"}.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            OutlinedButton(onClick = { selectedCharacter = "all" }, modifier = Modifier.heightIn(min = 40.dp * settings.buttonScale).semantics { selected = selectedCharacter == "all" }, colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selectedCharacter == "all") MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.08f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text(if (selectedCharacter == "all") "✓ All" else "All") }
            characters.forEach { profile ->
                OutlinedButton(onClick = { selectedCharacter = profile.id }, modifier = Modifier.heightIn(min = 40.dp * settings.buttonScale).semantics { selected = selectedCharacter == profile.id }, colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selectedCharacter == profile.id) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.08f), contentColor = MaterialTheme.colorScheme.onSurface)) {
                    Text(if (selectedCharacter == profile.id) "✓ ${profile.displayName}" else profile.displayName, maxLines = 1)
                }
            }
        }
        selectedProfiles.forEach { profile ->
            val earned = gameplay.achievementIds(profile.id)
            if (selectedCharacter == "all") {
                Text(profile.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            FamiliarAchievements.all.forEach { achievement ->
                AchievementCard(achievement, achievement.id in earned)
            }
        }
        Text("Achievements are tracked separately for every character. Locked entries remain visible so their requirements are easy to understand.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Workshop & Backup", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Create a custom companion or protect your local collection.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        RoadmapFeaturesPanel(vm, settings.buttonScale)
    }
}

@Composable
private fun AchievementCard(achievement: FamiliarAchievement, unlocked: Boolean) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (unlocked) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.32f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(54.dp).clip(CircleShape)
                    .background(if (unlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center,
            ) {
                Icon(achievementIcon(achievement.id), contentDescription = null, modifier = Modifier.size(28.dp), tint = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(achievement.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text(achievement.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (unlocked) "COMPLETED" else "NOT YET EARNED", style = MaterialTheme.typography.labelSmall, color = if (unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun achievementIcon(id: String): ImageVector = when (id) {
    "nice_catch" -> Icons.Default.Favorite
    "orbit_achieved" -> Icons.Default.Flight
    "double_bounce" -> Icons.Default.Bolt
    "combo_five", "combo_ten" -> Icons.Default.SportsEsports
    "boop_master" -> Icons.Default.TouchApp
    else -> Icons.Default.EmojiEvents
}
