package com.example.quran.core.design.scene.stillwater

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

internal enum class Hour { Day, Sunset, Night }

/** All scene layers sample the same light, including the reflection and the shore. */
internal class Light(val hour: Float, rain: Float) {
    val night = (hour - 1).coerceIn(0f, 1f)
    val day = (1 - hour).coerceIn(0f, 1f)
    private val storm = rain * .54f
    private fun tone(noon: Long, dusk: Long, midnight: Long, wet: Long): Color {
        val shade = if (hour < 1) lerp(Color(dusk), Color(noon), day) else lerp(Color(dusk), Color(midnight), night)
        return lerp(shade, Color(wet), storm * (1 - night * .55f))
    }

    val zenith = tone(0xff174466, 0xff172441, 0xff030a21, 0xff10263c)
    val sky = tone(0xff42a1ca, 0xff755f87, 0xff11295c, 0xff405977)
    val haze = tone(0xffa1dee5, 0xffff9077, 0xff385996, 0xff8292a8)
    val rim = tone(0xfffff2cc, 0xffffda8e, 0xff67acbe, 0xffe6c6b3)
    val sun = tone(0xfffff7dd, 0xffffefb9, 0xfffff4d1, 0xffffe8be)
    val halo = tone(0xfffff5c2, 0xffffac55, 0xffa0dfff, 0xffe9e9ff)
    val cloud = tone(0xfff8fffe, 0xffffbc91, 0xff5773a1, 0xff95a2b9)
    val distant = tone(0xff7cbdc3, 0xffd77e78, 0xff385787, 0xff62758c)
    val far = tone(0xff477d97, 0xff975e72, 0xff1a3862, 0xff485c77)
    val middle = tone(0xff296779, 0xff564565, 0xff102743, 0xff314461)
    val near = tone(0xff184954, 0xff29334e, 0xff0a1934, 0xff18273e)
    val shore = tone(0xff113637, 0xff122331, 0xff071429, 0xff0a1a2c)
    val water = tone(0xff51b6bb, 0xffbc7580, 0xff285286, 0xff506881)
    val deep = tone(0xff196878, 0xff294e66, 0xff0d2144, 0xff1a394f)
    val ink = tone(0xff072324, 0xff091822, 0xff030c1d, 0xff08181e)
    val blade = tone(0xff386c4d, 0xff435044, 0xff143446, 0xff193f40)
    val bloom = tone(0xffffdb66, 0xffffaa52, 0xff7f91ac, 0xffeb9b64)
    val glow = tone(0xfffdf4d4, 0xffffce7b, 0xff85cfe7, 0xffdae7ee)
}
