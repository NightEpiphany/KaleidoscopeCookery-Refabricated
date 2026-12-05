package com.github.ysbbbbbb.kaleidoscopecookery.client.init;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.SimpleUnbakedExtraModel;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

@Environment(EnvType.CLIENT)
public final class ModModelLoading {
    public static final Identifier STOCKPOT_LID = Identifier.fromNamespaceAndPath("kaleidoscope_cookery", "block/stockpot_lid");
    public static final Identifier STOCKPOT_CHAIN_LID = Identifier.fromNamespaceAndPath("kaleidoscope_cookery", "block/stockpot_chain_lid");
    private static final String MODELS = "models/item/";
    private static final String MODELS_CHOPPING_BOARD = MODELS + "chopping_board";
    private static final String MODELS_CARPET = MODELS + "carpet";
    private static final String JSON = ".json";

    @Deprecated(since = "26.1")
    public static void register() {
        ModelLoadingPlugin.register(context -> {
            context.addModel(ModModelKeys.getOrCreate(STOCKPOT_LID), SimpleUnbakedExtraModel.blockStateModel(STOCKPOT_LID));
            context.addModel(ModModelKeys.getOrCreate(STOCKPOT_CHAIN_LID), SimpleUnbakedExtraModel.blockStateModel(STOCKPOT_CHAIN_LID));
            ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();

            resourceManager.listResources(MODELS_CHOPPING_BOARD, id -> id.getPath().endsWith(JSON))
                    .keySet().stream().map(ModModelLoading::handleModelId).forEach(ids -> context.addModel(ModModelKeys.getOrCreate(ids), SimpleUnbakedExtraModel.blockStateModel(ids)));

            resourceManager.listResources(MODELS_CARPET, id -> id.getPath().endsWith(JSON))
                    .keySet().stream().map(ModModelLoading::handleModelId).forEach(ids -> context.addModel(ModModelKeys.getOrCreate(ids), SimpleUnbakedExtraModel.blockStateModel(ids)));
        });
    }

    public static Identifier handleModelId(Identifier input) {
        String namespace = input.getNamespace();
        String path = input.getPath();
        return Identifier.fromNamespaceAndPath(namespace, path.substring(MODELS.length(), path.length() - JSON.length()));
    }
}
