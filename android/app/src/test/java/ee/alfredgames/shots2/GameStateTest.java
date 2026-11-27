package ee.alfredgames.shots2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Random;

public final class GameStateTest {
    @Test
    public void nextRoundIsLiveTracksChamberIndex() {
        GameState state = new GameState();
        state.setChamberForTest(false, true, true, false, false, false);

        assertFalse(state.nextRoundIsLive());
        state.fire("player", "rival");
        assertTrue(state.nextRoundIsLive());
        state.fire("rival", "player");
        assertTrue(state.nextRoundIsLive());
    }

    @Test
    public void blankSelfShotKeepsPlayersTurn() {
        GameState state = new GameState();
        state.setChamberForTest(false, true, true, false, false, false);

        assertEquals("BLANK_KEEP", state.fire("player", "self"));
        assertEquals("player", state.turn);
        assertEquals(GameState.HEALTH, state.playerHealth);
        assertEquals(GameState.CHAMBER_SIZE - 1, state.remaining());
    }

    @Test
    public void blankShotAtRivalPassesTurn() {
        GameState state = new GameState();
        state.setChamberForTest(false, true, true, false, false, false);

        assertEquals("PLAYER_BLANK", state.fire("player", "rival"));
        assertEquals("rival", state.turn);
        assertEquals(GameState.HEALTH, state.rivalHealth);
    }

    @Test
    public void liveShotAtRivalReducesHealthAndPassesTurn() {
        GameState state = new GameState();
        state.setChamberForTest(true, false, false, false, false, false);

        assertEquals("DIRECT_HIT", state.fire("player", "rival"));
        assertEquals(GameState.HEALTH - 1, state.rivalHealth);
        assertEquals("rival", state.turn);
    }

    @Test
    public void liveRivalSelfShotReducesRivalHealth() {
        GameState state = new GameState();
        state.setChamberForTest(true, false, false, false, false, false);
        state.turn = "rival";

        assertEquals("RIVAL_SELF_HIT", state.fire("rival", "rival"));
        assertEquals(GameState.HEALTH, state.playerHealth);
        assertEquals(GameState.HEALTH - 1, state.rivalHealth);
        assertEquals("player", state.turn);
    }

    @Test
    public void liveRivalShotAtPlayerReducesPlayerHealth() {
        GameState state = new GameState();
        state.setChamberForTest(true, false, false, false, false, false);
        state.turn = "rival";

        assertEquals("RIVAL_HIT_YOU", state.fire("rival", "player"));
        assertEquals(GameState.HEALTH - 1, state.playerHealth);
        assertEquals(GameState.HEALTH, state.rivalHealth);
        assertEquals("player", state.turn);
    }

    @Test
    public void blankRivalSelfShotKeepsRivalsTurn() {
        GameState state = new GameState();
        state.setChamberForTest(false, true, true, false, false, false);
        state.turn = "rival";

        assertEquals("BLANK_RIVAL_KEEP", state.fire("rival", "rival"));
        assertEquals("rival", state.turn);
        assertEquals(GameState.HEALTH, state.rivalHealth);
    }

    @Test
    public void everyShooterAndTargetCombinationResolvesCorrectly() {
        assertShotOutcome("player", "self", true, "SELF_HIT",
                GameState.HEALTH - 1, GameState.HEALTH, "rival");
        assertShotOutcome("player", "self", false, "BLANK_KEEP",
                GameState.HEALTH, GameState.HEALTH, "player");
        assertShotOutcome("player", "rival", true, "DIRECT_HIT",
                GameState.HEALTH, GameState.HEALTH - 1, "rival");
        assertShotOutcome("player", "rival", false, "PLAYER_BLANK",
                GameState.HEALTH, GameState.HEALTH, "rival");
        assertShotOutcome("rival", "player", true, "RIVAL_HIT_YOU",
                GameState.HEALTH - 1, GameState.HEALTH, "player");
        assertShotOutcome("rival", "player", false, "RIVAL_BLANK",
                GameState.HEALTH, GameState.HEALTH, "player");
        assertShotOutcome("rival", "rival", true, "RIVAL_SELF_HIT",
                GameState.HEALTH, GameState.HEALTH - 1, "player");
        assertShotOutcome("rival", "rival", false, "BLANK_RIVAL_KEEP",
                GameState.HEALTH, GameState.HEALTH, "rival");
    }

