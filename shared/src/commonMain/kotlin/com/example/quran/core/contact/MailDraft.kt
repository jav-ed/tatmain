package com.example.quran.core.contact

/**
 * A letter that the reader's own email app opens as a draft. The app sends nothing itself: the reader reads the draft, changes it and presses send (the Privacy page says so).
 * A draft that cannot be a letter stops here with the reason, not later as an empty mail.
 */
data class MailDraft(val to: String, val subject: String, val body: String) {
    init {
        require(ADDRESS.matches(to)) { "A mail draft needs one plain address, got '$to'" }
        require(subject.isNotBlank()) { "A mail draft to $to needs a subject" }
        require(body.isNotBlank()) { "A mail draft to $to needs a body" }
    }

    /**
     * The `mailto:` link of RFC 6068. Spaces are `%20` and never `+`, because a mail app shows a plus as it is, and line breaks are `%0D%0A`. Every character outside the unreserved ones is
     * written as the percent-encoded bytes of its UTF-8, so an Arabic name, an `&` or a `#` in the text cannot end the subject early or cut the body.
     */
    fun link(): String = "mailto:$to?subject=${percentEncoded(subject)}&body=${percentEncoded(body)}"
}

// A plain address only: no name part, no comma list, no percent signs, so the address needs no encoding of its own in the link.
private val ADDRESS = Regex("""[A-Za-z0-9._+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}""")

private const val UNRESERVED = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~"

private fun percentEncoded(text: String): String = buildString {
    for (byte in text.replace("\r\n", "\n").replace("\n", "\r\n").encodeToByteArray()) {
        val value = byte.toInt() and 0xFF
        if (value < 0x80 && value.toChar() in UNRESERVED) append(value.toChar())
        else append('%').append(value.toString(16).uppercase().padStart(2, '0'))
    }
}
