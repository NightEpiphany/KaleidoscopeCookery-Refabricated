package com.github.ysbbbbbb.kaleidoscopecookery.event.effect;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModEffects;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class VitalityEvent {
    private static final DustParticleOptions CONVERSION_DUST = new DustParticleOptions(new Vector3f(0.12F, 0.95F, 0.15F), 1.1F);

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(VitalityEvent::onLivingDeath);
    }

    private static void onLivingDeath(LivingEntity entity, DamageSource damageSource) {
        Level level = entity.level();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        if (damageSource.getEntity() instanceof LivingEntity living && living.hasEffect(ModEffects.VITALITY.get())) {
            EntityType<?> type = entity.getType();
            Vec3 pos = entity.position();

            // 如果继承 AgeableMob 且成年
            if (entity instanceof AgeableMob mob && !mob.isBaby()) {
                if (type.create(level) instanceof AgeableMob ageableMob) {
                    ageableMob.setBaby(true);
                    ageableMob.setPos(pos);
                    spawnWithConversionEffect(serverLevel, ageableMob);
                }
                return;
            }

            // 或者是僵尸
            if (entity instanceof Zombie mob && !mob.isBaby()) {
                // 5% 概率生成小村民
                if (level.getRandom().nextInt(20) == 0) {
                    Villager villager = new Villager(EntityType.VILLAGER, level);
                    villager.setBaby(true);
                    villager.setPos(pos);
                    spawnWithConversionEffect(serverLevel, villager);
                    return;
                }

                // 否则生成幼体
                if (type.create(level) instanceof Zombie zombie) {
                    zombie.setBaby(true);
                    zombie.setPos(pos);
                    spawnWithConversionEffect(serverLevel, zombie);
                }
            }
        }
    }

    private static void spawnWithConversionEffect(ServerLevel level, Entity replacement) {
        if (!level.addFreshEntity(replacement)) {
            return;
        }

        Vec3 center = replacement.getBoundingBox().getCenter();
        double horizontalSpread = Math.max(0.15, replacement.getBbWidth() * 0.45);
        double verticalSpread = Math.max(0.1, replacement.getBbHeight() * 0.35);
        level.sendParticles(CONVERSION_DUST, center.x, center.y, center.z,
                28, horizontalSpread, verticalSpread, horizontalSpread, 0.02);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.5F, 1.4F);
    }
}