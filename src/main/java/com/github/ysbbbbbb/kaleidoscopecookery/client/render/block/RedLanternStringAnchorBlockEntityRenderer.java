package com.github.ysbbbbbb.kaleidoscopecookery.client.render.block;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.decoration.RedLanternStringAnchorBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.client.model.RedLanternModel;
import com.github.ysbbbbbb.kaleidoscopecookery.client.render.renderstate.RedLanternStringAnchorBlockEntityRenderState;
import com.github.ysbbbbbb.kaleidoscopecookery.util.LanternStringCurve;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@Environment(EnvType.CLIENT)
public class RedLanternStringAnchorBlockEntityRenderer implements BlockEntityRenderer<RedLanternStringAnchorBlockEntity, RedLanternStringAnchorBlockEntityRenderState> {
    private static final Identifier LANTERN_TEXTURE = Identifier.fromNamespaceAndPath(
            KaleidoscopeCookery.MOD_ID, "textures/entity/red_lantern.png");
    // The pose stack applies sway at the hanging ring, so keep the model bone neutral.
    private static final RedLanternModel.State LANTERN_STATE = new RedLanternModel.State(0.0F);
    private static final float ROPE_HALF_WIDTH = 0.05F;
    private static final int FULL_BRIGHT = 0xF000F0;

    private final RedLanternModel lanternModel;

