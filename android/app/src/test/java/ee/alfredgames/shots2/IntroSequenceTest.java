package ee.alfredgames.shots2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class IntroSequenceTest {
    @Test
    public void scenesAdvanceAndFinishInOrder() {
        IntroSequence intro = new IntroSequence();
        intro.start(100);

        assertEquals(IntroSequence.FOREST, intro.scene(100));
        assertEquals(IntroSequence.HOUSE, intro.scene(5101));
        assertEquals(IntroSequence.FALL, intro.scene(60000));
        assertTrue(intro.isComplete(60000));
    }

    @Test
    public void pausingFreezesTheSceneAndSkipStopsTheIntro() {
        IntroSequence intro = new IntroSequence();
        intro.start(100);
        intro.pause(500);

        assertEquals(IntroSequence.FOREST, intro.scene(10000));
        assertEquals(400f / 5000f, intro.sceneProgress(10000), 0.001f);

        intro.resume(10000);
        assertEquals(IntroSequence.FOREST, intro.scene(12200));
        intro.skip();
        assertFalse(intro.isRunning());
    }
}
