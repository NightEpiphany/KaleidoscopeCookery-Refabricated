package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public record LanternStringMarker(BlockPos anchorPos, BlockPos clickedPos, Direction facing, ResourceKey<Level> dimension) {
    public static final Codec<LanternStringMarker> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("anchor_pos").forGetter(LanternStringMarker::anchorPos),
            BlockPos.CODEC.fieldOf("clicked_pos").forGetter(LanternStringMarker::clickedPos),
            Direction.CODEC.fieldOf("facing").forGetter(LanternStringMarker::facing),
            Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(LanternStringMarker::dimension)
    ).apply(instance, LanternStringMarker::new));

    public static final StreamCodec<ByteBuf, LanternStringMarker> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, LanternStringMarker::anchorPos,
            BlockPos.STREAM_CODEC, LanternStringMarker::clickedPos,
            Direction.STREAM_CODEC, LanternStringMarker::facing,
            ResourceKey.streamCodec(Registries.DIMENSION), LanternStringMarker::dimension,
            LanternStringMarker::new
    );
}
