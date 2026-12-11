package com.example.quran.core.download

import com.example.quran.resources.Res

/**
 * The https address of our own asset service, written into the app by the build from `-Pquran.assets.fontBaseUrl` (a loopback address for a local build). The reciter pictures, the credential of
 * the test builds and anything else that must know "our origin" read it here. The file sits among the reciter files for historical reasons; it holds the origin of every hosted file.
 */
suspend fun ownOrigin(): String = Res.readBytes("files/reciters/origin.txt").decodeToString(throwOnInvalidSequence = true).trim()
