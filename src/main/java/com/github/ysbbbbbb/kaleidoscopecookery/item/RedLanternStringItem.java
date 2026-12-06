package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.github.ysbbbbbb.kaleidoscopecookery.block.decoration.RedLanternStringAnchorBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration.RedLanternStringAnchorBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

public class RedLanternStringItem extends Item {
    public static final double MAX_DISTANCE = 16.0;

    private static final String MARKER_TAG = "LanternMarker";
    private static final String ANCHOR_POS_TAG = "AnchorPos";
    private static final String CLICKED_POS_TAG = "ClickedPos";
    private static final String FACING_TAG = "Facing";
    private static final String DIMENSION_TAG = "Dimension";

    private static final DustParticleOptions RED_MARKER_DUST = new DustParticleOptions(0xFF4026, 1.1F);
    private static final DustParticleOptions GOLD_MARKER_DUST = new DustParticleOptions(0xFFD140, 0.9F);

    public RedLanternStringItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public @NonNull InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        BlockPos clickedPos = context.getClickedPos();
        Direction clickedFace = context.getClickedFace();

        BlockState clickedState = level.getBlockState(clickedPos);
        BlockPos targetAnchorPos;
        Direction targetFacing;
        if (clickedState.is(ModBlocks.RED_LANTERN_STRING_ANCHOR)) {
            // 可以多个灯串用一个节点
            targetAnchorPos = clickedPos;
            targetFacing = clickedState.getValue(RedLanternStringAnchorBlock.FACING);
        } else {
            targetAnchorPos = clickedPos.relative(clickedFace);
            targetFacing = clickedFace;

            if (!canPlaceAnchorAt(level, targetAnchorPos, targetFacing)) {
                if (!level.isClientSide()) {
                    player.sendOverlayMessage(Component.translatable("message.kaleidoscope_cookery.lantern_string.cannot_place"));
                }
                return InteractionResult.FAIL;
            }
        }

        String currentDim = level.dimension().identifier().toString();
        CompoundTag marker = getMarkerTag(stack);

