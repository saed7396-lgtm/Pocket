package com.mikazuki.pocketfamiliar

import android.app.AlertDialog
import android.content.Context
import android.os.Bundle
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.mikazuki.pocketfamiliar.ui.screens.HomeScreen
import com.mikazuki.pocketfamiliar.ui.theme.PocketFamiliarTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Show any crash that was recorded during the previous session.
        // This lets the user report the exact error without needing Logcat.
        showSavedCrashIfAny()

        // Let Android render the current system wallpaper behind this translucent activity.
        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
        window.decorView.setBackgroundColor(AndroidColor.TRANSPARENT)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER or
                WindowManager.LayoutParams.FLAG_DIM_BEHIND,
        )
        window.setDimAmount(0.08f)
        applyWallpaperBlur()

        enableEdgeToEdge()

        setContent {
            PocketFamiliarTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeContentPadding(),
                ) {
                    HomeScreen()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applyWallpaperBlur()
    }

    private fun applyWallpaperBlur() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Android applies this blur to the wallpaper/window content behind this activity.
            // If cross-window blur is disabled by the system, the translucent wallpaper still shows.
            window.setBackgroundBlurRadius((68f * resources.displayMetrics.density).toInt())
        }
    }

    private fun showSavedCrashIfAny() {
        val prefs = getSharedPreferences(PocketFamiliarApplication.CRASH_PREFS, Context.MODE_PRIVATE)
        val crash = prefs.getString(PocketFamiliarApplication.KEY_LAST_CRASH, null) ?: return
        prefs.edit().remove(PocketFamiliarApplication.KEY_LAST_CRASH).apply()

        AlertDialog.Builder(this)
            .setTitle("Crash report")
            .setMessage(crash)
            .setPositiveButton("OK") { d, _ -> d.dismiss() }
            .show()
    }
}
