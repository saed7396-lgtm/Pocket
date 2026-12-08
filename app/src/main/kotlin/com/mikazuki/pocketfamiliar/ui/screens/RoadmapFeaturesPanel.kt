package com.mikazuki.pocketfamiliar.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mikazuki.pocketfamiliar.data.FamiliarGameplayRepository
import com.mikazuki.pocketfamiliar.data.FamiliarMemoryRepository
import com.mikazuki.pocketfamiliar.data.FamiliarProgressRepository
import com.mikazuki.pocketfamiliar.data.PocketBackupRepository
import com.mikazuki.pocketfamiliar.data.PocketBackupSyncWorker
import com.mikazuki.pocketfamiliar.model.AttendantStoryProgress
import com.mikazuki.pocketfamiliar.model.BossRestorationState
import com.mikazuki.pocketfamiliar.model.PetRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun RoadmapFeaturesPanel(vm: HomeViewModel) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val activeProgress by vm.progress.collectAsStateWithLifecycle()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val progressRepository = remember(context) { FamiliarProgressRepository(context) }
    val gameplayRepository = remember(context) { FamiliarGameplayRepository(context) }
    val memoryRepository = remember(context) { FamiliarMemoryRepository(context) }
    val backupRepository = remember(context) { PocketBackupRepository(context) }
    var autoSyncEnabled by rememberSaveable { mutableStateOf(context.getSharedPreferences(PocketBackupSyncWorker.PREFS, android.content.Context.MODE_PRIVATE).getBoolean(PocketBackupSyncWorker.KEY_ENABLED, false)) }

    var showFullJournal by rememberSaveable { mutableStateOf(false) }
    var journalCategory by rememberSaveable { mutableStateOf("All") }
    var journalSearch by rememberSaveable { mutableStateOf("") }
    val customPrefs = remember(context) { context.getSharedPreferences("custom_familiar", android.content.Context.MODE_PRIVATE) }
    var customName by rememberSaveable { mutableStateOf(customPrefs.getString("display_name", "My Familiar") ?: "My Familiar") }
    var customBase by rememberSaveable { mutableStateOf(customPrefs.getString("base_id", "emi") ?: "emi") }
    var customPersonality by rememberSaveable { mutableStateOf(context.getSharedPreferences("custom_familiar", android.content.Context.MODE_PRIVATE).getString("personality", "balanced") ?: "balanced") }
    var customTint by rememberSaveable { mutableIntStateOf(context.getSharedPreferences("custom_familiar", android.content.Context.MODE_PRIVATE).getInt("visual_tint", 0xFFB58BFF.toInt())) }
    var customAccessory by rememberSaveable { mutableStateOf(context.getSharedPreferences("custom_familiar", android.content.Context.MODE_PRIVATE).getString("visual_accessory", "none") ?: "none") }
    val attendantProgress = listOf("emi", "kaelani", "mira").map { id ->
        val progress = progressRepository.load(id)
        AttendantStoryProgress(
            familiarId = id,
            bondLevel = progress.bondLevel,
            playLevel = progress.playLevel,
            achievementCount = gameplayRepository.achievementIds(id).size,
            memoryCount = memoryRepository.memoryCount(id),
        )
    }
    val restoration = BossRestorationState(attendants = attendantProgress)
    val selectedMemories = memoryRepository.memoryIds(settings.selectedPetId)
    val allMemoryEntries = memoryRepository.memoryEntries(settings.selectedPetId)
    val journalCategories = listOf("All") + allMemoryEntries.map { it.category }.distinct().sorted()
    val selectedMemoryEntries = allMemoryEntries.filter { entry ->
        (journalCategory == "All" || entry.category == journalCategory) &&
            (journalSearch.isBlank() ||
                entry.title.contains(journalSearch, ignoreCase = true) ||
                entry.category.contains(journalSearch, ignoreCase = true) ||
                entry.description.contains(journalSearch, ignoreCase = true))
    }

    val createBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                            it.write(backupRepository.createBackup())
                        } ?: error("Could not open the selected backup location.")
                    }
                }
                Toast.makeText(
                    context,
                    if (result.isSuccess) "Pocket Familiar backup saved." else "Backup failed: ${result.exceptionOrNull()?.message}",
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    val chooseSyncDestination = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            val permission = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            val persisted = runCatching { context.contentResolver.takePersistableUriPermission(uri, permission) }.isSuccess
            if (persisted) {
                PocketBackupSyncWorker.enable(context, uri)
                autoSyncEnabled = true
                Toast.makeText(context, "Automatic backup enabled. The app writes a JSON backup into the selected folder when online.", Toast.LENGTH_LONG).show()
            } else {
                Toast.makeText(context, "This folder provider did not grant persistent access. Automatic sync was not enabled.", Toast.LENGTH_LONG).show()
            }
        }
    }

    val importBackup = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Could not read the selected backup.")
                        backupRepository.restoreBackup(json)
                    }
                }
                Toast.makeText(
                    context,
                    result.fold({ "Restored ${it} data groups. Restart Pocket Familiar to refresh all screens." }, { "Restore failed: ${it.message}" }),
                    Toast.LENGTH_LONG,
                ).show()
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Memory & Discoveries", style = MaterialTheme.typography.titleMedium)
            Text(
                if (selectedMemories.isEmpty()) "Your familiar's journal is waiting for its first discovery."
                else "${selectedMemories.size} memories recovered: ${selectedMemories.sorted().joinToString(" · ") { it.replace('_', ' ') }}",
                style = MaterialTheme.typography.bodySmall,
            )
            OutlinedButton(
                onClick = {
                    showFullJournal = true
                    journalCategory = "All"
                    journalSearch = ""
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Open full journal (" + allMemoryEntries.size + ")") }
            allMemoryEntries.take(4).forEach { entry ->
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        "${entry.category} · ${entry.title}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        entry.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        if (entry.discoveredAt > 0L) DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(entry.discoveredAt)) else "Date unavailable",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
            Text(
                "Memories are discovered through bonding, play, gifts, achievements, walking, music and form changes. Each discovery is saved locally.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text("Seraphi Astrea · Restoration", style = MaterialTheme.typography.titleMedium)
            Text(
                if (restoration.canUnlockSeraphiAscendedSpirit) {
                    "Ascended Spirit milestone reached. All three attendants have reached Bond Lv 5 and earned an achievement."
                } else {
                    "Ascended Spirit: each attendant needs Bond Lv 5 and at least one achievement."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (restoration.canUnlockSeraphiAscendedSpirit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                if (restoration.canRestoreSeraphiHumanForm) {
                    "Restoration requirements reached. The story milestone is ready."
                } else {
                    "Restored Human: each attendant needs Bond Lv 10, Play Lv 5, three achievements and three memories."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (restoration.canRestoreSeraphiHumanForm) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            attendantProgress.forEach { attendant ->
                Text(
                    "${attendant.familiarId.replaceFirstChar { it.uppercase() }} · Bond ${attendant.bondLevel} · Play ${attendant.playLevel} · ${attendant.achievementCount} achievements · ${attendant.memoryCount} memories",
                    style = MaterialTheme.typography.labelSmall,
                )
            }

            Text("Create Your Familiar", style = MaterialTheme.typography.titleMedium)
            Text(
                "Choose an EMK foundation and give your familiar its own name. Its behavior and animations follow the chosen foundation.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = customName,
                onValueChange = { customName = it.take(24) },
                label = { Text("Familiar name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("emi", "kaelani", "mira").forEach { id ->
                    OutlinedButton(onClick = { customBase = id }) {
                        Text(if (customBase == id) "✓ ${id.replaceFirstChar { it.uppercase() }}" else id.replaceFirstChar { it.uppercase() }, maxLines = 1)
                    }
                }
            }
            Text("Personality", style = MaterialTheme.typography.titleSmall)
            Text("This changes autonomous behavior, not just the label.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("playful", "calm", "social", "balanced").forEach { personality ->
                    OutlinedButton(onClick = { customPersonality = personality }) {
                        Text(if (customPersonality == personality) "✓ ${personality.replaceFirstChar { it.uppercase() }}" else personality.replaceFirstChar { it.uppercase() }, maxLines = 1)
                    }
                }
            }
            Text("Appearance tint", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    "Violet" to 0xFFB58BFF.toInt(),
                    "Cyan" to 0xFF7FE8FF.toInt(),
                    "Rose" to 0xFFFF9FCB.toInt(),
                    "Gold" to 0xFFFFD98A.toInt(),
                ).forEach { (label, tint) ->
                    OutlinedButton(onClick = { customTint = tint }) {
                        Text(if (customTint == tint) "✓ $label" else label, maxLines = 1)
                    }
                }
            }
            Text("Accessory", style = MaterialTheme.typography.titleSmall)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("none" to "None", "halo" to "Halo", "crown" to "Crown", "star" to "Star", "bow" to "Bow").forEach { (id, label) ->
                    OutlinedButton(onClick = { customAccessory = id }) {
                        Text(if (customAccessory == id) "✓ $label" else label)
                    }
                }
            }
            Button(
                onClick = {
                    PetRegistry.saveCustomProfile(context, customName, customBase, customPersonality, customTint, customAccessory)
                    vm.setSelectedPetId("custom_familiar")
                    Toast.makeText(context, "Custom familiar saved and selected.", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Create and use familiar")
            }

            Text("Backup & Cloud Storage", style = MaterialTheme.typography.titleMedium)
            Text(
                "Manual export/import is available below. Optional automatic scheduled backups can write to a cloud-provider folder you choose; Android runs these periodically while connected.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { createBackup.launch("pocket-familiar-backup.json") }, modifier = Modifier.weight(1f)) {
                    Text("Save backup")
                }
                OutlinedButton(onClick = { importBackup.launch(arrayOf("application/json", "text/json")) }, modifier = Modifier.weight(1f)) {
                    Text("Restore backup")
                }
            }
            Text(
                if (autoSyncEnabled) "Automatic cloud backup is enabled. Android schedules folder sync while connected."
                else "Automatic sync is off. Choose a cloud-provider folder to enable scheduled backups.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { chooseSyncDestination.launch(null) },
                    modifier = Modifier.weight(1f),
                ) { Text(if (autoSyncEnabled) "Change sync file" else "Enable auto sync") }
                OutlinedButton(
                    onClick = {
                        PocketBackupSyncWorker.disable(context)
                        autoSyncEnabled = false
                        Toast.makeText(context, "Automatic backup disabled.", Toast.LENGTH_SHORT).show()
                    },
                    enabled = autoSyncEnabled,
                    modifier = Modifier.weight(1f),
                ) { Text("Disable sync") }
            }
        }
    }

    if (showFullJournal) {
        Dialog(
            onDismissRequest = { showFullJournal = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
        ) {
            Card(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Memory journal", style = MaterialTheme.typography.titleLarge)
                        OutlinedButton(onClick = { showFullJournal = false }) { Text("Close") }
                    }
                    Text(
                        "${allMemoryEntries.size} discoveries for ${settings.selectedPetId.replace('_', ' ')}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = journalSearch,
                        onValueChange = { journalSearch = it.take(60) },
                        label = { Text("Search title, category or description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        journalCategories.forEach { category ->
                            OutlinedButton(onClick = { journalCategory = category }) {
                                Text(if (journalCategory == category) "✓ $category" else category)
                            }
                        }
                    }
                    if (selectedMemoryEntries.isEmpty()) {
                        Text("No memories match this search.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        selectedMemoryEntries.forEach { entry ->
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text("${entry.category} · ${entry.title}", style = MaterialTheme.typography.titleSmall)
                                Text(entry.description, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    if (entry.discoveredAt > 0L) DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(entry.discoveredAt)) else "Date unavailable",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
