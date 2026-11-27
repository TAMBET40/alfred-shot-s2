package ee.alfredgames.shots2;

final class IntroSequence {
    static final int FOREST = 0;
    static final int HOUSE = 1;
    static final int DESK = 2;
    static final int PHOENIX = 3;
    static final int DEBIAN = 4;
    static final int PASSWORD = 5;
    static final int SEARCH_PARROT = 6;
    static final int PARROT_BOOT = 7;
    static final int SIGNAL_SEARCH = 8;
    static final int KERNEL_PANIC = 9;
    static final int DOOR_SLAM = 10;
    static final int MONSTER = 11;
    static final int FALL = 12;

    private static final long[] SCENE_DURATIONS = {
            5000, 4500, 3600, 3800, 3600, 3200, 4200,
            4200, 4000, 3000, 3000, 5000, 4000
    };

    private volatile long startedAt = -1L;
    private volatile long pausedAt = -1L;

    void start(long now) {
        startedAt = now;
        pausedAt = -1L;
    }

    void pause(long now) {
        if (isRunning() && pausedAt < 0 && !isComplete(now)) pausedAt = now;
    }

    void resume(long now) {
        if (pausedAt < 0) return;
        startedAt += Math.max(0, now - pausedAt);
        pausedAt = -1L;
    }

    void skip() {
        startedAt = -1L;
        pausedAt = -1L;
    }

    boolean isRunning() {
        return startedAt >= 0;
    }

    boolean isComplete(long now) {
        return isRunning() && elapsed(now) >= totalDuration();
    }

    int scene(long now) {
        long remaining = elapsed(now);
        for (int scene = 0; scene < SCENE_DURATIONS.length; scene++) {
            if (remaining < SCENE_DURATIONS[scene]) return scene;
            remaining -= SCENE_DURATIONS[scene];
        }
        return FALL;
    }

    float sceneProgress(long now) {
        long remaining = elapsed(now);
        for (long duration : SCENE_DURATIONS) {
            if (remaining < duration) return remaining / (float) duration;
            remaining -= duration;
        }
        return 1f;
    }

    private long elapsed(long now) {
        if (!isRunning()) return 0;
        long currentTime = pausedAt >= 0 ? pausedAt : now;
        return Math.max(0, currentTime - startedAt);
    }

    private long totalDuration() {
        long total = 0;
        for (long duration : SCENE_DURATIONS) total += duration;
        return total;
    }
}
