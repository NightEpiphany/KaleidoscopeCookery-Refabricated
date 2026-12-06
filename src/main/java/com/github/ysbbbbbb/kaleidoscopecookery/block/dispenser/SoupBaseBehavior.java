package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import org.jspecify.annotations.NonNull;

public final class SoupBaseBehavior implements DispenseBehavior {
    public static final MapCodec<SoupBaseBehavior> CODEC = MapCodec.unit(new SoupBaseBehavior());

    @Override
    public @NonNull DispenseResult execute(BlockSource source, @NonNull ItemStack stack) {
        ServerLevel level = source.level();
        Direction facing = source.state().getValue(DispenserBlock.FACING);
        if (!(level.getBlockEntity(source.pos().relative(facing)) instanceof StockpotBlockEntity stockpot)) {
            return DispenseResult.failure();
        }

        if (stack.is(Items.BUCKET)) {
            ItemStack returnedSoupBase = stockpot.removeSoupBaseByDispenser(level, stack);
            if (returnedSoupBase != null) {
                return returnRemainder(source, stack, returnedSoupBase);
            }
        }
        ItemStack returnedContainer = stockpot.addSoupBaseByDispenser(level, stack);
        if (returnedContainer == null) {
            return DispenseResult.failure();
        }
        stack.shrink(1);
        return returnRemainder(source, stack, returnedContainer);
    }

    private static DispenseResult returnRemainder(BlockSource source, ItemStack stack, ItemStack remainder) {
        if (stack.isEmpty()) {
            return DispenseResult.success(remainder);
        }
        if (!remainder.isEmpty()) {
            ItemStack remaining = source.blockEntity().insertItem(remainder);
            if (!remaining.isEmpty()) {
                DropItemDispenseBehavior.spawnItem(source, remaining);
            }
        }
        return DispenseResult.success(stack);
    }

    @Override
    public @NonNull MapCodec<SoupBaseBehavior> codec() {
        return CODEC;
    }
}
