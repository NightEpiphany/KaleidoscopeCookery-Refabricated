package com.github.ysbbbbbb.kaleidoscopecookery.compat.rrv.chopping_board;

import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.api.recipe.SlotPlacementDefinition;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

public class ChoppingBoardViewRecipe implements ReliableClientRecipe {
    private final Identifier id;
    private final SlotContent ingredient;
    private final List<SlotContent> results;
    private final SlotContent tool;

    @SuppressWarnings("unused")
    public ChoppingBoardViewRecipe(Identifier id, Ingredient ingredient, ItemStackTemplate result) {
        this(id, ingredient, List.of(result));
    }

    public ChoppingBoardViewRecipe(Identifier id, Ingredient ingredient, List<ItemStackTemplate> results) {
        this.id = id;
        this.ingredient = SlotContent.of(ingredient);
        this.results = results.stream().map(SlotContent::of).toList();
        ChoppingBoardViewType.INSTANCE.includeOutputs(results.size());
        this.tool = SlotContent.of(Ingredient.of(ModItems.IRON_KITCHEN_KNIFE));
    }

    @Override
    public ReliableClientRecipeType getType() {
        return ChoppingBoardViewType.INSTANCE;
    }

    @Override
    public void addSlots(SlotPlacementDefinition builder) {
        builder.addItemSlot(SlotContent.of(this.ingredient), 16, 8);
        builder.addItemSlot(SlotContent.of(this.tool), 48, 8);
        builder.addItemSlot(SlotContent.of(this.results.getFirst()), 75, 20);
        for (int i = 1; i < this.results.size(); i++) {
            builder.addItemSlot(SlotContent.of(this.results.get(i)), 75 + (i % 2) * 20, 38 + ((i - 1) / 2) * 20);
        }
    }

    @Override
    public Identifier getId() {
        return this.id;
    }

    @Override
    public List<SlotContent> getIngredients() {
        return List.of(this.ingredient);
    }

    @Override
    public List<SlotContent> getResults() {
        return this.results;
    }
}
