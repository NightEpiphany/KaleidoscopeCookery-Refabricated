package com.github.ysbbbbbb.kaleidoscopecookery.client.event;

import com.github.ysbbbbbb.kaleidoscopecookery.client.event.gui.overlay.RecipeBinderOverlay;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

@Environment(EnvType.CLIENT)
public final class RecipeBinderClientEvent {

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> RecipeBinderOverlay.tick());
    }
}
