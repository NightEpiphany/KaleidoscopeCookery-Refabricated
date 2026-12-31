package com.github.ysbbbbbb.kaleidoscopecookery.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.block.crop.ChiliCropBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.util.CropHooks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CropBlock.class)
public class CropBlockMixin {

    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"))
    public int randomTick(RandomSource instance, int i, Operation<Integer> original,
                          BlockState blockState, ServerLevel serverLevel, BlockPos blockPos, @Local(ordinal = 0) float f) {
        return CropHooks.onCropsGrowPre(
                serverLevel,
                blockPos,
                blockState,
                instance.nextInt((int)(25.0F / f) + 1) == 0)
                ? 0 : 1;
    }

    @WrapOperation(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/CropBlock;getStateForAge(I)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState kaleidoscopeCookery$keepChiliType(CropBlock crop, int age, Operation<BlockState> original,
                                                       BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState grownState = original.call(crop, age);
        return crop instanceof ChiliCropBlock chili ? chili.withGrownType(state, grownState, random) : grownState;
    }

    @Inject(method = "randomTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    public void kaleidoscopeCookery$injectRandomTick(BlockState blockState, ServerLevel serverLevel, BlockPos blockPos, RandomSource randomSource, CallbackInfo ci) {
        CropHooks.onCropsGrowPost(serverLevel, blockPos, blockState);
    }

}
