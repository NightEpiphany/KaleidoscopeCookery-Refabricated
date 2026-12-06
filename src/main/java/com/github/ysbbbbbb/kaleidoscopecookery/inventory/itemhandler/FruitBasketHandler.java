package com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.util.neo.ItemStackHandler;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public final class FruitBasketHandler extends ItemStackHandler {
    public static final int SLOT_COUNT = 8;
    private final Runnable onChange;

    public FruitBasketHandler(Runnable onChange) {
        super(SLOT_COUNT);
        this.onChange = onChange;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return canStore(stack.getItem());
    }

    public static boolean canStore(Item item) {
        return item.canFitInsideContainerItems() && item != ModItems.TRANSMUTATION_LUNCH_BAG;
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChange.run();
    }
}
