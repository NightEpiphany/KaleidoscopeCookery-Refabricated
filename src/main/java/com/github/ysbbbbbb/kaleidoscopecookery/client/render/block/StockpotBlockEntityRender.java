package com.github.ysbbbbbb.kaleidoscopecookery.client.render.block;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.api.client.render.ISoupBaseRender;
import com.github.ysbbbbbb.kaleidoscopecookery.api.recipe.soupbase.ISoupBase;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.StockpotBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.client.render.renderstate.StockpotBlockEntityRenderState;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.soupbase.MobSoupBase;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.soupbase.SoupBaseManager;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModDataComponents;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.model.loading.v1.ExtraModelKey;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.fish.Pufferfish;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.function.Function;

@Environment(EnvType.CLIENT)
public class StockpotBlockEntityRender implements BlockEntityRenderer<StockpotBlockEntity, StockpotBlockEntityRenderState> {
    private static final Identifier LID_MODEL_ID = Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "block/stockpot_lid");
    private static final Identifier CHAIN_LID_MODEL_ID = Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "block/stockpot_chain_lid");
    private static final ExtraModelKey<BlockStateModel> LID_MODEL_KEY = ExtraModelKey.create(LID_MODEL_ID::toString);
    private static final ExtraModelKey<BlockStateModel> CHAIN_LID_MODEL_KEY = ExtraModelKey.create(CHAIN_LID_MODEL_ID::toString);
    private static final Matrix4fc LID_MODEL_TRANSFORM = new Matrix4f();

    // 锅底上表面为 2/16，非空液面必须高于锅底。
    private static final float MIN_SOUP_HEIGHT = 2 / 16f;
    private static final float MAX_SOUP_HEIGHT = 0.38f;

    /*汤锅的可渲染实体只会做一层渲染，不会将真实实体属性添加到世界当中*/
    private static int nextRenderEntityId = Integer.MIN_VALUE;

    private final Function<Identifier, ISoupBaseRender> soupBaseRender;
    private final ItemModelResolver itemModelResolver;
    private final EntityRenderDispatcher entityRenderDispatcher;

    @SuppressWarnings("all")
    public StockpotBlockEntityRender(BlockEntityRendererProvider.Context context) {
        this.soupBaseRender = Util.memoize(id -> {
            ISoupBase soupBase = SoupBaseManager.getSoupBase(id);
            return soupBase == null ? null : soupBase.getRender();
        });
        this.itemModelResolver = context.itemModelResolver();
        this.entityRenderDispatcher = context.entityRenderer();
    }

    public static void registerModels() {
        ModelLoadingPlugin.register(context -> {
            context.addModel(LID_MODEL_KEY, SimpleUnbakedExtraModel.blockStateModel(LID_MODEL_ID));
            context.addModel(CHAIN_LID_MODEL_KEY, SimpleUnbakedExtraModel.blockStateModel(CHAIN_LID_MODEL_ID));
        });
    }

    @Override
    public @NonNull StockpotBlockEntityRenderState createRenderState() {
        return new StockpotBlockEntityRenderState();
    }

    @Override
    public void extractRenderState(@NonNull StockpotBlockEntity blockEntity, @NonNull StockpotBlockEntityRenderState blockEntityRenderState, float f, @NonNull Vec3 vec3, ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, blockEntityRenderState, f, vec3, crumblingOverlay);
        BlockState state = blockEntity.getBlockState();
        blockEntityRenderState.hasLid = state.getValue(StockpotBlock.HAS_LID);
        blockEntityRenderState.finished = state.getValue(StockpotBlock.FINISHED);
        blockEntityRenderState.partialTick = f;
        blockEntityRenderState.lidFacing = state.getValue(StockpotBlock.FACING).get2DDataValue();
        blockEntityRenderState.lidModel.clear();
        if (blockEntityRenderState.hasLid && blockEntityRenderState.finished) {
            ExtraModelKey<BlockStateModel> modelKey = !state.getValue(StockpotBlock.HAS_BASE) && state.getValue(StockpotBlock.HAS_CHAINS)
                    ? CHAIN_LID_MODEL_KEY : LID_MODEL_KEY;
            BlockStateModel model = Minecraft.getInstance().getModelManager().getModel(modelKey);
            var lidModel = blockEntityRenderState.lidModel;
            model.collectParts(lidModel.scratchRandomSource(blockEntity.getBlockPos().asLong()),
                    lidModel.setupModel(LID_MODEL_TRANSFORM, false));
        }
        if (blockEntityRenderState.hasLid) {
            return;
        }
        int posLong = (int) blockEntity.getBlockPos().asLong();
        blockEntityRenderState.seed = blockEntity.hashCode();
        blockEntityRenderState.soupBaseID = blockEntity.getSoupBaseId();
        blockEntityRenderState.items = new ArrayList<>(blockEntity.getInputs().size());
        blockEntityRenderState.randomSeeds = new ArrayList<>(blockEntity.getInputs().size());
        blockEntityRenderState.status = blockEntity.getStatus();
        blockEntityRenderState.hasLiquidIngredients = blockEntity.liquidMerged();
        for (var index = 0; index < blockEntity.getInputs().size(); index++) {
            ItemStackRenderState itemStackRenderState = new ItemStackRenderState();
            ItemStack itemStack = blockEntity.getInputs().get(index);
            if (itemStack.is(TagMod.SPECIAL)) {
                itemStack.set(ModDataComponents.SPECIAL_RENDER, true);
            }
            if (!(ItemUtils.getContainerItem(itemStack).getDefaultInstance().isEmpty() || itemStack.is(TagMod.SPECIAL)))
                continue;
            this.itemModelResolver.updateForTopItem(itemStackRenderState, itemStack, ItemDisplayContext.FIXED, blockEntity.getLevel(), null, posLong + index);
            blockEntityRenderState.items.add(itemStackRenderState);
            blockEntityRenderState.randomSeeds.add(itemStack.hashCode());
        }
        if (blockEntity.renderEntity == null
                && SoupBaseManager.getSoupBase(blockEntityRenderState.soupBaseID) instanceof MobSoupBase soupBase
                && blockEntity.getLevel() != null) {
            blockEntity.renderEntity = createRenderEntity(soupBase, blockEntity.getSoupBaseItem(), blockEntity.getLevel());
        }
        blockEntityRenderState.renderEntity = blockEntity.renderEntity == null ? null
                : this.entityRenderDispatcher.extractEntity(blockEntity.renderEntity, f);
        blockEntityRenderState.cookingTexture = blockEntity.getCookingTexture();
        blockEntityRenderState.finishedTexture = blockEntity.getFinishedTexture();
        blockEntityRenderState.takeOutCount = blockEntity.getTakeoutCount();
        blockEntityRenderState.syrupUses = blockEntity.getSyrupUses();
        blockEntityRenderState.output = blockEntity.getResult();
    }

    @Override
    public boolean shouldRender(StockpotBlockEntity blockEntity, Vec3 cameraPos) {
        BlockState state = blockEntity.getBlockState();
        return (state.getValue(StockpotBlock.HAS_LID) && state.getValue(StockpotBlock.FINISHED))
                || BlockEntityRenderer.super.shouldRender(blockEntity, cameraPos);
    }

    private static void applyLidMotion(PoseStack poseStack, long gameTime, float partialTick) {
        float time = gameTime % 20 + partialTick;
        float lift = puff(time / 5.0F);
        float rebound = puff((time - 5.0F) / 4.0F);
        poseStack.translate(0.0, (lift * 0.95F + rebound * 0.55F) / 16.0F, 0.0);
        poseStack.rotateDegrees(Axis.XP, lift * 3.5F - rebound * 2.0F);
    }

    private static float puff(float phase) {
        float height = (float) Math.sin(Math.PI * Math.clamp(phase, 0.0F, 1.0F));
        return height * height;
    }

    private static @Nullable Entity createRenderEntity(MobSoupBase soupBase, ItemStack soupBaseItem, Level level) {
        Entity entity = soupBase.getType().create(level, EntitySpawnReason.BUCKET);
        if (entity != null) {
            ItemStack sourceStack = soupBaseItem.isEmpty() ? soupBase.getDisplayStack() : soupBaseItem;
            entity.applyComponentsFromItemStack(sourceStack);
            entity.setId(nextRenderEntityId++);
            // 展示朝向由汤锅的矩阵控制，实体不执行常规 tick，需要同步新旧角度，避免反复插值抖动。
            entity.setYRot(0.0F);
            entity.setXRot(0.0F);
            entity.setOldPosAndRot();
            if (entity instanceof LivingEntity livingEntity) {
                livingEntity.yBodyRot = livingEntity.yBodyRotO = 0.0F;
                livingEntity.yHeadRot = livingEntity.yHeadRotO = 0.0F;
            }
        }
        // 河豚随机膨胀形态
        if (entity instanceof Pufferfish pufferfish)
            pufferfish.setPuffState(level.getRandom().nextInt(3));
        return entity;
    }

    @Override
    public void submit(@NonNull StockpotBlockEntityRenderState blockEntityRenderState, @NonNull PoseStack poseStack, @NonNull SubmitNodeCollector submitNodeCollector, @NonNull CameraRenderState cameraRenderState) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        if (blockEntityRenderState.hasLid) {
            if (blockEntityRenderState.finished && !blockEntityRenderState.lidModel.isEmpty()) {
                poseStack.pushPose();
                poseStack.translate(0.5, 8.0 / 16.0, 0.5);
                poseStack.rotateDegrees(Axis.YP, 180.0F - blockEntityRenderState.lidFacing * 90.0F);
                applyLidMotion(poseStack, level.getGameTime(), blockEntityRenderState.partialTick);
                poseStack.translate(-0.5, -8.0 / 16.0, -0.5);
                blockEntityRenderState.lidModel.submit(poseStack, submitNodeCollector,
                        blockEntityRenderState.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                poseStack.popPose();
            }
            return;
        }
        if (!SoupBaseManager.containsSoupBase(blockEntityRenderState.soupBaseID)) {
            return;
        }
        int status = blockEntityRenderState.status;
        ISoupBaseRender soupBase = this.soupBaseRender.apply(blockEntityRenderState.soupBaseID);
        if (soupBase == null) {
            return;
        }
        if (status == StockpotBlockEntity.PUT_INGREDIENT) {
            soupBase.renderWhenPutIngredient(blockEntityRenderState, 0, poseStack, submitNodeCollector, blockEntityRenderState.lightCoords, OverlayTexture.NO_OVERLAY, MAX_SOUP_HEIGHT, cameraRenderState);
            renderItems(blockEntityRenderState, poseStack, submitNodeCollector);
        } else if (status == StockpotBlockEntity.COOKING) {
            soupBase.renderWhenCooking(blockEntityRenderState, 0, poseStack, submitNodeCollector, blockEntityRenderState.lightCoords, OverlayTexture.NO_OVERLAY, blockEntityRenderState.cookingTexture, MAX_SOUP_HEIGHT, cameraRenderState);
            renderItems(blockEntityRenderState, poseStack, submitNodeCollector);
        } else if (status == StockpotBlockEntity.FINISHED) {
            int takeoutCount = blockEntityRenderState.takeOutCount;
            int maxCount = Math.clamp(blockEntityRenderState.output.getCount(), 1, StockpotBlockEntity.MAX_TAKEOUT_COUNT);
            if (takeoutCount <= 0 || maxCount <= 0) {
                return;
            }
            float soupHeight;
            if (blockEntityRenderState.syrupUses > 0) {
                soupHeight = 0.13F + 0.3F / StockpotBlockEntity.MAX_TAKEOUT_COUNT * blockEntityRenderState.syrupUses;
            } else {
                float fillRatio = Math.min(takeoutCount, maxCount) / (float) maxCount;
                soupHeight = MIN_SOUP_HEIGHT + (MAX_SOUP_HEIGHT - MIN_SOUP_HEIGHT) * fillRatio;
            }
            soupBase.renderWhenFinished(blockEntityRenderState, 0, poseStack, submitNodeCollector, blockEntityRenderState.lightCoords, OverlayTexture.NO_OVERLAY, blockEntityRenderState.finishedTexture, soupHeight, cameraRenderState);
        }
    }

    private void renderItems(StockpotBlockEntityRenderState blockEntityRenderState, @NonNull PoseStack poseStack, @NonNull SubmitNodeCollector submitNodeCollector) {
        for (int i = 0; i < blockEntityRenderState.items.size(); i++) {
            ItemStackRenderState itemStackRenderState = blockEntityRenderState.items.get(i);
            long random = blockEntityRenderState.randomSeeds.get(i);
            if (!itemStackRenderState.isEmpty()) {
                long time = random + System.currentTimeMillis();
                float offsetX = (random % 100) * 0.002f;
                float offsetZ = (float) (Math.sin(time * 0.0005) * 0.2);
                float offsetY = random % 50 * 0.004f;
                float yRot = (random % 2 == 0 ? -1 : 1) * 20 + random % 10;
                poseStack.pushPose();
                poseStack.rotateDegrees(Axis.XP, 85 + random % 10);
                poseStack.scale(0.5f, 0.5f, 0.5f);
                poseStack.translate(0.9 + offsetX, 0.9 + offsetY, -0.5 + offsetZ);
                poseStack.rotateDegrees(Axis.YP, yRot);
                poseStack.rotateDegrees(Axis.ZP, random % 360);
                itemStackRenderState.submit(
                        poseStack,
                        submitNodeCollector,
                        blockEntityRenderState.lightCoords,
                        OverlayTexture.NO_OVERLAY,
                        0
                );
                poseStack.popPose();
            }
        }
    }
}
