package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.DirectionalPlaceContext;
import net.minecraft.world.level.block.DispenserBlock;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

public final class FruitBasketDispenseBehavior extends OptionalDispenseItemBehavior {
    @Override
    protected @NotNull ItemStack execute(@NonNull BlockSource source, ItemStack stack) {
        setSuccess(false);
        if (stack.is(ModItems.FRUIT_BASKET) && stack.getItem() instanceof BlockItem blockItem) {
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            BlockPos pos = source.pos().relative(facing);
            Direction placement = facing.getAxis() == Direction.Axis.Y ? Direction.NORTH : facing;
            try {
                DirectionalPlaceContext context = new DirectionalPlaceContext(source.level(), pos, facing, stack, placement);
                setSuccess(blockItem.place(context).consumesAction());
            } catch (RuntimeException exception) {
                KaleidoscopeCookery.LOGGER.error("Error trying to place fruit basket at {}", pos, exception);
            }
        }
        return stack;
    }
}
