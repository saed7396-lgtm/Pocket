package com.mikazuki.pocketfamiliar.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import com.mikazuki.pocketfamiliar.ui.components.GlassCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mikazuki.pocketfamiliar.data.PocketBackupRepository
import com.mikazuki.pocketfamiliar.data.PocketBackupSyncWorker
import com.mikazuki.pocketfamiliar.model.PetRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RoadmapFeaturesPanel(vm: HomeViewModel, buttonScale: Float = 1f) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val backupRepository = remember(context) { PocketBackupRepository(context) }
    val customPrefs = remember(context) { context.getSharedPreferences("custom_familiar", Context.MODE_PRIVATE) }
    var customName by rememberSaveable { mutableStateOf(customPrefs.getString("display_name", "My Familiar") ?: "My Familiar") }
    var customBase by rememberSaveable { mutableStateOf(customPrefs.getString("base_id", "pet")?.takeIf { it in setOf("pet", "pimon", "hsin") } ?: "pet") }
    var customPersonality by rememberSaveable { mutableStateOf(customPrefs.getString("personality", "balanced") ?: "balanced") }
    var customTint by rememberSaveable { mutableIntStateOf(customPrefs.getInt("visual_tint", 0xFFB58BFF.toInt())) }
    var customAccessory by rememberSaveable { mutableStateOf(customPrefs.getString("visual_accessory", "none") ?: "none") }
    var autoSyncEnabled by rememberSaveable {
        mutableStateOf(context.getSharedPreferences(PocketBackupSyncWorker.PREFS, Context.MODE_PRIVATE).getBoolean(PocketBackupSyncWorker.KEY_ENABLED, false))
    }

    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(backupRepository.createBackup()) }
                        ?: error("Could not open the selected backup location.")
                }
            }
            Toast.makeText(context, if (result.isSuccess) "Pocket Familiar backup saved." else "Backup failed: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
        }
    }

    val chooseSyncDestination = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            val persisted = runCatching { context.contentResolver.takePersistableUriPermission(uri, flags) }.isSuccess
            if (persisted) {
                PocketBackupSyncWorker.enable(context, uri)
                autoSyncEnabled = true
                Toast.makeText(context, "Automatic backup enabled.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "This folder provider did not grant persistent access.", Toast.LENGTH_LONG).show()
            }
        }
    }

    val importBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read the selected backup.")
                    backupRepository.restoreBackup(json)
                }
            }
            Toast.makeText(context, result.fold({ "Restored ${it} data groups. Restart the app to refresh all screens." }, { "Restore failed: ${it.message}" }), Toast.LENGTH_LONG).show()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Create your familiar", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("Choose an animated companion as a foundation, then give your familiar its own name and personality.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it.take(24) },
                    label = { Text("Familiar name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Base character", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                ChoiceRow(listOf("pet", "pimon", "hsin"), customBase, buttonScale) { customBase = it }
                Text("Personality", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                ChoiceRow(listOf("playful", "calm", "social", "balanced"), customPersonality, buttonScale) { customPersonality = it }
                Text("Appearance tint", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Violet" to 0xFFB58BFF.toInt(), "Cyan" to 0xFF7FE8FF.toInt(), "Rose" to 0xFFFF9FCB.toInt(), "Gold" to 0xFFFFD98A.toInt()).forEach { (label, tint) ->
                        OutlinedButton(onClick = { customTint = tint }, modifier = Modifier.heightIn(min = 40.dp * buttonScale), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (customTint == tint) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.12f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text(if (customTint == tint) "✓ $label" else label) }
                    }
                }
                Text("Accessory", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("none" to "None", "halo" to "Halo", "crown" to "Crown", "star" to "Star", "bow" to "Bow").forEach { (id, label) ->
                        OutlinedButton(onClick = { customAccessory = id }, modifier = Modifier.heightIn(min = 40.dp * buttonScale), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (customAccessory == id) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.12f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text(if (customAccessory == id) "✓ $label" else label) }
                    }
                }
                Button(
                    onClick = {
                        PetRegistry.saveCustomProfile(context, customName, customBase, customPersonality, customTint, customAccessory)
                        vm.setSelectedPetId("custom_familiar")
                        Toast.makeText(context, "Custom familiar saved and selected.", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp * buttonScale),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) { Text("Create and use familiar") }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Backup & sync", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("Your collection is stored locally. Export a backup or choose a folder for optional scheduled sync.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { createBackup.launch("pocket-familiar-backup.json") }, modifier = Modifier.weight(1f).heightIn(min = 40.dp * buttonScale), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text("Save backup") }
                    OutlinedButton(onClick = { importBackup.launch(arrayOf("application/json", "text/json")) }, modifier = Modifier.weight(1f).heightIn(min = 40.dp * buttonScale), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f), contentColor = MaterialTheme.colorScheme.onSurface)) { Text("Restore backup") }
                }
                Text(if (autoSyncEnabled) "Automatic backup is enabled." else "Automatic backup is off.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { chooseSyncDestination.launch(null) }, modifier = Modifier.weight(1f).heightIn(min = 40.dp * buttonScale), colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)) {
                        Text(if (autoSyncEnabled) "Change folder" else "Enable auto sync")
                    }
                    OutlinedButton(
                        onClick = {
                            PocketBackupSyncWorker.disable(context)
                            autoSyncEnabled = false
                            Toast.makeText(context, "Automatic backup disabled.", Toast.LENGTH_SHORT).show()
                        },
                        enabled = autoSyncEnabled,
                        modifier = Modifier.weight(1f).heightIn(min = 40.dp * buttonScale),
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
                    ) { Text("Disable sync") }
                }
            }
        }
    }
}

@Composable
private fun ChoiceRow(options: List<String>, selected: String, buttonScale: Float, onSelect: (String) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { option ->
            OutlinedButton(onClick = { onSelect(option) }, modifier = Modifier.heightIn(min = 40.dp * buttonScale).semantics { this.selected = selected == option }, colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(containerColor = if (selected == option) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.08f), contentColor = MaterialTheme.colorScheme.onSurface)) {
                Text(if (selected == option) "✓ ${option.replaceFirstChar { it.uppercase() }}" else option.replaceFirstChar { it.uppercase() })
            }
        }
    }
}