    @Test
    public void playerLethalHitOnRivalEndsGame() {
        GameState state = new GameState();
        state.setChamberForTest(true, false, false, false, false, false);
        state.rivalHealth = 1;

        assertEquals("DIRECT_HIT", state.fire("player", "rival"));
        assertEquals(0, state.rivalHealth);
        assertTrue(state.gameOver);
        assertEquals("game_over", state.turn);
    }

    @Test
    public void exhaustedChamberCannotConsumeAnotherRound() {
        GameState state = new GameState();
        state.setChamberForTest(false, false, false, false, false, false);
        for (int i = 0; i < GameState.CHAMBER_SIZE; i++) {
            String shooter = state.turn;
            state.fire(shooter, "rival".equals(shooter) ? "player" : "rival");
        }

        assertNull(state.fire("player", "rival"));
        assertEquals(0, state.remaining());
        assertEquals("reload", state.turn);
        assertEquals(GameState.HEALTH, state.playerHealth);
        assertEquals(GameState.HEALTH, state.rivalHealth);
    }

    @Test
    public void rivalLethalSelfShotEndsGame() {
        GameState state = new GameState();
        state.setChamberForTest(true, false, false, false, false, false);
        state.turn = "rival";
        state.rivalHealth = 1;

        assertEquals("RIVAL_SELF_HIT", state.fire("rival", "rival"));
        assertTrue(state.gameOver);
        assertEquals("game_over", state.turn);
    }

