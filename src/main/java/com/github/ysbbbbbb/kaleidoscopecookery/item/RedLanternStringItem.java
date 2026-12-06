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
        boolean targetExists = clickedState.is(ModBlocks.RED_LANTERN_STRING_ANCHOR);
        BlockPos targetAnchorPos;
        Direction targetFacing;
        if (targetExists) {
            // 可以多个灯串用一个节点
            targetAnchorPos = clickedPos;
            targetFacing = clickedState.getValue(RedLanternStringAnchorBlock.FACING);
        } else {
            targetAnchorPos = clickedPos.relative(clickedFace);
            targetFacing = clickedFace;
        }
        if (!canUseAnchor(level, player, stack, targetAnchorPos, targetFacing)
            || (!targetExists && !canPlaceAnchorAt(level, targetAnchorPos, targetFacing))) {
            return failPlacement(level, player);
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

        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        return connectAnchors(serverLevel, player, stack, marker, targetAnchorPos, targetFacing);
    }

    @SuppressWarnings("deprecation")
    private static InteractionResult connectAnchors(ServerLevel level, Player player, ItemStack stack,
                                                     LanternStringMarker marker, BlockPos targetPos, Direction targetFacing) {
        BlockPos firstPos = marker.anchorPos();
        if (!level.hasChunkAt(firstPos)) {
            stack.remove(ModDataComponents.LANTERN_STRING_MARKER);
            return failPlacement(level, player);
        }

        BlockState firstState = level.getBlockState(firstPos);
        boolean firstExists = firstState.is(ModBlocks.RED_LANTERN_STRING_ANCHOR);
        Direction firstFacing = firstExists ? firstState.getValue(RedLanternStringAnchorBlock.FACING) : marker.facing();
        if (!canUseAnchor(level, player, stack, firstPos, firstFacing)
            || (!firstExists && !canPlaceAnchorAt(level, firstPos, firstFacing))) {
            stack.remove(ModDataComponents.LANTERN_STRING_MARKER);
            return failPlacement(level, player);
        }

        BlockState targetState = level.getBlockState(targetPos);
        boolean targetExists = targetState.is(ModBlocks.RED_LANTERN_STRING_ANCHOR);
        if (!firstExists && !placeAnchor(level, firstPos, firstFacing)) {
            return failPlacement(level, player);
        }
        if (!targetExists && (!canPlaceAnchorAt(level, targetPos, targetFacing) || !placeAnchor(level, targetPos, targetFacing))) {
            restoreAnchor(level, firstPos, firstState);
            return failPlacement(level, player);
        }

        if (!(level.getBlockEntity(firstPos) instanceof RedLanternStringAnchorBlockEntity firstAnchor)
            || !(level.getBlockEntity(targetPos) instanceof RedLanternStringAnchorBlockEntity targetAnchor)) {
            restoreAnchor(level, targetPos, targetState);
            restoreAnchor(level, firstPos, firstState);
            return failPlacement(level, player);
        }
        if (targetAnchor.hasConnectionWith(firstPos) || !firstAnchor.addOutgoing(targetPos)) {
            restoreAnchor(level, targetPos, targetState);
            restoreAnchor(level, firstPos, firstState);
            stack.remove(ModDataComponents.LANTERN_STRING_MARKER);
            player.sendOverlayMessage(Component.translatable("message.kaleidoscope_cookery.lantern_string.too_close"));
            return InteractionResult.FAIL;
        }

        targetAnchor.addIncoming(firstPos);
        stack.remove(ModDataComponents.LANTERN_STRING_MARKER);
        if (!player.isCreative()) {
            stack.shrink(1);
        }
        level.playSound(null, targetPos, SoundEvents.LEAD_TIED, SoundSource.BLOCKS, 1.0F, 1.0F);
        return InteractionResult.CONSUME;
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
        if (!level.hasChunkAt(anchorPos) || !level.hasChunkAt(anchorPos.relative(facing.getOpposite()))) {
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

    @SuppressWarnings("deprecation")
    private static boolean canUseAnchor(Level level, Player player, ItemStack stack, BlockPos pos, Direction facing) {
        BlockPos supportPos = pos.relative(facing.getOpposite());
        return level.isInWorldBounds(pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.hasChunkAt(pos) && level.hasChunkAt(supportPos)
                && level.mayInteract(player, pos) && level.mayInteract(player, supportPos)
                && player.mayUseItemAt(pos, facing, stack);
    }

    private static InteractionResult failPlacement(Level level, Player player) {
        if (!level.isClientSide()) {
            player.sendOverlayMessage(Component.translatable("message.kaleidoscope_cookery.lantern_string.cannot_place"));
        }
        return InteractionResult.FAIL;
    }

    private static boolean placeAnchor(Level level, BlockPos anchorPos, Direction facing) {
        BlockState state = ModBlocks.RED_LANTERN_STRING_ANCHOR.defaultBlockState()
                .setValue(RedLanternStringAnchorBlock.FACING, facing)
                .setValue(RedLanternStringAnchorBlock.WATERLOGGED, level.getFluidState(anchorPos).getType() == Fluids.WATER);
        return level.setBlock(anchorPos, state, Block.UPDATE_ALL);
    }

    private static void restoreAnchor(Level level, BlockPos pos, BlockState original) {
        if (!original.is(ModBlocks.RED_LANTERN_STRING_ANCHOR)
            && level.getBlockState(pos).is(ModBlocks.RED_LANTERN_STRING_ANCHOR)
            && (!(level.getBlockEntity(pos) instanceof RedLanternStringAnchorBlockEntity anchor) || anchor.hasNoConnections())) {
            level.setBlock(pos, original, Block.UPDATE_ALL);
        }
    }
}
