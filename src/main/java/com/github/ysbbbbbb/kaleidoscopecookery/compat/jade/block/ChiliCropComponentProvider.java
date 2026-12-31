package com.github.ysbbbbbb.kaleidoscopecookery.compat.jade.block;

import com.github.ysbbbbbb.kaleidoscopecookery.block.crop.ChiliCropBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.block.crop.ChiliCropBlock.ChiliType;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.jade.ModJadePlugin;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

public enum ChiliCropComponentProvider implements IBlockComponentProvider {
    INSTANCE;

    private static final String TYPE_KEY = "jade.kaleidoscope_cookery.chili_type";

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, @NonNull IPluginConfig pluginConfig) {
        ChiliType type = accessor.getBlockState().getValue(ChiliCropBlock.CHILI_TYPE);
        tooltip.add(Component.translatable(TYPE_KEY, Component.translatable(TYPE_KEY + "." + type.getSerializedName())));
    }

    @Override
    public @NonNull Identifier getUid() {
        return ModJadePlugin.CHILI_TYPE;
    }
}