    @Test
    public void outOfTurnShotDoesNotConsumeRound() {
        GameState state = new GameState();
        state.setChamberForTest(true, false, false, false, false, false);

        assertNull(state.fire("rival", "player"));
        assertEquals(GameState.CHAMBER_SIZE, state.remaining());
        assertEquals(GameState.HEALTH, state.playerHealth);
        assertEquals(GameState.HEALTH, state.rivalHealth);
        assertEquals("player", state.turn);
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidShooterIsRejected() {
        GameState state = new GameState();
        state.fire("unknown", "player");
    }

    @Test(expected = IllegalArgumentException.class)
    public void invalidTargetIsRejected() {
        GameState state = new GameState();
        state.fire("player", "unknown");
    }

    @Test(expected = IllegalArgumentException.class)
    public void playerCannotTargetPlayerByNameInsteadOfSelf() {
        new GameState().fire("player", "player");
    }

    @Test(expected = IllegalArgumentException.class)
    public void rivalCannotTargetSelfByName() {
        new GameState().fire("rival", "self");
    }

    @Test
    public void liveSelfShotEndsGameAtZeroHealth() {
        GameState state = new GameState();
        state.setChamberForTest(true, false, false, false, false, false);
        state.playerHealth = 1;

        assertEquals("SELF_HIT", state.fire("player", "self"));
        assertTrue(state.gameOver);
        assertEquals("game_over", state.turn);
        assertNull(state.fire("player", "rival"));
    }

    @Test
    public void lastRoundRequestsReload() {
        GameState state = new GameState();
        state.setChamberForTest(false, false, false, false, false, false);
        for (int i = 0; i < GameState.CHAMBER_SIZE; i++) {
            String shooter = state.turn;
            state.fire(shooter, "rival".equals(shooter) ? "player" : "rival");
        }

        assertEquals("reload", state.turn);
        assertEquals(0, state.remaining());
        state.loadChamber();
        assertEquals("player", state.turn);
        assertEquals(GameState.CHAMBER_SIZE, state.remaining());
    }

    @Test
    public void newGameRestoresHealthAndAdvancesRound() {
        GameState state = new GameState();
        assertEquals(0, state.round);

        state.newGame();
        assertEquals(1, state.round);
        state.playerHealth = 1;
        state.rivalHealth = 2;
        state.newGame();

        assertEquals(2, state.round);
        assertEquals(GameState.HEALTH, state.playerHealth);
        assertEquals(GameState.HEALTH, state.rivalHealth);
        assertFalse(state.gameOver);
    }

    @Test
    public void chamberAlwaysContainsTwoToFourLiveRounds() {
        GameState state = new GameState();
        for (int i = 0; i < 100; i++) {
            state.loadChamber();
            assertTrue(state.liveRounds() >= 2);
            assertTrue(state.liveRounds() <= 4);
            assertEquals(GameState.CHAMBER_SIZE, state.remaining());
        }
    }

    @Test
    public void snapshotRestoresExactChamberAndProgress() {
        GameState state = new GameState(new Random(9));
        state.setChamberForTest(true, false, true, false, false, true);
        state.fire("player", "rival");
        state.playerHealth = 3;
        state.rivalHealth = 2;

        String chamber = state.snapshotChamber();
        GameState restored = new GameState(new Random(1));
        restored.restoreSnapshot(state.round, state.playerHealth, state.rivalHealth,
                state.chamberIndex, state.gameOver, state.turn, chamber);

        assertEquals(state.round, restored.round);
        assertEquals(state.playerHealth, restored.playerHealth);
        assertEquals(state.rivalHealth, restored.rivalHealth);
        assertEquals(state.chamberIndex, restored.chamberIndex);
        assertEquals(state.gameOver, restored.gameOver);
        assertEquals(state.turn, restored.turn);
        assertEquals(chamber, restored.snapshotChamber());
    }

    @Test(expected = IllegalArgumentException.class)
    public void snapshotRejectsInvalidChamberCharacters() {
        new GameState().restoreSnapshot(1, 5, 5, 0, false,
                "player", "10120?");
    }

    @Test
    public void roundTwoAwardsCigaretteAndMagnifyingGlass() {
        GameState state = new GameState(new Random(7));
        state.newGame();
        state.newGame();

        assertTrue(state.itemCount(GameState.CIGARETTE) >= 1);
        assertTrue(state.itemCount(GameState.GLASS) >= 1);
    }

    @Test
    public void cigaretteRestoresOneHealthAndCostsOneItem() {
        GameState state = new GameState(new Random(3));
        state.playerHealth = 3;
        state.itemsForTest(GameState.CIGARETTE, 1);

        assertEquals("CIGARETTE_USED", state.useItem(GameState.CIGARETTE));
        assertEquals(4, state.playerHealth);
        assertEquals(0, state.itemCount(GameState.CIGARETTE));
    }

    @Test
    public void sawMakesNextLiveRivalHitDealTwoDamage() {
        GameState state = new GameState(new Random(4));
        state.setChamberForTest(true, false, false, false, false, false);
        state.itemsForTest(GameState.SAW, 1);
        state.useItem(GameState.SAW);

        assertEquals("DIRECT_HIT", state.fire("player", "rival"));
        assertEquals(3, state.rivalHealth);
        assertFalse(state.sawActive);
    }

    @Test
    public void sawAlsoMakesPlayerSelfHitDealTwoDamage() {
        GameState state = new GameState(new Random(8));
        state.setChamberForTest(true, false, false, false, false, false);
        state.itemsForTest(GameState.SAW, 1);
        state.useItem(GameState.SAW);

        assertEquals("SELF_HIT", state.fire("player", "self"));
        assertEquals(GameState.HEALTH - 2, state.playerHealth);
    }

    @Test
    public void savedInventoryRestoresCountsAndActiveEffects() {
        GameState state = new GameState(new Random(10));
        state.itemsForTest(GameState.CIGARETTE, 2);
        state.itemsForTest(GameState.BEER, 1);
        state.sawActive = true;
        state.rivalCuffed = true;

        GameState restored = new GameState(new Random(11));
        restored.restoreItems(state.snapshotItems(), state.sawActive, state.rivalCuffed);

        assertEquals(2, restored.itemCount(GameState.CIGARETTE));
        assertEquals(1, restored.itemCount(GameState.BEER));
        assertTrue(restored.sawActive);
        assertTrue(restored.rivalCuffed);
    }

    @Test
    public void savedInventoryPreservesCountsAboveNine() {
        GameState state = new GameState(new Random(12));
        state.itemsForTest(GameState.CIGARETTE, 12);
        state.itemsForTest(GameState.GLASS, 15);

        GameState restored = new GameState(new Random(13));
        restored.restoreItems(state.snapshotItems(), false, false);

        assertEquals(12, restored.itemCount(GameState.CIGARETTE));
        assertEquals(15, restored.itemCount(GameState.GLASS));
    }

    @Test
    public void beerEjectsNextRoundAndMagnifierPeeksItWithoutFiring() {
        GameState state = new GameState(new Random(5));
        state.setChamberForTest(true, false, false, false, false, false);
        state.itemsForTest(GameState.GLASS, 1);
        state.itemsForTest(GameState.BEER, 1);

        assertEquals("GLASS_LIVE", state.useItem(GameState.GLASS));
        assertEquals("BEER_USED", state.useItem(GameState.BEER));
        assertEquals(5, state.remaining());
        assertEquals(GameState.HEALTH, state.playerHealth);
        assertEquals(GameState.HEALTH, state.rivalHealth);
    }

    @Test
    public void handcuffsCauseNextRivalTurnToBeSkipped() {
        GameState state = new GameState(new Random(6));
        state.itemsForTest(GameState.HANDCUFFS, 1);

        assertEquals("HANDCUFFS_USED", state.useItem(GameState.HANDCUFFS));
        assertTrue(state.rivalCuffed);
    }

    @Test
    public void unavailableItemsCannotChangeState() {
        GameState state = new GameState(new Random(91));
        state.itemsForTest(GameState.CIGARETTE, 0);
        state.itemsForTest(GameState.GLASS, 0);
        state.itemsForTest(GameState.HANDCUFFS, 0);
        state.itemsForTest(GameState.SAW, 0);
        state.itemsForTest(GameState.BEER, 0);

        for (String item : GameState.ITEM_TYPES) {
            assertNull(state.useItem(item));
        }
        assertEquals(GameState.HEALTH, state.playerHealth);
        assertFalse(state.sawActive);
        assertFalse(state.rivalCuffed);
    }

    @Test
    public void cigaretteCannotBeUsedAtFullHealth() {
        GameState state = new GameState(new Random(92));
        state.itemsForTest(GameState.CIGARETTE, 1);

        assertNull(state.useItem(GameState.CIGARETTE));
        assertEquals(1, state.itemCount(GameState.CIGARETTE));
    }

    @Test
    public void beerLastRoundRequestsReloadWithoutChangingHealth() {
        GameState state = new GameState(new Random(93));
        state.setChamberForTest(false, false, false, false, false, true);
        state.chamberIndex = GameState.CHAMBER_SIZE - 1;
        state.turn = "player";
        state.itemsForTest(GameState.BEER, 1);

        assertEquals("BEER_USED", state.useItem(GameState.BEER));
        assertEquals("reload", state.turn);
        assertEquals(0, state.remaining());
        assertEquals(GameState.HEALTH, state.playerHealth);
        assertEquals(GameState.HEALTH, state.rivalHealth);
    }

    @Test
    public void sawDoesNotCarryIntoBlankRound() {
        GameState state = new GameState(new Random(94));
        state.setChamberForTest(false, true, false, false, false, false);
        state.itemsForTest(GameState.SAW, 1);
        state.useItem(GameState.SAW);

        assertEquals("PLAYER_BLANK", state.fire("player", "rival"));
        assertFalse(state.sawActive);
    }

    @Test
    public void invalidSnapshotGameOverCombinationsAreRejected() {
        assertSnapshotRejected(-1, 5, 5, 0, false, "player", "000000");
        assertSnapshotRejected(1, 6, 5, 0, false, "player", "000000");
        assertSnapshotRejected(1, 5, 5, 6, false, "player", "000000");
        assertSnapshotRejected(1, 0, 5, 0, false, "game_over", "000000");
        assertSnapshotRejected(1, 5, 5, 0, true, "player", "000000");
        assertSnapshotRejected(1, 5, 5, 0, false, "unknown", "000000");
    }

    @Test
    public void randomizedDuelsAlwaysReachGameOver() {
        for (int seed = 0; seed < 10000; seed++) {
            Random random = new Random(seed);
            GameState state = new GameState(random);
            state.newGame();
            assertValidState(state);

            int actions = 0;
            while (!state.gameOver && actions++ < 500) {
                if ("reload".equals(state.turn)) {
                    state.loadChamber();
                    assertValidState(state);
                    continue;
                }

                String shooter = state.turn;
                String target;
                if ("player".equals(shooter)) {
                    target = random.nextBoolean() ? "self" : "rival";
                } else {
                    target = random.nextBoolean() ? "rival" : "player";
                }
                assertTrue(state.fire(shooter, target) != null);
                assertValidState(state);
            }

            assertTrue("Game did not finish for seed " + seed, state.gameOver);
            assertTrue(actions < 500);
        }
    }

    @Test
    public void highVolumeDuelsRemainValidAfterItemAndSnapshotStress() {
        for (int seed = 0; seed < 100000; seed++) {
            Random random = new Random(seed);
            GameState state = new GameState(random);
            state.newGame();

            int actions = 0;
            while (!state.gameOver && actions++ < 1000) {
                if ("reload".equals(state.turn)) {
                    state.loadChamber();
                    state.awardRoundItems();
                    assertValidState(state);
                    continue;
                }

                if ("player".equals(state.turn) && random.nextInt(4) == 0) {
                    for (String item : GameState.ITEM_TYPES) {
                        if (state.itemCount(item) > 0) {
                            state.useItem(item);
                            assertValidState(state);
                            break;
                        }
                    }
                }

                String shooter = state.turn;
                if ("reload".equals(shooter)) {
                    state.loadChamber();
                    state.awardRoundItems();
                    assertValidState(state);
                    continue;
                }
                if ("game_over".equals(shooter)) break;
                String target = "player".equals(shooter)
                        ? (random.nextBoolean() ? "self" : "rival")
                        : (random.nextBoolean() ? "rival" : "player");
                state.fire(shooter, target);
                assertValidState(state);

                if (actions % 37 == 0 && !state.gameOver) {
                    GameState restored = new GameState(new Random(seed + 50000));
                    restored.restoreSnapshot(state.round, state.playerHealth, state.rivalHealth,
                            state.chamberIndex, state.gameOver, state.turn,
                            state.snapshotChamber());
                    restored.restoreItems(state.snapshotItems(),
                            state.sawActive, state.rivalCuffed);
                    assertValidState(restored);
                }
            }

            assertTrue("Stress duel did not finish for seed " + seed
                    + " turn=" + state.turn
                    + " health=" + state.playerHealth + "/" + state.rivalHealth
                    + " remaining=" + state.remaining()
                    + " saw=" + state.sawActive
                    + " cuff=" + state.rivalCuffed,
                    state.gameOver);
        }
    }

    private void assertSnapshotRejected(int round, int playerHealth,
                                        int rivalHealth, int chamberIndex,
                                        boolean gameOver, String turn,
                                        String chamber) {
        try {
            new GameState(new Random(100)).restoreSnapshot(round, playerHealth,
                    rivalHealth, chamberIndex, gameOver, turn, chamber);
            org.junit.Assert.fail("Invalid snapshot was accepted");
        } catch (IllegalArgumentException expected) {
            // Expected for corrupted or inconsistent save data.
        }
    }

    private void assertValidState(GameState state) {
        assertTrue(state.playerHealth >= 0 && state.playerHealth <= GameState.HEALTH);
        assertTrue(state.rivalHealth >= 0 && state.rivalHealth <= GameState.HEALTH);
        assertTrue(state.remaining() >= 0 && state.remaining() <= GameState.CHAMBER_SIZE);
        assertTrue(state.liveRounds() >= 0 && state.liveRounds() <= state.remaining());
        assertTrue("player".equals(state.turn) || "rival".equals(state.turn)
                || "reload".equals(state.turn) || "game_over".equals(state.turn));
        if (state.gameOver) {
            assertEquals("game_over", state.turn);
            assertTrue(state.playerHealth == 0 || state.rivalHealth == 0);
        }
    }

    private void assertShotOutcome(String shooter, String target, boolean live,
                                   String expectedMessage, int expectedPlayerHealth,
                                   int expectedRivalHealth, String expectedTurn) {
        GameState state = new GameState(new Random(1));
        state.setChamberForTest(live, false, false, false, false, false);
        state.turn = shooter;

        assertEquals(expectedMessage, state.fire(shooter, target));
        assertEquals(expectedPlayerHealth, state.playerHealth);
        assertEquals(expectedRivalHealth, state.rivalHealth);
        assertEquals(expectedTurn, state.turn);
        assertEquals(GameState.CHAMBER_SIZE - 1, state.remaining());
        assertFalse(state.gameOver);
    }

}
