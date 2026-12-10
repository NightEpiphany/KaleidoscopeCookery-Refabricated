package com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import org.jspecify.annotations.NonNull;

public class ShapelessRemainderRecipe extends ShapelessRecipe {
    private final ItemStack remainder;
    private final int remainderCount;

    public ShapelessRemainderRecipe(
            String group,
            CraftingBookCategory craftingBookCategory,
            ItemStack result,
            NonNullList<Ingredient> nonNullList,
            ItemStack remainder,
            int remainderCount
    ) {
        super(group, craftingBookCategory, result, nonNullList);
        this.remainder = remainder;
        this.remainderCount = remainderCount;
    }

    @Override
    public @NonNull NonNullList<ItemStack> getRemainingItems(CraftingInput recipeInput) {
        var remaining = super.getRemainingItems(recipeInput);
        if (this.remainder.isEmpty() || this.remainderCount <= 0) {
            return remaining;
        }
        // 将前 n 个空位变成所设置的遗留物
        int left = this.remainderCount;
        for (int i = 0; i < remaining.size() && left > 0; i++) {
            if (remaining.get(i).isEmpty() && !recipeInput.getItem(i).isEmpty()) {
                remaining.set(i, this.remainder.copy());
                left--;
            }
        }
        return remaining;
    }

    public ItemStack getRemainder() {
        return remainder;
    }

    public int getRemainderCount() {
        return remainderCount;
    }

    @Override
    public @NonNull RecipeSerializer<?> getSerializer() {
        return ModRecipes.SHAPELESS_REMAINDER_SERIALIZER;
    }
}
