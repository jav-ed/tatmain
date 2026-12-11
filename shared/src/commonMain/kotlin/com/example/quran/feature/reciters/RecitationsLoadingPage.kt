package com.example.quran.feature.reciters

import androidx.compose.runtime.Composable
import com.example.quran.core.design.components.loading.LoadingBanner
import com.example.quran.core.design.components.pages.LazyPageScaffold

/** The ordinary loading treatment while local download identities are read; no voice is declared unavailable yet. */
@Composable
internal fun RecitationsLoadingPage(title: String, onBack: () -> Unit) {
    LazyPageScaffold(title = title, onBack = onBack) {
        item(key = "preparing-recitations") { LoadingBanner("Preparing the recitations") }
    }
}
