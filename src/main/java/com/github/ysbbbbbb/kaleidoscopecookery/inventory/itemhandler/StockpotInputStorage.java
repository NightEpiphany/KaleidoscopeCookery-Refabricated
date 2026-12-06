package com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.StockpotRecipe;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class StockpotInputStorage extends CombinedStorage<ItemVariant, SingleStackStorage> {
    public StockpotInputStorage(StockpotBlockEntity stockpot) {
        super(createSlots(stockpot));
    }

    private static List<SingleStackStorage> createSlots(StockpotBlockEntity stockpot) {
        List<SingleStackStorage> slots = new ArrayList<>(StockpotRecipe.RECIPES_SIZE);
        for (int slot = 0; slot < StockpotRecipe.RECIPES_SIZE; slot++) {
            slots.add(new IngredientSlot(stockpot, slot));
        }
        return slots;
    }

    private static final class IngredientSlot extends SingleStackStorage {
        private final StockpotBlockEntity stockpot;
        private final int slot;

        private IngredientSlot(StockpotBlockEntity stockpot, int slot) {
            this.stockpot = stockpot;
            this.slot = slot;
        }

        @Override
        protected ItemStack getStack() {
            return this.stockpot.getInputs().get(this.slot);
        }

        @Override
        protected void setStack(ItemStack stack) {
            this.stockpot.getInputs().set(this.slot, stack);
        }

        @Override
        protected int getCapacity(ItemVariant variant) {
            return 1;
        }

        @Override
        protected boolean canInsert(ItemVariant variant) {
            return this.stockpot.getLevel() instanceof ServerLevel && !this.stockpot.isRemoved()
                    && this.stockpot.canInsertIngredient(variant.toStack());
        }

        @Override
        protected boolean canExtract(ItemVariant variant) {
            return false;
        }

        @Override
        public boolean supportsExtraction() {
            return false;
        }

        @Override
        protected void onFinalCommit() {
            this.stockpot.onIngredientInserted(this.getStack());
        }
    }
}
