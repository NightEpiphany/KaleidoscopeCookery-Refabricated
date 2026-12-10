package com.github.ysbbbbbb.kaleidoscopecookery.mixin.client;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.Map;

import static com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery.MOD_ID;

@Environment(EnvType.CLIENT)
@Mixin(ModelBakery.class)
public abstract class ModelBakeryMixin {

    @Unique
    private static final ModelResourceLocation DRAGON_BREATH = new ModelResourceLocation(new ResourceLocation(KaleidoscopeCookery.MOD_ID, "dragon_breath"), "inventory");
    @Unique
    private static final ModelResourceLocation HERCULES_HAM_BAT_GUI = gui("hercules_ham_bat");
    @Unique
    private static final ModelResourceLocation COLD_CUT_HAM_SLICES_GUI = gui("cold_cut_ham_slices");
    @Unique
    private static final ModelResourceLocation TEAPOT_GUI = gui("teapot");
    @Unique
    private static final ModelResourceLocation FRUIT_BASKET_GUI = gui("fruit_basket");
    @Unique
    private static final ModelResourceLocation HERCULES_HAM_BAT = handheld("hercules_ham_bat");
    @Unique
    private static final ModelResourceLocation COLD_CUT_HAM_SLICES = handheld("cold_cut_ham_slices");
    @Unique
    private static final ModelResourceLocation TEAPOT = handheld("teapot");
    @Unique
    private static final ModelResourceLocation FRUIT_BASKET = handheld("fruit_basket");

    @Shadow
    protected abstract void loadTopLevel(ModelResourceLocation modelLocation);

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/resources/model/ModelBakery;loadTopLevel(Lnet/minecraft/client/resources/model/ModelResourceLocation;)V", shift = At.Shift.AFTER, ordinal = 3))
    private void kaleidoscopeCookery$loadSpecialItemModelAndDependencies(BlockColors blockColors, ProfilerFiller profilerFiller, Map<ResourceLocation, BlockModel> modelResources, Map<ResourceLocation, List<ModelBakery.LoadedJson>> blockStateResources, CallbackInfo ci) {
        this.loadTopLevel(DRAGON_BREATH);
        this.loadTopLevel(HERCULES_HAM_BAT_GUI);
        this.loadTopLevel(COLD_CUT_HAM_SLICES_GUI);
        this.loadTopLevel(TEAPOT_GUI);
        this.loadTopLevel(FRUIT_BASKET_GUI);
        this.loadTopLevel(HERCULES_HAM_BAT);
        this.loadTopLevel(COLD_CUT_HAM_SLICES);
        this.loadTopLevel(TEAPOT);
        this.loadTopLevel(FRUIT_BASKET);
    }


    @Unique
    private static ModelResourceLocation handheld(String name) {
        return new ModelResourceLocation(new ResourceLocation(MOD_ID, name + "_handheld"), "inventory");
    }

    @Unique
    private static ModelResourceLocation gui(String name) {
        return new ModelResourceLocation(new ResourceLocation(MOD_ID, name + "_gui"), "inventory");
    }
}
