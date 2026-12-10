package com.github.ysbbbbbb.kaleidoscopecookery.block.food;

import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.NinePart;
import com.github.ysbbbbbb.kaleidoscopecookery.init.registry.FoodBiteAnimateTicks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

/**
 * 特殊的方块类食物，占地 3x3
 */
@SuppressWarnings("deprecation")
public class FoodBiteThreeByThreeBlock extends FoodBiteBlock {
    public static final EnumProperty<NinePart> PART = EnumProperty.create("part", NinePart.class);

    // 是一个 40x40x2 的形状
    private static final VoxelShape LEFT_UP = Block.box(4, 0, 4, 16, 2, 16);
    private static final VoxelShape UP = Block.box(0, 0, 4, 16, 2, 16);
    private static final VoxelShape RIGHT_UP = Block.box(0, 0, 4, 12, 2, 16);
    private static final VoxelShape LEFT_CENTER = Block.box(4, 0, 0, 16, 2, 16);
    private static final VoxelShape CENTER = Block.box(0, 0, 0, 16, 2, 16);
    private static final VoxelShape RIGHT_CENTER = Block.box(0, 0, 0, 12, 2, 16);
    private static final VoxelShape LEFT_DOWN = Block.box(4, 0, 0, 16, 2, 12);
    private static final VoxelShape DOWN = Block.box(0, 0, 0, 16, 2, 12);
    private static final VoxelShape RIGHT_DOWN = Block.box(0, 0, 0, 12, 2, 12);

    // 为附属模组保留原构造器。
    @SuppressWarnings("unused")
    public FoodBiteThreeByThreeBlock(FoodProperties foodProperties, int maxBites,
                                     @Nullable FoodBiteAnimateTicks.AnimateTick animateTick) {
        this(foodProperties, maxBites, animateTick, SoundType.WOOD);
    }

