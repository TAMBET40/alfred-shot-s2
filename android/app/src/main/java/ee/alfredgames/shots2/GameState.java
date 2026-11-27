package ee.alfredgames.shots2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

final class GameState {
    static final int HEALTH = 5;
    static final int CHAMBER_SIZE = 6;
    static final String CIGARETTE = "cigarette";
    static final String GLASS = "glass";
    static final String HANDCUFFS = "handcuffs";
    static final String SAW = "saw";
    static final String BEER = "beer";
    static final String[] ITEM_TYPES = {CIGARETTE, GLASS, HANDCUFFS, SAW, BEER};

    enum Item {
        CIGARETTE, GLASS, HANDCUFFS, SAW, BEER
    }

    private static final Item[] ITEMS = Item.values();

    int round = 0;
    int playerHealth;
    int rivalHealth;
    int chamberIndex;
    boolean gameOver;
    String turn;
    boolean sawActive;
    boolean rivalCuffed;
    private final java.util.EnumMap<Item, Integer> items =
            new java.util.EnumMap<>(Item.class);
    private final Random random;
    private final List<Boolean> chamber = new ArrayList<>(CHAMBER_SIZE);

    GameState() {
        this(new Random());
    }

    GameState(Random random) {
        this.random = random;
        playerHealth = HEALTH;
        rivalHealth = HEALTH;
        for (Item item : ITEMS) items.put(item, 0);
        loadChamber();
    }

    void newGame() {
        round++;
        playerHealth = HEALTH;
        rivalHealth = HEALTH;
        gameOver = false;
        sawActive = false;
        rivalCuffed = false;
        clearItems();
        loadChamber();
        awardRoundItems();
    }

    void loadChamber() {
        chamber.clear();
        int liveRounds = 2 + random.nextInt(3);
        for (int i = 0; i < liveRounds; i++) chamber.add(true);
        while (chamber.size() < CHAMBER_SIZE) chamber.add(false);
        Collections.shuffle(chamber, random);
        chamberIndex = 0;
        turn = "player";
    }

    int remaining() {
        return CHAMBER_SIZE - chamberIndex;
    }

    int liveRounds() {
        int count = 0;
        for (int i = chamberIndex; i < chamber.size(); i++) {
            if (chamber.get(i)) count++;
        }
        return count;
    }

    boolean nextRoundIsLive() {
        return remaining() > 0 && chamber.get(chamberIndex);
    }

    String fire(String shooter, String target) {
        if (!("player".equals(shooter) || "rival".equals(shooter))) {
            throw new IllegalArgumentException("Unknown shooter: " + shooter);
        }
        boolean validTarget = "player".equals(shooter)
                ? "self".equals(target) || "rival".equals(target)
                : "player".equals(target) || "rival".equals(target);
        if (!validTarget) {
            throw new IllegalArgumentException("Unknown target: " + target);
        }
        if (gameOver || !turn.equals(shooter) || remaining() == 0) return null;

        boolean live = chamber.get(chamberIndex++);
        boolean selfShot = "self".equals(target)
                || ("rival".equals(shooter) && "rival".equals(target));
        String message;

        if (live && "rival".equals(target)) {
            int damage = "player".equals(shooter) && sawActive ? 2 : 1;
            rivalHealth = Math.max(0, rivalHealth - damage);
            message = "rival".equals(shooter) ? "RIVAL_SELF_HIT" : "DIRECT_HIT";
        } else if (live) {
            int damage = "player".equals(shooter) && sawActive ? 2 : 1;
            playerHealth = Math.max(0, playerHealth - damage);
            message = "rival".equals(shooter) ? "RIVAL_HIT_YOU" : "SELF_HIT";
        } else if (selfShot) {
            message = "rival".equals(shooter) ? "BLANK_RIVAL_KEEP" : "BLANK_KEEP";
        } else {
            message = "rival".equals(shooter) ? "RIVAL_BLANK" : "PLAYER_BLANK";
        }
        if ("player".equals(shooter)) sawActive = false;

        if (playerHealth == 0 || rivalHealth == 0) {
            gameOver = true;
            turn = "game_over";
        } else if (remaining() == 0) {
            turn = "reload";
        } else if (!live && selfShot) {
            turn = shooter;
        } else {
            turn = "rival".equals(shooter) ? "player" : "rival";
        }
        return message;
    }

    void setChamberForTest(boolean... rounds) {
        if (rounds.length != CHAMBER_SIZE) {
            throw new IllegalArgumentException("Chamber must contain exactly 6 rounds");
        }
        chamber.clear();
        for (boolean live : rounds) chamber.add(live);
        chamberIndex = 0;
        turn = "player";
        gameOver = false;
    }

    int itemCount(String itemName) {
        Item item = itemFromName(itemName);
        return items.get(item);
    }

    void clearItems() {
        for (Item item : ITEMS) items.put(item, 0);
    }

    void itemsForTest(String itemName, int count) {
        Item item = itemFromName(itemName);
        items.put(item, count);
    }

