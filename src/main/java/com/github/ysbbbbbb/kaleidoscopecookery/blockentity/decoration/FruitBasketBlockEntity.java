package com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.FruitBasketHandler;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.FruitBasketItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

@SuppressWarnings("UnstableApiUsage")
public class FruitBasketBlockEntity extends BaseBlockEntity {
    public static final String ITEMS = "BasketItems";
    private final FruitBasketHandler items = new FruitBasketHandler(this::refresh);
    private final FruitBasketItemStorage itemStorage = new FruitBasketItemStorage(items, this::refresh);

    public FruitBasketBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(ModBlocks.FRUIT_BASKET_BE, pPos, pBlockState);
    }

    public boolean putOn(ItemStack stack, boolean isCreative) {
        if (this.level == null || stack.isEmpty()) {
            return false;
        }
        ItemStack remaining = stack.copy();
        for (int slot = 0; slot < this.items.getSlots() && !remaining.isEmpty(); slot++) {
            remaining = this.items.insertItem(slot, remaining, this.level.isClientSide);
        }
        int inserted = stack.getCount() - remaining.getCount();
        if (inserted == 0) {
            return false;
        }
        if (!this.level.isClientSide) {
            if (!isCreative) {
                stack.shrink(inserted);
            }
            this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS);
        }
        return true;
    }

    public boolean takeOut(Player player) {
        if (this.level == null) {
            return false;
        }
        for (int i = 0; i < this.items.getSlots(); i++) {
            ItemStack stack = this.items.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!this.level.isClientSide) {
                ItemStack extracted = this.items.extractItem(i, this.items.getSlotLimit(i), false);
                player.getInventory().placeItemBackInInventory(extracted);
                this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS);
            }
            return true;
        }
        return false;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(ITEMS, ContainerHelper.saveAllItems(new CompoundTag(), this.items.getStacks(), registries));
    }

    @Override
    public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(ITEMS)) {
            CompoundTag compound = tag.getCompound(ITEMS);
            ContainerHelper.loadAllItems(compound, this.items.getStacks(), registries);
        }
    }

    public NonNullList<ItemStack> getItems() {
        return this.items.getStacks();
    }

    public void setItems(NonNullList<ItemStack> items) {
        int maxSize = Math.min(items.size(), this.items.getSlots());
        for (int i = 0; i < this.items.getSlots(); i++) {
            this.items.getStacks().set(i, i < maxSize ? items.get(i).copy() : ItemStack.EMPTY);
        }
        this.refresh();
    }

    public Storage<ItemVariant> getItemStorage() {
        return this.itemStorage;
    }
}
