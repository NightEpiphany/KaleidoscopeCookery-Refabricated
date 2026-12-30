package com.github.ysbbbbbb.kaleidoscopecookery.mixin.client;

import com.github.ysbbbbbb.kaleidoscopecookery.client.event.gui.overlay.RecipeBinderOverlay;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(Minecraft.class)
public abstract class RecipeBinderInputMixin {
    @Shadow
    @Nullable
    public LocalPlayer player;

    @Shadow
    public HitResult hitResult;

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void kaleidoscopeCookery$handleBinderAttack(CallbackInfoReturnable<Boolean> callback) {
        LocalPlayer localPlayer = player;
        if (localPlayer == null || Minecraft.getInstance().gui.screen() != null) {
            return;
        }

        if (RecipeBinderOverlay.isOpen()) {
            RecipeBinderOverlay.confirmAndClose(localPlayer);
            localPlayer.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            callback.setReturnValue(false);
            return;
        }

        if (localPlayer.getMainHandItem().is(ModItems.RECIPE_BINDER)
                && (hitResult == null || hitResult.getType() == HitResult.Type.MISS)
                && RecipeBinderOverlay.open(localPlayer, localPlayer.getMainHandItem())) {
            localPlayer.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            callback.setReturnValue(false);
        }
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void kaleidoscopeCookery$closeBinderWithUse(CallbackInfo callback) {
        if (player != null && Minecraft.getInstance().gui.screen() == null && RecipeBinderOverlay.isOpen()) {
            RecipeBinderOverlay.clearSelectionAndClose(player);
            player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
            callback.cancel();
        }
    }
}