    void awardRoundItems() {
        if (round >= 2) {
            items.put(Item.CIGARETTE, items.get(Item.CIGARETTE) + 1);
            items.put(Item.GLASS, items.get(Item.GLASS) + 1);
        }
        for (int i = 0; i < 2; i++) {
            Item item = ITEMS[random.nextInt(ITEMS.length)];
            items.put(item, items.get(item) + 1);
        }
    }

    String useItem(String itemName) {
        if (!"player".equals(turn) || gameOver) return null;
        Item item = itemFromName(itemName);
        if (items.get(item) <= 0) return null;

        if (item == Item.CIGARETTE) {
            if (playerHealth >= HEALTH) return null;
            items.put(item, items.get(item) - 1);
            playerHealth++;
            return "CIGARETTE_USED";
        }
        if (item == Item.GLASS) {
            items.put(item, items.get(item) - 1);
            return nextRoundIsLive() ? "GLASS_LIVE" : "GLASS_BLANK";
        }
        if (item == Item.HANDCUFFS) {
            items.put(item, items.get(item) - 1);
            rivalCuffed = true;
            return "HANDCUFFS_USED";
        }
        if (item == Item.SAW) {
            items.put(item, items.get(item) - 1);
            sawActive = true;
            return "SAW_USED";
        }
        items.put(item, items.get(item) - 1);
        if (remaining() == 0) {
            turn = "reload";
        } else {
            chamberIndex++;
            if (remaining() == 0) turn = "reload";
        }
        return "BEER_USED";
    }

    private Item itemFromName(String itemName) {
        for (Item item : ITEMS) {
            if (item.name().equalsIgnoreCase(itemName)) return item;
        }
        throw new IllegalArgumentException("Unknown item: " + itemName);
    }

    String snapshotChamber() {
        StringBuilder result = new StringBuilder(CHAMBER_SIZE);
        for (boolean live : chamber) {
            result.append(live ? '1' : '0');
        }
        return result.toString();
    }

    String snapshotItems() {
        StringBuilder result = new StringBuilder(ITEMS.length);
        for (Item item : ITEMS) {
            int count = items.get(item);
            if (count < 10) result.append((char) ('0' + count));
            else result.append((char) ('A' + Math.min(count - 10, 5)));
        }
        return result.toString();
    }

    void restoreItems(String savedItems, boolean savedSawActive,
                      boolean savedRivalCuffed) {
        if (savedItems == null || savedItems.length() != ITEMS.length) {
            throw new IllegalArgumentException("Invalid saved items");
        }
        for (int i = 0; i < savedItems.length(); i++) {
            char count = savedItems.charAt(i);
            if ((count < '0' || count > '9') && (count < 'A' || count > 'F')) {
                throw new IllegalArgumentException("Invalid saved item count");
            }
        }
        for (int i = 0; i < savedItems.length(); i++) {
            char count = savedItems.charAt(i);
            int value = count <= '9' ? count - '0' : count - 'A' + 10;
            items.put(ITEMS[i], value);
        }
        sawActive = savedSawActive;
        rivalCuffed = savedRivalCuffed;
    }

    void restoreSnapshot(int savedRound, int savedPlayerHealth, int savedRivalHealth,
                         int savedChamberIndex, boolean savedGameOver,
                         String savedTurn, String savedChamber) {
        if (savedPlayerHealth < 0 || savedPlayerHealth > HEALTH
                || savedRivalHealth < 0 || savedRivalHealth > HEALTH
                || savedChamberIndex < 0 || savedChamberIndex > CHAMBER_SIZE
                || savedChamber == null || savedChamber.length() != CHAMBER_SIZE
                || savedRound < 0) {
            throw new IllegalArgumentException("Invalid saved game state");
        }
        for (int i = 0; i < savedChamber.length(); i++) {
            char round = savedChamber.charAt(i);
            if (round != '0' && round != '1') {
                throw new IllegalArgumentException("Invalid saved chamber");
            }
        }
        boolean validTurn = "player".equals(savedTurn) || "rival".equals(savedTurn)
                || "reload".equals(savedTurn) || "game_over".equals(savedTurn);
        if (!validTurn) throw new IllegalArgumentException("Invalid saved turn");
        boolean savedTurnIsGameOver = "game_over".equals(savedTurn);
        boolean depleted = savedPlayerHealth == 0 || savedRivalHealth == 0;
        if (savedGameOver != savedTurnIsGameOver || savedGameOver != depleted
                || (!savedGameOver
                && ("reload".equals(savedTurn) != (savedChamberIndex == CHAMBER_SIZE)))) {
            throw new IllegalArgumentException("Inconsistent saved game state");
        }

        round = savedRound;
        playerHealth = savedPlayerHealth;
        rivalHealth = savedRivalHealth;
        chamberIndex = savedChamberIndex;
        gameOver = savedGameOver;
        turn = savedTurn;
        chamber.clear();
        for (int i = 0; i < savedChamber.length(); i++) {
            chamber.add(savedChamber.charAt(i) == '1');
        }
    }
}
