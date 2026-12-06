package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.github.ysbbbbbb.kaleidoscopecookery.block.decoration.RedLanternStringAnchorBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration.RedLanternStringAnchorBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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

        LanternStringMarker marker = stack.get(ModDataComponents.LANTERN_STRING_MARKER);

        // 第一次点击：记录标记点
        if (marker == null || !level.dimension().equals(marker.dimension())) {
            if (!level.isClientSide()) {
                stack.set(ModDataComponents.LANTERN_STRING_MARKER,
                        new LanternStringMarker(targetAnchorPos, clickedPos, targetFacing, level.dimension()));
                player.sendOverlayMessage(Component.translatable("message.kaleidoscope_cookery.lantern_string.click_other"));
                level.playSound(null, targetAnchorPos, SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 0.8F, 1.1F);
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }

        // 第二次点击：校验距离并连接
        BlockPos firstAnchorPos = marker.anchorPos();
        BlockPos firstClickedPos = marker.clickedPos();
        Direction firstFacing = marker.facing();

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
                stack.remove(ModDataComponents.LANTERN_STRING_MARKER);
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
                    stack.remove(ModDataComponents.LANTERN_STRING_MARKER);
                    player.sendOverlayMessage(Component.translatable("message.kaleidoscope_cookery.lantern_string.too_close"));
                    return InteractionResult.FAIL;
                }

                firstBe.addOutgoing(targetAnchorPos);
                secondBe.addIncoming(firstAnchorPos);

                stack.remove(ModDataComponents.LANTERN_STRING_MARKER);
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
        LanternStringMarker marker = stack.get(ModDataComponents.LANTERN_STRING_MARKER);
        if (marker == null) {
            return;
        }

        boolean holding = player.getMainHandItem() == stack || player.getOffhandItem() == stack;
        if (!holding || !level.dimension().equals(marker.dimension())) {
            stack.remove(ModDataComponents.LANTERN_STRING_MARKER);
            return;
        }

        BlockPos anchorPos = marker.anchorPos();
        Direction facing = marker.facing();

        // 如果标记点太远或所附着方块已失效，自动清除
        if (player.distanceToSqr(Vec3.atCenterOf(anchorPos)) > (MAX_DISTANCE + 8.0) * (MAX_DISTANCE + 8.0)) {
            stack.remove(ModDataComponents.LANTERN_STRING_MARKER);
            return;
        }
        boolean validAnchor = level.getBlockState(anchorPos).is(ModBlocks.RED_LANTERN_STRING_ANCHOR)
                || canPlaceAnchorAt(level, anchorPos, facing);
        if (!validAnchor) {
            stack.remove(ModDataComponents.LANTERN_STRING_MARKER);
            return;
        }

        // 由服务端发送标记点粒子。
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

    private static void placeAnchor(Level level, BlockPos anchorPos, Direction facing) {
        BlockState state = ModBlocks.RED_LANTERN_STRING_ANCHOR.defaultBlockState()
                .setValue(RedLanternStringAnchorBlock.FACING, facing)
                .setValue(RedLanternStringAnchorBlock.WATERLOGGED, level.getFluidState(anchorPos).getType() == Fluids.WATER);
        level.setBlock(anchorPos, state, Block.UPDATE_ALL);
    }
}
