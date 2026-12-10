package app.codeg.android.feature.sessiondetail

import app.codeg.android.feature.sessiondetail.TurnWatch.Action
import app.codeg.android.feature.sessiondetail.TurnWatch.Kind
import app.codeg.android.feature.sessiondetail.TurnWatch.NotificationState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * When a running turn is worth a notification, and — just as much — when it is not. A turn
 * outlives the screen, so these are the two moments the user would otherwise have to keep
 * checking for by hand.
 */
class TurnWatchTest {

    private fun state(
        inFlight: Boolean = false,
        blocked: Boolean = false,
        endedWithError: Boolean = false,
        onScreenContext: Boolean = true,
        notified: Boolean = false,
    ) = NotificationState(inFlight, blocked, endedWithError, onScreenContext, notified)

    @Test
    fun `a turn ending while the screen is away says it finished`() {
        assertEquals(
            Action.Post(Kind.FINISHED),
            TurnWatch.action(state(inFlight = true), state(inFlight = false), screenVisible = false),
        )
    }

    @Test
    fun `a turn that ended with an error says so instead`() {
        assertEquals(
            Action.Post(Kind.FAILED),
            TurnWatch.action(state(inFlight = true), state(inFlight = false, endedWithError = true), screenVisible = false),
        )
    }

    @Test
    fun `a turn parked on the user says it needs them`() {
        assertEquals(
            Action.Post(Kind.NEEDS_YOU),
            TurnWatch.action(state(inFlight = true), state(inFlight = true, blocked = true), screenVisible = false),
        )
    }

    @Test
    fun `a turn already known to be in flight, and still running, says nothing`() {
        assertNull(TurnWatch.action(state(inFlight = true), state(inFlight = true), screenVisible = false))
        // The first observation says nothing either: whatever is running was not started by
        // this screen's absence.
        assertNull(TurnWatch.action(null, state(inFlight = true), screenVisible = false))
    }

    @Test
    fun `a held block is one notification, not one per observation`() {
        val blocked = state(inFlight = true, blocked = true)
        assertNull(TurnWatch.action(blocked, blocked, screenVisible = false))
    }

    @Test
    fun `nothing is posted while the screen is up, and what is up comes down`() {
        // A turn still running, the user watching it, nothing posted yet: nothing to do.
        assertNull(TurnWatch.action(state(inFlight = true), state(inFlight = true), screenVisible = true))
        // A notification is up and the user has come back to the conversation: take it down,
        // whether or not the turn that raised it is still running.
        assertEquals(Action.Clear, TurnWatch.action(state(inFlight = true, notified = true), state(inFlight = true), screenVisible = true))
        assertEquals(Action.Clear, TurnWatch.action(state(notified = true), state(), screenVisible = true))
        // A turn that ended while the user was watching the whole time: nothing to take down.
        assertNull(TurnWatch.action(state(inFlight = true), state(), screenVisible = true))
    }

    @Test
    fun `a delegated sub-session posts nothing`() {
        assertNull(
            TurnWatch.action(
                state(inFlight = true),
                state(inFlight = false, onScreenContext = false),
                screenVisible = false,
            ),
        )
        assertNull(
            TurnWatch.action(
                state(inFlight = true, onScreenContext = false),
                state(inFlight = true, blocked = true, onScreenContext = false),
                screenVisible = false,
            ),
        )
    }
}
