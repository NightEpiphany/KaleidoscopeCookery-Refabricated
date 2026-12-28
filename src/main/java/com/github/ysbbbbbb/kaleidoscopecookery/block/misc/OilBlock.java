package com.github.ysbbbbbb.kaleidoscopecookery.block.misc;

import io.github.fabricators_of_create.porting_lib.block.StickToBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.NotNull;


public class OilBlock extends Block implements StickToBlock {
    public OilBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.ICE)
                // 讨个好彩头，考上 985
                .friction(0.985f)
                .sound(SoundType.SLIME_BLOCK)
                .noOcclusion()
                .isValidSpawn(OilBlock::never)
        );
    }

    private static boolean never(BlockState state, BlockGetter blockGetter, BlockPos pos, EntityType<?> entityType) {
        return false;
    }

    @Override
    public boolean canStickTo(BlockState state, BlockState other) {
        return !other.is(Blocks.SLIME_BLOCK) && !other.is(Blocks.HONEY_BLOCK) && StickToBlock.super.canStickTo(state, other);
    }

    @Override
    public void animateTick(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, RandomSource random) {
        if (random.nextInt(50) != 0) {
            return;
        }
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1;
        double z = pos.getZ() + 0.5;

        level.addParticle(ParticleTypes.WAX_OFF,
                x + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                y + random.nextDouble() / 3,
                z + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                0.3, 0.1, 0.3);
    }
}


