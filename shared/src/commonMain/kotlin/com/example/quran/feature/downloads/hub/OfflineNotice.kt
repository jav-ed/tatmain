package com.example.quran.feature.downloads.hub

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.cards.NoticeCard
import com.example.quran.core.design.icons.LucideIcons

/** Said in words when the phone has no connection: what still works and what waits. It never offers an action that looks live (Project_Manag/Docs/Design/Navigation/downloads_Center.md). */
@Composable
internal fun OfflineNotice() {
    NoticeCard(
        LucideIcons.WifiOff,
        "No connection right now",
        "Everything on this phone still works. Downloads carry on when you are online.",
    )
}
