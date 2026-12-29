package dev.fatepaths.core;

import dev.fatepaths.Config;
import dev.fatepaths.FatePaths;
import dev.fatepaths.content.ModContent;
import dev.fatepaths.net.Network;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public final class Progression {
    private Progression() {}

    public static RpgData get(Player player) {
        return player.getData(ModContent.RPG_DATA);
    }

    public static void sync(ServerPlayer player) {
        Network.sync(player, get(player).save());
    }

    public static void addXp(ServerPlayer player, int amount) {
        RpgData d = get(player);
        int max = Config.MAX_LEVEL.get();
        if (d.level >= max || amount <= 0) return;
        d.xp += Math.max(1, (int) Math.round(amount * Config.XP_MULTIPLIER.get()));
        boolean levelled = false;
        while (d.level < max && d.xp >= d.xpToNext()) {
            d.xp -= d.xpToNext();
            d.level++;
            d.points += Config.POINTS_PER_LEVEL.get();
            levelled = true;
        }
        if (levelled) {
            applyAttributes(player);
            d.mana = d.maxMana();
            player.setHealth(player.getMaxHealth());
            player.sendSystemMessage(Component.translatable("msg.fatepaths.level_up", d.level));
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1f);
        }
        sync(player);
    }

    public static void addReputation(ServerPlayer player, Faction faction, int amount) {
        RpgData d = get(player);
        if (d.faction != faction) return;
        int before = d.factionRank();
        d.reputation = Math.max(0, d.reputation + amount);
        if (d.factionRank() > before) {
            player.sendSystemMessage(Component.translatable("msg.fatepaths.rank_up",
                    Component.translatable("rank.fatepaths." + d.factionRank())));
        }
        sync(player);
    }

    public static void spendPoint(ServerPlayer player, int statId) {
        RpgData d = get(player);
        if (statId < 0 || statId >= d.stats.length || d.points <= 0 || d.stats[statId] >= Stat.MAX) return;
        d.stats[statId]++;
        d.points--;
        applyAttributes(player);
        sync(player);
    }

    public static void chooseClass(ServerPlayer player, int id) {
        RpgData d = get(player);
        RpgClass c = RpgClass.byId(id);
        if (d.rpgClass != RpgClass.NONE || c == RpgClass.NONE) return;
        d.rpgClass = c;
        applyAttributes(player);
        sync(player);
    }

    public static void joinFaction(ServerPlayer player, int id) {
        RpgData d = get(player);
        Faction f = Faction.byId(id);
        if (f == Faction.NONE) {
            d.faction = Faction.NONE;
            d.reputation = 0;
        } else if (d.faction == Faction.NONE && d.level >= Faction.JOIN_LEVEL) {
            d.faction = f;
            d.reputation = 0;
        } else {
            return;
        }
        applyAttributes(player);
        sync(player);
    }

    /** Сброс класса и характеристик. Уровень остаётся. */
    public static void reset(ServerPlayer player) {
        RpgData d = get(player);
        java.util.Arrays.fill(d.stats, 0);
        d.points = 3 + (d.level - 1) * Config.POINTS_PER_LEVEL.get();
        d.rpgClass = RpgClass.NONE;
        applyAttributes(player);
        sync(player);
    }

    public static void applyAttributes(ServerPlayer p) {
        RpgData d = get(p);
        int str = d.stat(Stat.STRENGTH), agi = d.stat(Stat.AGILITY);
        int end = d.stat(Stat.ENDURANCE), luck = d.stat(Stat.LUCK);
        boolean warrior = d.rpgClass == RpgClass.WARRIOR, rogue = d.rpgClass == RpgClass.ROGUE;

        set(p, Attributes.ATTACK_DAMAGE, "damage", str * 0.25, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.BLOCK_BREAK_SPEED, "mining", str * 0.01, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(p, Attributes.MOVEMENT_SPEED, "speed", agi * 0.004 + (rogue ? 0.08 : 0), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(p, Attributes.ATTACK_SPEED, "attack_speed", agi * 0.01, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        set(p, Attributes.SAFE_FALL_DISTANCE, "fall", agi * 0.15, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.MAX_HEALTH, "health", end * 0.8 + (warrior ? 6 : 0), AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.KNOCKBACK_RESISTANCE, "knockback", end * 0.008, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.ARMOR, "armor", warrior ? 3 : 0, AttributeModifier.Operation.ADD_VALUE);
        set(p, Attributes.LUCK, "luck", luck * 0.1, AttributeModifier.Operation.ADD_VALUE);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        d.mana = Math.min(d.mana, d.maxMana());
    }

    private static void set(ServerPlayer p, Holder<Attribute> attribute, String name, double value,
                            AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attribute);
        if (inst == null) return;
        inst.removeModifier(FatePaths.id(name));
        if (value != 0) inst.addTransientModifier(new AttributeModifier(FatePaths.id(name), value, op));
    }
}
