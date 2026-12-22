package com.example.quran.widget.design

import com.example.quran.widget.WidgetKind

// Preview proportions only. The real host supplies exact bounds, including any padding applied by the launcher.
internal enum class WidgetSize(val label: String, val width: Float, val height: Float) {
    Short("2 × 1",176f,58f), Strip("4 × 1",368f,58f),
    // One row as the Galaxy S24+ and the Pixel give it. The others keep the lower strip, which every launcher can hold.
    Row("4 × 1",368f,93f), Square("2 × 2",176f,180f),
    Wide("4 × 2",368f,223f), Tall("4 × 3",368f,342f), Full("4 × 4",368f,460f);
    val ratio get() = width/height
}

internal val WidgetKind.sizes get() = when (this) {
    WidgetKind.Prayer -> listOf(WidgetSize.Wide,WidgetSize.Row,WidgetSize.Tall,WidgetSize.Full)
    WidgetKind.Next -> listOf(WidgetSize.Square,WidgetSize.Short,WidgetSize.Strip)
    WidgetKind.Player, WidgetKind.Reading -> listOf(WidgetSize.Strip,WidgetSize.Square,WidgetSize.Wide)
    WidgetKind.Date -> listOf(WidgetSize.Square,WidgetSize.Strip,WidgetSize.Wide)
}
