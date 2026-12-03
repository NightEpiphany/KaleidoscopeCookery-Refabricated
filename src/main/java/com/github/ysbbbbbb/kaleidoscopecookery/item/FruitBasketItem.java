package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration.FruitBasketBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.FruitBasketHandler;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.tooltip.ItemContainerTooltip;
import com.github.ysbbbbbb.kaleidoscopecookery.item.template.WithTooltipsBlockItem;
import com.github.ysbbbbbb.kaleidoscopecookery.util.forge.ItemStackHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class FruitBasketItem extends WithTooltipsBlockItem {
    private static final String TAG = "BlockEntityTag";

    public FruitBasketItem() {
        super(ModBlocks.FRUIT_BASKET, new Properties().stacksTo(1), "fruit_basket");
    }

    public static ItemStackHandler getItems(ItemStack stack) {
        ItemStackHandler items = new ItemStackHandler(FruitBasketHandler.SLOT_COUNT);
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(TAG)) {
            CompoundTag compound = tag.getCompound(TAG);
            if (compound.contains(FruitBasketBlockEntity.ITEMS)) {
                CompoundTag itemsTag = compound.getCompound(FruitBasketBlockEntity.ITEMS).copy();
                itemsTag.putInt("Size", FruitBasketHandler.SLOT_COUNT);
                items.deserializeNBT(itemsTag);
            }
        }
        return items;
    }

    public static void saveItems(ItemStack stack, ItemStackHandler items) {
        CompoundTag beTag = stack.getOrCreateTagElement(TAG);
        beTag.put(FruitBasketBlockEntity.ITEMS, items.serializeNBT());
    }

    @Override
    public @NotNull Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        CompoundTag blockEntityTag = stack.getTagElement(TAG);
        if (blockEntityTag != null && blockEntityTag.contains(FruitBasketBlockEntity.ITEMS)) {
            return Optional.of(new ItemContainerTooltip(getItems(stack)));
        }
        return Optional.empty();
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    @Override
    public void onDestroyed(@NotNull ItemEntity itemEntity) {
        ItemUtils.onContainerDestroyed(itemEntity,
                getItems(itemEntity.getItem()).getStacks().stream().filter(stack -> !stack.isEmpty()));
    }
}
