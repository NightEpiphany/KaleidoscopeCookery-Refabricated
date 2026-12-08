package com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.arm.point;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration.TableBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import com.github.ysbbbbbb.kaleidoscopecookery.util.neo.ItemStackHandler;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import com.zurrtum.create.infrastructure.items.ContainerExtension.CountFunc;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;

import java.util.function.Predicate;

public class TablePoint extends ArmInteractionPoint {
    public TablePoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    @Override
    public int countSpace(@NonNull ArmBlockEntity armBlockEntity, @NonNull ItemStack stack, int limit) {
        return getInsertableCount(stack, limit, true);
    }

    @Override
    public int insert(@NonNull ArmBlockEntity armBlockEntity, @NonNull ItemStack stack, int limit) {
        return getInsertableCount(stack, limit, false);
    }

    @Override
    public boolean anyMatch(@NonNull ArmBlockEntity armBlockEntity, @NonNull Predicate<ItemStack> predicate) {
        return false;
    }

    @Override
    public @NonNull ItemStack extract(@NonNull ArmBlockEntity armBlockEntity, @NonNull CountFunc func) {
        return ItemStack.EMPTY;
    }

    private int getInsertableCount(ItemStack stack, int limit, boolean simulate) {
        if (limit <= 0 || stack.isEmpty() || !(stack.is(TagMod.FEASTS) || stack.is(TagMod.MEALS))) {
            return 0;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof TableBlockEntity table)) {
            return 0;
        }

        int requested = Math.min(stack.getCount(), limit);
        ItemStack offered = stack.copyWithCount(requested);
        ItemStack remainder = ItemUtils.insertItemStacked(new ItemStackHandler(table.getItems()), offered, simulate);
        int inserted = requested - remainder.getCount();
        if (inserted > 0 && !simulate) {
            table.setChanged();
            table.refresh();
        }
        return inserted;
    }
}
