package com.github.ysbbbbbb.kaleidoscopecookery.client.render.renderstate;

import com.github.ysbbbbbb.kaleidoscopecookery.client.render.block.RedLanternStringAnchorBlockEntityRenderer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

@Environment(EnvType.CLIENT)
public class RedLanternStringAnchorBlockEntityRenderState extends BlockEntityRenderState {
    public Vec3 attachOffset = Vec3.ZERO;
    public float time;
    public float swayZAmplitude;
    public float gustAmplitude;
    public float swayXAmplitude;
    public List<RedLanternStringAnchorBlockEntityRenderer.ConnectionRenderState> connections = List.of();
}
