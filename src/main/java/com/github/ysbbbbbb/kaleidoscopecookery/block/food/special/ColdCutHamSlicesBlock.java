package com.github.ysbbbbbb.kaleidoscopecookery.block.food.special;

import com.github.ysbbbbbb.kaleidoscopecookery.block.food.FoodBiteThreeByThreeBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.food.special.ColdCutHamSlicesBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.registry.FoodBiteAnimateTicks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

public class ColdCutHamSlicesBlock extends FoodBiteThreeByThreeBlock implements EntityBlock {
    public ColdCutHamSlicesBlock(BlockBehaviour.Properties properties, FoodProperties foodProperties,
                                 Consumable consumable, int maxBites,
                                 @Nullable FoodBiteAnimateTicks.AnimateTick animateTick) {
        super(properties, foodProperties, consumable, maxBites, animateTick);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NonNull BlockPos pos, BlockState state) {
        return state.getValue(PART).isCenter() ? new ColdCutHamSlicesBlockEntity(pos, state) : null;
    }

    @Override
    public @NonNull RenderShape getRenderShape(@NonNull BlockState state) {
        return RenderShape.INVISIBLE;
    }
}
