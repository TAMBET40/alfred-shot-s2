package ee.alfredgames.shots2;

final class RoundBriefing {
    static final long DURATION_MILLIS = 4000L;

    private long startedAt = -1L;
    private long pausedAt = -1L;
    private int liveRounds;
    private int blankRounds;

    void start(GameState state, long now) {
        startedAt = now;
        pausedAt = -1L;
        liveRounds = state.liveRounds();
        blankRounds = state.remaining() - liveRounds;
    }

    void pause(long now) {
        if (pausedAt < 0 && isVisible(now)) pausedAt = now;
    }

    void resume(long now) {
        if (pausedAt < 0) return;
        startedAt += Math.max(0, now - pausedAt);
        pausedAt = -1L;
    }

    boolean isVisible(long now) {
        long currentTime = pausedAt >= 0 ? pausedAt : now;
        return startedAt >= 0 && currentTime >= startedAt
                && currentTime - startedAt < DURATION_MILLIS;
    }

    int secondsRemaining(long now) {
        if (!isVisible(now)) return 0;
        long currentTime = pausedAt >= 0 ? pausedAt : now;
        return (int) ((DURATION_MILLIS - (currentTime - startedAt) + 999) / 1000);
    }

    int liveRounds() {
        return liveRounds;
    }

    int blankRounds() {
        return blankRounds;
    }
}
