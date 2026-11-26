package com.example.mp3retrowidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.util.Locale

/**
 * Base class of the six widget skins.
 *
 * All interactions arrive as explicit broadcasts, so the receiver instance is
 * short lived and no state is kept here: the media data lives in
 * [MediaController], the per widget skin in [WidgetPrefs] and the photo on
 * disk. The only thing a subclass changes is [skinId].
 */
open class MP3WidgetProvider : AppWidgetProvider() {

    /** Skin drawn by this provider. Overridden by every subclass. */
    protected open val skinId: Int = Skins.ORANGE

    val spec: SkinSpec get() = Skins.of(skinId)

    companion object {
        const val ACTION_CENTER_TAP = "com.example.mp3retrowidget.ACTION_CENTER_TAP"
        const val ACTION_PLAY_PAUSE = "com.example.mp3retrowidget.ACTION_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.mp3retrowidget.ACTION_NEXT"
        const val ACTION_PREVIOUS = "com.example.mp3retrowidget.ACTION_PREVIOUS"
        const val ACTION_SHUFFLE = "com.example.mp3retrowidget.ACTION_SHUFFLE"
        const val ACTION_REFRESH = "com.example.mp3retrowidget.ACTION_REFRESH"

        /** Double tap window on the play key. */
        private const val DOUBLE_TAP_MS = 400L

        /** How long the pressed key stays highlighted. */
        private const val FLASH_MS = 180L

        private val handler = Handler(Looper.getMainLooper())
        private var pendingCentreTap: Runnable? = null
        private var lastCentreTap = 0L

        /**
         * Press highlight that survives the repaints triggered by the media
         * session callback (which arrives a few milliseconds after the tap and
         * would otherwise erase it).
         */
        private var flashWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        private var flashAction: String? = null
        private var flashUntil = 0L

        /** Repaints every instance of every skin. */
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            for (spec in Skins.ALL) {
                val ids = try {
                    manager.getAppWidgetIds(ComponentName(context, spec.provider))
                } catch (e: Exception) {
                    IntArray(0)
                }
                for (id in ids) {
                    render(context, manager, id, spec)
                }
            }
        }

        private fun render(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int,
            spec: SkinSpec,
            flashAction: String? = null
        ) {
            val controller = MediaController.getInstance(context)
            val options = manager.getAppWidgetOptions(appWidgetId)
            val scale = fitScale(context, spec, options)
            val widthDp = (spec.baseWidthDp * scale).toInt().coerceIn(120, 900)
            val highlight = flashAction ?: activeFlashFor(appWidgetId)
            val views = if (spec.id == Skins.ORANGE) {
                buildOrange(context, appWidgetId, controller, widthDp, scale, highlight)
            } else {
                buildArtwork(context, appWidgetId, spec, controller, widthDp, scale, highlight)
            }
            manager.updateAppWidget(appWidgetId, views)
        }

        /** Flash still in progress for this widget, if any. */
        private fun activeFlashFor(appWidgetId: Int): String? {
            if (appWidgetId != flashWidgetId) return null
            if (SystemClock.elapsedRealtime() > flashUntil) return null
            return flashAction
        }

        /**
         * Repaints one widget with the pressed key highlighted, then repaints it
         * normally again once [FLASH_MS] has elapsed.
         */
        private fun flashWidget(
            context: Context,
            appWidgetId: Int,
            spec: SkinSpec,
            action: String
        ) {
            // The broadcast context is dead after onReceive returns, and the
            // highlight is cleared a moment later.
            val app = context.applicationContext
            val manager = AppWidgetManager.getInstance(app) ?: return
            flashWidgetId = appWidgetId
            flashAction = action
            flashUntil = SystemClock.elapsedRealtime() + FLASH_MS
            render(app, manager, appWidgetId, spec, action)
            handler.postDelayed({
                if (SystemClock.elapsedRealtime() >= flashUntil) {
                    flashWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                    flashAction = null
                    render(app, manager, appWidgetId, spec, null)
                }
            }, FLASH_MS + 10L)
        }

        /**
         * Same RemoteViews the launcher receives, built without an
         * AppWidgetManager: used by the hidden preview screen to render the six
         * skins exactly as they will look.
         */
        internal fun previewViews(
            context: Context,
            spec: SkinSpec,
            appWidgetId: Int,
            widthDp: Int
        ): RemoteViews {
            val controller = MediaController.getInstance(context)
            return if (spec.id == Skins.ORANGE) {
                buildOrange(context, appWidgetId, controller, widthDp)
            } else {
                buildArtwork(context, appWidgetId, spec, controller, widthDp)
            }
        }

