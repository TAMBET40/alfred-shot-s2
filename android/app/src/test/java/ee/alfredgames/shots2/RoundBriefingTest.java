package ee.alfredgames.shots2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class RoundBriefingTest {
    @Test
    public void briefingExpiresAfterFourSeconds() {
        GameState state = new GameState();
        RoundBriefing briefing = new RoundBriefing();
        briefing.start(state, 1000);

        assertTrue(briefing.isVisible(1000));
        assertEquals(4, briefing.secondsRemaining(1000));
        assertTrue(briefing.isVisible(4999));
        assertEquals(1, briefing.secondsRemaining(4999));
        assertFalse(briefing.isVisible(5000));
        assertEquals(0, briefing.secondsRemaining(5000));
    }

    @Test
    public void briefingKeepsTheCountsFromWhenTheChamberWasLoaded() {
        GameState state = new GameState();
        state.setChamberForTest(true, false, true, false, false, true);
        RoundBriefing briefing = new RoundBriefing();
        briefing.start(state, 10);

        state.fire("player", "rival");

        assertEquals(3, briefing.liveRounds());
        assertEquals(3, briefing.blankRounds());
    }

    @Test
    public void briefingTimerPausesWhileTheGameIsHidden() {
        RoundBriefing briefing = new RoundBriefing();
        briefing.start(new GameState(), 1000);
        briefing.pause(2000);

        assertTrue(briefing.isVisible(9000));
        assertEquals(3, briefing.secondsRemaining(9000));

        briefing.resume(9000);
        assertTrue(briefing.isVisible(11999));
        assertFalse(briefing.isVisible(12000));
    }
}
