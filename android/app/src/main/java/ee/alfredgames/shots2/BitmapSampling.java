package ee.alfredgames.shots2;

final class BitmapSampling {
    private BitmapSampling() {
    }

    static int inSampleSize(int imageWidth, int imageHeight,
                            int targetWidth, int targetHeight) {
        if (imageWidth <= 0 || imageHeight <= 0 || targetWidth <= 0 || targetHeight <= 0) {
            throw new IllegalArgumentException("Image and target dimensions must be positive");
        }
        int sampleSize = 1;
        while (imageWidth / (sampleSize * 2) >= targetWidth
                && imageHeight / (sampleSize * 2) >= targetHeight) {
            sampleSize *= 2;
        }
        return sampleSize;
    }
}
