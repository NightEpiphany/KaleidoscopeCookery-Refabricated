package com.github.ysbbbbbb.kaleidoscopecookery.mixin.client;

import com.github.ysbbbbbb.kaleidoscopecookery.client.event.gui.overlay.RecipeBinderOverlay;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(MouseHandler.class)
public abstract class RecipeBinderMouseInputMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void kaleidoscopeCookery$scrollBinder(long window, double horizontal, double vertical, CallbackInfo callback) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!RecipeBinderOverlay.isOpen() || minecraft.player == null || minecraft.gui.screen() != null
                || window != minecraft.getWindow().handle() || vertical == 0.0) {
            return;
        }
        RecipeBinderOverlay.scroll(minecraft.player, vertical > 0.0 ? -1 : 1);
        callback.cancel();
    }
}
