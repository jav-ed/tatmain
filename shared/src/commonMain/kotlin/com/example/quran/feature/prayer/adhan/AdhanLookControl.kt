package com.example.quran.feature.prayer.adhan

import com.example.quran.core.prayer.adhan.look.AdhanLook

/** The look of the adhan screen as the reader chose it, and the way to change it, which the app keeps and saves. */
class AdhanLookControl(val look: AdhanLook, val change: ((AdhanLook) -> AdhanLook) -> Unit)
