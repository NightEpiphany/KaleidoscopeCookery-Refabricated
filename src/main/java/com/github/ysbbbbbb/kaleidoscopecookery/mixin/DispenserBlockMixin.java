package com.github.ysbbbbbb.kaleidoscopecookery.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModDispenseBehaviors;
import com.google.common.collect.Iterables;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(DispenserBlock.class)
public abstract class DispenserBlockMixin {
    @WrapOperation(method = "dispenseFrom", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/core/dispenser/DispenseBehavior;dispense(Ljava/lang/Iterable;Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack kaleidoscopeCookery$tryCookwareBehavior(Iterable<DispenseBehavior> behaviors, BlockSource source,
                                                               ItemStack stack, Operation<ItemStack> original) {
        ServerLevel level = source.level();
        if (source.blockEntity().getType() != BlockEntityTypes.DISPENSER || !stack.isItemEnabled(level.enabledFeatures())) {
            return original.call(behaviors, source, stack);
        }

        Direction facing = source.state().getValue(DispenserBlock.FACING);
        BlockEntity cookware = level.getBlockEntity(source.pos().relative(facing));
        if (!(cookware instanceof StockpotBlockEntity) && !(cookware instanceof PotBlockEntity)) {
            return original.call(behaviors, source, stack);
        }

        List<DispenseBehavior> cookwareBehaviors = level.registryAccess().get(ModDispenseBehaviors.COOKWARE)
                .map(Holder::value).orElseGet(List::of);
        if (cookwareBehaviors.isEmpty()) {
            return original.call(behaviors, source, stack);
        }
        return original.call(Iterables.concat(cookwareBehaviors, behaviors), source, stack);
    }

    @Inject(method = "dispenseFrom", at = @At("HEAD"), cancellable = true)
    private void kaleidoscopeCookery$extractStockpotLid(ServerLevel level, BlockState state, BlockPos pos, CallbackInfo ci) {
        Direction facing = state.getValue(DispenserBlock.FACING);
        if (!(level.getBlockEntity(pos.relative(facing)) instanceof StockpotBlockEntity stockpot)) {
            return;
        }
        DispenserBlockEntity dispenser = level.getBlockEntity(pos, BlockEntityTypes.DISPENSER).orElse(null);
        if (dispenser != null && stockpot.extractLidFromDispenser(level, dispenser)) {
            level.levelEvent(LevelEvent.SOUND_DISPENSER_DISPENSE, pos, 0);
            level.levelEvent(LevelEvent.PARTICLES_SHOOT_SMOKE, pos, facing.get3DDataValue());
            ci.cancel();
        }
    }
}
