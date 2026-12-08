package com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.arm.point;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration.FruitBasketBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import com.github.ysbbbbbb.kaleidoscopecookery.util.neo.ItemStackHandler;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;


public class FruitBasketPoint extends ArmInteractionPoint {
    public FruitBasketPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    @Override
    protected @NonNull Vec3 getInteractionPositionVector() {
        return Vec3.atLowerCornerOf(this.pos).add(0.5F, 0.5125F, 0.5F);
    }

    @Override
    public int countSpace(@NonNull ArmBlockEntity armBlockEntity, @NonNull ItemStack stack, int limit) {
        return getInsertableCount(stack, limit, true);
    }

    @Override
    public int insert(@NonNull ArmBlockEntity armBlockEntity, @NonNull ItemStack stack, int limit) {
        return getInsertableCount(stack, limit, false);
    }

    private int getInsertableCount(ItemStack stack, int limit, boolean simulate) {
        if (limit <= 0 || stack.isEmpty()) {
            return 0;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof FruitBasketBlockEntity entity)
                || entity.getItems().stream().noneMatch(item -> item.is(stack.getItem()))) {
            return 0;
        }

        int requested = Math.min(stack.getCount(), limit);
        ItemStack offered = stack.copyWithCount(requested);
        ItemStack remainder = ItemUtils.insertItemStacked(new ItemStackHandler(entity.getItems()), offered, simulate);
        return requested - remainder.getCount();
    }
}
