package com.example.quran

import com.example.quran.core.settings.AppIcon
import com.example.quran.core.settings.AppIcons
import kotlin.coroutines.suspendCoroutine
import platform.UIKit.UIApplication
import platform.UIKit.alternateIconName
import platform.UIKit.setAlternateIconName
import platform.UIKit.supportsAlternateIcons
import kotlin.coroutines.resume

internal fun iosAppIcons(): AppIcons? =
    if (UIApplication.sharedApplication.supportsAlternateIcons) IosAppIcons else null

private const val CLASSIC_ASSET = "Classic"

private object IosAppIcons : AppIcons {
    override fun current(): AppIcon = when (val name = UIApplication.sharedApplication.alternateIconName) {
        null -> AppIcon.WaterDrop
        CLASSIC_ASSET -> AppIcon.Classic
        else -> error("iOS returned an unknown Tatmain alternate icon '$name'")
    }

    override suspend fun apply(icon: AppIcon): String? = suspendCoroutine { continuation ->
        // UIKit restores the primary catalog icon with nil and announces the change itself.
        val name = if (icon == AppIcon.Classic) CLASSIC_ASSET else null
        UIApplication.sharedApplication.setAlternateIconName(name) { error ->
            continuation.resume(error?.localizedDescription)
        }
    }
}
