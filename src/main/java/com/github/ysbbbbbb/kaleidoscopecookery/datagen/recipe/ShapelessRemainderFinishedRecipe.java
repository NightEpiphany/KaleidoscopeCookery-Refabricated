package com.github.ysbbbbbb.kaleidoscopecookery.datagen.recipe;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jspecify.annotations.NonNull;

import javax.annotation.Nullable;
import java.util.Objects;

public record ShapelessRemainderFinishedRecipe(
        FinishedRecipe delegate,
        Item remainder,
        int remainderCount
) implements FinishedRecipe {
    @Override
    public void serializeRecipeData(@NonNull JsonObject json) {
        delegate.serializeRecipeData(json);
        JsonObject remainderJson = new JsonObject();
        remainderJson.addProperty("item", Objects.requireNonNull(BuiltInRegistries.ITEM.getKey(remainder)).toString());
        json.add("remainder", remainderJson);
        json.addProperty("remainder_count", remainderCount);
    }

    @Override
    public @NonNull ResourceLocation getId() {
        return delegate.getId();
    }

    @Override
    public @NonNull RecipeSerializer<?> getType() {
        return ModRecipes.SHAPELESS_REMAINDER_SERIALIZER;
    }

    @Override
    @Nullable
    public JsonObject serializeAdvancement() {
        return delegate.serializeAdvancement();
    }

    @Override
    @Nullable
    public ResourceLocation getAdvancementId() {
        return delegate.getAdvancementId();
    }
}
