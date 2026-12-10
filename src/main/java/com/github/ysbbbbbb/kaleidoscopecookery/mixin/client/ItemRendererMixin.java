package com.github.ysbbbbbb.kaleidoscopecookery.mixin.client;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.ItemModelShaper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import static com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery.MOD_ID;

@Environment(EnvType.CLIENT)
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @Shadow
    public abstract ItemModelShaper getItemModelShaper();

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    public BakedModel kaleidoscopeCookery$usePlateModel(
            BakedModel model, ItemStack stack,
            ItemDisplayContext renderMode,
            boolean leftHanded,
            PoseStack matrices,
            MultiBufferSource vertexConsumers,
            int light,
            int overlay
    ) {

        boolean bl = renderMode == ItemDisplayContext.GUI || renderMode == ItemDisplayContext.GROUND || renderMode == ItemDisplayContext.FIXED;
        if (bl) {
            if (stack.is(ModItems.HERCULES_HAM_BAT))
                return getItemModelShaper().getModelManager().getModel(gui("hercules_ham_bat"));
            if (stack.is(ModItems.COLD_CUT_HAM_SLICES))
                return getItemModelShaper().getModelManager().getModel(gui("cold_cut_ham_slices"));
            if (stack.is(ModItems.TEAPOT))
                return getItemModelShaper().getModelManager().getModel(gui("teapot"));
            if (stack.is(ModItems.FRUIT_BASKET))
                return getItemModelShaper().getModelManager().getModel(gui("fruit_basket"));
        } else {
            if (stack.is(ModItems.HERCULES_HAM_BAT))
                return getItemModelShaper().getModelManager().getModel(handheld("hercules_ham_bat"));
            if (stack.is(ModItems.COLD_CUT_HAM_SLICES))
                return getItemModelShaper().getModelManager().getModel(handheld("cold_cut_ham_slices"));
            if (stack.is(ModItems.TEAPOT))
                return getItemModelShaper().getModelManager().getModel(handheld("teapot"));
            if (stack.is(ModItems.FRUIT_BASKET))
                return getItemModelShaper().getModelManager().getModel(handheld("fruit_basket"));
        }
        return model;
    }

    @Unique
    private static ModelResourceLocation handheld(String name) {
        return ModelResourceLocation.inventory(ResourceLocation.fromNamespaceAndPath(MOD_ID, name + "_handheld"));
    }

    @Unique
    private static ModelResourceLocation gui(String name) {
        return ModelResourceLocation.inventory(ResourceLocation.fromNamespaceAndPath(MOD_ID, name + "_gui"));
    }
}
