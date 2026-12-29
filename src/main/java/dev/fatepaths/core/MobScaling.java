package dev.fatepaths.core;

import dev.fatepaths.Config;
import dev.fatepaths.FatePaths;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Чем дальше от спавна, тем сильнее монстры. */
public final class MobScaling {
    private static final String TAG = "fatepaths_level";

    private MobScaling() {}

    public static int levelOf(Entity e) {
        return e.getPersistentData().getInt(TAG);
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!Config.ELITE_MOBS.get() || !(event.getLevel() instanceof ServerLevel level)) return;
        if (!(event.getEntity() instanceof Mob mob) || !(mob instanceof Enemy)) return;
        if (mob.getPersistentData().contains(TAG)) return;

        BlockPos spawn = level.getSharedSpawnPos();
        double dx = mob.getX() - spawn.getX(), dz = mob.getZ() - spawn.getZ();
        int mobLevel = (int) (Math.sqrt(dx * dx + dz * dz) / Config.BLOCKS_PER_MOB_LEVEL.get());
        if (level.dimension() == Level.NETHER) mobLevel += 5;
        if (level.dimension() == Level.END) mobLevel += 10;
        mobLevel = Math.min(mobLevel, 20);
        boolean champion = mob.getRandom().nextFloat() < 0.04f;
        if (champion) mobLevel += 4;
        mob.getPersistentData().putInt(TAG, mobLevel);
        if (mobLevel <= 0) return;

        boost(mob.getAttribute(Attributes.MAX_HEALTH), mobLevel * 0.08);
        boost(mob.getAttribute(Attributes.ATTACK_DAMAGE), mobLevel * 0.05);
        mob.setHealth(mob.getMaxHealth());
        if (champion) {
            mob.setCustomName(Component.translatable("mob.fatepaths.champion", mob.getType().getDescription(), mobLevel)
                    .withStyle(ChatFormatting.GOLD));
        }
    }

    private static void boost(AttributeInstance inst, double amount) {
        if (inst != null && !inst.hasModifier(FatePaths.id("mob_level"))) {
            inst.addPermanentModifier(new AttributeModifier(FatePaths.id("mob_level"), amount,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }
}
