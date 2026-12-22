package com.example.quran.widget.design.drawing

import android.content.res.AssetManager
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build

internal class Lettering(assets: AssetManager) {
    private val root = "composeResources/com.example.quran.resources/font/"
    val serif = Typeface.createFromAsset(assets, root + "newsreader.ttf")
    val sans = Typeface.createFromAsset(assets, root + "figtree.ttf")

    /**
     * Both fonts are variable. Drawn without an axis Figtree is its lightest cut (300) and Newsreader the cut for small print, so large figures looked heavy and small words thin.
     * Android 7 cannot set an axis and keeps those cuts.
     */
    fun cut(paint: Paint, face: Typeface, size: Float, strong: Boolean) {
        val known = face == sans || face == serif
        if (!known || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            paint.isFakeBoldText = strong
            return
        }
        val weight = if (strong) 600 else 400
        paint.fontVariationSettings = if (face == sans) "'wght' $weight" else "'wght' $weight, 'opsz' ${size.coerceIn(6f, 72f)}"
    }
}
