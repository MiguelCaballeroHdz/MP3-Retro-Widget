package com.example.mp3retrowidget

/**
 * The six widget skins. Each one is its own [AppWidgetProvider] so the
 * launcher reserves the exact footprint of the artwork, but they all share the
 * same drawing code, the same media session and the same settings.
 */
data class SkinSpec(
    val id: Int,
    val provider: Class<out MP3WidgetProvider>,
    val configure: Class<out WidgetConfigureActivity>,
    val layout: Int,
    val bodyRes: Int,
    val maskRes: Int,
    /** Size of the artwork the layout was measured on, in pixels. */
    val artW: Int,
    val artH: Int,
    /** Layout size of the device container in dp, at its 1x scale. */
    val baseWidthDp: Float,
    val baseHeightDp: Float,
    val labelRes: Int,
    val hasShuffle: Boolean = true,
    val hasSecondLcd: Boolean = false
)

object Skins {

    const val ORANGE = 0
    const val SILVER = 1
    const val BRICK = 2
    const val SWIVEL = 3
    const val BLACK = 4
    const val DIGITAL = 5

    val ALL: List<SkinSpec> = listOf(
        SkinSpec(
            id = ORANGE,
            provider = OrangeWidgetProvider::class.java,
            configure = OrangeConfigureActivity::class.java,
            layout = R.layout.widget_orange_layout,
            bodyRes = R.drawable.skin_orange_body,
            maskRes = R.drawable.skin_orange_photo_mask,
            artW = 720,
            artH = 1361,
            baseWidthDp = 153f,
            baseHeightDp = 289f,
            labelRes = R.string.widget_orange,
            hasShuffle = false
        ),
        SkinSpec(
            id = SILVER,
            provider = SilverWidgetProvider::class.java,
            configure = SilverConfigureActivity::class.java,
            layout = R.layout.widget_silver_layout,
            bodyRes = R.drawable.skin_silver_body,
            maskRes = R.drawable.skin_silver_photo_mask,
            artW = 826,
            artH = 226,
            baseWidthDp = 281f,
            baseHeightDp = 76.9f,
            labelRes = R.string.widget_silver
        ),
        SkinSpec(
            id = BRICK,
            provider = BrickWidgetProvider::class.java,
            configure = BrickConfigureActivity::class.java,
            layout = R.layout.widget_brick_layout,
            bodyRes = R.drawable.skin_brick_body,
            maskRes = R.drawable.skin_brick_photo_mask,
            artW = 803,
            artH = 334,
            baseWidthDp = 329f,
            baseHeightDp = 136.8f,
            labelRes = R.string.widget_brick,
            hasSecondLcd = true
        ),
        SkinSpec(
            id = SWIVEL,
            provider = SwivelWidgetProvider::class.java,
            configure = SwivelConfigureActivity::class.java,
            layout = R.layout.widget_swivel_layout,
            bodyRes = R.drawable.skin_swivel_body,
            maskRes = R.drawable.skin_swivel_photo_mask,
            artW = 820,
            artH = 271,
            baseWidthDp = 329f,
            baseHeightDp = 108.7f,
            labelRes = R.string.widget_swivel
        ),
        SkinSpec(
            id = BLACK,
            provider = BlackWidgetProvider::class.java,
            configure = BlackConfigureActivity::class.java,
            layout = R.layout.widget_black_layout,
            bodyRes = R.drawable.skin_black_body,
            maskRes = R.drawable.skin_black_photo_mask,
            artW = 829,
            artH = 223,
            baseWidthDp = 286f,
            baseHeightDp = 76.9f,
            labelRes = R.string.widget_black
        ),
        SkinSpec(
            id = DIGITAL,
            provider = DigitalWidgetProvider::class.java,
            configure = DigitalConfigureActivity::class.java,
            layout = R.layout.widget_digital_layout,
            bodyRes = R.drawable.skin_digital_body,
            maskRes = R.drawable.skin_digital_photo_mask,
            artW = 1278,
            artH = 415,
            baseWidthDp = 237f,
            baseHeightDp = 77f,
            labelRes = R.string.widget_digital,
            hasShuffle = false
        )
    )

    fun of(id: Int): SkinSpec = ALL.getOrElse(id) { ALL[0] }

    fun ofProvider(clazz: Class<*>): SkinSpec? = ALL.firstOrNull { it.provider == clazz }
}
