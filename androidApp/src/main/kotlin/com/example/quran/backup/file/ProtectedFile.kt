package com.example.quran.backup.file

import com.example.quran.core.language.words.PersonalProtectedText
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Portable v1. A fixed work factor keeps untrusted files from supplying arbitrary costs. */
internal object ProtectedFile {
    private val format = "Tatmain-backup\u0001".toByteArray()
    private const val SALT = 16
    private const val NONCE = 12
    private const val TAG = 16
    private const val LIMIT = 20 * 1024 * 1024
    private val headerSize = format.size + SALT + NONCE
    private val random = SecureRandom()

    fun seal(text: String, password: String): ByteArray {
        require(password.length >= 12 && password.isNotBlank()) { "Use at least 12 characters for the password." }
        val bytes = text.toByteArray()
        try {
            require(bytes.size <= LIMIT) { "This backup is larger than 20 MB. Choose fewer groups." }
            val header = format + ByteArray(SALT + NONCE).also(random::nextBytes)
            return header + cipher(header, password, Cipher.ENCRYPT_MODE).doFinal(bytes)
        } finally {
            bytes.fill(0)
        }
    }

    fun open(bytes: ByteArray, password: String): String {
        checkHeader(bytes)
        val header = bytes.copyOf(headerSize)
        val plain = cipher(header, password, Cipher.DECRYPT_MODE).doFinal(bytes, headerSize, bytes.size - headerSize)
        return try { plain.decodeToString(throwOnInvalidSequence = true) } finally { plain.fill(0) }
    }

    fun checkHeader(bytes: ByteArray) {
        require(bytes.size in (headerSize + TAG + 1)..(LIMIT + headerSize + TAG) &&
            bytes.copyOf(format.size).contentEquals(format)) { PersonalProtectedText.notProtected }
    }

    fun read(source: InputStream): ByteArray = source.use { input ->
        val out = ByteArrayOutputStream()
        val block = ByteArray(8192)
        while (true) {
            val n = input.read(block)
            if (n == -1) break
            require(out.size() + n <= LIMIT + headerSize + TAG) { "The selected file is too large for a Tatmain backup." }
            out.write(block, 0, n)
        }
        out.toByteArray().also(::checkHeader)
    }

    private fun cipher(header: ByteArray, password: String, operation: Int): Cipher {
        val secret = password.toCharArray()
        val spec = PBEKeySpec(secret, header.copyOfRange(format.size, format.size + SALT), 600_000, 256)
        secret.fill('\u0000')
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword() }
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(operation, SecretKeySpec(key, "AES"), GCMParameterSpec(8 * TAG, header, headerSize - NONCE, NONCE))
                updateAAD(header)
            }
        } finally { key.fill(0) }
    }
}
