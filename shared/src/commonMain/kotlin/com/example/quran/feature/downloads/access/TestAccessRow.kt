package com.example.quran.feature.downloads.access

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.quran.core.design.icons.LucideIcons
import com.example.quran.core.download.access.TestAccess
import com.example.quran.feature.downloads.hub.KindEnd
import com.example.quran.feature.downloads.hub.KindRow

/**
 * The one row of a test build under "For testers" in the downloads center: where the tester adds the password of the hosted files, once, on this phone. A release build gets no
 * [TestAccess], so this row is never composed there. The line says only whether the password is on this phone, never the password.
 */
@Composable
internal fun TestAccessRow(access: TestAccess, onOpen: () -> Unit) {
    val saved by access.isSaved.collectAsState()
    KindRow(
        icon = LucideIcons.KeyRound,
        name = "Test access",
        line = if (saved) "Password saved on this phone" else "Needed to download from the test server",
        end = KindEnd.Word(if (saved) "Change" else "Add"),
        onClick = onOpen,
        onClickLabel = if (saved) "Change the test password" else "Add the test password",
    )
}
