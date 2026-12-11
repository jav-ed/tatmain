package com.example.quran.navigation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

/** What asks the back stack to open a place is taken once, in order, and is not lost when it asks before the screens listen. */
class NavigationRequestsTest {
    @Test
    fun requestsMadeBeforeAnyoneListensAreTakenLaterInTheOrderTheyWereMade() = runTest {
        val requests = NavigationRequests()
        requests.ask(NavigationRequest.ReaderAt(18))
        requests.ask(NavigationRequest.Reciters)
        requests.ask(NavigationRequest.Link("quran://read/2:255"))
        assertEquals(
            listOf(NavigationRequest.ReaderAt(18), NavigationRequest.Reciters, NavigationRequest.Link("quran://read/2:255")),
            requests.incoming.take(3).toList(),
        )
    }

    @Test
    fun twoRequestsInARowAreBothTaken() = runTest {
        // The state with a "handled" callback this replaces kept only the last of two quick requests.
        val requests = NavigationRequests()
        requests.ask(NavigationRequest.ReaderAt(2))
        requests.ask(NavigationRequest.ReaderAt(3))
        assertEquals(listOf(NavigationRequest.ReaderAt(2), NavigationRequest.ReaderAt(3)), requests.incoming.take(2).toList())
    }

    @Test
    fun aRequestIsTakenOnceAndNotAgainByTheNextListener() = runTest {
        val requests = NavigationRequests()
        requests.ask(NavigationRequest.Reciters)
        requests.ask(NavigationRequest.ReaderAt(1))
        assertEquals(listOf(NavigationRequest.Reciters), requests.incoming.take(1).toList())
        assertEquals(listOf(NavigationRequest.ReaderAt(1)), requests.incoming.take(1).toList())
    }
}
