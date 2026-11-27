package ee.alfredgames.shots2;

final class ShotGeometry {
    private ShotGeometry() {
    }

    static float angle(String shooter, String target) {
        if ("player".equals(shooter) && "rival".equals(target)
                || "rival".equals(shooter) && "rival".equals(target)) {
            return 0f;
        }
        if ("player".equals(shooter) && "self".equals(target)
                || "rival".equals(shooter) && "player".equals(target)) {
            return (float) Math.PI;
        }
        throw new IllegalArgumentException("Invalid shot: " + shooter + " -> " + target);
    }
}
