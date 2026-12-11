package com.example.quran.core.design.marks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import com.example.quran.core.audio.LocalReciterPictures
import com.example.quran.core.audio.PictureCredit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Recheck optional-photo availability after installs/removals; hashing and decoding stay off the UI thread. */
@Composable
fun rememberPortraitBitmap(credit: PictureCredit): ImageBitmap? {
    val pictures = LocalReciterPictures.current
    val revision by pictures.changes.collectAsState()
    val bitmap by produceState<ImageBitmap?>(null, pictures, credit, revision) {
        value = withContext(Dispatchers.Default) { pictures.availableBitmap(credit) }
    }
    return bitmap
}
