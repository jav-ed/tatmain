package com.example.quran.core.download.brotli

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.quran.core.download.FakeFetcher
import com.example.quran.core.download.newTestRoot
import com.example.quran.core.download.policy.DownloadNetwork
import com.example.quran.core.download.policy.DownloadPolicy
import com.example.quran.core.download.policy.DownloadSettingsStore
import com.example.quran.core.download.policy.PolicyFileFetcher
import com.example.quran.core.download.policy.WifiRequired
import com.example.quran.core.download.transfer.DownloadFailure
import java.io.File
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import okio.ByteString.Companion.decodeHex
import okio.ByteString.Companion.encodeUtf8
import okio.ByteString.Companion.toByteString
import okio.FileSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Benefit 9/10. A broken or substituted update must never replace a reader's verified offline copy. */
class BrotliDeliveryTest {
    private val source = "This is a repeated line of text for the dictionary.".repeat(10).encodeUtf8()
    // Standard Brotli stream for the synthetic text above. No encoder or network needed at test time.
    private val encoded = "1ffd01c01ca9539f3886cb3034ba02212b973270c801fbb783957b82106c8cad25d28d20072fc1da6b279e42e6cafc4200".decodeHex()
    private val origin = "https://assets.example.invalid/test/"
    private val key = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }.generateKeyPair()

    private fun envelope(
        name: String = "one.json", size: Int = source.size, digest: String = source.sha256().hex(),
        scope: String = "test", duplicate: Boolean = false, corrupt: Boolean = false,
    ): ByteArray {
        val row = """{"file":"$name","encoded":{"bytes":${encoded.size},"sha256":"${encoded.sha256().hex()}"},"decoded":{"bytes":$size,"sha256":"$digest"}}"""
        val entries = if (duplicate) "$row,$row" else row
        val body = """{"schema":1,"scope":"$scope","encoding":"br","files":[$entries]}""".encodeUtf8()
        val signature = Signature.getInstance("SHA256withECDSA").run {
            initSign(key.private)
            update(body.toByteArray())
            sign().toByteString().hex()
        }
        val payload = if (corrupt) "modified".encodeUtf8() else body
        return """{"payload":"${payload.base64()}","signature":"$signature"}""".encodeToByteArray()
    }

    @Test
    fun rejectsWrongSignatureScopeTraversalAndDuplicates() {
        for (invalid in listOf(envelope(corrupt = true), envelope(scope = "other"), envelope("../one"), envelope(duplicate = true))) {
            assertFailsWith<IllegalArgumentException> { BrotliCatalogue.verify(invalid, "test", key.public.encoded) }
        }
    }

    @Test
    fun policyOneBatchAndOfflineReuse() = fixture {
        policy.chooseWifiOnly(true)
        assertFailsWith<WifiRequired> { delivery.open() }
        assertTrue(fake.requests.isEmpty())
        network.value = DownloadNetwork.Wifi
        val batch = delivery.open()
        val installed = batch.install("one.json") { assertEquals(source, it) }
        assertEquals(source, fs.read(installed) { readByteString() })
        network.value = DownloadNetwork.Offline
        assertEquals(installed, batch.install("one.json") { assertEquals(source, it) })
        assertEquals(listOf("brotli.json", "one.json.br"), fake.requests.map { it.url.removePrefix(origin) })
        fake.requests.forEach { assertTrue(it.requiresWifi); assertFalse(it.allowRedirects) }
    }

    @Test
    fun badBytesLengthHashInterruptedTransferAndWrongContentKeepLastCopy() = fixture {
        val old = dir / "one.json"
        fs.createDirectories(dir)
        fs.write(old) { writeUtf8("previous") }
        val batch = delivery.open()
        fake.cutAfter = 4
        assertFailsWith<DownloadFailure.NoConnection> { batch.install("one.json") {} }
        served[origin + "one.json.br"] = ByteArray(encoded.size)
        assertFailsWith<IllegalStateException> { batch.install("one.json") {} }
        served[origin + "one.json.br"] = encoded.toByteArray()
        for (bad in listOf(envelope(size = 2), envelope(size = source.size + 1), envelope(digest = "0".repeat(64)))) {
            served[origin + "brotli.json"] = bad
            assertFailsWith<IllegalStateException> { delivery.open().install("one.json") {} }
        }
        assertFailsWith<IllegalArgumentException> { batch.install("one.json") { require(it.size == 0) } }
        assertEquals(listOf(old), fs.list(dir))
        assertEquals("previous", fs.read(old) { readUtf8() })
    }

    private inner class Fixture(scope: CoroutineScope) {
        val root = newTestRoot()
        val dir = root / "assets"
        val fs = FileSystem.SYSTEM
        val network = MutableStateFlow(DownloadNetwork.Other)
        val served = mutableMapOf(origin + "brotli.json" to envelope(), origin + "one.json.br" to encoded.toByteArray())
        val fake = FakeFetcher(fs, served)
        val policy = DownloadPolicy(DownloadSettingsStore(PreferenceDataStoreFactory.create(scope = scope) {
            File(root.toString(), "policy.preferences_pb")
        }), network, scope)
        val delivery = BrotliDelivery(PolicyFileFetcher(fake, policy), dir, origin, "test", key.public.encoded, 65536)
    }

    private fun fixture(block: suspend Fixture.() -> Unit) = runBlocking {
        val job = SupervisorJob()
        val fixture = Fixture(CoroutineScope(coroutineContext + job))
        try {
            fixture.policy.load()
            fixture.block()
        } finally {
            job.cancelAndJoin()
            fixture.fs.deleteRecursively(fixture.root)
        }
    }
}
