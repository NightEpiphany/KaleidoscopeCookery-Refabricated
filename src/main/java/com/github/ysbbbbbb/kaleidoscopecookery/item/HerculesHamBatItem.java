package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.google.common.base.Suppliers;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.NonNull;

import java.util.function.Supplier;

/**
 * 大力神火腿棒：双手举起、手持减速、攻击附带击退+8与重锤音效（10s 冷却），放置后可右键进食
 */
public class HerculesHamBatItem extends LiftBlockItem {

    private static final int COOLDOWN_TICKS = 10 * 20;
    private static final int HUNGER_DURATION_TICKS = 45 * 20;
    private static final int HUNGER_AMPLIFIER = 2; // 饥饿 III
    private static final int FOOD_COST = 5;
    private static final double KNOCKBACK_STRENGTH = 8 * 0.5; // 击退 +8
    private static final double MOVEMENT_SPEED_PENALTY = -0.3;

    private final Supplier<ItemAttributeModifiers> defaultModifiers;

    public HerculesHamBatItem(Block block, String name) {
        super(LiftBlockItem.AnimDisplayType.TWO_HANDS_LIFT_POSE, block, new Properties().stacksTo(1), name);

        this.defaultModifiers = Suppliers.memoize(() -> {
            ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
            builder.add(
                    Attributes.MOVEMENT_SPEED,
                    new AttributeModifier(
                            ResourceLocation.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "main_hand_holding_hercules_ham_speed"),
                            MOVEMENT_SPEED_PENALTY, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    ),
                    EquipmentSlotGroup.bySlot(EquipmentSlot.MAINHAND)
            );
            builder.add(
                    Attributes.MOVEMENT_SPEED,
                    new AttributeModifier(
                            ResourceLocation.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "off_hand_holding_hercules_ham_speed"),
                            MOVEMENT_SPEED_PENALTY, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL
                    ),
                    EquipmentSlotGroup.bySlot(EquipmentSlot.OFFHAND)
            );
            return builder.build();
        });
    }

    @SuppressWarnings("deprecation")
    @Override
    public @NonNull ItemAttributeModifiers getDefaultAttributeModifiers() {
        return this.defaultModifiers.get();
    }

    @Override
    public boolean hurtEnemy(@NonNull ItemStack stack, @NonNull LivingEntity target, @NonNull LivingEntity attacker) {
        if (attacker instanceof Player player && !player.getCooldowns().isOnCooldown(this)) {
            Level level = player.level();
            double ratioX = Mth.sin(attacker.getYRot() * Mth.DEG_TO_RAD);
            double ratioZ = -Mth.cos(attacker.getYRot() * Mth.DEG_TO_RAD);
            target.knockback(KNOCKBACK_STRENGTH, ratioX, ratioZ);
            target.hurtMarked = true;

            // 1.21 才有重锤，此处使用铁砧音效
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8F, 0.85F);
            level.playSound(null, target.getX(), target.getY(), target.getZ(),
                    SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 0.7F);

            // 消耗所有饱和度、5 饱食度，并获得饥饿 III 效果 45s
            FoodData foodData = player.getFoodData();
            foodData.setSaturation(0.0F);
            foodData.setFoodLevel(Math.max(0, foodData.getFoodLevel() - FOOD_COST));
            player.addEffect(new MobEffectInstance(MobEffects.HUNGER, HUNGER_DURATION_TICKS, HUNGER_AMPLIFIER));

            // 10s 冷却时间
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
