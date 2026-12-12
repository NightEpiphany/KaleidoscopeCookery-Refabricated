package com.github.ysbbbbbb.kaleidoscopecookery.crafting.serializer;

import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.ShapelessRemainderRecipe;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import org.jetbrains.annotations.NotNull;

public final class ShapelessRemainderRecipeSerializer {
    private static final MapCodec<ShapelessRemainderRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC)
                            .forGetter(ShapelessRemainderRecipe::category),
                    Ingredient.CODEC.listOf(1, 9).fieldOf("ingredients")
                            .forGetter(ShapelessRemainderRecipe::ingredients),
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("remainder")
                            .forGetter(ShapelessRemainderRecipe::remainder),
                    Codec.INT.fieldOf("remainder_count")
                            .forGetter(ShapelessRemainderRecipe::remainderCount),
                    ItemStackTemplate.CODEC.fieldOf("result")
                            .forGetter(ShapelessRemainderRecipe::result)
            ).apply(instance, ShapelessRemainderRecipe::new)
    );

    private static final StreamCodec<RegistryFriendlyByteBuf, ShapelessRemainderRecipe> STREAM_CODEC = StreamCodec.composite(
            CraftingBookCategory.STREAM_CODEC, ShapelessRemainderRecipe::category,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), ShapelessRemainderRecipe::ingredients,
            ByteBufCodecs.registry(Registries.ITEM), ShapelessRemainderRecipe::remainder,
            ByteBufCodecs.INT, ShapelessRemainderRecipe::remainderCount,
            ItemStackTemplate.STREAM_CODEC, ShapelessRemainderRecipe::result,
            ShapelessRemainderRecipe::new
    );

    public static @NotNull MapCodec<ShapelessRemainderRecipe> codec() {
        return CODEC;
    }

    public static @NotNull StreamCodec<RegistryFriendlyByteBuf, ShapelessRemainderRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}
