package com.github.ysbbbbbb.kaleidoscopecookery.compat.rrv.pot;

import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.api.recipe.SlotPlacementDefinition;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.List;

public class PotViewRecipe implements ReliableClientRecipe {
    private final Identifier id;
    private final ReliableClientRecipeType type;
    private final List<SlotContent> ingredients;
    private final SlotContent carrier;
    private final SlotContent result;
    private final SlotContent tool;

    public PotViewRecipe(Identifier id, List<Ingredient> ingredients, Ingredient carrier, ItemStackTemplate result) {
        this(id, PotViewType.INSTANCE, ingredients, carrier, result);
    }

    public PotViewRecipe(Identifier id, ReliableClientRecipeType type, List<Ingredient> ingredients, Ingredient carrier, ItemStackTemplate result) {
        this.id = id;
        this.type = type;
        this.ingredients = ingredients.stream()
                .filter(ingredient -> !ingredient.isEmpty())
                .limit(9)
                .map(SlotContent::of)
                .toList();
        this.carrier = SlotContent.of(carrier);
        this.result = SlotContent.of(result);
        this.tool = SlotContent.of(Ingredient.of(ModItems.KITCHEN_SHOVEL));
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
        builder.addItemSlot(SlotContent.of(this.carrier), 143, 8);
        builder.addItemSlot(SlotContent.of(this.result), 127, 39);
        builder.addItemSlot(SlotContent.of(this.tool), 105, 3);
    }

    @Override
    public Identifier getId() {
        return this.id;
    }

    @Override
    public List<SlotContent> getIngredients() {
        List<SlotContent> contents = new ArrayList<>(this.ingredients);
        contents.add(this.carrier);
        return contents;
    }

    @Override
    public List<SlotContent> getResults() {
        return List.of(this.result);
    }
}
