package com.mikazuki.pocketfamiliar.service

import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.mikazuki.pocketfamiliar.MainActivity
import com.mikazuki.pocketfamiliar.R

/** Quick Settings control for starting and stopping the floating familiar. */
class PocketFamiliarTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        syncTile()
    }

    override fun onClick() {
        super.onClick()
        if (!Settings.canDrawOverlays(this)) {
            startActivityAndCollapse(
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            return
        }

        val serviceIntent = Intent(this, PetOverlayService::class.java).apply {
            action = ACTION_TOGGLE_CHARACTER
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }

    private fun syncTile() {
        val running = PetOverlayService.characterRunning
        qsTile?.apply {
            icon = Icon.createWithResource(this@PocketFamiliarTileService, R.drawable.ic_notification)
            label = getString(R.string.quick_settings_tile_label)
            state = if (running) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = getString(
                    if (running) R.string.quick_settings_tile_active
                    else R.string.quick_settings_tile_inactive
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    stateDescription = subtitle
                }
            }
            contentDescription = getString(
                if (running) R.string.quick_settings_tile_active
                else R.string.quick_settings_tile_inactive
            )
            updateTile()
        }
    }

    companion object {
        fun requestTileUpdate(context: android.content.Context) {
            requestListeningState(
                context,
                ComponentName(context, PocketFamiliarTileService::class.java)
            )
        }
    }
}
