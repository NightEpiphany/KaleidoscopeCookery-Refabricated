package com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration;

import com.github.ysbbbbbb.kaleidoscopecookery.api.annotations.ServerThreadSafe;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.FruitBasketHandler;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.FruitBasketItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;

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
        try (Transaction tx = Transaction.openOuter()) {
            int inserted = (int) this.itemStorage.insert(ItemVariant.of(stack), stack.getCount(), tx);
            if (inserted == 0) {
                return false;
            }
            if (!this.level.isClientSide()) {
                tx.commit();
                if (!isCreative) {
                    stack.shrink(inserted);
                }
                this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS);
            }
            return true;
        }
    }

    public boolean takeOut(Player player) {
        if (this.level == null) {
            return false;
        }
        for (int slot = 0; slot < this.items.getSlots(); slot++) {
            ItemStack stack = this.items.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (!this.level.isClientSide()) {
                ItemStack extracted = this.items.extractItem(slot, stack.getCount(), false);
                player.getInventory().placeItemBackInInventory(extracted, Prediction.SERVER_ONLY);
                this.level.playSound(null, this.worldPosition, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS);
            }
            return true;
        }
        return false;
    }

    @ServerThreadSafe
    @Override
    protected void saveAdditional(@NonNull ValueOutput valueOutput) {
        super.saveAdditional(valueOutput);
        ValueOutput.TypedOutputList<ItemStackWithSlot> typedOutputList = valueOutput.list(ITEMS, ItemStackWithSlot.CODEC);

        for (int i = 0; i < this.items.getSlots(); i++) {
            ItemStack itemStack = this.items.getStackInSlot(i);
            if (!itemStack.isEmpty()) {
                typedOutputList.add(new ItemStackWithSlot(i, itemStack));
            }
        }
    }

    @ServerThreadSafe
    @Override
    protected void loadAdditional(@NonNull ValueInput valueInput) {
        super.loadAdditional(valueInput);

        this.items.getStacks().clear();
        for (ItemStackWithSlot itemStackWithSlot : valueInput.listOrEmpty(ITEMS, ItemStackWithSlot.CODEC)) {
            if (itemStackWithSlot.isValidInContainer(this.items.getSlots())) {
                this.items.getStacks().set(itemStackWithSlot.slot(), itemStackWithSlot.stack());
            }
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
