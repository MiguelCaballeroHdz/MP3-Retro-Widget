package com.example.mp3retrowidget

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

/**
 * Settings screen: per-widget skin, photo personalisation (crop, brightness,
 * darken), notification access and the "hide from drawer" switch.
 */
class MainActivity : Activity() {

    private lateinit var widgetList: LinearLayout
    private lateinit var photoPreview: ImageView
    private lateinit var photoStatus: TextView
    private lateinit var clearPhotoButton: Button
    private lateinit var brightnessBar: SeekBar
    private lateinit var darkenBar: SeekBar
    private lateinit var brightnessValue: TextView
    private lateinit var darkenValue: TextView
    private lateinit var notificationsStatus: TextView
    private lateinit var hideSwitch: Switch
    private lateinit var hideStatus: TextView

    private var bindingHide = false
    private var previewBitmap: Bitmap? = null

    private val skinNames: IntArray = Skins.ALL.map { it.labelRes }.toIntArray()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        widgetList = findViewById(R.id.widgetList)
        photoPreview = findViewById(R.id.imgPhotoPreview)
        photoStatus = findViewById(R.id.txtPhotoStatus)
        clearPhotoButton = findViewById(R.id.btnClearPhoto)
        brightnessBar = findViewById(R.id.sbBrightness)
        darkenBar = findViewById(R.id.sbDarken)
        brightnessValue = findViewById(R.id.txtBrightnessValue)
        darkenValue = findViewById(R.id.txtDarkenValue)
        notificationsStatus = findViewById(R.id.txtNotificationStatus)
        hideSwitch = findViewById(R.id.switchHide)
        hideStatus = findViewById(R.id.txtHideStatus)

        findViewById<Button>(R.id.btnPickPhoto).setOnClickListener {
            PhotoPicker.pick(this, currentSkinForPhoto())
        }

        findViewById<Button>(R.id.btnAddWidget).setOnClickListener {
            addWidget()
        }

        clearPhotoButton.setOnClickListener {
            PhotoProcessor.delete(this)
            WidgetPrefs.setPhotoEnabled(this, false)
            MP3WidgetProvider.updateAllWidgets(this)
            refreshPhoto()
        }

        bindSlider(brightnessBar, brightnessValue) {
            WidgetPrefs.setPhotoBrightness(this, it)
        }
        bindSlider(darkenBar, darkenValue) {
            WidgetPrefs.setPhotoDarken(this, it)
        }

        findViewById<Button>(R.id.btnNotifications).setOnClickListener {
            NotificationAccess.openSettings(this)
        }

        findViewById<Button>(R.id.btnWhyAccess).setOnClickListener {
            startActivity(Intent(this, NotificationOnboardingActivity::class.java))
        }

        hideSwitch.setOnCheckedChangeListener { _, checked ->
            if (bindingHide) return@setOnCheckedChangeListener
            if (checked && !LauncherVisibility.isHidden(this)) {
                confirmHide()
            } else {
                LauncherVisibility.setHidden(this, checked)
                refreshHide()
            }
        }

