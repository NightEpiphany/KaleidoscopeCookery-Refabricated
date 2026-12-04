package com.github.ysbbbbbb.kaleidoscopecookery.compat.rrv.millstone;

import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.ReliableClientRecipeType;
import cc.cassian.rrv.api.recipe.SlotPlacementDefinition;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.output.RandomOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

public class MillstoneViewRecipe implements ReliableClientRecipe {
    private final Identifier id;
    private final SlotContent ingredient;
    private final List<SlotContent> results;

    public MillstoneViewRecipe(Identifier id, Ingredient ingredient, List<RandomOutput> results) {
        this.id = id;
        this.ingredient = SlotContent.of(ingredient);
        this.results = results.stream()
                .filter(output -> !output.isEmpty())
                .limit(4)
                .map(RandomOutput::stack)
                .map(SlotContent::of)
                .toList();
    }

    @Override
    public ReliableClientRecipeType getType() {
        return MillstoneViewType.INSTANCE;
    }

    @Override
    public void addSlots(SlotPlacementDefinition builder) {
        builder.addItemSlot(SlotContent.of(this.ingredient), 16, 21);
        builder.addItemSlot(SlotContent.of(this.results.getFirst()), 91, 30);
        if (results.size() > 1)
            builder.addItemSlot(SlotContent.of(this.results.get(1)), 91, 8);
        if (results.size() > 2)
            builder.addItemSlot(SlotContent.of(this.results.get(2)), 72, 30);
        if (results.size() > 3)
            builder.addItemSlot(SlotContent.of(this.results.get(3)), 91, 52);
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
