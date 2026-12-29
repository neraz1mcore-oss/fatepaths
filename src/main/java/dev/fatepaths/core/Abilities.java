package dev.fatepaths.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class Abilities {
    private Abilities() {}

    public static void use(ServerPlayer p, int slot) {
        if (slot < 0 || slot > 1 || p.isSpectator() || !p.isAlive()) return;
        RpgData d = Progression.get(p);
        if (d.rpgClass == RpgClass.NONE) { msg(p, "msg.fatepaths.no_class"); return; }
        if (slot == 1 && d.level < RpgClass.SECOND_ABILITY_LEVEL) { msg(p, "msg.fatepaths.locked"); return; }
        long now = p.serverLevel().getGameTime();
        if (now < d.readyAt[slot]) return;
        int cost = d.rpgClass.manaCost(slot);
        if (d.mana < cost) { msg(p, "msg.fatepaths.no_mana"); return; }

        d.mana -= cost;
        d.readyAt[slot] = now + d.rpgClass.cooldownTicks(slot);
        float power = d.power();
        switch (d.rpgClass) {
            case WARRIOR -> { if (slot == 0) dash(p, power); else warCry(p); }
            case RANGER -> { if (slot == 0) arrowFan(p, power); else hunterSense(p); }
            case MAGE -> { if (slot == 0) fireBolt(p, 7f * power); else frostNova(p, power); }
            case ROGUE -> { if (slot == 0) shadowStep(p); else vanish(p); }
            case CLERIC -> { if (slot == 0) heal(p, power); else holyLight(p, power); }
            default -> {}
        }
        Progression.sync(p);
    }

    private static void msg(ServerPlayer p, String key) {
        p.displayClientMessage(Component.translatable(key), true);
    }

    /** Не бьём игроков, жителей и мирных животных площадными умениями. */
    private static boolean hostile(ServerPlayer p, LivingEntity e) {
        return e != p && e.isAlive() && (e instanceof Enemy || (e instanceof Mob m && m.getTarget() == p));
    }

    private static List<LivingEntity> enemies(ServerPlayer p, double radius) {
        return p.serverLevel().getEntitiesOfClass(LivingEntity.class,
                p.getBoundingBox().inflate(radius), e -> hostile(p, e));
    }

    private static void particles(ServerLevel level, ParticleOptions type, Vec3 at, int count, double spread) {
        level.sendParticles(type, at.x, at.y, at.z, count, spread, spread, spread, 0.02);
    }

    private static void sound(ServerPlayer p, SoundEvent s) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, 1f, 1f);
    }

    private static void dash(ServerPlayer p, float power) {
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * 1.6, 0.25, look.z * 1.6);
        p.hurtMarked = true;
        AABB path = p.getBoundingBox().expandTowards(look.scale(5)).inflate(1);
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, path, x -> hostile(p, x))) {
            e.hurt(p.damageSources().playerAttack(p), 6f * power);
            e.knockback(1.0, -look.x, -look.z);
        }
        sound(p, SoundEvents.PLAYER_ATTACK_SWEEP);
    }

    private static void warCry(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
        for (LivingEntity e : enemies(p, 12)) if (e instanceof Mob m) m.setTarget(p);
        particles(p.serverLevel(), ParticleTypes.ANGRY_VILLAGER, p.position().add(0, 1.5, 0), 20, 0.8);
        sound(p, SoundEvents.RAVAGER_ROAR);
    }

    private static void arrowFan(ServerPlayer p, float power) {
        Vec3 look = p.getLookAngle();
        for (int i = -3; i <= 3; i++) {
            Vec3 dir = look.yRot((float) Math.toRadians(i * 6));
            Arrow arrow = new Arrow(p.level(), p, new ItemStack(Items.ARROW), null);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.setBaseDamage(2.0 * power);
            arrow.shoot(dir.x, dir.y, dir.z, 2.4f, 1.0f);
            p.level().addFreshEntity(arrow);
        }
        sound(p, SoundEvents.ARROW_SHOOT);
    }

    private static void hunterSense(ServerPlayer p) {
        for (LivingEntity e : enemies(p, 32)) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600));
        sound(p, SoundEvents.EXPERIENCE_ORB_PICKUP);
    }

    /** Луч огня. Используется умением мага и посохом. */
    public static void fireBolt(ServerPlayer p, float damage) {
        ServerLevel level = p.serverLevel();
        Vec3 pos = p.getEyePosition();
        Vec3 step = p.getLookAngle().scale(0.5);
        sound(p, SoundEvents.BLAZE_SHOOT);
        for (int i = 0; i < 48; i++) {
            pos = pos.add(step);
            BlockPos bp = BlockPos.containing(pos);
            if (!level.getBlockState(bp).getCollisionShape(level, bp).isEmpty()) break;
            particles(level, ParticleTypes.FLAME, pos, 3, 0.05);
            List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(pos, pos).inflate(0.6), e -> e != p && e.isAlive());
            if (!hit.isEmpty()) {
                LivingEntity e = hit.get(0);
                e.hurt(p.damageSources().indirectMagic(p, p), damage);
                e.igniteForSeconds(4);
                break;
            }
        }
    }

    private static void frostNova(ServerPlayer p, float power) {
        for (LivingEntity e : enemies(p, 7)) {
            e.hurt(p.damageSources().indirectMagic(p, p), 8f * power);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 3));
        }
        particles(p.serverLevel(), ParticleTypes.SNOWFLAKE, p.position().add(0, 1, 0), 250, 3);
        sound(p, SoundEvents.GLASS_BREAK);
    }

    private static void shadowStep(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 dir = p.getLookAngle().multiply(1, 0, 1).normalize();
        particles(level, ParticleTypes.SMOKE, p.position().add(0, 1, 0), 30, 0.4);
        for (double dist = 8; dist >= 1; dist -= 0.5) {
            Vec3 to = p.position().add(dir.scale(dist));
            if (level.noCollision(p, p.getBoundingBox().move(to.subtract(p.position())))) {
                p.teleportTo(to.x, to.y, to.z);
                p.fallDistance = 0;
                break;
            }
        }
        sound(p, SoundEvents.ENDERMAN_TELEPORT);
    }

    private static void vanish(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 200));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1));
        for (LivingEntity e : enemies(p, 24)) if (e instanceof Mob m && m.getTarget() == p) m.setTarget(null);
        particles(p.serverLevel(), ParticleTypes.LARGE_SMOKE, p.position().add(0, 1, 0), 40, 0.6);
    }

    private static void heal(ServerPlayer p, float power) {
        for (ServerPlayer ally : p.serverLevel().getEntitiesOfClass(ServerPlayer.class, p.getBoundingBox().inflate(8))) {
            ally.heal(6f * power);
            particles(p.serverLevel(), ParticleTypes.HEART, ally.position().add(0, 2, 0), 6, 0.4);
        }
        sound(p, SoundEvents.AMETHYST_BLOCK_CHIME);
    }

    private static void holyLight(ServerPlayer p, float power) {
        for (LivingEntity e : enemies(p, 10)) {
            float mult = e.getType().is(EntityTypeTags.UNDEAD) ? 2f : 1f;
            e.hurt(p.damageSources().indirectMagic(p, p), 7f * power * mult);
            particles(p.serverLevel(), ParticleTypes.END_ROD, e.position().add(0, 1, 0), 25, 0.4);
        }
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1));
        sound(p, SoundEvents.TRIDENT_RETURN);
    }
}