        /**
         * ORANGE skin. Its layout carries the exact photo artwork of the
         * device plus the LCD contents of that first design.
         */
        private fun buildOrange(
            context: Context,
            appWidgetId: Int,
            controller: MediaController,
            widthDp: Int,
            scale: Float = 1f,
            flashAction: String? = null
        ): RemoteViews {
            val spec = Skins.of(Skins.ORANGE)
            val views = RemoteViews(context.packageName, spec.layout)

            val photo = if (WidgetPrefs.isPhotoEnabled(context)) {
                PhotoProcessor.render(context, spec, widthDp)
            } else {
                null
            }
            if (photo != null) {
                views.setImageViewBitmap(R.id.orange_photo, photo)
                views.setViewVisibility(R.id.orange_photo, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.orange_photo, View.GONE)
            }

            val title = controller.title
            val playing = controller.isPlaying
            val hint = controller.transientHint
            val hasTrack = !title.isNullOrEmpty()

            views.setTextViewText(
                R.id.orange_title,
                when {
                    hint != null -> hint
                    hasTrack -> title
                    else -> context.getString(R.string.lcd_no_disc)
                }
            )
            views.setInt(
                R.id.orange_note,
                "setImageAlpha",
                when {
                    hasTrack && playing -> 255
                    hasTrack -> 165
                    else -> 120
                }
            )

            val duration = controller.durationMs
            val position = controller.positionMs
            val progress = if (duration > 0L) {
                (position * 1000L / duration).toInt().coerceIn(0, 1000)
            } else {
                0
            }
            views.setProgressBar(R.id.orange_progress, 1000, progress, false)

            if (hasTrack) {
                views.setViewVisibility(R.id.orange_chrono, View.VISIBLE)
                views.setViewVisibility(R.id.orange_total, View.VISIBLE)
                views.setChronometer(
                    R.id.orange_chrono,
                    SystemClock.elapsedRealtime() - position,
                    "%s",
                    playing
                )
                views.setTextViewText(
                    R.id.orange_total,
                    if (duration > 0L) formatTime(duration) else "--:--"
                )
            } else {
                views.setViewVisibility(R.id.orange_chrono, View.GONE)
                views.setViewVisibility(R.id.orange_total, View.GONE)
            }

            views.setOnClickPendingIntent(
                R.id.orange_play,
                broadcast(context, appWidgetId, spec, ACTION_CENTER_TAP, 1)
            )
            views.setOnClickPendingIntent(
                R.id.orange_prev,
                broadcast(context, appWidgetId, spec, ACTION_PREVIOUS, 2)
            )
            views.setOnClickPendingIntent(
                R.id.orange_next,
                broadcast(context, appWidgetId, spec, ACTION_NEXT, 3)
            )

            views.setOnClickPendingIntent(R.id.orange_lcd, openMusic(context, appWidgetId))

            // The glass always stays lit: an empty session says INSERT MUSIC.
            bindFlash(views, spec, flashAction)

            // Uniform scale around the device centre: the launcher may give a
            // larger cell than the artwork's 1x size, and everything (art, LCD
            // text and key hitboxes) has to grow together.
            scaleDevice(views, R.id.orange_device, scale)

            return views
        }

