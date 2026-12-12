package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.github.ysbbbbbb.kaleidoscopecookery.item.template.WithTooltipsBlockItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.NonNull;

import java.util.function.Consumer;

public class LiftBlockItem extends WithTooltipsBlockItem {
    private final AnimDisplayType displayType;

    public LiftBlockItem(AnimDisplayType displayType, Block block, Properties properties, String name) {
        super(block, properties, name);
        this.displayType = displayType;
    }

    @Deprecated
    public LiftBlockItem(Block block, Properties properties, String name) {
        this(AnimDisplayType.NONE, block, properties, name);
    }

    public AnimDisplayType getDisplayType() {
        return this.displayType;
    }

    @Deprecated
    public LiftBlockItem(Block block, String name) {
        super(block, name);
        this.displayType = AnimDisplayType.NONE;
    }


    @Override
    public void appendHoverText(@NonNull ItemStack stack, @NonNull TooltipContext tooltip, @NonNull TooltipDisplay tooltipDisplay, @NonNull Consumer<Component> consumer, @NonNull TooltipFlag tooltipFlag) {
        consumer.accept(Component.translatable(getKey()).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    public enum AnimDisplayType {
        LIFT_POSE,
        TWO_HANDS_LIFT_POSE,
        NONE
    }
}
