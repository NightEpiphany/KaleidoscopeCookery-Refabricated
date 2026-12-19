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
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.hoglin.HoglinBase;
import net.minecraft.world.entity.monster.piglin.Piglin;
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
                    if (mob instanceof MushroomCow cow && ageableMob instanceof MushroomCow babyCowAccess) {
                        babyCowAccess.setVariant(cow.getVariant());
                    }
                    if (mob instanceof Fox fox && ageableMob instanceof Fox babyFoxAccess) {
                        babyFoxAccess.setVariant(fox.getVariant());
                    }
                    if (mob instanceof Horse horse && ageableMob instanceof Horse babyHorse
                            && babyHorse instanceof Horse babyHorseAccess
                            && horse instanceof Horse horseAccess) {
                        babyHorseAccess.setVariant(horseAccess.getVariant());
                    }
                    if (mob instanceof Sheep sheep && ageableMob instanceof Sheep babySheep) {
                        babySheep.setColor(sheep.getColor());
                    }
                    if (mob instanceof Panda panda && ageableMob instanceof Panda babyPanda) {
                        babyPanda.setMainGene(panda.getMainGene());
                        babyPanda.setHiddenGene(panda.getHiddenGene());
                    }
                    if (mob instanceof Axolotl axolotl && ageableMob instanceof Axolotl babyAxolotlAccess) {
                        babyAxolotlAccess.setVariant(axolotl.getVariant());
                    }
                    if (mob instanceof Llama llama && ageableMob instanceof Llama babyLlamaAccess) {
                        babyLlamaAccess.setVariant(llama.getVariant());
                    }
                    if (mob instanceof Rabbit rabbit && ageableMob instanceof Rabbit bunnyAccess) {
                        bunnyAccess.setVariant(rabbit.getVariant());
                    }
                    if (mob instanceof Cat cat && ageableMob instanceof Cat kittenAccess) {
                        kittenAccess.setVariant(cat.getVariant());
                    }
                    ageableMob.setBaby(true);
                    ageableMob.setPos(pos);
                    spawnWithConversionEffect(serverLevel, ageableMob);
                }
                return;
            }

            if (entity instanceof HoglinBase && !entity.isBaby()) {
                if (entity instanceof Hoglin hoglin) {
                    hoglin.setBaby(true);
                    hoglin.setPos(pos);
                    spawnWithConversionEffect(serverLevel, hoglin);
                }
                if (entity instanceof Zoglin zoglin) {
                    zoglin.setBaby(true);
                    zoglin.setPos(pos);
                    spawnWithConversionEffect(serverLevel, zoglin);
                }
                return;
            }

            if (entity instanceof Piglin piglin && !entity.isBaby()) {
                piglin.setBaby(true);
                piglin.setPos(pos);
                spawnWithConversionEffect(serverLevel, piglin);
                return;
            }

            if (entity instanceof ZombifiedPiglin zombifiedPiglin && !entity.isBaby()) {
                zombifiedPiglin.setBaby(true);
                zombifiedPiglin.setPos(pos);
                spawnWithConversionEffect(serverLevel, zombifiedPiglin);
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