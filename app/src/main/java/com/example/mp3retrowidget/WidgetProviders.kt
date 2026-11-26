package com.example.mp3retrowidget

/** ORANGE · 2x4 – the vertical artwork with the built-in LCD and three keys. */
class OrangeWidgetProvider : MP3WidgetProvider() {
    override val skinId: Int = Skins.ORANGE
}

/** SILVER OVAL · 4x1 – silver oval player, four keys. */
class SilverWidgetProvider : MP3WidgetProvider() {
    override val skinId: Int = Skins.SILVER
}

/** BRICK · 4x2 – brick player with two displays and four keys. */
class BrickWidgetProvider : MP3WidgetProvider() {
    override val skinId: Int = Skins.BRICK
}

/** SWIVEL · 4x2 – swivel Walkman with the round play dial. */
class SwivelWidgetProvider : MP3WidgetProvider() {
    override val skinId: Int = Skins.SWIVEL
}

/** BLACK 2008 · 4x1 – black player, four keys. */
class BlackWidgetProvider : MP3WidgetProvider() {
    override val skinId: Int = Skins.BLACK
}

/** DIGITAL · 4x1 – horizontal player: dial = play, oval = prev, rocker = next. */
class DigitalWidgetProvider : MP3WidgetProvider() {
    override val skinId: Int = Skins.DIGITAL
}
