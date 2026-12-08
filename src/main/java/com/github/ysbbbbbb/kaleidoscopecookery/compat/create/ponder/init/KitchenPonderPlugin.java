package com.github.ysbbbbbb.kaleidoscopecookery.compat.create.ponder.init;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.zurrtum.create.client.ponder.api.registration.PonderPlugin;
import com.zurrtum.create.client.ponder.api.registration.PonderSceneRegistrationHelper;
import com.zurrtum.create.client.ponder.api.registration.PonderTagRegistrationHelper;
import com.zurrtum.create.client.ponder.foundation.PonderIndex;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

@Environment(EnvType.CLIENT)
public class KitchenPonderPlugin implements PonderPlugin {
    @Override
    public @NonNull String getModId() {
        return KaleidoscopeCookery.MOD_ID;
    }

    @Override
    public void registerScenes(@NonNull PonderSceneRegistrationHelper<Identifier> helper) {
        KitchenBlockPonderScreen.register(helper);
    }

    @Override
    public void registerTags(@NonNull PonderTagRegistrationHelper<Identifier> helper) {
        KitchenBlockPonderTag.register(helper);
    }

    public static void init() {
        PonderIndex.addPlugin(new KitchenPonderPlugin());
    }
}
