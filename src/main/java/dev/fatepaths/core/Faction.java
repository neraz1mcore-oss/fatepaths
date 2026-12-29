package dev.fatepaths.core;

public enum Faction {
    NONE("none", 0xAAAAAA),
    DAWN("dawn", 0xFFD75E),
    GROVE("grove", 0x6BCB5A),
    ASH("ash", 0xB266D9);

    public static final int JOIN_LEVEL = 3;
    private static final int[] RANKS = {0, 100, 300, 700, 1500};
    public final String key;
    public final int color;

    Faction(String key, int color) {
        this.key = key;
        this.color = color;
    }

    public static int rankFor(int reputation) {
        int rank = 0;
        for (int i = 0; i < RANKS.length; i++) if (reputation >= RANKS[i]) rank = i;
        return rank;
    }

    /** Репутация для следующего ранга или -1, если ранг максимальный. */
    public static int nextRankAt(int reputation) {
        for (int r : RANKS) if (reputation < r) return r;
        return -1;
    }

    public static Faction byId(int i) {
        return i >= 0 && i < values().length ? values()[i] : NONE;
    }
}
