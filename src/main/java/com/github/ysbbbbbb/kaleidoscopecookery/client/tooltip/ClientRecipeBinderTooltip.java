package com.github.ysbbbbbb.kaleidoscopecookery.client.tooltip;

import com.github.ysbbbbbb.kaleidoscopecookery.inventory.tooltip.RecipeBinderTooltip;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeItem;
import com.github.ysbbbbbb.kaleidoscopecookery.util.PortHelper;
import com.github.ysbbbbbb.kaleidoscopecookery.util.neo.ItemStackHandler;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@Environment(EnvType.CLIENT)
public final class ClientRecipeBinderTooltip implements ClientTooltipComponent {
    private static final int COLUMNS = 8;
    private static final int CELL_SIZE = 20;
    private static final int SELECTED_BORDER_COLOR = 0xFFC0392B;
    private static final int SELECTED_BG_COLOR = 0x33C0392B;

    private final List<Entry> entries = new ArrayList<>(32);
    private @Nullable MutableComponent emptyTip;

    public ClientRecipeBinderTooltip(RecipeBinderTooltip tooltip) {
        ItemStackHandler handler = tooltip.handler();
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            ItemStack recipe = handler.getStackInSlot(slot);
            RecipeItem.RecipeRecord record = RecipeItem.getRecipe(recipe);
            if (record != null && !record.output().isEmpty()) {
                entries.add(new Entry(record.output(), slot == tooltip.selectedSlot()));
            }
        }
        if (entries.isEmpty()) {
            emptyTip = Component.translatable("tooltip.kaleidoscope_cookery.recipe_binder.empty");
        }
    }

    @Override
    public int getHeight(@NonNull Font font) {
        if (emptyTip != null) {
            return 10;
        }
        return CELL_SIZE * ((entries.size() - 1) / COLUMNS + 1);
    }

    @Override
    public int getWidth(@NonNull Font font) {
        if (emptyTip != null) {
            return font.width(emptyTip);
        }
        return Math.min(entries.size(), COLUMNS) * CELL_SIZE;
    }

    @Override
    public void extractImage(@NonNull Font font, int x, int y, int a, int b, @NonNull GuiGraphicsExtractor graphics) {
        if (emptyTip != null) {
            graphics.text(font, emptyTip, x, y, PortHelper.DEFAULT_COLOR);
            return;
        }

        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            int drawX = x + i % COLUMNS * CELL_SIZE;
            int drawY = y + i / COLUMNS * CELL_SIZE;
            if (entry.selected()) {
                graphics.fill(drawX - 1, drawY - 1, drawX + 17, drawY + 17, SELECTED_BG_COLOR);
                graphics.outline(drawX - 1, drawY - 1, 18, 18, SELECTED_BORDER_COLOR);
            }
            graphics.fakeItem(entry.output(), drawX, drawY);
            graphics.itemDecorations(font, entry.output(), drawX, drawY);
        }
    }

    private record Entry(ItemStack output, boolean selected) {
    }
}
