package com.github.ysbbbbbb.kaleidoscopecookery.inventory.tooltip;

import com.github.ysbbbbbb.kaleidoscopecookery.util.neo.ItemStackHandler;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

public record RecipeBinderTooltip(ItemStackHandler handler, int selectedSlot) implements TooltipComponent {
}
