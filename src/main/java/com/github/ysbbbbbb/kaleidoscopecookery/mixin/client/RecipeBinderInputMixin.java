package com.github.ysbbbbbb.kaleidoscopecookery.mixin.client;

import com.github.ysbbbbbb.kaleidoscopecookery.client.gui.overlay.RecipeBinderOverlay;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(Minecraft.class)
public class RecipeBinderInputMixin {
    @Shadow
    public LocalPlayer player;

    @Shadow
    public HitResult hitResult;

    @Shadow
    public net.minecraft.client.gui.screens.Screen screen;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void kaleidoscopeCookery$handleBinderAttack(CallbackInfoReturnable<Boolean> cir) {
        LocalPlayer localPlayer = this.player;
        if (localPlayer == null || this.screen != null) {
            return;
        }

        if (RecipeBinderOverlay.isOpen()) {
            RecipeBinderOverlay.confirmAndClose(localPlayer);
            localPlayer.swing(InteractionHand.MAIN_HAND);
            cir.setReturnValue(false);
            return;
        }

        var mainHand = localPlayer.getMainHandItem();
        if (mainHand.is(ModItems.RECIPE_BINDER)
                && (this.hitResult == null || this.hitResult.getType() == HitResult.Type.MISS)
                && RecipeBinderOverlay.open(localPlayer, mainHand)) {
            localPlayer.swing(InteractionHand.MAIN_HAND);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void kaleidoscopeCookery$closeBinderWithUse(CallbackInfo ci) {
        if (this.player != null && this.screen == null && RecipeBinderOverlay.isOpen()) {
            RecipeBinderOverlay.clearSelectionAndClose(this.player);
            this.player.swing(InteractionHand.MAIN_HAND);
            ci.cancel();
        }
    }
}
