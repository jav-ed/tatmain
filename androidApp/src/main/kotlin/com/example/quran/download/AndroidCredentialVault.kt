package com.example.quran.download

import android.content.Context
import com.example.quran.core.download.access.CredentialVault
import java.io.File

/**
 * The password of a test build, in one file of the app's own folder that the system leaves out of every backup and of a phone-to-phone transfer (`noBackupFilesDir`), so it stays on this
 * device. Other apps cannot read the folder. It is a plain file on purpose: the password is the shared one of the testing phase, and it never leaves the phone except in the request to our own origin.
 */
class AndroidCredentialVault(context: Context) : CredentialVault {
    private val file = File(context.noBackupFilesDir, "test_access.password")

    override fun read(): String? {
        if (!file.exists()) return null
        val secret = file.readText(Charsets.UTF_8)
        check(secret.isNotBlank()) { "The saved test password at ${file.name} is empty; use Forget it in Downloads, Test access, and add it again" }
        return secret
    }

    // Written beside the old file and moved over it, so a stop in the middle never leaves half a password.
    override fun write(secret: String) {
        val part = File(file.parentFile, file.name + ".part")
        part.writeText(secret, Charsets.UTF_8)
        check(part.renameTo(file)) { "The test password could not be saved to ${file.name}" }
    }

    override fun erase() {
        check(!file.exists() || file.delete()) { "The saved test password at ${file.name} could not be removed" }
    }
}
