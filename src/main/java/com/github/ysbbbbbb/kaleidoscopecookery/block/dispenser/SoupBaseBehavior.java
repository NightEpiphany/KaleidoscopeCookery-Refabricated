package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import org.jetbrains.annotations.NotNull;

public record SoupBaseBehavior(DispenseItemBehavior fallback) implements DispenseItemBehavior {
    @Override
    public @NotNull ItemStack dispense(BlockSource source, @NotNull ItemStack stack) {
        ServerLevel level = source.getLevel();
        Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
        if (level.getBlockEntity(source.getPos().relative(facing)) instanceof StockpotBlockEntity stockpot) {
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
                if (!returned.isEmpty() && source.<DispenserBlockEntity>getEntity().addItem(returned) < 0) {
                    DefaultDispenseItemBehavior.spawnItem(level, returned, 6, facing, DispenserBlock.getDispensePosition(source));
                }
                return stack;
            }
        }
        return fallback.dispense(source, stack);
    }

    private static void storeOrDispenseReturnedItem(BlockSource source, ItemStack returned, Direction facing) {
        if (returned.isEmpty()) {
            return;
        }
        DispenserBlockEntity dispenser = source.getEntity();
        for (int slot = 0; slot < dispenser.getContainerSize(); slot++) {
            if (dispenser.getItem(slot).isEmpty()) {
                dispenser.setItem(slot, returned);
                return;
            }
        }
        DefaultDispenseItemBehavior.spawnItem(source.getLevel(), returned, 6, facing,
                DispenserBlock.getDispensePosition(source));
    }
}
