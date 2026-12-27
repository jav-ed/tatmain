package com.example.quran.feature.settings.about.credits.people

import com.example.quran.core.language.words.DownloadsKindsText
import com.example.quran.core.language.words.PlayerRecitersText
import com.example.quran.core.language.words.SettingsAboutThanksText
import com.example.quran.feature.settings.about.credits.CreditsLoading
import com.example.quran.core.credits.thanks
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import com.example.quran.core.audio.LocalReciterPictures
import com.example.quran.core.audio.Reciters
import com.example.quran.core.design.components.text.NameText
import com.example.quran.core.design.components.controls.buttons.TextButton
import com.example.quran.core.design.components.pages.PageScaffold
import com.example.quran.core.design.marks.rememberPortraitBitmap
import com.example.quran.core.design.theme.QuranTheme
import com.example.quran.feature.settings.about.credits.source.LinkText

/** A per-original credit, available even before its optional image is downloaded. */
@Composable
fun PhotoCreditScreen(reciterId: String, file: String, onGallery: () -> Unit, onBack: () -> Unit) {
    val pictures = LocalReciterPictures.current
    if (!pictures.loaded) { CreditsLoading(onBack); return }
    val credit = checkNotNull(pictures.allCredits.singleOrNull { it.reciterId == reciterId && it.file == file }) { "Photo credit route names an unregistered image: reciter=$reciterId, file=$file" }
    val reciter = Reciters.byId(reciterId)
    val typography = QuranTheme.typography
    PageScaffold(title = PlayerRecitersText.photoCredits, onBack = onBack) {
        NameText(reciter.name, typography.entry)
        val bitmap = rememberPortraitBitmap(credit)
        if (bitmap != null) Image(bitmap, PlayerRecitersText.photographSpoken(reciter.name, credit.author), Modifier.fillMaxWidth().aspectRatio((bitmap.width.toFloat() / bitmap.height).coerceIn(0.8f, 1.6f)), contentScale = ContentScale.Fit)
        NameText(PlayerRecitersText.photographer(credit.author), typography.body)
        NameText(credit.thanks, typography.body, noWidow = true)
        NameText(credit.changes, typography.caption, color = QuranTheme.colors.textSecondary)
        if (credit.licenceUrl.isEmpty()) NameText(credit.licence, typography.body)
        // Older Commons grants use HTTP; LinkText opens the same deed over HTTPS. Keep the imported credit unchanged.
        else LinkText(credit.licenceUrl.removePrefix("https://").removePrefix("http://"), label = credit.licence)
        LinkText(credit.page.removePrefix("https://"), label = SettingsAboutThanksText.originalPhotograph)
        TextButton(DownloadsKindsText.photographUse, onGallery, atStart = true)
    }
}
