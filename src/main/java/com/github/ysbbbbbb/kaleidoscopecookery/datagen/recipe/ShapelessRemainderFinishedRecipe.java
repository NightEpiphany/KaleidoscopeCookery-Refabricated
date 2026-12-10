package com.github.ysbbbbbb.kaleidoscopecookery.datagen.recipe;

import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.ShapelessRemainderRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jspecify.annotations.NonNull;

import java.util.Objects;

public record ShapelessRemainderFinishedRecipe(
        ShapelessRemainderRecipe delegate,
        Item remainder,
        int remainderCount
) {
    public void serializeRecipeData(@NonNull JsonObject json) {
        JsonObject remainderJson = new JsonObject();
        remainderJson.addProperty("item", Objects.requireNonNull(BuiltInRegistries.ITEM.getKey(remainder)).toString());
        json.add("remainder", remainderJson);
        json.addProperty("remainder_count", remainderCount);
    }

    public @NonNull RecipeSerializer<?> getType() {
        return ModRecipes.SHAPELESS_REMAINDER_SERIALIZER;
    }
}
