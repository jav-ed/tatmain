package com.example.quran.core.notifications

/** The answer of the phone to the question whether the app may show notices. */
enum class NoticeAnswer {
    Allowed,

    /** The reader said no. The phone still shows the question the next time. */
    Denied,

    /** The phone no longer shows the question (it was refused for good), so only the phone's settings can change it. */
    Blocked,
}