        /**
         * All the horizontal skins share the same layout skeleton: the exact
         * artwork, an optional masked photo, up to two LCD text blocks and
         * invisible key hitboxes. Only the positions and the colours differ,
         * and those live in the layout files.
         */
        private fun buildArtwork(
            context: Context,
            appWidgetId: Int,
            spec: SkinSpec,
            controller: MediaController,
            widthDp: Int,
            scale: Float = 1f,
            flashAction: String? = null
        ): RemoteViews {
            val views = RemoteViews(context.packageName, spec.layout)

            val photo = if (WidgetPrefs.isPhotoEnabled(context)) {
                PhotoProcessor.render(context, spec, widthDp)
            } else {
                null
            }
            if (photo != null) {
                views.setImageViewBitmap(R.id.photo, photo)
                views.setViewVisibility(R.id.photo, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.photo, View.GONE)
            }

            bindLcd(
                views, context, controller,
                R.id.txt_artist, R.id.txt_title, R.id.chrono, R.id.txt_total
            )
            if (spec.hasSecondLcd) {
                bindLcd(
                    views, context, controller,
                    R.id.b_txt_artist, R.id.b_txt_title,
                    R.id.b_chrono, R.id.b_txt_total
                )
            }

            // The glass stays lit whether or not something is playing.
            bindFlash(views, spec, flashAction)

            views.setOnClickPendingIntent(
                R.id.btn_play,
                broadcast(context, appWidgetId, spec, ACTION_CENTER_TAP, 1)
            )
            views.setOnClickPendingIntent(
                R.id.btn_prev,
                broadcast(context, appWidgetId, spec, ACTION_PREVIOUS, 2)
            )
            views.setOnClickPendingIntent(
                R.id.btn_next,
                broadcast(context, appWidgetId, spec, ACTION_NEXT, 3)
            )
            if (spec.hasShuffle) {
                views.setOnClickPendingIntent(
                    R.id.btn_shuffle,
                    broadcast(context, appWidgetId, spec, ACTION_SHUFFLE, 5)
                )
            }

            // Tapping the screen opens the music app that owns the session.
            val openMusic = openMusic(context, appWidgetId)
            views.setOnClickPendingIntent(R.id.lcd1, openMusic)
            if (spec.hasSecondLcd) {
                views.setOnClickPendingIntent(R.id.b_lcd2, openMusic)
            }

            // See buildOrange: one scale factor for the whole device.
            scaleDevice(views, R.id.device, scale)

            return views
        }

        /** Writes the three LCD lines of one display. */
        private fun bindLcd(
            views: RemoteViews,
            context: Context,
            controller: MediaController,
            artistId: Int,
            titleId: Int,
            chronoId: Int,
            totalId: Int
        ) {
            val title = controller.title
            val playing = controller.isPlaying
            val hint = controller.transientHint
            val hasTrack = !title.isNullOrEmpty()

            val main = when {
                hint != null -> hint
                hasTrack -> title
                else -> context.getString(R.string.lcd_no_disc)
            }
            val secondary = if (hasTrack) {
                controller.artist?.takeIf { it.isNotBlank() }
                    ?: context.getString(R.string.lcd_mp3_retro)
            } else {
                ""
            }

            views.setTextViewText(artistId, secondary)
            views.setTextViewText(titleId, main)

            val duration = controller.durationMs
            val position = controller.positionMs

            if (hasTrack) {
                views.setViewVisibility(chronoId, View.VISIBLE)
                views.setViewVisibility(totalId, View.VISIBLE)
                views.setChronometer(
                    chronoId,
                    SystemClock.elapsedRealtime() - position,
                    "%s",
                    playing
                )
                views.setTextViewText(
                    totalId,
                    "/ " + if (duration > 0L) formatTime(duration) else "--:--"
                )
            } else {
                views.setViewVisibility(chronoId, View.GONE)
                views.setViewVisibility(totalId, View.GONE)
            }
        }

        /** Highlights the key that was just pressed, if any. */
        private fun bindFlash(views: RemoteViews, spec: SkinSpec, action: String?) {
            views.setViewVisibility(
                R.id.flash_prev,
                if (action == ACTION_PREVIOUS) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.flash_play,
                if (action == ACTION_CENTER_TAP || action == ACTION_PLAY_PAUSE) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
            )
            views.setViewVisibility(
                R.id.flash_next,
                if (action == ACTION_NEXT) View.VISIBLE else View.GONE
            )
            // The ORANGE and DIGITAL skins have no shuffle key.
            if (spec.hasShuffle) {
                views.setViewVisibility(
                    R.id.flash_shuffle,
                    if (action == ACTION_SHUFFLE) View.VISIBLE else View.GONE
                )
            }
        }

        /**
         * Largest uniform scale that keeps the whole device inside the cell the
         * launcher gave us. Widgets are resizable, so this changes as the user
         * drags the handles; it never distorts the artwork.
         *
         * The options bundle stores both orientations at once. In portrait the
         * current size is min width × max height; in landscape it is the reverse.
         * Using min height here made every horizontal skin scale down to its
         * landscape height and sit tiny in the cell.
         */
        private fun fitScale(context: Context, spec: SkinSpec, options: Bundle): Float {
            val portrait = context.resources.configuration.orientation !=
                Configuration.ORIENTATION_LANDSCAPE
            val width = options.getInt(
                if (portrait) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH
                else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,
                0
            )
            val height = options.getInt(
                if (portrait) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT
                else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,
                0
            )
            val safeWidth = if (width > 0) {
                width
            } else {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            }
            val safeHeight = if (height > 0) {
                height
            } else {
                options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            }
            if (safeWidth <= 0 || safeHeight <= 0) return 1f
            val byWidth = safeWidth / spec.baseWidthDp
            val byHeight = safeHeight / spec.baseHeightDp
            return minOf(byWidth, byHeight).coerceIn(0.6f, 3f)
        }

