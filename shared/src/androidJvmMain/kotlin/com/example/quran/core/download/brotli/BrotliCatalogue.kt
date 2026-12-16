package com.example.quran.core.download.brotli

import java.security.KeyFactory
import java.security.Signature
import java.security.interfaces.ECPublicKey
import java.security.spec.X509EncodedKeySpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.decodeHex

/** A public key and scope come from the app. No download can select its own key, destination or origin. */
internal class BrotliCatalogue private constructor(private val entries: Map<String, Asset>) {
    fun asset(name: String): Asset = requireNotNull(entries[name]) { "Missing signed Brotli entry for $name" }

    companion object {
        const val MAX_CATALOGUE = 256 * 1024
        private val namePattern = Regex("[a-zA-Z0-9][a-zA-Z0-9_.-]{0,119}")

        fun verify(envelope: ByteArray, expectedScope: String, publicKeyDer: ByteArray): BrotliCatalogue {
            require(envelope.size in 1..MAX_CATALOGUE) { "Invalid Brotli catalogue size: ${envelope.size}" }
            val signed = Json.decodeFromString<Signed>(envelope.decodeToString(throwOnInvalidSequence = true))
            val payload = requireNotNull(signed.payload.decodeBase64()) { "Invalid base64 Brotli catalogue" }.toByteArray()
            val key = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(publicKeyDer)) as ECPublicKey
            require(key.params.curve.field.fieldSize == 256) { "Expected a 256-bit EC public key" }
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(key)
            verifier.update(payload)
            require(verifier.verify(signed.signature.decodeHex().toByteArray())) {
                "Invalid Brotli catalogue signature for $expectedScope"
            }

            val manifest = Json.decodeFromString<Manifest>(payload.decodeToString(throwOnInvalidSequence = true))
            require(manifest.schema == 1 && manifest.encoding == "br" && manifest.scope == expectedScope) {
                "Unexpected Brotli catalogue schema=${manifest.schema}, encoding=${manifest.encoding}, scope=${manifest.scope}"
            }
            val entries = manifest.files.associateBy { it.file }
            require(entries.isNotEmpty() && entries.size == manifest.files.size) {
                "Empty or duplicate entries in Brotli catalogue for $expectedScope"
            }
            for (name in entries.keys) {
                require(namePattern.matches(name) && name != "brotli.json" && !name.endsWith(".br")) {
                    "Invalid Brotli file name: $name"
                }
            }
            return BrotliCatalogue(entries)
        }
    }

    @Serializable
    private data class Signed(val payload: String, val signature: String)

    @Serializable
    private data class Manifest(val schema: Int, val scope: String, val encoding: String, val files: List<Asset>)

    @Serializable
    data class Asset(val file: String, val encoded: Identity, val decoded: Identity)

    @Serializable
    data class Identity(val bytes: Long, val sha256: String) {
        init {
            require(bytes > 0 && sha256.length == 64 && sha256.all { it in '0'..'9' || it in 'a'..'f' }) {
                "Invalid Brotli file identity: bytes=$bytes, sha256=$sha256"
            }
        }
    }
}
