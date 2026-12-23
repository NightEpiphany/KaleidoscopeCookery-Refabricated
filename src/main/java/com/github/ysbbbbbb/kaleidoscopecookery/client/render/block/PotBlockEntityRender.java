package com.github.ysbbbbbb.kaleidoscopecookery.client.render.block;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.client.render.renderstate.PotBlockEntityRenderState;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.PotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModDataComponents;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;

@Environment(EnvType.CLIENT)
public class PotBlockEntityRender implements BlockEntityRenderer<PotBlockEntity, PotBlockEntityRenderState> {
    private static final double ITEM_LAYER_OFFSET = 0.025;

    private final ItemModelResolver itemModelResolver;

    public PotBlockEntityRender(BlockEntityRendererProvider.Context context) {
        this.itemModelResolver = context.itemModelResolver();
    }

    @Override
    public @NonNull PotBlockEntityRenderState createRenderState() {
        return new PotBlockEntityRenderState();
    }

    @Override
    public void extractRenderState(@NonNull PotBlockEntity blockEntity, @NonNull PotBlockEntityRenderState blockEntityRenderState, float f, @NonNull Vec3 vec3, ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, blockEntityRenderState, f, vec3, crumblingOverlay);
        blockEntityRenderState.data = blockEntity.animationData;
        blockEntityRenderState.seed = blockEntity.getSeed();
        blockEntityRenderState.rotation = blockEntity.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).get2DDataValue() * 90;
        int status = blockEntity.getStatus();
        // 焦糊了菜会变黑
        if (status == PotBlockEntity.BURNT) {
            blockEntityRenderState.lightCoords = OverlayTexture.u(Math.clamp(blockEntity.getCurrentTick() / 25, 0, 16));
        }

        int posLong = (int) blockEntity.getBlockPos().asLong();
        if ((status == PotBlockEntity.FINISHED || status == PotBlockEntity.BURNT) && !blockEntity.requiresServingContainer()) {
            // 锅铲出锅的成品按份数堆叠，烧焦时只显示一份。
            ItemStack result = blockEntity.getResult();
            int count = Math.min(result.getCount(), status == PotBlockEntity.BURNT ? 1 : PotRecipe.RECIPES_SIZE);
            ItemStackRenderState output = new ItemStackRenderState();
            this.itemModelResolver.updateForTopItem(output, result, ItemDisplayContext.FIXED, blockEntity.getLevel(), null, posLong - 1);
            blockEntityRenderState.items = Collections.nCopies(count, output);
            return;
        }

        // 烹饪中或需要另备盛具时，锅中只显示原料。
        var inputs = blockEntity.getInputs();
        blockEntityRenderState.items = new ArrayList<>(inputs.size());
        for (int index = 0; index < inputs.size(); index++) {
            ItemStackRenderState itemStackRenderState = new ItemStackRenderState();
            ItemStack itemStack = inputs.get(index);
            if (itemStack.is(TagMod.SPECIAL)) {
                itemStack.set(ModDataComponents.SPECIAL_RENDER, true);
            }
            this.itemModelResolver.updateForTopItem(itemStackRenderState, itemStack, ItemDisplayContext.FIXED, blockEntity.getLevel(), null, posLong + index);
            blockEntityRenderState.items.add(itemStackRenderState);
        }
    }

    @Override
    public void submit(PotBlockEntityRenderState blockEntityRenderState, @NonNull PoseStack poseStack, @NonNull SubmitNodeCollector submitNodeCollector, @NonNull CameraRenderState cameraRenderState) {
        RandomSource source = RandomSource.create(blockEntityRenderState.seed);
        var data = blockEntityRenderState.data;
        long time = System.currentTimeMillis() - data.timestamp;

        if (data.preSeed == -1L) {
            data.preSeed = blockEntityRenderState.seed;
        }
        if (data.preSeed != blockEntityRenderState.seed) {
            data.preSeed = blockEntityRenderState.seed;
            if (time > 1000) {
                data.timestamp = System.currentTimeMillis();
                data.randomHeights = new float[PotRecipe.RECIPES_SIZE];
                for (int i = 0; i < data.randomHeights.length; i++) {
                    data.randomHeights[i] = 0.25f + source.nextFloat();
                }
            }
        }

        poseStack.pushPose();
        poseStack.translate(0.5, 0.1, 0.5);
        poseStack.mulPose(Axis.YN.rotationDegrees(blockEntityRenderState.rotation));
        poseStack.mulPose(Axis.XN.rotationDegrees(90));
        poseStack.scale(0.5f, 0.5f, 0.5f);

        for (int i = 0; i < blockEntityRenderState.items.size(); i++) {
            ItemStackRenderState item = blockEntityRenderState.items.get(i);
            if (item.isEmpty()) {
                continue;
            }

            poseStack.pushPose();
            poseStack.mulPose(Axis.ZN.rotationDegrees(i * (90 + source.nextInt(90))));
            if (time < 1000) {
                poseStack.translate(0, 0, data.randomHeights[i] * Mth.sin(Mth.PI * time / 1000f));
                poseStack.mulPose(Axis.XN.rotationDegrees(720f / 1000 * time));
            }
            item.submit(poseStack, submitNodeCollector, blockEntityRenderState.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
            poseStack.translate(0, 0, ITEM_LAYER_OFFSET);
        }

        poseStack.popPose();
    }
}