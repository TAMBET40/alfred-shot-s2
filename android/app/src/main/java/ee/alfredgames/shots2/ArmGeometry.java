package ee.alfredgames.shots2;

final class ArmGeometry {
    private static final float ELBOW_POSITION = 0.55f;

    private ArmGeometry() {
    }

    static float elbowX(float shoulderX, float handX, float bendX) {
        return shoulderX + (handX - shoulderX) * ELBOW_POSITION + bendX;
    }

    static float elbowY(float shoulderY, float handY, float bendY) {
        return shoulderY + (handY - shoulderY) * ELBOW_POSITION + bendY;
    }
}
