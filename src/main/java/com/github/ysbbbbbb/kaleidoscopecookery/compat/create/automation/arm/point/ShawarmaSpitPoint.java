package com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.arm.point;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.ShawarmaSpitBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import com.zurrtum.create.infrastructure.items.ContainerExtension.CountFunc;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;

import java.util.function.Predicate;

public class ShawarmaSpitPoint extends ArmInteractionPoint {
    public static final RecipeManager.CachedCheck<SingleRecipeInput, CampfireCookingRecipe> quickCheck =
            RecipeManager.createCheck(RecipeType.CAMPFIRE_COOKING);

    public ShawarmaSpitPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    @Override
    public int countSpace(@NonNull ArmBlockEntity armBlockEntity, @NonNull ItemStack stack, int limit) {
        if (limit <= 0 || stack.isEmpty() || !(this.level instanceof ServerLevel serverLevel)) {
            return 0;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof ShawarmaSpitBlockEntity spit)
                || !spit.cookingItem.isEmpty() || !spit.cookedItem.isEmpty()) {
            return 0;
        }

        SingleRecipeInput input = new SingleRecipeInput(stack);
        if (quickCheck.getRecipeFor(input, serverLevel).isEmpty()) {
            return 0;
        }
        return Math.min(Math.min(limit, stack.getCount()), 8);
    }

    @Override
    public int insert(@NonNull ArmBlockEntity armBlockEntity, @NonNull ItemStack stack, int limit) {
        int count = countSpace(armBlockEntity, stack, limit);
        if (count <= 0) {
            return 0;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof ShawarmaSpitBlockEntity spit)
                || !spit.onPutCookingItem(this.level, stack.copyWithCount(count))) {
            return 0;
        }
        return count;
    }

    @Override
    public boolean anyMatch(@NonNull ArmBlockEntity armBlockEntity, @NonNull Predicate<ItemStack> predicate) {
        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        return blockEntity instanceof ShawarmaSpitBlockEntity spit
                && spit.cookTime <= 0
                && !spit.cookedItem.isEmpty()
                && predicate.test(spit.cookedItem);
    }

    @Override
    public @NonNull ItemStack extract(@NonNull ArmBlockEntity armBlockEntity, @NonNull CountFunc func) {
        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof ShawarmaSpitBlockEntity spit)
                || spit.cookTime > 0 || spit.cookedItem.isEmpty()) {
            return ItemStack.EMPTY;
        }

        int count = spit.cookedItem.getCount();
        int remaining = Math.max(0, Math.min(count, func.compute(spit.cookedItem, count)));
        int extracted = count - remaining;
        if (extracted <= 0) {
            return ItemStack.EMPTY;
        }

        ItemStack result = spit.cookedItem.copyWithCount(extracted);
        if (extracted == count) {
            spit.cookingItem = ItemStack.EMPTY;
            spit.cookedItem = ItemStack.EMPTY;
            spit.cookTime = 0;
        } else {
            spit.cookedItem.shrink(extracted);
        }
        spit.setChanged();
        spit.refresh();
        return result;
    }
}
