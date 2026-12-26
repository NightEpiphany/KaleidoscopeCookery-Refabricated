package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

public class HerculesHamBatItem extends LiftBlockItem {
    private static final int COOLDOWN_TICKS = 8 * 20;
    private static final float SATURATION_COST = 5.0F;
    private static final int HUNGER_DURATION_TICKS = 45 * 20;
    private static final int HUNGER_AMPLIFIER = 2;
    private static final int FOOD_COST = 5;
    private static final double KNOCKBACK_STRENGTH = 4.0;
    private static final double MOVEMENT_SPEED_PENALTY = -0.3;
    private static final ItemAttributeModifiers ATTRIBUTES = ItemAttributeModifiers.builder()
            .add(Attributes.MOVEMENT_SPEED,
                    new AttributeModifier(Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "main_hand_holding_hercules_ham_speed"),
                            MOVEMENT_SPEED_PENALTY, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                    EquipmentSlotGroup.MAINHAND)
            .add(Attributes.MOVEMENT_SPEED,
                    new AttributeModifier(Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "off_hand_holding_hercules_ham_speed"),
                            MOVEMENT_SPEED_PENALTY, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL),
                    EquipmentSlotGroup.OFFHAND)
            .build();
    private static final DustParticleOptions KNOCKBACK_DUST = new DustParticleOptions(0xED545A, 1.0F);

    public HerculesHamBatItem(Block block, Item.Properties properties, String name) {
        super(AnimDisplayType.TWO_HANDS_LIFT_POSE, block,
                properties.stacksTo(1).attributes(ATTRIBUTES)
                        .component(DataComponents.WEAPON, new Weapon(0)), name);
    }

    @Override
    public void hurtEnemy(@NonNull ItemStack stack, @NonNull LivingEntity target, @NonNull LivingEntity attacker) {
        if (!(attacker instanceof Player player) || player.getCooldowns().isOnCooldown(stack)) {
            return;
        }

        double ratioX = Mth.sin(attacker.getYRot() * Mth.DEG_TO_RAD);
        double ratioZ = -Mth.cos(attacker.getYRot() * Mth.DEG_TO_RAD);
        Vec3 velocityBeforeKnockback = target.getDeltaMovement();
        target.knockback(KNOCKBACK_STRENGTH, ratioX, ratioZ,
                player.damageSources().playerAttack(player), 0.0F);
        target.hurtMarked = true;
        if (!target.getDeltaMovement().equals(velocityBeforeKnockback)) {
            sendKnockbackParticles(player, target);
        }

        player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8F, 0.85F);
        player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
                SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 0.7F);

        FoodData foodData = player.getFoodData();
        foodData.setSaturation(Math.max(0.0F, foodData.getSaturationLevel() - SATURATION_COST));
        foodData.setFoodLevel(Math.max(0, foodData.getFoodLevel() - FOOD_COST));
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, HUNGER_DURATION_TICKS, HUNGER_AMPLIFIER));
        player.getCooldowns().addCooldown(stack, COOLDOWN_TICKS);
    }

    private static void sendKnockbackParticles(Player attacker, LivingEntity target) {
        if (!(attacker.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 center = target.getBoundingBox().getCenter();
        double horizontalSpread = Math.max(0.155, target.getBbWidth() * 0.45);
        double verticalSpread = Math.max(0.12, target.getBbHeight() * 0.35);
        for (ServerPlayer viewer : serverLevel.players()) {
            boolean overrideLimiter = viewer == attacker;
            serverLevel.sendParticles(viewer, KNOCKBACK_DUST, overrideLimiter, false,
                    center.x, center.y, center.z, 28, horizontalSpread, verticalSpread, horizontalSpread, 0.02);
        }
    }
}
