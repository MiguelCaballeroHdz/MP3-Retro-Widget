package com.example.mp3retrowidget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.TextView

/**
 * Shown when a widget is dropped on the home screen (and from
 * Settings › Tus widgets). The skin is already fixed by the provider the user
 * picked, so this screen shows the exact artwork plus the photo and
 * notification options.
 */
open class WidgetConfigureActivity : Activity() {

    /** Skin configured by this activity. Overridden by every subclass. */
    protected open val skinId: Int = Skins.ORANGE

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    private lateinit var preview: ImageView
    private lateinit var photoStatus: TextView
    private lateinit var brightnessBar: SeekBar
    private lateinit var darkenBar: SeekBar
    private lateinit var brightnessValue: TextView
    private lateinit var darkenValue: TextView
    private lateinit var clearPhotoButton: Button
    private lateinit var notificationsStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The widget is only created if we return RESULT_OK with its id.
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setContentView(R.layout.activity_configure)

        val spec = Skins.of(skinId)

        preview = findViewById(R.id.imgSkinPreview)
        photoStatus = findViewById(R.id.txtPhotoStatus)
        brightnessBar = findViewById(R.id.sbBrightness)
        darkenBar = findViewById(R.id.sbDarken)
        brightnessValue = findViewById(R.id.txtBrightnessValue)
        darkenValue = findViewById(R.id.txtDarkenValue)
        clearPhotoButton = findViewById(R.id.btnClearPhoto)
        notificationsStatus = findViewById(R.id.txtNotificationStatus)
        val saveButton = findViewById<Button>(R.id.btnSave)

        findViewById<TextView>(R.id.txtSkinName).setText(spec.labelRes)
        preview.setImageResource(spec.bodyRes)

        saveButton.setOnClickListener { saveAndFinish() }
        findViewById<Button>(R.id.btnClose).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnOpenSettings).setOnClickListener {
            startActivity(Intent(this, MainActivity::class.java))
        }
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            saveButton.visibility = View.GONE
        }

        findViewById<Button>(R.id.btnPickPhoto).setOnClickListener {
            PhotoPicker.pick(this, spec.id)
        }
        clearPhotoButton.setOnClickListener {
            PhotoProcessor.delete(this)
            WidgetPrefs.setPhotoEnabled(this, false)
            MP3WidgetProvider.updateAllWidgets(this)
            refreshPhoto()
        }

        bindSlider(brightnessBar, brightnessValue, WidgetPrefs.photoBrightness(this)) {
            WidgetPrefs.setPhotoBrightness(this, it)
        }
        bindSlider(darkenBar, darkenValue, WidgetPrefs.photoDarken(this)) {
            WidgetPrefs.setPhotoDarken(this, it)
        }

        findViewById<Button>(R.id.btnNotifications).setOnClickListener {
            NotificationAccess.openSettings(this)
        }

        findViewById<Button>(R.id.btnWhyAccess).setOnClickListener {
            startActivity(Intent(this, NotificationOnboardingActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshPhoto()
        refreshNotifications()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (PhotoPicker.onActivityResult(this, requestCode, resultCode, data)) {
            refreshPhoto()
        }
    }

    private fun saveAndFinish() {
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetPrefs.setSkin(this, appWidgetId, skinId)
            MP3WidgetProvider.updateAllWidgets(this)
            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            )
        }
        finish()
    }

    private fun bindSlider(
        bar: SeekBar,
        value: TextView,
        initial: Int,
        write: (Int) -> Unit
    ) {
        bar.max = 100
        bar.progress = initial
        value.text = "$initial %"

        bar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) value.text = "$progress %"
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                write(seekBar?.progress ?: initial)
                PhotoProcessor.invalidate()
                MP3WidgetProvider.updateAllWidgets(this@WidgetConfigureActivity)
                refreshPhoto()
            }
        })
    }

    private fun refreshPhoto() {
        val hasSource = PhotoProcessor.hasSource(this)
        val enabled = WidgetPrefs.isPhotoEnabled(this)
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
}
