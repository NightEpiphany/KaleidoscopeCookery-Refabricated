package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.jspecify.annotations.NonNull;

public final class StockpotLidBehavior implements DispenseBehavior {
    public static final MapCodec<StockpotLidBehavior> CODEC = MapCodec.unit(new StockpotLidBehavior());

    @Override
    public @NonNull DispenseResult execute(@NonNull BlockSource source, ItemStack stack) {
        if (!stack.is(ModItems.STOCKPOT_LID)) {
            return DispenseResult.failure();
        }
        Direction facing = source.state().getValue(DispenserBlock.FACING);
        if (source.level().getBlockEntity(source.pos().relative(facing)) instanceof StockpotBlockEntity stockpot
                && stockpot.putLidFromDispenser(source.level(), stack)) {
            stack.shrink(1);
            return DispenseResult.success(stack);
        }
        return DispenseResult.failure();
    }

    @Override
    public @NonNull MapCodec<StockpotLidBehavior> codec() {
        return CODEC;
    }
}
