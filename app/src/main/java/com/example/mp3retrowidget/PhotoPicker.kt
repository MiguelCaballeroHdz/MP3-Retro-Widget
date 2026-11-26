package com.example.mp3retrowidget

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

/** Small helper shared by the settings screen and the skin picker. */
object PhotoPicker {

    const val REQUEST_PICK = 701
    const val REQUEST_CROP = 702

    /** Skin whose crop frame is used; set by [pick]. */
    private var pendingSkin = Skins.ORANGE

    fun pick(activity: Activity, skinId: Int = Skins.ORANGE) {
        pendingSkin = skinId
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "image/*"
            addCategory(Intent.CATEGORY_OPENABLE)
        }
        activity.startActivityForResult(
            Intent.createChooser(intent, activity.getString(R.string.photo_pick)),
            REQUEST_PICK
        )
    }

    /**
     * Call from onActivityResult. Returns true when the result belonged to the
     * photo flow (so the caller knows it has to refresh).
     */
    fun onActivityResult(
        activity: Activity,
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ): Boolean {
        when (requestCode) {
            REQUEST_PICK -> {
                if (resultCode == Activity.RESULT_OK) {
                    // Some ROMs (MIUI) hand the picture over through clipData
                    // and leave Intent.getData() null.
                    val uri = data?.data
                        ?: data?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
                    if (uri != null) {
                        copyThenCrop(activity, uri)
                    }
                }
                return true
            }

            REQUEST_CROP -> return true
        }
        return false
    }

    /**
     * The picker grant is only valid while we hold it, so the stream is copied
     * to our own cache before the crop screen opens: that also makes MIUI's
     * content provider work reliably.
     */
    private fun copyThenCrop(activity: Activity, uri: Uri) {
        val target = File(activity.cacheDir, "photo_pick_tmp")
        Thread {
            val copied = try {
                activity.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(target).use { output -> input.copyTo(output) }
                }
                target.length() > 0
            } catch (e: Exception) {
                false
            }
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                if (!copied) {
                    Toast.makeText(activity, R.string.photo_pick_error, Toast.LENGTH_SHORT).show()
                    return@runOnUiThread
                }
                activity.startActivityForResult(
                    Intent(activity, CropActivity::class.java)
                        .putExtra(CropActivity.EXTRA_PATH, target.absolutePath)
                        .putExtra(CropActivity.EXTRA_SKIN, pendingSkin),
                    REQUEST_CROP
                )
            }
        }.start()
    }
}