        /**
         * RemoteViews.setFloat exists only from API 31. Calling it earlier
         * crashes the update and the launcher keeps a blank widget.
         */
        private fun scaleDevice(views: RemoteViews, viewId: Int, scale: Float) {
            if (scale == 1f || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
            views.setFloat(viewId, "setScaleX", scale)
            views.setFloat(viewId, "setScaleY", scale)
        }

        private fun openMusic(context: Context, appWidgetId: Int): PendingIntent {
            return PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 4,
                Intent(context, OpenMusicActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun formatTime(ms: Long): String {
            val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0L) {
                String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%d:%02d", minutes, seconds)
            }
        }

        /**
         * Play key: single tap = play/pause after a short delay, so a second
         * tap inside the window can be understood as "shuffle".
         */
        private fun handleCentreTap(context: Context) {
            val app = context.applicationContext
            val now = SystemClock.elapsedRealtime()
            val pending = pendingCentreTap

            if (pending != null && now - lastCentreTap <= DOUBLE_TAP_MS) {
                handler.removeCallbacks(pending)
                pendingCentreTap = null
                lastCentreTap = 0L
                MediaController.getInstance(app).toggleShuffle()
                updateAllWidgets(app)
                return
            }

            lastCentreTap = now
            val runnable = Runnable {
                pendingCentreTap = null
                MediaController.getInstance(app).playPause()
                updateAllWidgets(app)
            }
            pendingCentreTap = runnable
            handler.postDelayed(runnable, DOUBLE_TAP_MS)
        }

        private fun broadcast(
            context: Context,
            appWidgetId: Int,
            spec: SkinSpec,
            action: String,
            slot: Int
        ): PendingIntent {
            val intent = Intent(context, spec.provider)
                .setAction(action)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            return PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + slot,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        MediaController.getInstance(context).refresh()
        val spec = Skins.of(skinId)
        for (appWidgetId in appWidgetIds) {
            WidgetPrefs.setSkin(context, appWidgetId, skinId)
            render(context, appWidgetManager, appWidgetId, spec)
        }
        super.onUpdate(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        render(context, appWidgetManager, appWidgetId, Skins.of(skinId))
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        val action = intent.action
        val isKeyPress = action == ACTION_CENTER_TAP ||
            action == ACTION_PLAY_PAUSE ||
            action == ACTION_NEXT ||
            action == ACTION_PREVIOUS ||
            action == ACTION_SHUFFLE
        if (isKeyPress) Haptics.tap(context)

        val controller = MediaController.getInstance(context)
        controller.refresh()
        when (action) {
            ACTION_CENTER_TAP -> {
                handleCentreTap(context)
                flash(context, intent, ACTION_CENTER_TAP)
            }

            ACTION_PLAY_PAUSE -> {
                controller.playPause()
                updateAllWidgets(context)
                flash(context, intent, ACTION_PLAY_PAUSE)
            }

            ACTION_NEXT -> {
                controller.next()
                updateAllWidgets(context)
                flash(context, intent, ACTION_NEXT)
            }

            ACTION_PREVIOUS -> {
                controller.previous()
                updateAllWidgets(context)
                flash(context, intent, ACTION_PREVIOUS)
            }

            ACTION_SHUFFLE -> {
                controller.toggleShuffle()
                updateAllWidgets(context)
                flash(context, intent, ACTION_SHUFFLE)
            }

            // Repaint after an app update or when asked with adb
            Intent.ACTION_MY_PACKAGE_REPLACED, ACTION_REFRESH -> updateAllWidgets(context)
        }
    }

    /** Repaints only the widget that was tapped, with its key highlighted. */
    private fun flash(context: Context, intent: Intent, action: String) {
        val id = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        flashWidget(context, id, Skins.of(skinId), action)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            WidgetPrefs.removeSkin(context, appWidgetId)
        }
        super.onDeleted(context, appWidgetIds)
    }
}
