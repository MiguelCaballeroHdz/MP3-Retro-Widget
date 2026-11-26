package com.example.mp3retrowidget

import android.app.Activity
import android.content.Intent
import android.os.Bundle

/**
 * Invisible activity used by the widget to open Spotify / YouTube Music.
 *
 * A widget cannot start an activity directly from a broadcast on Android 10+
 * (background activity start restriction), but a PendingIntent.getActivity sent
 * by the launcher can. This trampoline finishes immediately.
 */
class OpenMusicActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val controller = MediaController.getInstance(this)
        controller.refresh()

        var launched = false
        val mediaPackage = controller.packageName
            ?: WidgetPrefs.lastMediaPackage(this)
        if (mediaPackage == null) {
            finish()
            return
        }

        // 1) Its normal launcher entry, i.e. what tapping the app icon does
        //    (visible thanks to <queries>).
        val launchIntent = packageManager.getLaunchIntentForPackage(mediaPackage)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                startActivity(launchIntent)
                launched = true
            } catch (e: Exception) {
                android.util.Log.w("MP3OpenMusic", "start failed", e)
            }
        }

        // 2) Ask the system for the music entry point of that exact package.
        //    setPackage() works even without package visibility.
        if (!launched) {
            val musicIntent = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_APP_MUSIC)
                .setPackage(mediaPackage)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                startActivity(musicIntent)
            } catch (e: Exception) {
                // The app has no music entry point: nothing to open.
            }
        }

        finish()
    }
}
