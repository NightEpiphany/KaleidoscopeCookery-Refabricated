package com.github.ysbbbbbb.kaleidoscopecookery.config;

import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import static com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery.MOD_ID;

@Environment(EnvType.CLIENT)
public final class ClientConfig {
    public static IConfigSpec initConfig() {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        client(builder);
        return builder.build();
    }

    static ModConfigSpec.BooleanValue SHOW_FOOD_EFFECT_TOOLTIPS;
    static ModConfigSpec.BooleanValue SHOW_LIFT_POSE;
    static ModConfigSpec.BooleanValue SHOW_TWO_HANDS_LIFT_POSE;

    private static void client(ModConfigSpec.Builder builder) {
        builder.push("cookery");

        builder.comment("Whether to show food effect tooltips when hovering over food items.");
        SHOW_FOOD_EFFECT_TOOLTIPS = builder.define("ShowFoodEffectTooltips", true);

        builder.comment("是否在第三人称视角下显示单手举起物品的动画。");
        SHOW_LIFT_POSE = builder.define("ShowLiftPose", true);

        builder.comment("是否在第三人称视角下显示双手举起物品的动画。");
        SHOW_TWO_HANDS_LIFT_POSE = builder.define("ShowTwoHandsLiftPose", true);

        builder.pop();
    }

    public static void init() {
        ConfigRegistry.INSTANCE.register(MOD_ID, ModConfig.Type.CLIENT, ClientConfig.initConfig());
    }
}
