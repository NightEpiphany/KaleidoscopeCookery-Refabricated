package com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedSlottedStorage;
import net.minecraft.world.item.ItemStack;

import java.util.stream.IntStream;

@SuppressWarnings("UnstableApiUsage")
public final class FruitBasketItemStorage extends CombinedSlottedStorage<ItemVariant, SingleStackStorage> {
    public FruitBasketItemStorage(FruitBasketHandler items, Runnable onCommit) {
        super(IntStream.range(0, items.getSlots())
                .<SingleStackStorage>mapToObj(slot -> new BasketSlot(items, slot, onCommit))
                .toList());
    }

    private static final class BasketSlot extends SingleStackStorage {
        private final FruitBasketHandler items;
        private final int slot;
        private final Runnable onCommit;

        private BasketSlot(FruitBasketHandler items, int slot, Runnable onCommit) {
            this.items = items;
            this.slot = slot;
            this.onCommit = onCommit;
        }

        @Override
        protected ItemStack getStack() {
            return items.getStackInSlot(slot);
        }

        @Override
        protected void setStack(ItemStack stack) {
            items.getStacks().set(slot, stack);
        }

        @Override
        protected boolean canInsert(ItemVariant variant) {
            return FruitBasketHandler.canStore(variant.getItem());
        }

        @Override
        protected void onFinalCommit() {
            onCommit.run();
        }
    }
}
