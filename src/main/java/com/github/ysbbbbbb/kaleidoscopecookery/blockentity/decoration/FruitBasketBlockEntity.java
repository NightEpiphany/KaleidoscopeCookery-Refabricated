package com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.FruitBasketHandler;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.FruitBasketItemStorage;
import com.github.ysbbbbbb.kaleidoscopecookery.util.forge.ItemHandlerHelper;
import com.github.ysbbbbbb.kaleidoscopecookery.util.forge.ItemStackHandler;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

@SuppressWarnings("UnstableApiUsage")
public class FruitBasketBlockEntity extends BaseBlockEntity {
    public static final String ITEMS = "BasketItems";
    private final FruitBasketHandler items = new FruitBasketHandler(this::refresh);
    private final FruitBasketItemStorage itemStorage = new FruitBasketItemStorage(items, this::refresh);

    public FruitBasketBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(ModBlocks.FRUIT_BASKET_BE, pPos, pBlockState);
    }

    public boolean putOn(ItemStack stack, boolean isCreative) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        ItemStack remaining = ItemHandlerHelper.insertItemStacked(items, stack.copy(), level.isClientSide);
        int inserted = stack.getCount() - remaining.getCount();
        if (inserted == 0) {
            return false;
        }
        if (!level.isClientSide) {
            if (!isCreative) {
                stack.shrink(inserted);
            }
            level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS);
        }
        return true;
    }

    public boolean takeOut(Player player) {
        if (level == null) {
            return false;
        }
        for (int i = 0; i < items.getSlots(); i++) {
            if (items.getStackInSlot(i).isEmpty()) {
                continue;
            }
            if (!level.isClientSide) {
                ItemStack extracted = items.extractItem(i, items.getSlotLimit(i), false);
                ItemHandlerHelper.giveItemToPlayer(player, extracted);
                level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS);
            }
            return true;
        }
        return false;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put(ITEMS, this.items.serializeNBT());
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        CompoundTag savedItems = tag.getCompound(ITEMS).copy();
        savedItems.putInt("Size", FruitBasketHandler.SLOT_COUNT);
        this.items.deserializeNBT(savedItems);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public Storage<ItemVariant> getItemStorage() {
        return itemStorage;
    }
}
