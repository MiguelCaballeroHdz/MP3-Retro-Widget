package com.example.mp3retrowidget

import android.app.Activity
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Hidden preview screen used only to check the six skins on a device
 * (open with `adb shell am start`).
 *
 * It asks the provider for the very same [android.widget.RemoteViews] the
 * launcher receives and inflates them with RemoteViews.apply(), at the exact
 * cell size the launcher reserves. No AppWidgetHost / bind permission needed.
 */
class WidgetPreviewActivity : Activity() {

    companion object {
        // Real usable sizes HyperOS grants on this device (measured from the
        // launcher: 4x1 347x95 -> 331x79, 4x2 347x190 -> 331x174, 2x4 171x381
        // -> 155x365, i.e. 4 cell columns of 88 dp plus 8 dp inset).
        private const val CELL_4 = 331
        private const val CELL_1 = 79
        private const val CELL_2 = 174
        private const val CELL_2W = 155
        private const val CELL_4H = 365
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MediaController.getInstance(this).refresh()

        // Optional test photo: `adb shell am start ... --es photo <path>`
        intent?.getStringExtra("photo")?.let { path ->
            try {
                val bitmap = android.graphics.BitmapFactory.decodeFile(path)
                if (bitmap != null) {
                    PhotoProcessor.saveCropped(this, bitmap)
                    WidgetPrefs.setPhotoEnabled(this, true)
                    bitmap.recycle()
                }
            } catch (e: Exception) {
                // ignore, preview still shows the artwork
            }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }

        for ((index, spec) in Skins.ALL.withIndex()) {
            root.addView(TextView(this).apply {
                text = getString(spec.labelRes)
                setTextColor(0xFFAAAAAA.toInt())
                textSize = 11f
                setPadding(0, dp(10), 0, dp(3))
            })

            val (w, h) = when (spec.id) {
                Skins.ORANGE -> CELL_2W to CELL_4H
                Skins.SILVER, Skins.BLACK, Skins.DIGITAL -> CELL_4 to CELL_1
                else -> CELL_4 to CELL_2
            }

            val holder = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(w), dp(h))
                setBackgroundColor(0xFF2B2B31.toInt())
            }

            val view = try {
                MP3WidgetProvider.previewViews(this, spec, 9000 + index, w).apply(this, null)
            } catch (e: Exception) {
                TextView(this).apply {
                    text = "Error: ${e.message}"
                    setTextColor(0xFFFF8A65.toInt())
                    textSize = 10f
                }
            }
            holder.addView(
                view,
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            root.addView(holder)
        }

        setContentView(ScrollView(this).apply {
            setBackgroundColor(0xFF101014.toInt())
            addView(root)
        })
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics
    ).toInt()
}
