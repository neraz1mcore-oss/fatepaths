package dev.fatepaths.core;

import dev.fatepaths.Config;
import dev.fatepaths.content.ModContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerXpEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Влияние RPG-системы на выживание. */
public final class RpgEvents {
    private RpgEvents() {}

    private static void refresh(net.minecraft.world.entity.player.Player player) {
        if (player instanceof ServerPlayer p) {
            Progression.applyAttributes(p);
            Progression.sync(p);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) { refresh(e.getEntity()); }

    @SubscribeEvent
    public static void onDimension(PlayerEvent.PlayerChangedDimensionEvent e) { refresh(e.getEntity()); }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        refresh(e.getEntity());
        e.getEntity().setHealth(e.getEntity().getMaxHealth());
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || p.tickCount % 20 != 0 || !p.isAlive()) return;
        RpgData d = Progression.get(p);

        boolean resting = nearCampfire(p);
        d.mana = Math.min(d.maxMana(), d.mana + d.manaPerSecond() * (resting ? 3 : 1));

        // Выносливость: меньше голода при беге
        if (p.isSprinting()) p.getFoodData().addExhaustion(-d.stat(Stat.ENDURANCE) * 0.004f);

        boolean day = p.level().isDay() && p.level().canSeeSky(p.blockPosition());
        boolean night = !p.level().isDay();
        if (d.rpgClass == RpgClass.CLERIC && p.tickCount % 100 == 0) p.heal(1f);
        if (d.is(Faction.DAWN, 3) && day) p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
        if (d.is(Faction.GROVE, 3) && p.level().getBlockState(p.getOnPos()).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) {
            p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
        }
        if (d.is(Faction.ASH, 1) && night) {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 0, true, false));
            if (d.factionRank() >= 4) p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60, 0, true, false));
        }
        Progression.sync(p);
    }

    private static boolean nearCampfire(ServerPlayer p) {
        BlockPos c = p.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-3, -1, -3), c.offset(3, 1, 3))) {
            BlockState s = p.level().getBlockState(pos);
            if (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void onDamage(LivingIncomingDamageEvent e) {
        LivingEntity victim = e.getEntity();
        if (e.getSource().getEntity() instanceof ServerPlayer p && victim != p) {
            RpgData d = Progression.get(p);
            float amount = e.getAmount();
            if (e.getSource().getDirectEntity() instanceof AbstractArrow) {
                amount *= 1f + d.stat(Stat.AGILITY) * 0.015f + (d.rpgClass == RpgClass.RANGER ? 0.2f : 0f);
            }
            if (d.rpgClass == RpgClass.ROGUE && e.getSource().is(DamageTypes.PLAYER_ATTACK)
                    && p.getLookAngle().multiply(1, 0, 1).normalize()
                        .dot(victim.getLookAngle().multiply(1, 0, 1).normalize()) > 0.5) {
                amount *= 1.4f; // удар в спину
            }
            if (victim.getType().is(EntityTypeTags.UNDEAD)) {
                if (d.rpgClass == RpgClass.CLERIC) amount *= 1.25f;
                if (d.faction == Faction.DAWN) amount *= 1f + d.factionRank() * 0.05f;
            }
            if (p.getRandom().nextFloat() < d.stat(Stat.LUCK) * 0.005f) {
                amount *= 1.5f;
                p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT,
                        victim.getX(), victim.getY() + 1, victim.getZ(), 15, 0.3, 0.3, 0.3, 0.2);
            }
            e.setAmount(amount);
        }
        // Дух защищает от магии
        if (victim instanceof ServerPlayer p && (e.getSource().is(DamageTypes.MAGIC) || e.getSource().is(DamageTypes.INDIRECT_MAGIC))) {
            e.setAmount(e.getAmount() * (1f - Progression.get(p).stat(Stat.SPIRIT) * 0.008f));
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        LivingEntity victim = e.getEntity();
        if (victim instanceof ServerPlayer dead) {
            RpgData d = Progression.get(dead);
            d.xp -= (int) (d.xp * Config.DEATH_XP_LOSS.get());
            return;
        }
        if (!(e.getSource().getEntity() instanceof ServerPlayer p)) return;
        RpgData d = Progression.get(p);

        if (victim instanceof Enemy) {
            int mobLevel = MobScaling.levelOf(victim);
            Progression.addXp(p, (int) (victim.getMaxHealth() * 0.6f) + mobLevel * 4);
            boolean undead = victim.getType().is(EntityTypeTags.UNDEAD);
            Progression.addReputation(p, Faction.DAWN, undead ? 3 : 1);
            Progression.addReputation(p, Faction.GROVE, 1);
        }
        if (victim instanceof Villager) {
            Progression.addReputation(p, Faction.DAWN, -50);
            Progression.addReputation(p, Faction.ASH, 5);
        } else if (victim instanceof IronGolem) {
            Progression.addReputation(p, Faction.ASH, 10);
        } else {
            if (victim instanceof Animal) Progression.addReputation(p, Faction.GROVE, -1);
            Progression.addReputation(p, Faction.ASH, p.level().isDay() ? 1 : 2);
        }
        if (d.is(Faction.ASH, 3)) p.heal(2f);
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || !(e.getEntity() instanceof Enemy)) return;
        LivingEntity mob = e.getEntity();
        int level = MobScaling.levelOf(mob);
        float chance = level * 0.04f + Progression.get(p).stat(Stat.LUCK) * 0.004f;
        if (level > 0 && p.getRandom().nextFloat() < chance) {
            e.getDrops().add(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(),
                    new ItemStack(ModContent.SOUL_SHARD.get(), level >= 8 ? 2 : 1)));
        }
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent e) {
        if (!(e.getNewAboutToBeSetTarget() instanceof ServerPlayer p) || !(e.getEntity() instanceof Mob mob)) return;
        if (mob.getLastHurtByMob() == p) return;
        RpgData d = Progression.get(p);
        boolean ashPact = d.is(Faction.ASH, 2) && mob.getType().is(EntityTypeTags.UNDEAD);
        boolean grovePact = d.is(Faction.GROVE, 2) && mob.getType().is(EntityTypeTags.ARTHROPOD);
        if (ashPact || grovePact) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.isCanceled() || !(e.getPlayer() instanceof ServerPlayer p) || p.isCreative()) return;
        BlockState state = e.getState();
        if (state.is(Tags.Blocks.ORES)) {
            var silk = p.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
            // с шёлковым касанием опыт не даётся, чтобы руду нельзя было фармить
            if (EnchantmentHelper.getItemEnchantmentLevel(silk, p.getMainHandItem()) == 0
                    && p.hasCorrectToolForDrops(state)) {
                Progression.addXp(p, 8);
            }
        } else if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
            Progression.addXp(p, 2);
            Progression.addReputation(p, Faction.GROVE, 1);
            RpgData d = Progression.get(p);
            float bonus = d.stat(Stat.LUCK) * 0.01f + (d.faction == Faction.GROVE ? d.factionRank() * 0.1f : 0f);
            if (p.getRandom().nextFloat() < bonus) {
                Block.dropResources(state, p.serverLevel(), e.getPos());
            }
        }
    }

    @SubscribeEvent
    public static void onFish(ItemFishedEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Progression.addXp(p, 12);
    }

    @SubscribeEvent
    public static void onBreed(BabyEntitySpawnEvent e) {
        if (e.getCausedByPlayer() instanceof ServerPlayer p) {
            Progression.addXp(p, 5);
            Progression.addReputation(p, Faction.GROVE, 3);
        }
    }

    @SubscribeEvent
    public static void onVanillaXp(PlayerXpEvent.XpChange e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getAmount() > 0) {
            float mult = 1f + Progression.get(p).stat(Stat.INTELLECT) * 0.01f;
            e.setAmount(Math.round(e.getAmount() * mult));
        }
    }
}
