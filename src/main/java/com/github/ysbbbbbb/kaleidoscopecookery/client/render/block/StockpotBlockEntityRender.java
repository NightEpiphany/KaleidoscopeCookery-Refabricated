package com.github.ysbbbbbb.kaleidoscopecookery.client.render.block;

import com.github.ysbbbbbb.kaleidoscopecookery.api.client.render.ISoupBaseRender;
import com.github.ysbbbbbb.kaleidoscopecookery.api.recipe.soupbase.ISoupBase;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.StockpotBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.client.init.ModModelLoading;
import com.github.ysbbbbbb.kaleidoscopecookery.client.resources.ItemRenderReplacer;
import com.github.ysbbbbbb.kaleidoscopecookery.client.resources.ItemRenderReplacerReloadListener;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.StockpotVisuals;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.soupbase.SoupBaseManager;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Objects;
import java.util.function.Function;

@Environment(EnvType.CLIENT)
public class StockpotBlockEntityRender implements BlockEntityRenderer<StockpotBlockEntity> {
    private final BlockEntityRendererProvider.Context context;
    private final Function<ResourceLocation, ISoupBaseRender> soupBaseRender;
    private static final int LOOP_TICKS = 20;

    public StockpotBlockEntityRender(BlockEntityRendererProvider.Context context) {
        this.context = context;
        this.soupBaseRender = Util.memoize(id -> {
            ISoupBase soupBase = SoupBaseManager.getSoupBase(id);
            if (soupBase != null) {
                return soupBase.getRender();
            }
            return null;
        });
    }

    @SuppressWarnings("ExtractMethodRecommender")
    @Override
    public void render(@NotNull StockpotBlockEntity stockpot, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        BlockState state = stockpot.getBlockState();
        if (state.getValue(StockpotBlock.HAS_LID)) {
            if (state.getValue(StockpotBlock.FINISHED)) {
                this.renderLid(state, level.getGameTime(), partialTick, poseStack, buffer, packedLight, packedOverlay);
            }
            return;
        }
        int status = stockpot.getStatus();
        ISoupBaseRender soupBase = this.soupBaseRender.apply(stockpot.getSoupBaseId());
        if (status == StockpotBlockEntity.PUT_INGREDIENT) {
            soupBase.renderWhenPutIngredient(stockpot, partialTick, poseStack, buffer, packedLight, packedOverlay, 0.38f);
            renderItems(stockpot, poseStack, buffer, packedLight, packedOverlay, false);
        } else if (status == StockpotBlockEntity.COOKING) {
            StockpotVisuals visuals = Objects.requireNonNullElse(stockpot.visuals, StockpotVisuals.DEFAULT);
            soupBase.renderWhenCooking(
                    stockpot, partialTick,
                    poseStack, buffer,
                    packedLight, packedOverlay,
                    visuals.cookingTexture(), 0.38f
            );
            renderItems(stockpot, poseStack, buffer, packedLight, packedOverlay, true);
        } else if (status == StockpotBlockEntity.FINISHED) {
            StockpotVisuals visuals = Objects.requireNonNullElse(stockpot.visuals, StockpotVisuals.DEFAULT);
            float soupHeight = 0.065f;

            // 如果是糖浆
            int syrupUses = stockpot.getSyrupUses();
            if (syrupUses > 0) {
                soupHeight += 0.065f + 0.3f / StockpotBlockEntity.MAX_TAKEOUT_COUNT * syrupUses;
            } else {
                int takeoutCount = stockpot.getTakeoutCount();
                int maxCount = Math.min(stockpot.getResult().getCount(), StockpotBlockEntity.MAX_TAKEOUT_COUNT);
                soupHeight += 0.315f / maxCount * takeoutCount;
            }

            soupBase.renderWhenFinished(
                    stockpot, partialTick,
                    poseStack, buffer,
                    packedLight, packedOverlay,
                    visuals.finishedTexture(), soupHeight
            );
        }
    }

