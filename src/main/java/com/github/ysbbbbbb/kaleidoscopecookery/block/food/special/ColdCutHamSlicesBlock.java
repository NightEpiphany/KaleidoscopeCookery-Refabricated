package com.github.ysbbbbbb.kaleidoscopecookery.block.food.special;

import com.github.ysbbbbbb.kaleidoscopecookery.block.food.FoodBiteThreeByThreeBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.food.special.ColdCutHamSlicesBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.registry.FoodBiteAnimateTicks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

/**
 * 冷切火腿片，占地 3x3，使用自定义实体模型渲染
 */
public class ColdCutHamSlicesBlock extends FoodBiteThreeByThreeBlock implements EntityBlock {
    public ColdCutHamSlicesBlock(FoodProperties foodProperties, int maxBites,
                                 @Nullable FoodBiteAnimateTicks.AnimateTick animateTick) {
        super(foodProperties, maxBites, animateTick, SoundType.DECORATED_POT);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NonNull BlockPos pos, BlockState state) {
        if (state.getValue(PART).isCenter()) {
            return new ColdCutHamSlicesBlockEntity(pos, state);
        }
        return null;
    }

    @SuppressWarnings("deprecation")
    @Override
    public @NonNull RenderShape getRenderShape(@NonNull BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }
}
