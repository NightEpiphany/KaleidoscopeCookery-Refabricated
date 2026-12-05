package com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration;

import com.github.ysbbbbbb.kaleidoscopecookery.block.decoration.RedLanternStringAnchorBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.util.LanternStringCurve;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class RedLanternStringAnchorBlockEntity extends BaseBlockEntity {
    private static final String OUTGOING_TAG = "Outgoing";
    private static final String INCOMING_TAG = "Incoming";

    // 因为可能存在一个节点连接多个灯串的情况，故使用 List 存储
    private final List<OutgoingConnection> outgoing = Lists.newArrayList();
    private final List<BlockPos> incoming = Lists.newArrayList();

    private boolean removing = false;

    public RedLanternStringAnchorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.RED_LANTERN_STRING_ANCHOR_BE, pos, state);
    }

    public Direction getFacing() {
        BlockState state = this.getBlockState();
        if (state.hasProperty(RedLanternStringAnchorBlock.FACING)) {
            return state.getValue(RedLanternStringAnchorBlock.FACING);
        }
        return Direction.NORTH;
    }

    public Vec3 getAttachOffset() {
        return RedLanternStringAnchorBlock.getAttachOffset(this.getFacing());
    }

    public Vec3 getWorldAttachPoint() {
        return RedLanternStringAnchorBlock.getWorldAttachPoint(this.worldPosition, this.getFacing());
    }

    public List<OutgoingConnection> getOutgoing() {
        return this.outgoing;
    }

    public boolean hasConnectionWith(BlockPos otherPos) {
        for (OutgoingConnection conn : this.outgoing) {
            if (conn.targetPos.equals(otherPos)) {
                return true;
            }
        }
        return this.incoming.contains(otherPos);
    }

    public boolean hasNoConnections() {
        return this.outgoing.isEmpty() && this.incoming.isEmpty();
    }

    /**
     * 在起点添加一条指向 targetPos 的连接，并在沿途放置隐形光源。
     */
    public boolean addOutgoing(BlockPos targetPos) {
        if (this.level == null || this.hasConnectionWith(targetPos)) {
            return false;
        }
        OutgoingConnection conn = new OutgoingConnection(targetPos);
        this.outgoing.add(conn);
        if (!this.level.isClientSide()) {
            this.placeLightsForConnection(conn);
        }
        this.refresh();
        return true;
    }

    /**
     * 在终点登记来自 originPos 的连接引用。
     */
    public void addIncoming(BlockPos originPos) {
        if (!this.incoming.contains(originPos)) {
            this.incoming.add(originPos);
            this.refresh();
        }
    }

    /**
     * 移除一条 outgoing 连接，清理沿途光源并按需掉落灯笼串物品。
     */
    public void removeOutgoing(BlockPos targetPos, boolean dropItem) {
        Iterator<OutgoingConnection> it = this.outgoing.iterator();
        boolean removed = false;
        while (it.hasNext()) {
            OutgoingConnection conn = it.next();
            if (conn.targetPos.equals(targetPos)) {
                it.remove();
                this.clearLights(conn);
                if (dropItem && this.level != null && !this.level.isClientSide()) {
                    this.dropLanternString(this.level, this.worldPosition);
                }
                removed = true;
                break;
            }
        }
        if (removed) {
            if (this.level != null && !this.level.isClientSide() && !this.removing && this.hasNoConnections()) {
                this.level.removeBlock(this.worldPosition, false);
            } else {
                this.refresh();
            }
        }
    }

    /**
     * 移除一条 incoming 引用；若本锚点已无任何连接则自动移除本方块。
     */
    public void removeIncoming(BlockPos originPos) {
        if (this.incoming.remove(originPos)) {
            if (this.level != null && !this.level.isClientSide() && !this.removing && this.hasNoConnections()) {
                this.level.removeBlock(this.worldPosition, false);
            } else {
                this.refresh();
            }
        }
    }

    /**
     * 当本锚点被破坏或附着方块消失时调用：断开所有关联连接、清理光源并掉落物品。
     */
    @SuppressWarnings("deprecation")
    public void onAnchorRemoved() {
        if (this.removing || this.level == null || this.level.isClientSide()) {
            return;
        }
        this.removing = true;

        List<OutgoingConnection> outgoingCopy = Lists.newArrayList(this.outgoing);
        this.outgoing.clear();
        for (OutgoingConnection conn : outgoingCopy) {
            this.clearLights(conn);
            if (this.level.hasChunkAt(conn.targetPos) && this.level.getBlockEntity(conn.targetPos) instanceof RedLanternStringAnchorBlockEntity target) {
                target.removeIncoming(this.worldPosition);
            }
            this.dropLanternString(this.level, this.worldPosition);
        }

        List<BlockPos> incomingCopy = Lists.newArrayList(this.incoming);
        this.incoming.clear();
        for (BlockPos originPos : incomingCopy) {
            if (this.level.hasChunkAt(originPos) && this.level.getBlockEntity(originPos) instanceof RedLanternStringAnchorBlockEntity origin) {
                origin.removeOutgoing(this.worldPosition, false);
                this.dropLanternString(this.level, this.worldPosition);
            }
        }
    }

    @Override
    public void preRemoveSideEffects(@NonNull BlockPos pos, @NonNull BlockState state) {
        super.preRemoveSideEffects(pos, state);
        this.onAnchorRemoved();
    }

    private void dropLanternString(Level level, BlockPos pos) {
        Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                new ItemStack(ModItems.RED_LANTERN_STRING));
    }

    @SuppressWarnings("deprecation")
    private void placeLightsForConnection(OutgoingConnection conn) {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }

        Vec3 start = this.getWorldAttachPoint();
        Vec3 end = getTargetWorldAttachPoint(this.level, conn.targetPos);
        LanternStringCurve curve = LanternStringCurve.build(end.subtract(start));

        for (Vec3 localPos : curve.getLanternPositions()) {
            BlockPos lightPos = BlockPos.containing(start.add(localPos));
            if (this.level.hasChunkAt(lightPos)
                && this.level.isEmptyBlock(lightPos)
                && this.level.getBrightness(LightLayer.BLOCK, lightPos) < 14
            ) {
                this.level.setBlock(lightPos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 14), Block.UPDATE_CLIENTS);
                conn.litBlocks.add(lightPos);
            }
        }
    }

    @SuppressWarnings("deprecation")
    private void clearLights(OutgoingConnection conn) {
        if (this.level == null || this.level.isClientSide()) {
            return;
        }
        for (BlockPos lightPos : conn.litBlocks) {
            if (this.level.hasChunkAt(lightPos) && this.level.getBlockState(lightPos).is(Blocks.LIGHT)) {
                this.level.removeBlock(lightPos, false);
            }
        }
        conn.litBlocks.clear();
    }

    @SuppressWarnings("deprecation")
    public static Vec3 getTargetWorldAttachPoint(Level level, BlockPos targetPos) {
        if (level.hasChunkAt(targetPos) && level.getBlockEntity(targetPos) instanceof RedLanternStringAnchorBlockEntity targetAnchor) {
            return targetAnchor.getWorldAttachPoint();
        }
        return Vec3.atCenterOf(targetPos);
    }

    @Override
    protected void saveAdditional(@NonNull ValueOutput valueOutput) {
        super.saveAdditional(valueOutput);
        ValueOutput.TypedOutputList<ConnectionData> outgoingList = valueOutput.list(OUTGOING_TAG, ConnectionData.CODEC);
        for (OutgoingConnection connection : this.outgoing) {
            outgoingList.add(new ConnectionData(connection.targetPos, List.copyOf(connection.litBlocks)));
        }
        ValueOutput.TypedOutputList<BlockPos> incomingList = valueOutput.list(INCOMING_TAG, BlockPos.CODEC);
        this.incoming.forEach(incomingList::add);
    }

    @Override
    protected void loadAdditional(@NonNull ValueInput valueInput) {
        super.loadAdditional(valueInput);
        this.outgoing.clear();
        for (ConnectionData connection : valueInput.listOrEmpty(OUTGOING_TAG, ConnectionData.CODEC)) {
            this.outgoing.add(new OutgoingConnection(connection.target(), connection.litBlocks()));
        }
        this.incoming.clear();
        for (BlockPos incomingPos : valueInput.listOrEmpty(INCOMING_TAG, BlockPos.CODEC)) {
            if (!this.incoming.contains(incomingPos)) {
                this.incoming.add(incomingPos);
            }
        }
    }

    private record ConnectionData(BlockPos target, List<BlockPos> litBlocks) {
        private static final Codec<ConnectionData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BlockPos.CODEC.fieldOf("target").forGetter(ConnectionData::target),
                BlockPos.CODEC.listOf().fieldOf("lights").forGetter(ConnectionData::litBlocks)
        ).apply(instance, ConnectionData::new));
    }

    public static final class OutgoingConnection {
        private final BlockPos targetPos;
        private final Set<BlockPos> litBlocks = Sets.newHashSet();

        private Vec3 cachedDelta;
        private LanternStringCurve cachedCurve;

        public OutgoingConnection(BlockPos targetPos) {
            this.targetPos = targetPos;
        }

        private OutgoingConnection(BlockPos targetPos, List<BlockPos> litBlocks) {
            this.targetPos = targetPos;
            this.litBlocks.addAll(litBlocks);
        }

        public BlockPos getTargetPos() {
            return this.targetPos;
        }

        public LanternStringCurve getOrComputeCurve(Level level, Vec3 startWorld) {
            Vec3 endWorld = getTargetWorldAttachPoint(level, this.targetPos);
            Vec3 delta = endWorld.subtract(startWorld);
            if (this.cachedCurve == null || this.cachedDelta == null || this.cachedDelta.distanceToSqr(delta) > 1.0E-6) {
                this.cachedDelta = delta;
                this.cachedCurve = LanternStringCurve.build(delta);
            }
            return this.cachedCurve;
        }
    }
}
