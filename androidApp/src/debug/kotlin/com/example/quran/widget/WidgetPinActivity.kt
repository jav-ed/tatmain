package com.example.quran.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName

/**
 * Debug builds only: asks the launcher to place one widget, `--es kind Date` (a [WidgetKind] name), so a check on an emulator needs no long press, picker and drag
 * (Code/Development/Device_Checks/Widgets/place_widget.py). The launcher shows its own "Add to home screen" dialog; the script taps it.
 */
class WidgetPinActivity : Activity() {
    // The launcher answers only an app in front ("must have a foreground activity", 2026-12-19), so the page is see-through and asks once it is resumed.
    override fun onResume() {
        super.onResume()
        if (isFinishing) return
        val name = intent.getStringExtra("kind") ?: error("Name the widget with --es kind, one of ${WidgetKind.entries.joinToString { it.name }}")
        val kind = WidgetKind.entries.firstOrNull { it.name == name } ?: error("No widget kind '$name', one of ${WidgetKind.entries.joinToString { it.name }}")
        val manager = getSystemService(AppWidgetManager::class.java)
        check(manager.isRequestPinAppWidgetSupported) { "This launcher cannot place a widget for an app; place it by hand from the widget picker" }
        check(manager.requestPinAppWidget(ComponentName(this, kind.receiverClass), null, null)) { "The launcher refused to place the $name widget" }
        finish()
    }
}
