package com.mikazuki.pocketfamiliar.ui.screens

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mikazuki.pocketfamiliar.data.FamiliarGameplayRepository
import com.mikazuki.pocketfamiliar.data.FamiliarProgressRepository
import com.mikazuki.pocketfamiliar.data.PetSettingsRepository
import com.mikazuki.pocketfamiliar.model.BatteryState
import com.mikazuki.pocketfamiliar.model.FamiliarGift
import com.mikazuki.pocketfamiliar.model.FamiliarGiftCatalog
import com.mikazuki.pocketfamiliar.model.FamiliarProgress
import com.mikazuki.pocketfamiliar.model.FamiliarReward
import com.mikazuki.pocketfamiliar.model.FamiliarRewardEngine
import com.mikazuki.pocketfamiliar.model.FamiliarTheme
import com.mikazuki.pocketfamiliar.model.FamiliarThemeCatalog
import com.mikazuki.pocketfamiliar.model.PetRegistry
import com.mikazuki.pocketfamiliar.model.PetSettings
import com.mikazuki.pocketfamiliar.service.ACTION_DEBUG_STATE
import com.mikazuki.pocketfamiliar.service.EXTRA_DEBUG_STATE
import com.mikazuki.pocketfamiliar.service.PetOverlayService
import com.mikazuki.pocketfamiliar.util.BatteryMonitor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PetSettingsRepository(application)
    private val progressRepository = FamiliarProgressRepository(application)
    private val gameplayRepository = FamiliarGameplayRepository(application)
    private val batteryMonitor = BatteryMonitor(application)

    val settings: StateFlow<PetSettings> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PetSettings())

    val batteryState: StateFlow<BatteryState> = batteryMonitor.batteryState
    val giftCatalog: List<FamiliarGift> = FamiliarGiftCatalog.all
    val themeCatalog: List<FamiliarTheme> = FamiliarThemeCatalog.all

    private val _hasOverlayPermission = MutableStateFlow(checkOverlayPermission())
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _hasActivityPermission = MutableStateFlow(checkActivityPermission())
    val hasActivityPermission: StateFlow<Boolean> = _hasActivityPermission.asStateFlow()

    private val _progress = MutableStateFlow(progressRepository.load(PetSettings().selectedPetId))
    val progress: StateFlow<FamiliarProgress> = _progress.asStateFlow()

    private val _achievementCount = MutableStateFlow(0)
    val achievementCount: StateFlow<Int> = _achievementCount.asStateFlow()

    private val _giftMessage = MutableStateFlow<String?>(null)
    private val _updateCheckMessage = MutableStateFlow<String?>(null)
    val updateCheckMessage: StateFlow<String?> = _updateCheckMessage.asStateFlow()
    private val _latestReleaseUrl = MutableStateFlow<String?>(null)
    val latestReleaseUrl: StateFlow<String?> = _latestReleaseUrl.asStateFlow()
    val giftMessage: StateFlow<String?> = _giftMessage.asStateFlow()

    init {
        batteryMonitor.register()
        viewModelScope.launch {
            repository.settingsFlow.collect { value -> refreshProgress(value.selectedPetId) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        batteryMonitor.unregister()
    }

    fun refreshPermissionsAndProgress() {
        _hasOverlayPermission.value = checkOverlayPermission()
        _hasActivityPermission.value = checkActivityPermission()
        refreshProgress(settings.value.selectedPetId)
    }

    fun refreshOverlayPermission() = refreshPermissionsAndProgress()

    private fun checkOverlayPermission(): Boolean = Settings.canDrawOverlays(getApplication())

    private fun checkActivityPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            getApplication<Application>().checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED

    fun startPet(characterId: String? = null) = viewModelScope.launch {
        // Gallery Start must launch the card's character, not whichever profile
        // happened to be selected before opening the gallery.
        if (characterId != null) repository.setSelectedPetId(characterId)
        sendServiceIntent(Intent(getApplication(), PetOverlayService::class.java))
    }

    fun stopPet() {
        getApplication<Application>().stopService(Intent(getApplication(), PetOverlayService::class.java))
    }

    fun debugState(stateName: String) {
        val intent = Intent(getApplication(), PetOverlayService::class.java).apply {
            action = ACTION_DEBUG_STATE
            putExtra(EXTRA_DEBUG_STATE, stateName)
        }
        sendServiceIntent(intent)
    }

    private fun sendServiceIntent(intent: Intent) {
        val context = getApplication<Application>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
        else context.startService(intent)
    }

    fun redeemGift(gift: FamiliarGift) {
        val id = settings.value.selectedPetId
        val profile = PetRegistry.getById(id)
        val current = progressRepository.load(id)
        if (current.charms < gift.costCharms) {
            _giftMessage.value = "Need ${gift.costCharms - current.charms} more Charms for ${gift.displayName}."
            return
        }

        progressRepository.addReward(id, FamiliarReward(charms = -gift.costCharms))
        val reward = FamiliarRewardEngine.rewardForGift(gift, profile.preferences)
        _progress.value = progressRepository.addReward(id, reward)
        gameplayRepository.addGift(id)
        refreshProgress(id)
        _giftMessage.value = if (reward.preferenceBonusApplied) {
            "${profile.displayName} loves ${gift.displayName}! a favorite gift."
        } else {
            "${profile.displayName} enjoyed ${gift.displayName}."
        }
    }

    fun selectTheme(theme: FamiliarTheme) {
        if (!FamiliarThemeCatalog.isUnlocked(theme, _progress.value, _achievementCount.value)) return
        viewModelScope.launch { repository.setSelectedThemeId(theme.id) }
    }

    fun setDebugThemeEnabled(themeId: String, enabled: Boolean) = viewModelScope.launch {
        repository.setDebugThemeEnabled(themeId, enabled)
    }

    fun clearDebugThemes() = viewModelScope.launch { repository.clearDebugThemes() }
    fun clearGiftMessage() { _giftMessage.value = null }

    fun resetSettings() = viewModelScope.launch {
        repository.resetSettings()
        refreshPermissionsAndProgress()
    }

    fun checkForUpdates() = viewModelScope.launch {
        _updateCheckMessage.value = "Checking GitHub for updates…"
        _latestReleaseUrl.value = null
        val result = runCatching {
            withContext(Dispatchers.IO) {
                val connection = (URL("https://api.github.com/repos/saed7396-lgtm/Pocket/releases/latest").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                }
                try {
                    if (connection.responseCode !in 200..299) error("GitHub returned HTTP ${connection.responseCode}")
                    val payload = connection.inputStream.bufferedReader().use { it.readText() }
                    val release = JSONObject(payload)
                    val tag = release.optString("tag_name").removePrefix("v")
                    val url = release.optString("html_url")
                    require(tag.isNotBlank() && url.startsWith("https://github.com/")) { "Invalid release response" }
                    tag to url
                } finally {
                    connection.disconnect()
                }
            }
        }
        result.onSuccess { (latest, url) ->
            val current = getApplication<Application>().packageManager
                .getPackageInfo(getApplication<Application>().packageName, 0).versionName.orEmpty()
            _latestReleaseUrl.value = url
            _updateCheckMessage.value = if (compareVersions(latest, current) > 0) {
                "Update available: v$latest (installed: v$current)."
            } else {
                "You're up to date · v$current."
            }
        }.onFailure {
            _updateCheckMessage.value = "Couldn't check for updates. Check your connection and try again."
        }
    }

    private fun compareVersions(left: String, right: String): Int {
        val a = Regex("\\d+").findAll(left).mapNotNull { it.value.toIntOrNull() }.toList()
        val b = Regex("\\d+").findAll(right).mapNotNull { it.value.toIntOrNull() }.toList()
        for (index in 0 until maxOf(a.size, b.size)) {
            val comparison = (a.getOrElse(index) { 0 }).compareTo(b.getOrElse(index) { 0 })
            if (comparison != 0) return comparison
        }
        return 0
    }

    private fun refreshProgress(id: String) {
        _progress.value = progressRepository.load(id)
        _achievementCount.value = gameplayRepository.achievementIds(id).size
    }

    fun setPetSize(value: Float) = viewModelScope.launch { repository.setPetSize(value) }
    fun setMovementSpeed(value: Float) = viewModelScope.launch { repository.setMovementSpeed(value) }
    fun setAnimationSpeed(value: Float) = viewModelScope.launch { repository.setAnimationSpeed(value) }
    fun setSleepEnabled(value: Boolean) = viewModelScope.launch { repository.setSleepEnabled(value) }
    fun setAutoStartOnBoot(value: Boolean) = viewModelScope.launch { repository.setAutoStartOnBoot(value) }
    fun setHapticFeedbackEnabled(value: Boolean) = viewModelScope.launch { repository.setHapticFeedbackEnabled(value) }
    fun setSelectedPetId(id: String) = viewModelScope.launch { repository.setSelectedPetId(id) }
    fun setCleanMode(value: Boolean) = viewModelScope.launch { repository.setCleanMode(value) }
    fun setGyroscopeEnabled(value: Boolean) = viewModelScope.launch { repository.setGyroscopeEnabled(value) }
    fun setKeyboardClimbingLoopEnabled(value: Boolean) = viewModelScope.launch { repository.setKeyboardClimbingLoopEnabled(value) }
    fun setSurpriseVisitorsEnabled(value: Boolean) = viewModelScope.launch { repository.setSurpriseVisitorsEnabled(value) }
    fun setTopRestingEnabled(value: Boolean) = viewModelScope.launch { repository.setTopRestingEnabled(value) }
    fun setVisitorSizeMultiplier(value: Float) = viewModelScope.launch { repository.setVisitorSizeMultiplier(value) }
    fun setVisitorIntervalSeconds(value: Float) = viewModelScope.launch { repository.setVisitorIntervalSeconds(value) }
    fun setGalleryPlaybackSpeed(value: Float) = viewModelScope.launch { repository.setGalleryPlaybackSpeed(value) }
    fun setButtonScale(value: Float) = viewModelScope.launch { repository.setButtonScale(value) }
}
