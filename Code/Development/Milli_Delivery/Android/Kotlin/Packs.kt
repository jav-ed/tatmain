package quran.delivery

import android.content.Context
import android.os.Build
import android.system.Os
import android.system.OsConstants
import kotlinx.serialization.json.*
import quran.milli.bytesHash
import quran.milli.string
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

class PackFailure(val code: String) : IllegalStateException("Native pack rejected: $code")
private fun need(condition: Boolean, code: String) { if (!condition) throw PackFailure(code) }

/** Delivery proof only: a pinned test key, fixed filenames, bounded decoding, and private storage. */
class Packs(private val context: Context) {
    val active = File(context.filesDir, "packs/v1")
    private val staging = File(context.filesDir, "packs/staging")
    val metadata = Json.parseToJsonElement(context.assets.open("metadata.json").bufferedReader().use { it.readText() }).jsonObject
    val host = Json.parseToJsonElement(context.assets.open("host.json").bufferedReader().use { it.readText() }).jsonObject
    val prefs = context.getSharedPreferences("selection", Context.MODE_PRIVATE)
    val selection: String get() = prefs.getString("backend", "kotlin")!!
    val library: File get() = File(active, "libtatmain_milli_delivery.so")

    private fun verifiedManifest(bytes: ByteArray, signature: ByteArray): JsonObject {
        need(bytes.size <= 65536 && signature.size <= 256, "METADATA_LIMIT")
        val key = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(context.assets.open("pack-public.der").use { it.readBytes() }))
        val verifier = Signature.getInstance("SHA256withECDSA")
        verifier.initVerify(key); verifier.update(bytes)
        need(verifier.verify(signature), "SIGNATURE")
        val manifest = Json.parseToJsonElement(bytes.decodeToString(throwOnInvalidSequence = true)).jsonObject
        val protocol = manifest.getValue("protocol").jsonPrimitive.int
        need((protocol == 1 || protocol == PackDecoder.protocol) && manifest.getValue("version").jsonPrimitive.int == 1, "PROTOCOL_VERSION")
        need(manifest.string("abi") == host.string("abi") && host.string("abi") in Build.SUPPORTED_ABIS, "ABI")
        need(Build.VERSION.SDK_INT >= manifest.getValue("min_api").jsonPrimitive.int, "ANDROID_API")
        need(manifest.string("corpus_sha256") == metadata.string("data_sha256"), "CORPUS_IDENTITY")
        val entries = manifest.getValue("files").jsonArray.map { it.jsonObject }
        need(entries.map { it.string("name") } == listOf("libc++_shared.so", "libtatmain_milli_delivery.so", "documents.jsonl"), "FILE_ALLOWLIST")
        need(entries.all { it.getValue("bytes").jsonPrimitive.long in 1..40000000L && it.string("sha256").matches(Regex("[0-9a-f]{64}")) }, "FILE_LIMIT")
        need(entries.last().string("sha256") == metadata.string("data_sha256"), "DERIVED_IDENTITY")
        if (protocol != 1) for (entry in entries) {
            val encoded = entry.getValue("download").jsonObject
            val name = (if (entry.string("name") == "libc++_shared.so") "libcxx_shared.so" else entry.string("name")) + PackDecoder.suffix
            need(encoded.string("name") == name && encoded.string("encoding") == PackDecoder.encoding, "ENCODING_ALLOWLIST")
            need(encoded.getValue("bytes").jsonPrimitive.long in 1..40000000L && encoded.string("sha256").matches(Regex("[0-9a-f]{64}")), "ENCODED_LIMIT")
        }
        return manifest
    }

    private fun download(url: URL, file: File, limit: Long): Long {
        // Plain HTTP is loopback-only. Live preview uses Android's normal trusted HTTPS, with no TLS override.
        val local = host.getValue("allow_loopback").jsonPrimitive.boolean && url.protocol == "http" && url.host == "127.0.0.1"
        val preview = url.protocol == "https" && url.host == "tatmain.javedab.com" && url.port in listOf(-1, 443)
            && url.path.matches(Regex("/objects/[0-9a-f]{64}/[A-Za-z0-9][A-Za-z0-9._-]*"))
        need((local || preview) && url.userInfo == null && url.query == null && url.ref == null, "PROBE_TRANSPORT")
        val authorization = if (preview) {
            // Injected through stdin into this debug app's private directory, never into APK/assets/arguments.
            val credential = File(context.filesDir, "preview-authorization")
            need(credential.isFile && credential.length() in 7..1024, "PREVIEW_AUTH_FILE")
            credential.readText().also { value ->
                need(value.startsWith("Basic ") && value.none { it == '\r' || it == '\n' }, "PREVIEW_AUTH")
            }
        } else null
        val connection = url.openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false; connection.connectTimeout = 15000; connection.readTimeout = 30000
        connection.setRequestProperty("Accept-Encoding", "identity")
        if (authorization != null) connection.setRequestProperty("Authorization", authorization)
        try {
            need(connection.responseCode == 200, "HTTP_STATUS_${connection.responseCode}")
            need(connection.getHeaderField("Content-Encoding") in listOf(null, "identity"), "HTTP_ENCODING")
            val length = connection.contentLengthLong
            need(length in 0..limit, "DOWNLOAD_LENGTH")
            var count = 0L
            connection.inputStream.use { input -> file.outputStream().use { output ->
                val buffer = ByteArray(65536)
                while (true) {
                    val size = input.read(buffer)
                    if (size == -1) break
                    count += size; need(count <= limit, "DOWNLOAD_LIMIT")
                    output.write(buffer, 0, size)
                }
                output.fd.sync()
            } }
            need(count == length, "DOWNLOAD_TRUNCATED")
            return count
        } finally { connection.disconnect() }
    }

    private fun decode(encoded: File, output: File, size: Long): Long {
        val started = System.nanoTime()
        // Authenticate compressed bytes before the fixed base decoder; cap exact expanded bytes independently.
        encoded.inputStream().use { raw -> PackDecoder.open(raw).use { input -> output.outputStream().use { destination ->
            val buffer = ByteArray(65536)
            var count = 0L
            while (true) {
                val length = input.read(buffer)
                if (length == -1) break
                count += length; need(count <= size, "DECODE_LIMIT")
                destination.write(buffer, 0, length)
            }
            need(count == size, "DECODE_LENGTH"); destination.fd.sync()
        } } }
        return System.nanoTime() - started
    }

    private fun verifyFile(file: File, entry: JsonObject) {
        need(file.isFile, "FILE_MISSING")
        val parent = file.parentFile!!.canonicalFile
        need(parent == staging.canonicalFile || parent == active.canonicalFile, "PRIVATE_DIRECTORY")
        need(OsConstants.S_ISREG(Os.lstat(file.absolutePath).st_mode), "PAYLOAD_NOT_REGULAR")
        need(file.length() == entry.getValue("bytes").jsonPrimitive.long, "PAYLOAD_LENGTH")
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(65536)
            while (true) { val size = input.read(buffer); if (size == -1) break; digest.update(buffer, 0, size) }
        }
        need(digest.digest().joinToString("") { "%02x".format(it) } == entry.string("sha256"), "PAYLOAD_HASH")
    }

    fun install(base: String): JsonObject {
        need(!active.exists(), "ALREADY_INSTALLED")
        need(selection == "kotlin", "INSTALL_SELECTION")
        if (staging.exists()) need(staging.deleteRecursively(), "STALE_STAGING")
        need(staging.mkdirs(), "STAGING_CREATE")
        try {
            var bytes = download(URL("$base/manifest.json"), File(staging, "manifest.json"), 65536)
            bytes += download(URL("$base/manifest.sig"), File(staging, "manifest.sig"), 256)
            val manifest = verifiedManifest(File(staging, "manifest.json").readBytes(), File(staging, "manifest.sig").readBytes())
            var decodedNs = 0L
            for (entry in manifest.getValue("files").jsonArray.map { it.jsonObject }) {
                val file = File(staging, entry.string("name"))
                if (manifest.getValue("protocol").jsonPrimitive.int == 1) {
                    bytes += download(URL("$base/${file.name}"), file, entry.getValue("bytes").jsonPrimitive.long)
                } else {
                    val transfer = entry.getValue("download").jsonObject
                    val encoded = File(staging, transfer.string("name"))
                    bytes += download(URL("$base/${encoded.name}"), encoded, transfer.getValue("bytes").jsonPrimitive.long)
                    verifyFile(encoded, transfer)
                    decodedNs += decode(encoded, file, entry.getValue("bytes").jsonPrimitive.long)
                    need(encoded.delete(), "ENCODED_CLEANUP")
                }
                verifyFile(file, entry)
                need(file.setReadOnly(), "PAYLOAD_READ_ONLY")
            }
            // Publish verified payloads together; index readiness is a separate state, never inferred from this rename.
            need(staging.renameTo(active), "PUBLISH_RENAME")
            return buildJsonObject { put("downloaded_bytes", bytes); put("decode_ms", decodedNs / 1e6)
                put("manifest_sha256", bytesHash(File(active, "manifest.json").readBytes())) }
        } finally { if (staging.exists()) need(staging.deleteRecursively(), "STAGING_CLEANUP") }
    }

    fun load(requireReady: Boolean = true) {
        need(active.isDirectory, "MISSING")
        val manifest = verifiedManifest(File(active, "manifest.json").readBytes(), File(active, "manifest.sig").readBytes())
        for (entry in manifest.getValue("files").jsonArray.map { it.jsonObject }) verifyFile(File(active, entry.string("name")), entry)
        if (requireReady) need(File(active, "ready").let { it.isFile && it.readText() == metadata.string("data_sha256") }, "INDEX_NOT_READY")
        System.load(File(active, "libc++_shared.so").absolutePath)
        System.load(library.absolutePath)
    }

    fun selectNative() {
        load()
        need(prefs.edit().putString("backend", "ranked").commit(), "SELECTION_WRITE")
    }

    fun selectKotlin() { need(prefs.edit().putString("backend", "kotlin").commit(), "SELECTION_WRITE") }
}
