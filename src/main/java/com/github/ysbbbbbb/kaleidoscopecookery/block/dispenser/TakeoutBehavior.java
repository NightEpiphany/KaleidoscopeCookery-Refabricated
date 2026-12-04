package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;

@SuppressWarnings("UnstableApiUsage")
public record TakeoutBehavior(DispenseItemBehavior fallback) implements DispenseItemBehavior {
    @Override
    public @NotNull ItemStack dispense(BlockSource source, @NotNull ItemStack stack) {
        Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
        BlockPos cookwarePos = source.getPos().relative(facing);
        ServerLevel level = source.getLevel();
        BlockEntity cookware = level.getBlockEntity(cookwarePos);
        ItemStack product;
        if (cookware instanceof StockpotBlockEntity stockpot) {
            product = stockpot.takeOutProductByDispenser(level, stack);
        } else if (cookware instanceof PotBlockEntity pot) {
            product = pot.takeOutProductByDispenser(level, stack);
            if (product.isEmpty() && stack.is(TagMod.KITCHEN_SHOVEL)) {
                level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, source.getPos(), 0);
                return stack;
            }
        } else {
            return fallback.dispense(source, stack);
        }
        if (product.isEmpty()) {
            return fallback.dispense(source, stack);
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
        CookwareDispenseBehaviors.playSuccess(source, facing);
        return stack;
    }
}
