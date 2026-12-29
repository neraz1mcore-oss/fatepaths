package dev.fatepaths.core;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;

/** Всё RPG-состояние игрока. Сохраняется вместе с миром и переживает смерть. */
public class RpgData implements INBTSerializable<CompoundTag> {
    public int level = 1;
    public int xp = 0;
    public int points = 3;
    public double mana = 100;
    public final int[] stats = new int[Stat.values().length];
    public RpgClass rpgClass = RpgClass.NONE;
    public Faction faction = Faction.NONE;
    public int reputation = 0;
    public final long[] readyAt = new long[2];

    public int stat(Stat s) { return stats[s.ordinal()]; }
    public int xpToNext() { return 50 + level * level * 8 + level * 20; }
    public int factionRank() { return faction == Faction.NONE ? 0 : Faction.rankFor(reputation); }
    public boolean is(Faction f, int minRank) { return faction == f && factionRank() >= minRank; }

    public double maxMana() {
        return 100 + stat(Stat.INTELLECT) * 6 + (rpgClass == RpgClass.MAGE ? 50 : 0);
    }

    public double manaPerSecond() {
        return 1.5 + stat(Stat.SPIRIT) * 0.25;
    }

    /** Множитель силы умений. */
    public float power() {
        return 1f + stat(Stat.INTELLECT) * 0.03f + level * 0.01f;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        t.putInt("level", level);
        t.putInt("xp", xp);
        t.putInt("points", points);
        t.putDouble("mana", mana);
        t.putIntArray("stats", stats.clone());
        t.putInt("class", rpgClass.ordinal());
        t.putInt("faction", faction.ordinal());
        t.putInt("rep", reputation);
        t.putLong("cd0", readyAt[0]);
        t.putLong("cd1", readyAt[1]);
        return t;
    }

    public void load(CompoundTag t) {
        level = Math.max(1, t.getInt("level"));
        xp = t.getInt("xp");
        points = t.getInt("points");
        mana = t.getDouble("mana");
        int[] s = t.getIntArray("stats");
        for (int i = 0; i < stats.length; i++) stats[i] = i < s.length ? s[i] : 0;
        rpgClass = RpgClass.byId(t.getInt("class"));
        faction = Faction.byId(t.getInt("faction"));
        reputation = t.getInt("rep");
        readyAt[0] = t.getLong("cd0");
        readyAt[1] = t.getLong("cd1");
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) { return save(); }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) { load(tag); }
}
