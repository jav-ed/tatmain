package com.example.quran.core.download.access

import com.example.quran.core.download.ownOrigin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Where a platform keeps the one password of the testing phase, on the device and nowhere else. Only a test build is given one (see [TestAccess]). */
interface CredentialVault {
    /** The saved password, or null when none is saved. A file that cannot be read is an error, not "none". */
    fun read(): String?

    fun write(secret: String)

    fun erase()
}

/**
 * The test access of a test build (Quran_Resources: Decisions/object_Access.md): during the testing phase the hosted files are behind the shared preview password, which is typed once on the
 * phone, kept on that device only ([vault]) and sent to our own origin only, by [com.example.quran.core.download.transfer.KtorFileFetcher]. A release build is never given a [TestAccess], so
 * it has neither the row that asks for the password nor any code path that sends one. [origin] is the address of our asset service, read when it is first needed.
 */
class TestAccess(private val vault: CredentialVault, private val origin: suspend () -> String = { ownOrigin() }) {
    private val saved = MutableStateFlow(vault.read() != null)

    /** Whether a password is saved, for the row and the sheet. */
    val isSaved: StateFlow<Boolean> = saved.asStateFlow()

    /** Surrounding spaces are removed: a password pasted from a message carries them, and the server's password has none. */
    fun save(password: String) {
        val clean = password.trim()
        require(clean.isNotEmpty()) { "The test password cannot be empty" }
        vault.write(clean)
        saved.value = true
    }

    fun forget() {
        vault.erase()
        saved.value = false
    }

    /** The login for our origin, or null while no password is saved. Read from the vault each time, so a change takes effect on the next request. */
    suspend fun credential(): OriginCredential? = vault.read()?.let { OriginCredential(origin(), LOGIN, it) }

    companion object {
        /** The login of the preview gate (HTTP Basic), see Quran_Resources: Project_Manag/Docs/Decisions/object_Access.md. */
        const val LOGIN = "preview"
    }
}
