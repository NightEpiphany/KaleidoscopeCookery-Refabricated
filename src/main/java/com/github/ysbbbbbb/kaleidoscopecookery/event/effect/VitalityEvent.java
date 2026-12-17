package com.github.ysbbbbbb.kaleidoscopecookery.event.effect;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModEffects;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.mixin.accessor.VariantAccessor;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.Tadpole;
import net.minecraft.world.entity.animal.panda.Panda;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.Zoglin;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.hoglin.HoglinBase;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;

public class VitalityEvent {
    private static final DustParticleOptions CONVERSION_DUST = new DustParticleOptions(0x65E64D, 1.0F);

    public static void register() {
        ServerLivingEntityEvents.AFTER_DEATH.register(VitalityEvent::onLivingDeath);
    }

    private static void onLivingDeath(LivingEntity entity, DamageSource damageSource) {
        if (!(entity.level() instanceof ServerLevel level) || entity.is(TagMod.VITALITY_EXCLUDED)) {
            return;
        }

        if (damageSource.getEntity() instanceof LivingEntity living && living.hasEffect(ModEffects.VITALITY)) {
            EntityType<?> type = entity.getType();
            Vec3 pos = entity.position();

            // 如果继承 AgeableMob 且成年
            switch (entity) {
                case Slime cubeMob when cubeMob.isTiny() -> {
                    // 跳过最小可分裂实体，防止无限复制
                }

                case Slime cubeMob when cubeMob.getSize() > 1 -> {
                    Slime smaller = (Slime) type.create(level, EntitySpawnReason.EVENT);
                    if (smaller != null) {
                        smaller.setSize(cubeMob.getSize() - 1, false);
                        smaller.setPos(pos);
                        level.addFreshEntity(smaller);
                    }
                }

                case MagmaCube cubeMob when cubeMob.isTiny() -> {
                    // 跳过最小可分裂实体，防止无限复制
                }

                case MagmaCube cubeMob when cubeMob.getSize() > 1 -> {
                    MagmaCube smaller = (MagmaCube) type.create(level, EntitySpawnReason.EVENT);
                    if (smaller != null) {
                        smaller.setSize(cubeMob.getSize() - 1, false);
                        smaller.setPos(pos);
                        level.addFreshEntity(smaller);
                    }
                }

                case Frog _ -> {
                    // 防止青蛙无限复制
                    Tadpole tadpole = new Tadpole(EntityType.TADPOLE, level);
                    tadpole.setPos(pos);
                    spawnWithConversionEffect(level, tadpole);
                }

                case ArmorStand armorStand when !armorStand.isSmall() -> {
                    if (type.create(level, EntitySpawnReason.EVENT) instanceof ArmorStand smaller
                            && smaller instanceof VariantAccessor.ArmorStandAccess smallArmorStandAccess) {
                        smaller.setPos(pos);
                        smallArmorStandAccess.kaleidoscopeCookery$setSmall(true);
                        smaller.setArmorStandPose(armorStand.getArmorStandPose());
                        spawnWithConversionEffect(level, smaller);
                    }
                }

                case AgeableMob mob when !mob.isBaby() -> {
                    if (type.create(level, EntitySpawnReason.EVENT) instanceof AgeableMob ageableMob) {
                        if (mob instanceof Pig pig && ageableMob instanceof Pig
                                && ageableMob instanceof VariantAccessor.PigAccess babyPigAccess) {
                            babyPigAccess.kaleidoscopeCookery$setVariant(pig.getVariant());
                        }
                        if (mob instanceof Sheep sheep && ageableMob instanceof Sheep babySheep) {
                            babySheep.setColor(sheep.getColor());
                        }
                        if (mob instanceof Panda panda && ageableMob instanceof Panda babyPanda) {
                            babyPanda.setMainGene(panda.getMainGene());
                            babyPanda.setHiddenGene(panda.getHiddenGene());
                        }
                        if (mob instanceof Axolotl axolotl && ageableMob instanceof Axolotl
                                && ageableMob instanceof VariantAccessor.AxolotlAccess babyAxolotlAccess) {
                            babyAxolotlAccess.kaleidoscopeCookery$setVariant(axolotl.getVariant());
                        }
                        if (mob instanceof Llama llama && ageableMob instanceof Llama
                                && ageableMob instanceof VariantAccessor.LlamaAccess babyLlamaAccess) {
                            babyLlamaAccess.kaleidoscopeCookery$setVariant(llama.getVariant());
                        }
                        if (mob instanceof Rabbit rabbit && ageableMob instanceof Rabbit
                                && ageableMob instanceof VariantAccessor.RabbitAccess bunnyAccess) {
                            bunnyAccess.kaleidoscopeCookery$setVariant(rabbit.getVariant());
                        }
                        if (mob instanceof Cow cow && ageableMob instanceof Cow babyCow) {
                            babyCow.setVariant(cow.getVariant());
                        }
                        if (mob instanceof MushroomCow cow && ageableMob instanceof MushroomCow
                                && ageableMob instanceof VariantAccessor.MushroomCowAccess babyCowAccess) {
                            babyCowAccess.kaleidoscopeCookery$setVariant(cow.getVariant());
                        }
                        if (mob instanceof Fox fox && ageableMob instanceof Fox
                                && ageableMob instanceof VariantAccessor.FoxAccess babyFoxAccess) {
                            babyFoxAccess.kaleidoscopeCookery$setVariant(fox.getVariant());
                        }
                        if (mob instanceof Horse horse && ageableMob instanceof Horse babyHorse
                                && babyHorse instanceof VariantAccessor.HorseAccess babyHorseAccess
                                && horse instanceof VariantAccessor.HorseAccess horseAccess) {
                            babyHorseAccess.kaleidoscopeCookery$setVariantAndMarkings(horseAccess.kaleidoscopeCookery$getVariant(), horseAccess.kaleidoscopeCookery$getMarkings());
                        }
                        if (mob instanceof Chicken chicken && ageableMob instanceof Chicken babyChicken) {
                            babyChicken.setVariant(chicken.getVariant());
                        }
                        if (mob instanceof Wolf wolf && ageableMob instanceof Wolf babyWolf
                                && babyWolf instanceof VariantAccessor.WolfAccess babyWolfAccess
                                && wolf instanceof VariantAccessor.WolfAccess wolfAccess) {
                            babyWolfAccess.kaleidoscopeCookery$setVariant(wolfAccess.kaleidoscopeCookery$getVariant());
                        }
                        if (mob instanceof Cat cat && ageableMob instanceof Cat
                                && ageableMob instanceof VariantAccessor.CatAccess kittenAccess) {
                            kittenAccess.kaleidoscopeCookery$setVariant(cat.getVariant());
                        }
                        ageableMob.setBaby(true);
                        ageableMob.setPos(pos);
                        spawnWithConversionEffect(level, ageableMob);
                    }
                }

                case HoglinBase _ when !entity.isBaby() -> {
                    if (type.create(level, EntitySpawnReason.EVENT) instanceof Zoglin zoglin) {
                        zoglin.setBaby(true);
                        zoglin.setPos(pos);
                        spawnWithConversionEffect(level, zoglin);
                    } else if (type.create(level, EntitySpawnReason.EVENT) instanceof Hoglin hoglin) {
                        hoglin.setBaby(true);
                        hoglin.setPos(pos);
                        spawnWithConversionEffect(level, hoglin);
                    }
                }

                case Piglin _ when !entity.isBaby() -> {
                    if (type.create(level, EntitySpawnReason.EVENT) instanceof Piglin piglin) {
                        piglin.setBaby(true);
                        piglin.setPos(pos);
                        spawnWithConversionEffect(level, piglin);
                    }
                }

                case ZombifiedPiglin _ when !entity.isBaby() -> {
                    if (type.create(level, EntitySpawnReason.EVENT) instanceof ZombifiedPiglin zombifiedPiglin) {
                        zombifiedPiglin.setBaby(true);
                        zombifiedPiglin.setPos(pos);
                        spawnWithConversionEffect(level, zombifiedPiglin);
                    }
                }

                // 或者是僵尸
                case Zombie mob when !mob.isBaby() -> {
                    // 5% 概率生成小村民
                    if (level.getRandom().nextInt(20) == 0) {
                        Villager villager = new Villager(EntityType.VILLAGER, level);
                        villager.setBaby(true);
                        villager.setPos(pos);
                        spawnWithConversionEffect(level, villager);
                        return;
                    }

                    // 否则生成幼体
                    if (type.create(level, EntitySpawnReason.EVENT) instanceof Zombie zombie) {
                        zombie.setBaby(true);
                        zombie.setPos(pos);
                        spawnWithConversionEffect(level, zombie);
                    }
                }
                default -> {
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
