package dev.fatepaths;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Настройки: config/fatepaths-common.toml */
public final class Config {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue XP_MULTIPLIER;
    public static final ModConfigSpec.IntValue POINTS_PER_LEVEL;
    public static final ModConfigSpec.IntValue MAX_LEVEL;
    public static final ModConfigSpec.BooleanValue ELITE_MOBS;
    public static final ModConfigSpec.IntValue BLOCKS_PER_MOB_LEVEL;
    public static final ModConfigSpec.DoubleValue DEATH_XP_LOSS;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        XP_MULTIPLIER = b.comment("Множитель опыта RPG").defineInRange("xpMultiplier", 1.0, 0.1, 20.0);
        POINTS_PER_LEVEL = b.comment("Очков характеристик за уровень").defineInRange("pointsPerLevel", 3, 1, 10);
        MAX_LEVEL = b.comment("Максимальный уровень").defineInRange("maxLevel", 60, 5, 200);
        ELITE_MOBS = b.comment("Уровни монстров растут вдали от спавна").define("eliteMobs", true);
        BLOCKS_PER_MOB_LEVEL = b.comment("Блоков на один уровень монстра").defineInRange("blocksPerMobLevel", 250, 50, 10000);
        DEATH_XP_LOSS = b.comment("Доля опыта уровня, теряемая при смерти").defineInRange("deathXpLoss", 0.25, 0.0, 1.0);
        SPEC = b.build();
    }

    private Config() {}
}
