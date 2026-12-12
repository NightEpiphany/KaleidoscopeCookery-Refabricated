package com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.NormalCraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;

import java.util.List;

public final class ShapelessRemainderRecipe extends NormalCraftingRecipe {
    private final List<Ingredient> ingredients;
    private final Item remainder;
    private final int remainderCount;
    private final ItemStackTemplate result;

    public ShapelessRemainderRecipe(
            CraftingBookCategory category,
            List<Ingredient> ingredients,
            Item remainder,
            int remainderCount,
            ItemStackTemplate result
    ) {
        super(new Recipe.CommonInfo(false), new CraftingRecipe.CraftingBookInfo(category, ""));
        this.ingredients = List.copyOf(ingredients);
        this.remainder = remainder;
        this.remainderCount = remainderCount;
        this.result = result;
    }

    @Override
    protected @NonNull PlacementInfo createPlacementInfo() {
        return PlacementInfo.create(this.ingredients);
    }

    @Override
    public boolean matches(CraftingInput input, @NonNull Level level) {
        if (input.ingredientCount() != this.ingredients.size()) {
            return false;
        }

        if (input.size() == 1 && this.ingredients.size() == 1) {
            return this.ingredients.getFirst().test(input.getItem(0));
        }

        return input.stackedContents().canCraft(this, null);
    }

    @Override
    public @NonNull ItemStack assemble(@NonNull CraftingInput input) {
        return this.result.create();
    }

    @Override
    public @NonNull NonNullList<ItemStack> getRemainingItems(@NonNull CraftingInput input) {
        NonNullList<ItemStack> remaining = CraftingRecipe.defaultCraftingReminder(input);
        if (this.remainderCount == 0) {
            return remaining;
        }

        int remainingCount = this.remainderCount;
        for (int slot = 0; slot < remaining.size() && remainingCount > 0; slot++) {
            if (remaining.get(slot).isEmpty() && !input.getItem(slot).isEmpty()) {
                remaining.set(slot, this.remainder.getDefaultInstance());
                remainingCount--;
            }
        }
        return remaining;
    }

    @Override
    public @NonNull List<RecipeDisplay> display() {
        return List.of(new ShapelessCraftingRecipeDisplay(
                this.ingredients.stream().map(Ingredient::display).toList(),
                new SlotDisplay.ItemStackSlotDisplay(this.result),
                new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)
        ));
    }

    @Override
    public RecipeSerializer<? extends NormalCraftingRecipe> getSerializer() {
        return ModRecipes.SHAPELESS_REMAINDER_SERIALIZER;
    }

    public List<Ingredient> ingredients() {
        return this.ingredients;
    }

    public Item remainder() {
        return this.remainder;
    }

    public int remainderCount() {
        return this.remainderCount;
    }

    public ItemStackTemplate result() {
        return this.result;
    }
}
