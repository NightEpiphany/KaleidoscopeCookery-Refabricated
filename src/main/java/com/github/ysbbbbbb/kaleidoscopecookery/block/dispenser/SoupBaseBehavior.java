package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import org.jetbrains.annotations.NotNull;

record SoupBaseBehavior(DispenseItemBehavior fallback) implements DispenseItemBehavior {
    @Override
    public @NotNull ItemStack dispense(BlockSource source, @NotNull ItemStack stack) {
        ServerLevel level = source.getLevel();
        Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
        if (level.getBlockEntity(source.getPos().relative(facing)) instanceof StockpotBlockEntity stockpot) {
            ItemStack returned = stockpot.addSoupBaseByDispenser(level, stack);
            if (returned != null) {
                CookwareDispenseBehaviors.playSuccess(source, facing);
                stack.shrink(1);
                if (stack.isEmpty()) {
                    return returned;
                }
                if (!returned.isEmpty() && source.<DispenserBlockEntity>getEntity().addItem(returned) < 0) {
                    DefaultDispenseItemBehavior.spawnItem(level, returned, 6, facing, DispenserBlock.getDispensePosition(source));
                }
                return stack;
            }
        }
        return fallback.dispense(source, stack);
    }
}
