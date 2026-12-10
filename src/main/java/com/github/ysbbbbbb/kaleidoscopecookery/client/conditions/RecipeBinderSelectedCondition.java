package com.github.ysbbbbbb.kaleidoscopecookery.client.conditions;

import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeBinderItem;
import com.mojang.serialization.MapCodec;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

@Environment(EnvType.CLIENT)
public final class RecipeBinderSelectedCondition implements ConditionalItemModelProperty {
    public static final MapCodec<RecipeBinderSelectedCondition> MAP_CODEC = MapCodec.unit(new RecipeBinderSelectedCondition());

    @Override
    public @NonNull MapCodec<? extends ConditionalItemModelProperty> type() {
        return MAP_CODEC;
    }

    @Override
    public boolean get(@NonNull ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity,
                       int seed, @NonNull ItemDisplayContext displayContext) {
        return RecipeBinderItem.getSelectedIndex(stack) >= 0;
    }
}
