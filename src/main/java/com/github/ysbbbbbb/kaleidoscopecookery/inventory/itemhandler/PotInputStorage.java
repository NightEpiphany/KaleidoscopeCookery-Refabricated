package com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.PotRecipe;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.InsertionOnlyStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class PotInputStorage extends SnapshotParticipant<PotInputStorage.PendingInput>
        implements InsertionOnlyStorage<ItemVariant> {
    private final PotBlockEntity pot;
    private final List<ItemStack> pendingIngredients = new ArrayList<>(PotRecipe.RECIPES_SIZE);
    private boolean pendingOil;

    public PotInputStorage(PotBlockEntity pot) {
        this.pot = pot;
    }

    @Override
    public long insert(ItemVariant variant, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(variant, maxAmount);
        if (maxAmount == 0) {
            return 0;
        }

        ItemStack ingredient = variant.toStack();
        if (!this.pendingOil && this.pot.canInsertOil(ingredient)) {
            this.updateSnapshots(transaction);
            this.pendingOil = true;
            return 1;
        }
        if (!this.pot.canInsertIngredient(ingredient, this.pendingOil)) {
            return 0;
        }

        int available = PotRecipe.RECIPES_SIZE - this.pot.countIngredients() - this.pendingIngredients.size();
        int inserted = (int) Math.min(maxAmount, available);
        if (inserted <= 0) {
            return 0;
        }
        this.updateSnapshots(transaction);
        for (int i = 0; i < inserted; i++) {
            this.pendingIngredients.add(ingredient.copy());
        }
        return inserted;
    }

    @Override
    protected PendingInput createSnapshot() {
        return new PendingInput(this.pendingOil, this.pendingIngredients.size());
    }

    @Override
    protected void readSnapshot(PendingInput snapshot) {
        this.pendingOil = snapshot.oil();
        this.pendingIngredients.subList(snapshot.ingredients(), this.pendingIngredients.size()).clear();
    }

    @Override
    protected void onFinalCommit() {
        boolean oil = this.pendingOil;
        List<ItemStack> ingredients = List.copyOf(this.pendingIngredients);
        this.pendingOil = false;
        this.pendingIngredients.clear();
        this.pot.commitAutomationInput(oil, ingredients);
    }

    record PendingInput(boolean oil, int ingredients) {
    }
}