    public RedLanternStringAnchorBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.lanternModel = new RedLanternModel(context.bakeLayer(RedLanternModel.LAYER_LOCATION));
    }

    @Override
    public @NonNull RedLanternStringAnchorBlockEntityRenderState createRenderState() {
        return new RedLanternStringAnchorBlockEntityRenderState();
    }

    @Override
    public void extractRenderState(@NonNull RedLanternStringAnchorBlockEntity anchor,
                                   @NonNull RedLanternStringAnchorBlockEntityRenderState state,
                                   float partialTick,
                                   @NonNull Vec3 cameraPosition,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(anchor, state, partialTick, cameraPosition, crumblingOverlay);
        Level level = anchor.getLevel();
        if (level == null || anchor.getOutgoing().isEmpty()) {
            state.connections = List.of();
            return;
        }

        Vec3 startWorld = anchor.getWorldAttachPoint();
        state.attachOffset = anchor.getAttachOffset();
        state.time = level.getGameTime() + partialTick;
        float rainLevel = level.getRainLevel(partialTick);
        float thunderLevel = level.getThunderLevel(partialTick);
        state.swayZAmplitude = 2.5F + rainLevel * 5.0F + thunderLevel * 7.5F;
        state.gustAmplitude = rainLevel * 1.5F + thunderLevel * 3.0F;
        state.swayXAmplitude = 0.8F + rainLevel * 2.2F + thunderLevel * 3.5F;
        List<ConnectionRenderState> connections = new ArrayList<>(anchor.getOutgoing().size());
        for (RedLanternStringAnchorBlockEntity.OutgoingConnection connection : anchor.getOutgoing()) {
            LanternStringCurve curve = connection.getOrComputeCurve(level, startWorld);
            Vec3[] points = curve.getPoints();
            int[] lights = new int[points.length];
            for (int i = 0; i < points.length; i++) {
                lights[i] = LevelRenderer.getLightCoords(level, BlockPos.containing(startWorld.add(points[i])));
            }
            connections.add(new ConnectionRenderState(points, lights, curve.getLanternPositions()));
        }
        state.connections = connections;
    }

    @Override
    public void submit(@NonNull RedLanternStringAnchorBlockEntityRenderState state,
                       @NonNull PoseStack poseStack,
                       @NonNull SubmitNodeCollector submitNodeCollector,
                       @NonNull CameraRenderState cameraRenderState) {
        if (state.connections.isEmpty()) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(state.attachOffset.x, state.attachOffset.y, state.attachOffset.z);
        for (ConnectionRenderState connection : state.connections) {
            this.renderRope(connection, poseStack, submitNodeCollector);
            this.renderLanterns(connection.lanternPositions, state, poseStack, submitNodeCollector);
        }
        poseStack.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    private void renderRope(ConnectionRenderState connection, PoseStack poseStack,
                            SubmitNodeCollector submitNodeCollector) {
        if (connection.points.length < 2) {
            return;
        }

        float[] sideXs = new float[connection.points.length];
        float[] sideZs = new float[connection.points.length];
        for (int i = 0; i < connection.points.length; i++) {
            Vec3 previous = connection.points[Math.max(0, i - 1)];
            Vec3 next = connection.points[Math.min(connection.points.length - 1, i + 1)];
            float dx = (float) (next.x - previous.x);
            float dz = (float) (next.z - previous.z);
            float horizontalLengthSquared = dx * dx + dz * dz;
            if (horizontalLengthSquared > 1.0E-6F) {
                float inverseLength = Mth.invSqrt(horizontalLengthSquared);
                sideXs[i] = dz * inverseLength * ROPE_HALF_WIDTH;
                sideZs[i] = -dx * inverseLength * ROPE_HALF_WIDTH;
            } else {
                sideXs[i] = ROPE_HALF_WIDTH;
            }
        }

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.leash(), (pose, consumer) -> {
            Matrix4f matrix = pose.pose();
            emitRopeStrip(consumer, matrix, connection, sideXs, null, sideZs);
            emitRopeStrip(consumer, matrix, connection, null, ROPE_HALF_WIDTH, null);
        });
    }

    private static void emitRopeStrip(VertexConsumer consumer, Matrix4f matrix,
                                      ConnectionRenderState connection, float @Nullable [] offsetX,
                                      @Nullable Float fixedOffsetY, float @Nullable [] offsetZ) {
        for (int i = 0; i < connection.points.length; i++) {
            Vec3 point = connection.points[i];
            float x = (float) point.x;
            float y = (float) point.y;
            float z = (float) point.z;
            float ox = offsetX == null ? 0.0F : offsetX[i];
            float oy = fixedOffsetY == null ? 0.0F : fixedOffsetY;
            float oz = offsetZ == null ? 0.0F : offsetZ[i];
            float shade = (i & 1) == 0 ? 1.0F : 0.72F;
            float red = 0.62F * shade;
            float green = 0.48F * shade;
            float blue = 0.28F * shade;
            int light = connection.lights[i];

            if (i == 0) {
                addRopeVertex(consumer, matrix, x - ox, y - oy, z - oz, red, green, blue, light);
            }
            addRopeVertex(consumer, matrix, x - ox, y - oy, z - oz, red, green, blue, light);
            addRopeVertex(consumer, matrix, x + ox, y + oy, z + oz, red, green, blue, light);
            if (i == connection.points.length - 1) {
                addRopeVertex(consumer, matrix, x + ox, y + oy, z + oz, red, green, blue, light);
            }
        }
    }

    private static void addRopeVertex(VertexConsumer consumer, Matrix4f matrix,
                                      float x, float y, float z,
                                      float red, float green, float blue, int light) {
        consumer.addVertex(matrix, x, y, z)
                .setColor(red, green, blue, 1.0F)
                .setLight(light);
    }

    private void renderLanterns(List<Vec3> positions, RedLanternStringAnchorBlockEntityRenderState state,
                                PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        for (int i = 0; i < positions.size(); i++) {
            Vec3 position = positions.get(i);
            float swayZ = Mth.sin(state.time * 0.06F + i * 1.3F) * state.swayZAmplitude
                    + Mth.sin(state.time * 0.13F + i * 2.1F) * state.gustAmplitude;
            float swayX = Mth.cos(state.time * 0.05F + i * 1.7F) * state.swayXAmplitude;

            poseStack.pushPose();
            poseStack.translate(position.x, position.y, position.z);
            poseStack.mulPose(Axis.ZP.rotationDegrees(swayZ));
            poseStack.mulPose(Axis.XP.rotationDegrees(swayX));
            poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
            poseStack.translate(0.0, -8.5 / 16.0, 0.0);
            submitNodeCollector.submitModel(this.lanternModel, LANTERN_STATE, poseStack,
                    RenderTypes.entityCutout(LANTERN_TEXTURE), FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 0, null);
            poseStack.popPose();
        }
    }

    public record ConnectionRenderState(Vec3[] points, int[] lights, List<Vec3> lanternPositions) {
    }
}