        // 第一次点击：记录标记点
        if (marker == null || !currentDim.equals(marker.getStringOr(DIMENSION_TAG, ""))) {
            if (!level.isClientSide()) {
                setMarker(stack, targetAnchorPos, clickedPos, targetFacing, currentDim);
                player.sendOverlayMessage(Component.translatable("message.kaleidoscope_cookery.lantern_string.click_other"));
                level.playSound(null, targetAnchorPos, SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 0.8F, 1.1F);
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }

        // 第二次点击：校验距离并连接
        BlockPos firstAnchorPos = readBlockPos(marker.get(ANCHOR_POS_TAG));
        BlockPos firstClickedPos = readBlockPos(marker.get(CLICKED_POS_TAG));
        if (firstAnchorPos == null || firstClickedPos == null) {
            if (!level.isClientSide()) {
                clearMarker(stack);
            }
            return InteractionResult.FAIL;
        }
        Direction firstFacing = Direction.from3DDataValue(marker.getIntOr(FACING_TAG, Direction.NORTH.get3DDataValue()));

        // 点击同一个方块位置或距离过近
        if (clickedPos.equals(firstClickedPos)
            || targetAnchorPos.equals(firstAnchorPos)
            || firstAnchorPos.distSqr(targetAnchorPos) < 1.0
        ) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.kaleidoscope_cookery.lantern_string.too_close"));
            }
            return InteractionResult.FAIL;
        }

        // 超过最大连接距离
        double dist = Math.sqrt(firstAnchorPos.distSqr(targetAnchorPos));
        if (dist > MAX_DISTANCE) {
            if (!level.isClientSide()) {
                player.sendOverlayMessage(Component.translatable("message.kaleidoscope_cookery.lantern_string.too_far"));
            }
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
            // 校验第一个点现在依然有效
            boolean firstExists = level.getBlockState(firstAnchorPos).is(ModBlocks.RED_LANTERN_STRING_ANCHOR);

            // 首次放置，但是位置不可用
            if (!firstExists && !canPlaceAnchorAt(level, firstAnchorPos, firstFacing)) {
                clearMarker(stack);
                player.sendOverlayMessage(Component.translatable("message.kaleidoscope_cookery.lantern_string.cannot_place"));
                return InteractionResult.FAIL;
            }

            // 首次放置
            if (!firstExists) {
                placeAnchor(level, firstAnchorPos, firstFacing);
            }

            // 第二个点放置（前面已经检查过放置条件了）
            boolean secondExists = level.getBlockState(targetAnchorPos).is(ModBlocks.RED_LANTERN_STRING_ANCHOR);
            if (!secondExists) {
                placeAnchor(level, targetAnchorPos, targetFacing);
            }

            // 都存在，开始构建灯串
            if (level.getBlockEntity(firstAnchorPos) instanceof RedLanternStringAnchorBlockEntity firstBe
                && level.getBlockEntity(targetAnchorPos) instanceof RedLanternStringAnchorBlockEntity secondBe) {
                // 距离过近
                if (firstBe.hasConnectionWith(targetAnchorPos)) {
                    clearMarker(stack);
                    player.sendOverlayMessage(Component.translatable("message.kaleidoscope_cookery.lantern_string.too_close"));
                    return InteractionResult.FAIL;
                }

                firstBe.addOutgoing(targetAnchorPos);
                secondBe.addIncoming(firstAnchorPos);

                clearMarker(stack);
                if (!player.isCreative()) {
                    stack.shrink(1);
                }
                level.playSound(null, targetAnchorPos, SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    @Override
    public void inventoryTick(@NonNull ItemStack stack, @NonNull ServerLevel level, @NonNull Entity entity, @Nullable EquipmentSlot slot) {
        if (!(entity instanceof Player player)) {
            return;
        }
        CompoundTag marker = getMarkerTag(stack);
        if (marker == null) {
            return;
        }

        boolean holding = player.getMainHandItem() == stack || player.getOffhandItem() == stack;
        String currentDim = level.dimension().identifier().toString();
        if (!holding || !currentDim.equals(marker.getStringOr(DIMENSION_TAG, ""))) {
            clearMarker(stack);
            return;
        }

        BlockPos anchorPos = readBlockPos(marker.get(ANCHOR_POS_TAG));
        if (anchorPos == null) {
            clearMarker(stack);
            return;
        }
        Direction facing = Direction.from3DDataValue(marker.getIntOr(FACING_TAG, Direction.NORTH.get3DDataValue()));

        // 如果标记点太远或所附着方块已失效，自动清除
        if (player.distanceToSqr(Vec3.atCenterOf(anchorPos)) > (MAX_DISTANCE + 8.0) * (MAX_DISTANCE + 8.0)) {
            clearMarker(stack);
            return;
        }
        boolean validAnchor = level.getBlockState(anchorPos).is(ModBlocks.RED_LANTERN_STRING_ANCHOR)
                || canPlaceAnchorAt(level, anchorPos, facing);
        if (!validAnchor) {
            clearMarker(stack);
            return;
        }

        // 在服务端生成粒子，便于 26.1.2 的物品栏 tick 生命周期展示标记点。
        Vec3 center = RedLanternStringAnchorBlock.getWorldAttachPoint(anchorPos, facing);
        RandomSource random = level.getRandom();
        double ox = (random.nextDouble() - 0.5) * 1.5;
        double oy = (random.nextDouble() - 0.5) * 1.5;
        double oz = (random.nextDouble() - 0.5) * 1.5;
        DustParticleOptions dust = random.nextBoolean() ? RED_MARKER_DUST : GOLD_MARKER_DUST;
        level.sendParticles(dust, center.x + ox, center.y + oy, center.z + oz,
                1, 0.0, 0.01, 0.0, 0.0);
    }

    @SuppressWarnings("deprecation")
    private static boolean canPlaceAnchorAt(Level level, BlockPos anchorPos, Direction facing) {
        if (!level.hasChunkAt(anchorPos)) {
            return false;
        }
        BlockState existing = level.getBlockState(anchorPos);
        if (!existing.isAir() && !existing.canBeReplaced()) {
            return false;
        }
        BlockState candidate = ModBlocks.RED_LANTERN_STRING_ANCHOR
                .defaultBlockState()
                .setValue(RedLanternStringAnchorBlock.FACING, facing);
        return candidate.canSurvive(level, anchorPos);
    }

    @Nullable
    private static CompoundTag getMarkerTag(ItemStack stack) {
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return null;
        }
        CompoundTag tag = customData.copyTag();
        return tag.getCompound(MARKER_TAG).orElse(null);
    }

    private static void setMarker(ItemStack stack, BlockPos anchorPos, BlockPos clickedPos, Direction facing, String dimension) {
        CompoundTag marker = new CompoundTag();
        marker.put(ANCHOR_POS_TAG, writeBlockPos(anchorPos));
        marker.put(CLICKED_POS_TAG, writeBlockPos(clickedPos));
        marker.putInt(FACING_TAG, facing.get3DDataValue());
        marker.putString(DIMENSION_TAG, dimension);
        CompoundTag customData = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        customData.put(MARKER_TAG, marker);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(customData));
    }

    private static void clearMarker(ItemStack stack) {
        CustomData currentData = stack.get(DataComponents.CUSTOM_DATA);
        if (currentData == null) {
            return;
        }
        CompoundTag customData = currentData.copyTag();
        customData.remove(MARKER_TAG);
        if (customData.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(customData));
        }
    }

    private static void placeAnchor(Level level, BlockPos anchorPos, Direction facing) {
        BlockState state = ModBlocks.RED_LANTERN_STRING_ANCHOR.defaultBlockState()
                .setValue(RedLanternStringAnchorBlock.FACING, facing)
                .setValue(RedLanternStringAnchorBlock.WATERLOGGED, level.getFluidState(anchorPos).getType() == Fluids.WATER);
        level.setBlock(anchorPos, state, Block.UPDATE_ALL);
    }

    @Nullable
    private static BlockPos readBlockPos(Tag tag) {
        if (tag instanceof CompoundTag position) {
            var x = position.getInt("X");
            var y = position.getInt("Y");
            var z = position.getInt("Z");
            if (x.isPresent() && y.isPresent() && z.isPresent()) {
                return new BlockPos(x.get(), y.get(), z.get());
            }
        }
        return null;
    }

    private static CompoundTag writeBlockPos(BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("X", pos.getX());
        tag.putInt("Y", pos.getY());
        tag.putInt("Z", pos.getZ());
        return tag;
    }
}
