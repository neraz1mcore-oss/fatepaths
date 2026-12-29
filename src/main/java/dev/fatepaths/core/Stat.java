package dev.fatepaths.core;

public enum Stat {
    STRENGTH("strength"), AGILITY("agility"), ENDURANCE("endurance"),
    INTELLECT("intellect"), SPIRIT("spirit"), LUCK("luck");

    public static final int MAX = 50;
    public final String key;

    Stat(String key) { this.key = key; }
}
