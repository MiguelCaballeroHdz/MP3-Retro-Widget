package com.example.mp3retrowidget

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings

/**
 * Notification access is how Android exposes the active media session to a
 * widget: without it we cannot read the current song, and the LCD can only say
 * "no music". It is never used to read the content of ordinary notifications.
 */
object NotificationAccess {

    /** True when the user has enabled our listener in the system settings. */
    fun isGranted(context: Context): Boolean = try {
        Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        )
            ?.split(':')
            ?.mapNotNull { ComponentName.unflattenFromString(it) }
            ?.any { it.packageName == context.packageName } == true
    } catch (e: Exception) {
        false
    }

    /**
     * Opens the system list where the user flips our switch. Some ROMs expose a
     * different screen, so the second intent is the documented constant name.
     */
    fun openSettings(context: Context) {
        val intents = listOf(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
            Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
        )
        for (intent in intents) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: Exception) {
                // Try the next one.
            }
        }
    }
}
