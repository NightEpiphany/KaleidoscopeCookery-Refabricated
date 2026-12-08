package com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.arm.point;

import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.SteamerBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.SteamerBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.SteamerRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import com.zurrtum.create.infrastructure.items.ContainerExtension.CountFunc;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;

import java.util.Optional;
import java.util.function.Predicate;

public class SteamerPoint extends ArmInteractionPoint {
    public static final RecipeManager.CachedCheck<SingleRecipeInput, SteamerRecipe> quickCheck =
            RecipeManager.createCheck(ModRecipes.STEAMER_RECIPE);

    public SteamerPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    @Override
    public int countSpace(@NonNull ArmBlockEntity armBlockEntity, @NonNull ItemStack stack, int limit) {
        if (limit <= 0 || stack.isEmpty() || !(this.level instanceof ServerLevel serverLevel)) {
            return 0;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof SteamerBlockEntity steamer)
                || getSteamerRecipe(serverLevel, stack).isEmpty()) {
            return 0;
        }

        NonNullList<ItemStack> items = steamer.getItems();
        int emptySlots = 0;
        int slotCount = getActiveSlotCount(steamer);
        for (int i = 0; i < slotCount; i++) {
            if (items.get(i).isEmpty()) {
                emptySlots++;
            }
        }
        return Math.min(Math.min(limit, stack.getCount()), emptySlots);
    }

    @Override
    public int insert(@NonNull ArmBlockEntity armBlockEntity, @NonNull ItemStack stack, int limit) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return 0;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof SteamerBlockEntity steamer)) {
            return 0;
        }

        Optional<RecipeHolder<SteamerRecipe>> optional = getSteamerRecipe(serverLevel, stack);
        if (optional.isEmpty()) {
            return 0;
        }

        int accepted = countSpace(armBlockEntity, stack, limit);
        if (accepted <= 0) {
            return 0;
        }

        NonNullList<ItemStack> items = steamer.getItems();
        SteamerRecipe recipe = optional.get().value();
        int inserted = 0;
        int slotCount = getActiveSlotCount(steamer);
        for (int i = 0; i < slotCount && inserted < accepted; i++) {
            if (items.get(i).isEmpty()) {
                items.set(i, stack.copyWithCount(1));
                steamer.getCookingTime()[i] = recipe.getCookTick();
                steamer.getCookingProgress()[i] = 0;
                inserted++;
            }
        }

        if (inserted > 0) {
            steamer.setChanged();
            steamer.refresh();
        }
        return inserted;
    }

    @Override
    public boolean anyMatch(@NonNull ArmBlockEntity armBlockEntity, @NonNull Predicate<ItemStack> predicate) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return false;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof SteamerBlockEntity steamer)) {
            return false;
        }

        NonNullList<ItemStack> items = steamer.getItems();
        int slotCount = getActiveSlotCount(steamer);
        for (int i = 0; i < slotCount; i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty() && getSteamerRecipe(serverLevel, stack).isEmpty() && predicate.test(stack)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public @NonNull ItemStack extract(@NonNull ArmBlockEntity armBlockEntity, @NonNull CountFunc func) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return ItemStack.EMPTY;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof SteamerBlockEntity steamer)) {
            return ItemStack.EMPTY;
        }

        NonNullList<ItemStack> items = steamer.getItems();
        int slotCount = getActiveSlotCount(steamer);
        for (int i = 0; i < slotCount; i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty() || getSteamerRecipe(serverLevel, stack).isPresent()) {
                continue;
            }

            int count = stack.getCount();
            int remaining = Math.max(0, Math.min(count, func.compute(stack, count)));
            int extracted = count - remaining;
            if (extracted <= 0) {
                continue;
            }

            ItemStack result = stack.copyWithCount(extracted);
            if (extracted == count) {
                items.set(i, ItemStack.EMPTY);
            } else {
                stack.shrink(extracted);
            }
            steamer.setChanged();
            steamer.refresh();
            return result;
        }
        return ItemStack.EMPTY;
    }

    private Optional<RecipeHolder<SteamerRecipe>> getSteamerRecipe(ServerLevel level, ItemStack stack) {
        return quickCheck.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    private int getActiveSlotCount(SteamerBlockEntity steamer) {
        return steamer.getBlockState().getValue(SteamerBlock.HALF) ? 4 : 8;
    }
}
