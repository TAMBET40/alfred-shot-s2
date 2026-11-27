package ee.alfredgames.shots2;

final class ScreenTransform {
    static final float GAME_WIDTH = 900f;
    static final float GAME_HEIGHT = 620f;

    final float scale;
    final float scaleX;
    final float scaleY;
    final float offsetX;
    final float offsetY;

    ScreenTransform(int screenWidth, int screenHeight) {
        if (screenWidth <= 0 || screenHeight <= 0) {
            throw new IllegalArgumentException("Screen dimensions must be positive");
        }
        scaleX = screenWidth / GAME_WIDTH;
        scaleY = screenHeight / GAME_HEIGHT;
        scale = Math.min(scaleX, scaleY);
        offsetX = 0f;
        offsetY = 0f;
    }

    float toGameX(float screenX) {
        return (screenX - offsetX) / scaleX;
    }

    float toGameY(float screenY) {
        return (screenY - offsetY) / scaleY;
    }
}
