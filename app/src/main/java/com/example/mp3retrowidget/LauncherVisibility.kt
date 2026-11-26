package com.example.mp3retrowidget

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The launcher entry is an activity-alias, so it can be disabled without
 * touching MainActivity: the app keeps working and stays reachable through the
 * widget's "Ajustes" entry or Settings > Apps, but disappears from the drawer.
 */
object LauncherVisibility {

    /** Derives the alias from the real class package, so renaming the namespace
     *  (or changing the applicationId) cannot silently break the toggle. */
    private val ALIAS: String = MainActivity::class.java.name
        .replace(".MainActivity", ".LauncherAlias")

    fun setHidden(context: Context, hidden: Boolean) {
        val manager = context.packageManager
        val component = ComponentName(context.packageName, ALIAS)
        val newState = if (hidden) {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        } else {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED
        }
        try {
            manager.setComponentEnabledSetting(
                component,
                newState,
                PackageManager.DONT_KILL_APP
            )
            WidgetPrefs.setLauncherHidden(context, hidden)
        } catch (e: Exception) {
            // Nothing sensible to do; the switch will snap back on resume.
        }
    }

    /**
     * Reads the alias itself. The saved preference can lie after a data clear
     * or a restore, and then the switch would not match the drawer.
     */
    fun isHidden(context: Context): Boolean {
        val state = context.packageManager.getComponentEnabledSetting(
            ComponentName(context.packageName, ALIAS)
        )
        return state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
            state == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER
    }
}
