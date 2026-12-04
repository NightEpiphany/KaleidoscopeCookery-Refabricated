package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.jetbrains.annotations.NotNull;

public record StockpotLidBehavior(DispenseItemBehavior fallback) implements DispenseItemBehavior {
    @Override
    public @NotNull ItemStack dispense(BlockSource source, @NotNull ItemStack stack) {
        Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
        ServerLevel level = source.getLevel();
        if (level.getBlockEntity(source.getPos().relative(facing)) instanceof StockpotBlockEntity stockpot
                && stockpot.putLidFromDispenser(level, stack)) {
            stack.shrink(1);
            CookwareDispenseBehaviors.playSuccess(source, facing);
            return stack;
        }
        return fallback.dispense(source, stack);
    }
}