    @Override
    public boolean shouldRender(StockpotBlockEntity stockpot, @NonNull Vec3 cameraPos) {
        BlockState state = stockpot.getBlockState();
        return (state.getValue(StockpotBlock.HAS_LID) && state.getValue(StockpotBlock.FINISHED))
                || BlockEntityRenderer.super.shouldRender(stockpot, cameraPos);
    }

    private void renderLid(BlockState state, long gameTime, float partialTick, PoseStack poseStack,
                           MultiBufferSource buffer, int packedLight, int packedOverlay) {
        ResourceLocation modelId = !state.getValue(StockpotBlock.HAS_BASE) && state.getValue(StockpotBlock.HAS_CHAINS)
                ? ModModelLoading.STOCKPOT_CHAIN_LID : ModModelLoading.STOCKPOT_LID;
        ItemRenderer itemRenderer = this.context.getItemRenderer();
        BakedModel model = itemRenderer.getItemModelShaper().getModelManager().getModel(modelId);
        int facing = state.getValue(StockpotBlock.FACING).get2DDataValue();

        poseStack.pushPose();
        poseStack.translate(0.5, 8.0 / 16.0, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - facing * 90.0F));
        applyLidMotion(poseStack, gameTime, partialTick);
        poseStack.translate(-0.5, -8.0 / 16.0, -0.5);
        assert model != null;
        itemRenderer.renderModelLists(model, ItemStack.EMPTY, packedLight, packedOverlay,
                poseStack, buffer.getBuffer(Sheets.cutoutBlockSheet()));
        poseStack.popPose();
    }

    private void renderItems(StockpotBlockEntity stockpot, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay, boolean isFinished) {
        NonNullList<ItemStack> items = stockpot.getInputs();
        items.stream().filter(s -> ItemUtils.getContainerItem(s).getDefaultInstance().isEmpty() || s.is(TagMod.SPECIAL)).forEach(stack -> {
            if (!stack.isEmpty()) {
                int random = stack.hashCode();
                long time = random + System.currentTimeMillis();
                float offsetX = (random % 100) * 0.002f;
                float offsetZ = (float) (Math.sin(time * 0.0005) * 0.2);
                float offsetY = random % 50 * 0.004f;
                float yRot = (random % 2 == 0 ? -1 : 1) * 20 + random % 10;

                BakedModel model;
                if (isFinished) {
                    model = ItemRenderReplacer.getModel(stockpot.getLevel(), stack, ItemRenderReplacerReloadListener.INSTANCE.stockpotFinished());
                } else {
                    model = ItemRenderReplacer.getModel(stockpot.getLevel(), stack, ItemRenderReplacerReloadListener.INSTANCE.stockpotCooking());
                }

                poseStack.pushPose();
                poseStack.mulPose(Axis.XP.rotationDegrees(85 + random % 10));
                poseStack.scale(0.5f, 0.5f, 0.5f);
                poseStack.translate(0.9 + offsetX, 0.9 + offsetY, -0.5 + offsetZ);
                poseStack.mulPose(Axis.YP.rotationDegrees(yRot));
                poseStack.mulPose(Axis.ZP.rotationDegrees(random % 360));
                this.context.getItemRenderer().render(stack, ItemDisplayContext.FIXED,
                        false, poseStack, buffer, packedLight, packedOverlay, model);
                poseStack.popPose();
            }
        });
    }

    protected static void applyLidMotion(PoseStack poseStack, long gameTime, float partialTick) {
        float time = gameTime % LOOP_TICKS + partialTick;
        // 盖子会被蒸汽顶起
        float lift = puff(time / 5.0F);
        float rebound = puff((time - 5.0F) / 4.0F);
        poseStack.translate(0.0, (lift * 0.95F + rebound * 0.55F) / 16.0F, 0.0);
        poseStack.mulPose(Axis.XP.rotationDegrees(lift * 3.5F - rebound * 2.0F));
    }

    private static float puff(float phase) {
        float height = Mth.sin(Mth.PI * Mth.clamp(phase, 0.0F, 1.0F));
        return height * height;
    }
}
