package com.github.ysbbbbbb.kaleidoscopecookery.crafting.serializer;

import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.ShapelessRemainderRecipe;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.jspecify.annotations.NonNull;

public class ShapelessRemainderRecipeSerializer implements RecipeSerializer<ShapelessRemainderRecipe> {

    public static final MapCodec<ShapelessRemainderRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    Codec.STRING.optionalFieldOf("group", "").forGetter(ShapelessRemainderRecipe::getGroup),
                    CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(ShapelessRemainderRecipe::category),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(s -> s.getResultItem(RegistryAccess.EMPTY)),
                    Ingredient.CODEC_NONEMPTY.listOf().fieldOf("ingredients").flatXmap(list -> {
                        Ingredient[] ingredients = list.stream().filter((ingredient) -> !ingredient.isEmpty()).toArray(Ingredient[]::new);
                        if (ingredients.length == 0 || ingredients.length > 9)
                            return DataResult.error(() -> "Illicit input.");
                        return DataResult.success(NonNullList.of(Ingredient.EMPTY, ingredients));
                    }, DataResult::success).forGetter(ShapelessRecipe::getIngredients),
                    ItemStack.CODEC.optionalFieldOf("remainder", ItemStack.EMPTY).forGetter(ShapelessRemainderRecipe::getRemainder),
                    Codec.INT.optionalFieldOf("remainder_count", 1).forGetter(ShapelessRemainderRecipe::getRemainderCount)
            ).apply(instance, ShapelessRemainderRecipe::new)
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, ShapelessRemainderRecipe> STREAM_CODEC = StreamCodec.of(
            (registryFriendlyByteBuf, shapelessRecipe) -> {
                registryFriendlyByteBuf.writeUtf(shapelessRecipe.getGroup());
                registryFriendlyByteBuf.writeEnum(shapelessRecipe.category());
                ItemStack.STREAM_CODEC.encode(registryFriendlyByteBuf, shapelessRecipe.getResultItem(RegistryAccess.EMPTY));
                registryFriendlyByteBuf.writeVarInt(shapelessRecipe.getIngredients().size());
                for(Ingredient ingredient : shapelessRecipe.getIngredients()) {
                    Ingredient.CONTENTS_STREAM_CODEC.encode(registryFriendlyByteBuf, ingredient);
                }
                ItemStack.STREAM_CODEC.encode(registryFriendlyByteBuf, shapelessRecipe.getRemainder());
                registryFriendlyByteBuf.writeVarInt(shapelessRecipe.getRemainderCount());
            },
            (registryFriendlyByteBuf) -> {
                String string = registryFriendlyByteBuf.readUtf();
                CraftingBookCategory craftingBookCategory = registryFriendlyByteBuf.readEnum(CraftingBookCategory.class);
                ItemStack result = ItemStack.STREAM_CODEC.decode(registryFriendlyByteBuf);
                NonNullList<Ingredient> nonNullList = NonNullList.withSize(registryFriendlyByteBuf.readVarInt(), Ingredient.EMPTY);
                nonNullList.replaceAll((ingredient) -> Ingredient.CONTENTS_STREAM_CODEC.decode(registryFriendlyByteBuf));
                ItemStack remainder = ItemStack.STREAM_CODEC.decode(registryFriendlyByteBuf);
                int remainderCount = registryFriendlyByteBuf.readVarInt();
                return new ShapelessRemainderRecipe(string, craftingBookCategory, result, nonNullList, remainder, remainderCount);
            }
    );

    @Override
    public @NonNull MapCodec<ShapelessRemainderRecipe> codec() {
            return CODEC;
    }

    @Override
    public @NonNull StreamCodec<RegistryFriendlyByteBuf, ShapelessRemainderRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}
