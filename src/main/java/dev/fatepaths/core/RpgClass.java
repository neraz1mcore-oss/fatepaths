package dev.fatepaths.core;

public enum RpgClass {
    NONE("none", 0, 0),
    WARRIOR("warrior", 20, 30),
    RANGER("ranger", 25, 30),
    MAGE("mage", 30, 45),
    ROGUE("rogue", 20, 35),
    CLERIC("cleric", 35, 50);

    public static final int SECOND_ABILITY_LEVEL = 5;
    public final String key;
    private final int cost1;
    private final int cost2;

    RpgClass(String key, int cost1, int cost2) {
        this.key = key;
        this.cost1 = cost1;
        this.cost2 = cost2;
    }

    public int manaCost(int slot) { return slot == 0 ? cost1 : cost2; }
    public int cooldownTicks(int slot) { return slot == 0 ? 20 * 8 : 20 * 30; }

    public static RpgClass byId(int i) {
        return i >= 0 && i < values().length ? values()[i] : NONE;
    }
}
