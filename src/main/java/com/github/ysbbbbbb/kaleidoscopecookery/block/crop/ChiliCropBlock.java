package com.github.ysbbbbbb.kaleidoscopecookery.block.crop;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jspecify.annotations.NonNull;

public class ChiliCropBlock extends BaseCropBlock {

    public static final EnumProperty<ChiliType> CHILI_TYPE = EnumProperty.create("chili_type", ChiliType.class);
    private static final int TYPE_SELECTION_AGE = 3;

    public ChiliCropBlock(Properties p) {
        super(p, () -> ModItems.RED_CHILI, () -> ModItems.CHILI_SEED);
        this.registerDefaultState(this.defaultBlockState().setValue(CHILI_TYPE, ChiliType.UNDEFINED));
    }

    @Override
    protected boolean isRandomlyTicking(@NonNull BlockState state) {
        return super.isRandomlyTicking(state) || state.getValue(CHILI_TYPE) == ChiliType.UNDEFINED;
    }

    @Override
    protected void randomTick(@NonNull BlockState state, @NonNull ServerLevel level, @NonNull BlockPos pos, @NonNull RandomSource random) {
        // 旧存档中已经成熟的辣椒也需要补上类型。
        if (this.isMaxAge(state) && state.getValue(CHILI_TYPE) == ChiliType.UNDEFINED) {
            level.setBlock(pos, this.withGrownType(state, state, random), Block.UPDATE_CLIENTS);
            return;
        }
        super.randomTick(state, level, pos, random);
    }

    @Override
    public void growCrops(@NonNull Level level, @NonNull BlockPos pos, @NonNull BlockState state) {
        if (level instanceof ServerLevel serverLevel) {
            int age = Math.min(this.getMaxAge(), this.getAge(state) + this.getBonemealAgeIncrease(serverLevel));
            BlockState grownState = state.setValue(AGE, age);
            serverLevel.setBlock(pos, this.withGrownType(state, grownState, serverLevel.getRandom()), Block.UPDATE_CLIENTS);
        }
    }

    public BlockState withGrownType(BlockState oldState, BlockState grownState, RandomSource random) {
        ChiliType type = oldState.getValue(CHILI_TYPE);
        if (type == ChiliType.UNDEFINED && this.getAge(grownState) >= TYPE_SELECTION_AGE) {
            type = random.nextInt(5) == 0 ? ChiliType.GREEN : ChiliType.RED;
        }
        return grownState.setValue(CHILI_TYPE, type);
    }

    @Override
    protected ItemStack getHarvestDrop(ServerLevel serverLevel, BlockState state) {
        return switch (state.getValue(CHILI_TYPE)) {
            case UNDEFINED -> {
                // 碳化了
                if (serverLevel.getRandom().nextInt(1000) == 0) {
                    yield Items.COAL.getDefaultInstance();
                }
                yield ItemStack.EMPTY;
            }
            case GREEN -> ModItems.GREEN_CHILI.getDefaultInstance();
            case RED -> super.getHarvestDrop(serverLevel, state);
        };
    }

    @Override
    protected BlockState getStateAfterHarvest(BlockState state) {
        return super.getStateAfterHarvest(state).setValue(CHILI_TYPE, state.getValue(CHILI_TYPE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NonNull Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CHILI_TYPE);
    }

    public enum ChiliType implements StringRepresentable {
        UNDEFINED("undefined"),
        GREEN("green"),
        RED("red");

        private final String descName;

        ChiliType(String descName) {
            this.descName = descName;
        }

        @Override
        public @NonNull String getSerializedName() {
            return this.descName;
        }
    }
}