    public FoodBiteThreeByThreeBlock(FoodProperties foodProperties, int maxBites,
                                     @Nullable FoodBiteAnimateTicks.AnimateTick animateTick, SoundType soundType) {
        super(foodProperties, maxBites, animateTick, soundType);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(bites, 0)
                .setValue(FACING, Direction.SOUTH)
                .setValue(PART, NinePart.CENTER)
                .setValue(QUALITY, DEFAULT_QUALITY)
        );
    }

    protected void handleRemove(Level world, BlockPos pos, BlockState state, @Nullable Player player) {
        if (world.isClientSide) {
            return;
        }
        NinePart part = state.getValue(PART);
        BlockPos centerPos = pos.subtract(new Vec3i(part.getPosX(), 0, part.getPosY()));
        if (!world.getBlockState(centerPos).is(this)) {
            return;
        }
        for (int i = -1; i < 2; i++) {
            for (int j = -1; j < 2; j++) {
                BlockPos offsetPos = centerPos.offset(i, 0, j);
                if (i == 0 && j == 0) {
                    world.destroyBlock(offsetPos, true, player);
                } else {
                    world.setBlock(offsetPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
                }
            }
        }
    }

    protected static BlockPos getCenterPos(BlockPos pos, NinePart part) {
        return pos.offset(-part.getPosX(), 0, -part.getPosY());
    }

    protected boolean isMatchingPart(BlockState state, NinePart part, Direction facing) {
        return state.is(this) && state.getValue(PART) == part && state.getValue(FACING) == facing;
    }

    protected void destroyCenter(Level level, BlockPos centerPos, Direction facing, @Nullable Player player) {
        if (isMatchingPart(level.getBlockState(centerPos), NinePart.CENTER, facing)) {
            level.destroyBlock(centerPos, true, player);
        }
    }

    protected void removeOuterParts(Level level, BlockPos centerPos, Direction facing) {
        for (NinePart part : NinePart.values()) {
            if (part.isCenter()) {
                continue;
            }
            BlockPos partPos = centerPos.offset(part.getPosX(), 0, part.getPosY());
            BlockState partState = level.getBlockState(partPos);
            if (isMatchingPart(partState, part, facing)) {
                level.setBlock(partPos, partState.getFluidState().createLegacyBlock(),
                        Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public @NotNull InteractionResult use(BlockState state, @NotNull Level level, @NotNull BlockPos pos, Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        BlockPos centerPos = getCenterPos(pos, state.getValue(PART));
        BlockState centerState = level.getBlockState(centerPos);
        if (!isMatchingPart(centerState, NinePart.CENTER, state.getValue(FACING))) {
            return InteractionResult.PASS;
        }

        // 将使用逻辑全部交给中心部分处理
        ItemStack itemInHand = player.getItemInHand(hand);
        int bites = centerState.getValue(this.bites);
        if (bites >= getMaxBites()) {
            handleRemove(level, centerPos, centerState, player);
            return InteractionResult.SUCCESS;
        }
        if (level.isClientSide) {
            if (eat(level, centerPos, centerState, player).consumesAction()) {
                return InteractionResult.SUCCESS;
            }
            if (itemInHand.isEmpty()) {
                return InteractionResult.CONSUME;
            }
        }
        return eat(level, centerPos, centerState, player);
    }

    @Override
    public void playerWillDestroy(@NotNull Level world, @NotNull BlockPos pos, @NotNull BlockState state, @NotNull Player player) {
        if (!world.isClientSide) {
            destroyCenter(world, getCenterPos(pos, state.getValue(PART)), state.getValue(FACING), player);
        }
        super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    public void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos,
                         @NotNull BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !newState.is(this) && !movedByPiston) {
            NinePart part = state.getValue(PART);
            Direction facing = state.getValue(FACING);
            if (part.isCenter()) {
                removeOuterParts(level, pos, facing);
            } else {
                destroyCenter(level, getCenterPos(pos, part), facing, null);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos centerPos = context.getClickedPos();
        FluidState fluidState = context.getLevel().getFluidState(context.getClickedPos());
        for (int i = -1; i < 2; i++) {
            for (int j = -1; j < 2; j++) {
                BlockPos searchPos = centerPos.offset(i, 0, j);
                if (!context.getLevel().getBlockState(searchPos).canBeReplaced(context)) {
                    return null;
                }
            }
        }
        return this.defaultBlockState()
                .setValue(WATERLOGGED, fluidState.getType() == Fluids.WATER)
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(@NotNull Level worldIn, @NotNull BlockPos pos, @NotNull BlockState state, @Nullable LivingEntity placer, @NotNull ItemStack stack) {
        super.setPlacedBy(worldIn, pos, state, placer, stack);
        if (worldIn.isClientSide) {
            return;
        }
        for (NinePart part : NinePart.values()) {
            if (part.isCenter()) {
                continue;
            }
            BlockPos partPos = pos.offset(part.getPosX(), 0, part.getPosY());
            BlockState partState = state.setValue(PART, part)
                    .setValue(WATERLOGGED, worldIn.getFluidState(partPos).getType() == Fluids.WATER);
            worldIn.setBlock(partPos, partState, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> pBuilder) {
        pBuilder.add(FACING, QUALITY, PART, WATERLOGGED);
    }

    @Override
    protected void createBitesBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(bites, FACING, QUALITY, PART, WATERLOGGED);
    }

    @SuppressWarnings("DuplicatedCode")
    @Override
    public @NotNull VoxelShape getShape(@NotNull BlockState pState, @NotNull BlockGetter pLevel, @NotNull BlockPos pPos, @NotNull CollisionContext pContext) {
        NinePart value = pState.getValue(PART);
        return switch (value) {
            case LEFT_UP -> LEFT_UP;
            case UP -> UP;
            case RIGHT_UP -> RIGHT_UP;
            case LEFT_CENTER -> LEFT_CENTER;
            case CENTER -> CENTER;
            case RIGHT_CENTER -> RIGHT_CENTER;
            case LEFT_DOWN -> LEFT_DOWN;
            case DOWN -> DOWN;
            case RIGHT_DOWN -> RIGHT_DOWN;
        };
    }

    @Override
    public @NotNull List<ItemStack> getDrops(@NotNull BlockState state, LootParams.@NotNull Builder pParams) {
        // 只有中心部分掉落物品
        if (state.getValue(PART) != NinePart.CENTER) {
            return Collections.emptyList();
        }
        return super.getDrops(state, pParams);
    }
}
