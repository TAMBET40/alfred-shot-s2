package ee.alfredgames.shots2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public final class ScreenTransformTest {
    @Test
    public void preservesAspectRatioAndCentersGameOnWideScreen() {
        ScreenTransform transform = new ScreenTransform(2400, 1080);
        assertEquals(2400f / ScreenTransform.GAME_WIDTH, transform.scaleX, 0.001f);
        assertEquals(1080f / ScreenTransform.GAME_HEIGHT, transform.scaleY, 0.001f);
        assertEquals(0f, transform.offsetX, 0.001f);
        assertEquals(0f, transform.offsetY, 0.001f);
        assertEquals(229f,
                transform.toGameX(229 * transform.scaleX), 0.001f);
        assertEquals(599f, transform.toGameY(599 * transform.scaleY), 0.001f);
    }

    @Test
    public void mapsCoordinatesOnSixteenByNineScreen() {
        ScreenTransform transform = new ScreenTransform(1920, 1080);

        assertEquals(0f, transform.offsetY, 0.001f);
        assertEquals(450f,
                transform.toGameX(transform.offsetX + 450 * transform.scaleX), 0.001f);
        assertEquals(310f, transform.toGameY(310 * transform.scaleY), 0.001f);
    }

    @Test
    public void centersGameVerticallyWhenViewIsNarrowerThanGame() {
        ScreenTransform transform = new ScreenTransform(1080, 1920);

        assertEquals(0f, transform.offsetX, 0.001f);
        assertEquals(0f, transform.offsetY, 0.001f);
        assertEquals(450f,
                transform.toGameX(540), 0.001f);
        assertEquals(310f,
                transform.toGameY(transform.offsetY + 310 * transform.scaleY), 0.001f);
    }

    @Test
    public void fillsWideScreenWithoutLetterbox() {
        ScreenTransform transform = new ScreenTransform(2400, 1080);
        assertEquals(0f, transform.offsetX, 0.001f);
        assertEquals(0f, transform.offsetY, 0.001f);
        assertEquals(0f, transform.toGameX(0), 0.001f);
        assertEquals(ScreenTransform.GAME_WIDTH,
                transform.toGameX(2400), 0.001f);
        assertEquals(ScreenTransform.GAME_HEIGHT,
                transform.toGameY(1080), 0.001f);
    }

    @Test
    public void gameBoundsFitAcrossCommonDisplayShapes() {
        int[][] sizes = {
                {2400, 1080}, {1920, 1080}, {2340, 1080}, {1080, 1920}, {800, 600}
        };
        for (int[] size : sizes) {
            ScreenTransform transform = new ScreenTransform(size[0], size[1]);
            float right = transform.offsetX + ScreenTransform.GAME_WIDTH * transform.scaleX;
            float bottom = transform.offsetY + ScreenTransform.GAME_HEIGHT * transform.scaleY;

            assertTrue(transform.scale > 0);
            assertTrue(transform.scaleX > 0);
            assertTrue(transform.scaleY > 0);
            assertTrue(transform.offsetX >= 0);
            assertTrue(transform.offsetY >= 0);
            assertTrue(right <= size[0] + 0.001f);
            assertTrue(bottom <= size[1] + 0.001f);
            assertEquals(0f, transform.toGameX(transform.offsetX), 0.001f);
            assertEquals(0f, transform.toGameY(transform.offsetY), 0.001f);
            assertEquals(ScreenTransform.GAME_WIDTH, transform.toGameX(right), 0.001f);
            assertEquals(ScreenTransform.GAME_HEIGHT, transform.toGameY(bottom), 0.001f);
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsZeroWidth() {
        new ScreenTransform(0, 620);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsZeroHeight() {
        new ScreenTransform(900, 0);
    }
}
