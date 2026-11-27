package ee.alfredgames.shots2;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public final class BitmapSamplingTest {
    @Test
    public void keepsFullResolutionWhenTargetNeedsIt() {
        assertEquals(1, BitmapSampling.inSampleSize(2031, 1398, 1524, 1049));
    }

    @Test
    public void downsamplesForSmallDisplaysWithoutUndersampling() {
        assertEquals(2, BitmapSampling.inSampleSize(2031, 1398, 800, 550));
        assertEquals(4, BitmapSampling.inSampleSize(2031, 1398, 400, 275));
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidImageDimensions() {
        BitmapSampling.inSampleSize(0, 1398, 400, 275);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsInvalidTargetDimensions() {
        BitmapSampling.inSampleSize(2031, 1398, 400, 0);
    }
}
