package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.DispenserBlock;
import org.jspecify.annotations.NonNull;

public final class FruitBasketDispenseBehavior implements DispenseBehavior {
    public static final MapCodec<FruitBasketDispenseBehavior> CODEC = MapCodec.unit(new FruitBasketDispenseBehavior());

    @Override
    public @NonNull DispenseResult execute(@NonNull BlockSource source, ItemStack stack) {
        if (stack.is(ModItems.FRUIT_BASKET) && stack.getItem() instanceof BlockItem blockItem) {
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            BlockPos pos = source.pos().relative(facing);
            Direction placement = facing.getAxis() == Direction.Axis.Y ? Direction.NORTH : facing;
            try {
                DirectionalPlaceContext context = new DirectionalPlaceContext(source.level(), pos, facing, stack, placement);
                if (blockItem.place(context).consumesAction()) {
                    return DispenseResult.success(stack);
                }
            } catch (RuntimeException exception) {
                KaleidoscopeCookery.LOGGER.error("Error trying to place fruit basket at {}", pos, exception);
            }
        }
        return DispenseResult.stoppingFailure();
    }

    @Override
    public @NonNull MapCodec<FruitBasketDispenseBehavior> codec() {
        return CODEC;
    }
}
