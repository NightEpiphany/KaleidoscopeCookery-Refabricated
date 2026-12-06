package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.NonNull;

public final class TakeoutBehavior implements DispenseBehavior {
    public static final MapCodec<TakeoutBehavior> CODEC = MapCodec.unit(new TakeoutBehavior());

    @Override
    public @NonNull DispenseResult execute(@NonNull BlockSource source, @NonNull ItemStack stack) {
        if (!isTakeoutItem(stack)) {
            return DispenseResult.failure();
        }

        Direction facing = source.state().getValue(DispenserBlock.FACING);
        BlockPos cookwarePos = source.pos().relative(facing);
        ServerLevel level = source.level();
        BlockEntity cookware = level.getBlockEntity(cookwarePos);
        ItemStack product;
        if (cookware instanceof StockpotBlockEntity stockpot) {
            product = stockpot.takeOutProductByDispenser(level, stack);
        } else if (cookware instanceof PotBlockEntity pot) {
            product = pot.takeOutProductByDispenser(level, stack);
            if (product.isEmpty() && stack.is(TagMod.KITCHEN_SHOVEL)) {
                return DispenseResult.stoppingFailure();
            }
        } else {
            return DispenseResult.failure();
        }
        if (product.isEmpty()) {
            return DispenseResult.failure();
        }

        BlockPos outputPos = cookwarePos.relative(facing);
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, outputPos, facing.getOpposite());
        if (storage != null) {
            try (Transaction transaction = Transaction.openOuter()) {
                long inserted = storage.insert(ItemVariant.of(product), product.getCount(), transaction);
                transaction.commit();
                product.shrink((int) inserted);
            }
        }
        if (!product.isEmpty()) {
            Block.popResource(level, outputPos, product);
        }
        DispenseBehavior.playDefaultAnimation(source, facing);
        return DispenseResult.success(stack);
    }

    private static boolean isTakeoutItem(ItemStack stack) {
        return stack.is(Items.BOWL) || stack.is(Items.FLOWER_POT) || stack.is(ModItems.KITCHEN_SHOVEL)
                || stack.is(ModItems.GLOW_BERRY_SKEWER) || stack.is(ModItems.SWEET_BERRY_SKEWER)
                || stack.is(ModItems.CHORUS_FRUIT_SKEWER) || stack.is(ModItems.APPLE_SKEWER)
                || stack.is(ModItems.CATERPILLAR_SKEWER);
    }

    @Override
    public void playAnimation(BlockSource source, Direction facing) {
        // Only a successful takeout emits smoke.
    }

    @Override
    public @NonNull MapCodec<TakeoutBehavior> codec() {
        return CODEC;
    }
}
