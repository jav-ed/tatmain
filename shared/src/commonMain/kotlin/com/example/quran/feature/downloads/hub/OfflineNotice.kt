package com.example.quran.feature.downloads.hub

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.cards.NoticeCard
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.language.words.DownloadsPageText

/** Said in words when the phone has no connection: what still works and what waits. It never offers an action that looks live (Project_Manag/Docs/Design/Navigation/downloads_Center.md). */
@Composable
internal fun OfflineNotice() {
    NoticeCard(
        LucideIcons.WifiOff,
        DownloadsPageText.noConnection,
        DownloadsPageText.stillWorks,
    )
}
