package com.github.ysbbbbbb.kaleidoscopecookery.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DispenserBlock.class)
public abstract class DispenserBlockMixin {
    @Inject(
            method = "dispenseFrom",
            at = @At("HEAD"),
            cancellable = true
    )
    private void kaleidoscopeCookery$extractStockpotLid(ServerLevel level, BlockState state, BlockPos pos, CallbackInfo ci) {
        if (!(level.getBlockEntity(pos) instanceof DispenserBlockEntity dispenser) || !dispenser.isEmpty()) {
            return;
        }
        Direction facing = level.getBlockState(pos).getValue(DispenserBlock.FACING);
        if (level.getBlockEntity(pos.relative(facing)) instanceof StockpotBlockEntity stockpot
                && stockpot.extractLidFromDispenser(level, dispenser)) {
            level.levelEvent(LevelEvent.SOUND_DISPENSER_DISPENSE, pos, 0);
            level.levelEvent(LevelEvent.PARTICLES_SHOOT_SMOKE, pos, facing.get3DDataValue());
            ci.cancel();
        }
    }
}
