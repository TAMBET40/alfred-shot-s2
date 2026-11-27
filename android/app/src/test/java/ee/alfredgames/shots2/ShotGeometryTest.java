package ee.alfredgames.shots2;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class ShotGeometryTest {
    @Test
    public void playerAimsAtRival() {
        assertEquals(0f, ShotGeometry.angle("player", "rival"), 0f);
    }

    @Test
    public void playerAimsAtSelf() {
        assertEquals((float) Math.PI, ShotGeometry.angle("player", "self"), 0f);
    }

    @Test
    public void rivalAimsAtItself() {
        assertEquals(0f, ShotGeometry.angle("rival", "rival"), 0f);
    }

    @Test
    public void rivalAimsAtPlayer() {
        assertEquals((float) Math.PI, ShotGeometry.angle("rival", "player"), 0f);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidTarget() {
        ShotGeometry.angle("rival", "self");
    }
}
