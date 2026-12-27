package com.example.quran.core.design.components.downloads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import com.example.quran.core.download.install.DownloadCenter
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.language.words.PlayerRecitersText

/** What a blocked ask says where its size stood. */
internal val NO_NETWORK: String get() = PlayerRecitersText.noNetwork

/** Whether the phone is known to have no network, so an ask can say so before anything starts. False where the platform cannot tell. */
@Composable
fun DownloadCenter.isOffline(): Boolean = policy?.state?.collectAsState()?.value?.network == DownloadNetwork.Offline
