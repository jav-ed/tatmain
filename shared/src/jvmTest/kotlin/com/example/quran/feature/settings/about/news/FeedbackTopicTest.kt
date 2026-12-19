package com.example.quran.feature.settings.about.news

import com.example.quran.core.contact.SupportContact
import kotlin.test.Test
import kotlin.test.assertEquals

class FeedbackTopicTest {
    @Test
    fun theDisplayedVersionChangesOnlyTheDraftSubject() {
        val version = "Tatmain 0.9.0 · Android 17"
        for (topic in FeedbackTopic.entries) {
            val plain = topic.draft(null)
            val versioned = topic.draft(version)
            assertEquals(SupportContact.EMAIL, plain.to)
            assertEquals("Tatmain · ${topic.label}", plain.subject)
            assertEquals(plain.copy(subject = "${topic.label} · $version"), versioned)
        }
    }
}
