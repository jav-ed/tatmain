package com.example.quran.core.personal

import com.example.quran.core.language.words.PersonalSavedText

/** How many places a collection holds, in words (feature P2): "Nothing in it yet", "1 place", "3 places". */
fun AyahCollection.placesText(): String = PersonalSavedText.places(passages.size)