        // First launch: explain the notification access before anything else.
        if (!WidgetPrefs.isOnboardingDone(this) && !NotificationAccess.isGranted(this)) {
            startActivity(Intent(this, NotificationOnboardingActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        MediaController.getInstance(this).refresh()
        refreshWidgets()
        refreshPhoto()
        refreshNotifications()
        refreshHide()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (PhotoPicker.onActivityResult(this, requestCode, resultCode, data)) {
            refreshPhoto()
        }
    }

    // ------------------------------------------------------------------ sliders

    private fun bindSlider(bar: SeekBar, value: TextView, write: (Int) -> Unit) {
        bar.max = 100
        bar.progress = if (bar === brightnessBar) {
            WidgetPrefs.photoBrightness(this)
        } else {
            WidgetPrefs.photoDarken(this)
        }
        value.text = "${bar.progress} %"

        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) value.text = "$progress %"
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                write(seekBar?.progress ?: 0)
                PhotoProcessor.invalidate()
                MP3WidgetProvider.updateAllWidgets(this@MainActivity)
                refreshPhoto()
            }
        })
    }

    // ------------------------------------------------------------------ widgets

    private fun refreshWidgets() {
        widgetList.removeAllViews()

        val manager = AppWidgetManager.getInstance(this)
        var any = false

        for (spec in Skins.ALL) {
            val ids = try {
                manager?.getAppWidgetIds(ComponentName(this, spec.provider)) ?: IntArray(0)
            } catch (e: Exception) {
                IntArray(0)
            }
            for (id in ids) {
                any = true
                widgetList.addView(buildRow(id, spec))
            }
        }

        if (!any) {
            val empty = TextView(this).apply {
                text = getString(R.string.widget_list_empty)
                setTextColor(0xFF8C919B.toInt())
                textSize = 12.5f
                setLineSpacing(dp(2f).toFloat(), 1f)
                setPadding(0, dp(4f), 0, dp(4f))
            }
            widgetList.addView(empty)
        }
    }

    private fun buildRow(appWidgetId: Int, spec: SkinSpec): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6f), 0, dp(6f))
        }

        val label = TextView(this).apply {
            text = getString(
                R.string.widget_row_name,
                appWidgetId,
                getString(skinNames.getOrElse(spec.id) { R.string.widget_orange })
            )
            setTextColor(0xFFE6E6E6.toInt())
            textSize = 13f
        }
        row.addView(label, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val edit = Button(this).apply {
            text = getString(R.string.widget_row_edit)
            textSize = 12f
            setOnClickListener { openConfigure(appWidgetId, spec) }
        }
        row.addView(edit)
        return row
    }

    private fun openConfigure(appWidgetId: Int, spec: SkinSpec) {
        startActivity(
            Intent(this, spec.configure)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        )
    }

    /** Skin of the first widget on the home screen, used for the crop frame. */
    private fun currentSkinForPhoto(): Int {
        val manager = AppWidgetManager.getInstance(this) ?: return Skins.ORANGE
        for (spec in Skins.ALL) {
            val ids = try {
                manager.getAppWidgetIds(ComponentName(this, spec.provider))
            } catch (e: Exception) {
                IntArray(0)
            }
            if (ids.isNotEmpty()) return spec.id
        }
        return Skins.ORANGE
    }

    /** Lets the user pick which of the six skins to pin (Android 8+). */
    private fun addWidget() {
        val manager = AppWidgetManager.getInstance(this)
        if (manager == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            Toast.makeText(this, R.string.add_widget_manual, Toast.LENGTH_LONG).show()
            return
        }

        val names = Skins.ALL.map { getString(it.labelRes) }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.add_widget)
            .setItems(names) { _, which ->
                val spec = Skins.ALL.getOrNull(which) ?: return@setItems
                val provider = ComponentName(this, spec.provider)
                val requested = try {
                    manager.isRequestPinAppWidgetSupported &&
                        manager.requestPinAppWidget(provider, null, null)
                } catch (e: Exception) {
                    false
                }
                if (!requested) {
                    Toast.makeText(this, R.string.add_widget_unsupported, Toast.LENGTH_LONG).show()
                }
            }
            .show()
    }

    // -------------------------------------------------------------------- photo

    private fun refreshPhoto() {
        val hasSource = PhotoProcessor.hasSource(this)
        val enabled = WidgetPrefs.isPhotoEnabled(this)

        val previousPreview = previewBitmap
        if (hasSource) {
            val bitmap = PhotoProcessor.preview(this, 320)
            previewBitmap = bitmap
            photoPreview.setImageBitmap(bitmap)
            photoPreview.setBackgroundColor(0xFF1B1B20.toInt())
        } else {
            previewBitmap = null
            photoPreview.setImageDrawable(null)
            photoPreview.setBackgroundColor(0xFF1B1B20.toInt())
        }
        if (previousPreview != null && previousPreview !== previewBitmap && !previousPreview.isRecycled) {
            previousPreview.recycle()
        }

        photoStatus.setText(
            if (hasSource && enabled) R.string.photo_active else R.string.photo_none
        )
        photoStatus.setTextColor(
            if (hasSource && enabled) 0xFF8FDDA0.toInt() else 0xFFB9BCC4.toInt()
        )
        clearPhotoButton.isEnabled = hasSource

        brightnessBar.progress = WidgetPrefs.photoBrightness(this)
        darkenBar.progress = WidgetPrefs.photoDarken(this)
        brightnessValue.text = "${brightnessBar.progress} %"
        darkenValue.text = "${darkenBar.progress} %"
    }

    // ------------------------------------------------------------ notifications

    private fun refreshNotifications() {
        val enabled = NotificationAccess.isGranted(this)

        notificationsStatus.setText(
            if (enabled) R.string.notifications_granted else R.string.notifications_missing
        )
        notificationsStatus.setTextColor(
            if (enabled) 0xFF8FDDA0.toInt() else 0xFFFFCC80.toInt()
        )
        findViewById<Button>(R.id.btnNotifications).setText(
            if (enabled) R.string.notification_access_open
            else R.string.notification_access_open_missing
        )
    }

    // --------------------------------------------------------------------- hide

    private fun confirmHide() {
        AlertDialog.Builder(this)
            .setTitle(R.string.hide_title)
            .setMessage(R.string.hide_warning)
            .setPositiveButton(R.string.hide_confirm) { _, _ ->
                LauncherVisibility.setHidden(this, true)
                refreshHide()
            }
            .setNegativeButton(R.string.hide_cancel) { _, _ -> refreshHide() }
            .setOnCancelListener { refreshHide() }
            .show()
    }

    private fun refreshHide() {
        val hidden = LauncherVisibility.isHidden(this)
        bindingHide = true
        hideSwitch.isChecked = hidden
        bindingHide = false
        hideStatus.setText(if (hidden) R.string.hide_on else R.string.hide_off)
        hideStatus.setTextColor(
            if (hidden) 0xFFFFB74D.toInt() else 0xFF8C919B.toInt()
        )
    }

    override fun onDestroy() {
        photoPreview.setImageDrawable(null)
        previewBitmap?.takeIf { !it.isRecycled }?.recycle()
        previewBitmap = null
        super.onDestroy()
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()
}
