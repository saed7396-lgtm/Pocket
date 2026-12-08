package com.mikazuki.pocketfamiliar.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mikazuki.pocketfamiliar.model.FamiliarThemeCatalog

@Composable
fun FamiliarProgressPanel(vm: HomeViewModel) {
    val progress by vm.progress.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val hasActivityPermission by vm.hasActivityPermission.collectAsStateWithLifecycle()
    val achievementCount by vm.achievementCount.collectAsStateWithLifecycle()
    val giftMessage by vm.giftMessage.collectAsStateWithLifecycle()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refreshPermissionsAndProgress() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(modifier = Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CURRENT COMPANION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("Bond Level ${progress.bondLevel}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("${progress.bondXp} Bond XP  ·  Play Level ${progress.playLevel} (${progress.playXp} XP)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("${progress.charms} Charms  ·  ${progress.lifetimeSteps} Steps  ·  Best juggle ×${progress.bestJuggleCombo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        Card(modifier = Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("Milestones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Signature memories ${progress.signatureMemories}/3", style = MaterialTheme.typography.titleSmall)
                Text(if (progress.ascendedSpiritUnlocked) "Ascended spirit milestone unlocked." else "Next: ${progress.nextMemoryHint}. Ascension target: Bond 10 + Play 10 + all 3 memories.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$achievementCount achievements earned", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!hasActivityPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    Button(onClick = { permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION) }) { Text("Enable step rewards") }
                } else {
                    Text("Walking earns Bond XP and Charms. Preferred activities give a bonus, but every familiar can level through any activity.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Card(modifier = Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Gifts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Spend Charms to make your companion's day.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vm.giftCatalog, key = { it.id }) { gift ->
                        OutlinedButton(onClick = { vm.redeemGift(gift) }, modifier = Modifier.widthIn(min = 118.dp)) {
                            Column {
                                Text(gift.displayName)
                                Text("${gift.costCharms} Charms", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                giftMessage?.let { message ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(message, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = vm::clearGiftMessage) { Text("OK") }
                    }
                }
            }
        }
        Card(modifier = Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Theme rewards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("Unlock optional screen atmospheres through Bond and achievements. Clean mode keeps them hidden.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vm.themeCatalog, key = { it.id }) { theme ->
                        val unlocked = FamiliarThemeCatalog.isUnlocked(theme, progress, achievementCount)
                        val selected = settings.selectedThemeId == theme.id
                        OutlinedButton(onClick = { vm.selectTheme(theme) }, enabled = unlocked, modifier = Modifier.widthIn(min = 148.dp)) {
                            Column {
                                Text(if (selected) "✓ ${theme.displayName}" else theme.displayName)
                                Text(if (unlocked) theme.category.name.lowercase().replaceFirstChar { it.uppercase() } else "Unlock: ${FamiliarThemeCatalog.unlockLabel(theme)}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
