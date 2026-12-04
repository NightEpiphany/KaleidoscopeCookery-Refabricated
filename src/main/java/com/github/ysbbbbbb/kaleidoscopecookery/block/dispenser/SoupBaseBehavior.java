package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import org.jetbrains.annotations.NotNull;

public record SoupBaseBehavior(DispenseItemBehavior fallback) implements DispenseItemBehavior {
    @Override
    public @NotNull ItemStack dispense(BlockSource source, @NotNull ItemStack stack) {
        ServerLevel level = source.level();
        Direction facing = source.state().getValue(DispenserBlock.FACING);
        if (level.getBlockEntity(source.pos().relative(facing)) instanceof StockpotBlockEntity stockpot) {
            if (stack.is(Items.BUCKET)) {
                ItemStack returnedSoupBase = stockpot.removeSoupBaseByDispenser(level, stack);
                if (returnedSoupBase != null) {
                    CookwareDispenseBehaviors.playSuccess(source, facing);
                    if (stack.isEmpty()) {
                        return returnedSoupBase;
                    }
                    storeOrDispenseReturnedItem(source, returnedSoupBase, facing);
                    return stack;
                }
            }
            ItemStack returned = stockpot.addSoupBaseByDispenser(level, stack);
            if (returned != null) {
                CookwareDispenseBehaviors.playSuccess(source, facing);
                stack.shrink(1);
                if (stack.isEmpty()) {
                    return returned;
                }
                storeOrDispenseReturnedItem(source, returned, facing);
                return stack;
            }
        }
        return fallback.dispense(source, stack);
    }

    private static void storeOrDispenseReturnedItem(BlockSource source, ItemStack returned, Direction facing) {
        if (returned.isEmpty()) {
            return;
        }
        for (int slot = 0; slot < source.blockEntity().getContainerSize(); slot++) {
            if (source.blockEntity().getItem(slot).isEmpty()) {
                source.blockEntity().setItem(slot, returned);
                return;
            }
        }
        DefaultDispenseItemBehavior.spawnItem(source.level(), returned, 6, facing,
                DispenserBlock.getDispensePosition(source));
    }

}
