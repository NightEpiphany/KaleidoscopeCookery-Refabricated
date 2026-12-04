package com.github.ysbbbbbb.kaleidoscopecookery.compat.rrv.stockpot;

import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.api.recipe.SlotPlacementDefinition;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

public class StockpotViewRecipe implements ReliableClientRecipe {
    private final Identifier id;
    private final ReliableClientRecipeType type;
    private final List<SlotContent> ingredients;
    private final SlotContent soupBase;
    private final SlotContent carrier;
    private final SlotContent result;

    public StockpotViewRecipe(Identifier id, List<Ingredient> ingredients, ItemStackTemplate soupBase, Ingredient carrier, ItemStackTemplate result) {
        this(id, StockpotViewType.INSTANCE, ingredients, soupBase, carrier, result);
    }

    public StockpotViewRecipe(Identifier id, ReliableClientRecipeType type, List<Ingredient> ingredients, ItemStackTemplate soupBase, Ingredient carrier, ItemStackTemplate result) {
        this.id = id;
        this.type = type;
        this.ingredients = ingredients.stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .limit(9)
                .map(SlotContent::of)
                .toList();
        this.soupBase = SlotContent.of(soupBase);
        this.carrier = SlotContent.of(carrier);
        this.result = SlotContent.of(result);
    }

    @Override
    public ReliableClientRecipeType getType() {
        return this.type;
    }

    @Override
    public void addSlots(SlotPlacementDefinition builder) {
        for (int i = 0; i < this.ingredients.size(); i++) {
            builder.addItemSlot(SlotContent.of(this.ingredients.get(i)), 4 + 18 * (i % 3), 8 + 18 * (i / 3));
        }
        builder.addItemSlot(SlotContent.of(this.soupBase), 64, 51);
        builder.addItemSlot(SlotContent.of(this.carrier), 143, 8);
        builder.addItemSlot(SlotContent.of(this.result), 127, 39);
    }

    @Override
    public Identifier getId() {
        return this.id;
    }

    @Override
    public List<SlotContent> getIngredients() {
        List<SlotContent> contents = new ArrayList<>(this.ingredients);
        contents.add(this.soupBase);
        contents.add(this.carrier);
        return contents;
    }

    @Override
    public List<SlotContent> getResults() {
        return List.of(this.result);
    }
}
