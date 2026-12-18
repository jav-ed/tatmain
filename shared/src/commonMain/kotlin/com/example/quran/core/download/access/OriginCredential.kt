package com.example.quran.core.download.access

import io.ktor.http.URLProtocol
import io.ktor.http.Url
import io.ktor.util.encodeBase64

/**
 * The login of the testing phase for one exact origin (Quran_Resources: Decisions/object_Access.md). It answers with the Basic header for an address that is on that origin and for no other:
 * the same scheme (https only), the same host written out in full and the same port. A recitation provider, a look-alike name ("tatmain.example.com.other.org"), an address that hides another
 * host behind a user name ("https://tatmain.example.com@other.org") and a plain http address all get null, so the password cannot leave for them. The password is held in this object only; it is not
 * in its [toString], and nothing here writes it anywhere.
 */
class OriginCredential(origin: String, private val login: String, private val password: String) {
    private val own: Url = Url(origin)

    init {
        require(own.protocol == URLProtocol.HTTPS) { "The login of the test server is for an https origin only, not '$origin'" }
        require(own.host.isNotBlank() && own.encodedPath.trim('/').isEmpty() && own.encodedUser == null && own.parameters.isEmpty() && own.fragment.isEmpty()) {
            "The origin of the test server is a scheme and a host (and a port) only, not '$origin'"
        }
        require(login.isNotEmpty() && ':' !in login) { "A Basic login is not empty and has no colon" }
        require(password.isNotEmpty()) { "The password of the test server is empty" }
    }

    /** The value of the Authorization header for [url], or null when [url] is not on this origin. */
    fun authorizationFor(url: String): String? {
        val target = Url(url)
        if (target.protocol != URLProtocol.HTTPS || target.host != own.host || target.port != own.port || target.encodedUser != null) return null
        return "Basic " + "$login:$password".encodeBase64()
    }

    override fun toString(): String = "OriginCredential(${own.protocol.name}://${own.host}:${own.port}, login=$login, password hidden)"
}
