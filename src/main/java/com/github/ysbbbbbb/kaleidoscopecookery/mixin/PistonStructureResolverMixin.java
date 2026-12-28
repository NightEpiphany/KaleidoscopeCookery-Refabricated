package com.github.ysbbbbbb.kaleidoscopecookery.mixin;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PistonStructureResolver.class)
public abstract class PistonStructureResolverMixin {
    @ModifyReturnValue(method = "canStickToEachOther", at = @At("RETURN"))
    private static boolean kaleidoscopeCookery$preventOilAdhesion(boolean original, BlockState state1, BlockState state2) {
        BlockState neighbor;
        if (state1.is(ModBlocks.OIL_BLOCK)) {
            neighbor = state2;
        } else if (state2.is(ModBlocks.OIL_BLOCK)) {
            neighbor = state1;
        } else {
            return original;
        }
        return original && !neighbor.is(Blocks.SLIME_BLOCK) && !neighbor.is(Blocks.HONEY_BLOCK);
    }
}
