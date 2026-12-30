package com.github.ysbbbbbb.kaleidoscopecookery.client.event.gui.overlay;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModSounds;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeBinderItem;
import com.github.ysbbbbbb.kaleidoscopecookery.item.RecipeItem;
import com.github.ysbbbbbb.kaleidoscopecookery.network.message.RecipeBinderSelectMessage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

@Environment(EnvType.CLIENT)
public final class RecipeBinderOverlay {
    private static final Identifier CARD_TEXTURE = Identifier.fromNamespaceAndPath(
            KaleidoscopeCookery.MOD_ID, "textures/gui/recipe_binder_card.png");
    private static final Identifier TEXT_BG_TEXTURE = Identifier.fromNamespaceAndPath(
            KaleidoscopeCookery.MOD_ID, "textures/gui/recipe_binder_text_bg.png");
    private static final int MAX_VISIBLE = 7;
    private static final int TEXTURE_SIZE = 32;
    private static final int CARD_SIZE = 48;
    private static final float ITEM_SCALE = 1.5F;
    private static final float CARD_STEP = 51.0F;
    private static final float SELECTED_LIFT = 12.0F;
    private static final int TEXT_COLOR = 0xFF4A3728;
    private static final Component NO_RECORDS_LABEL = Component.translatable("tooltip.kaleidoscope_cookery.recipe_binder.empty");

    private static boolean open;
    private static int trackedHotbarSlot = -1;
    private static List<RecipeEntry> entries = List.of();
    private static int cursor;
    private static int windowStart;
    private static float openProgress;
    private static float previousOpenProgress;
    private static float[] cardLift = new float[0];
    private static float[] previousCardLift = new float[0];

    private RecipeBinderOverlay() {
    }

    public static void register() {
        HudElementRegistry.attachElementAfter(
                VanillaHudElements.CROSSHAIR,
                Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "recipe_binder_overlay"),
                RecipeBinderOverlay::render
        );
    }

    public static boolean isOpen() {
        return open;
    }

    public static boolean isOpenFor(ItemStack stack, @Nullable LivingEntity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        return open && minecraft.player != null && entity == minecraft.player && stack == minecraft.player.getMainHandItem();
    }

    public static boolean open(LocalPlayer player, ItemStack binder) {
        entries = collectEntries(binder);
        trackedHotbarSlot = player.getInventory().getSelectedSlot();
        int selectedSlot = RecipeBinderItem.getSelectedIndex(binder);
        cursor = 0;
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index).slotIndex() == selectedSlot) {
                cursor = index;
                break;
            }
        }
        windowStart = entries.size() <= MAX_VISIBLE
                ? 0
                : Math.clamp(cursor - MAX_VISIBLE / 2, 0, entries.size() - MAX_VISIBLE);
        openProgress = 0.0F;
        previousOpenProgress = 0.0F;
        int visualCardCount = Math.max(entries.size(), 1);
        cardLift = new float[visualCardCount];
        previousCardLift = new float[visualCardCount];
        cardLift[cursor] = 1.0F;
        previousCardLift[cursor] = 1.0F;
        open = true;
        player.playSound(ModSounds.ITEM_RECIPE_BINDER_OPEN, 1.0F, 1.0F);
        return true;
    }

    public static void scroll(LocalPlayer player, int direction) {
        if (!open || entries.size() <= 1) {
            return;
        }
        int next = Math.clamp(cursor + direction, 0, entries.size() - 1);
        if (next == cursor) {
            return;
        }

        cursor = next;
        if (entries.size() > MAX_VISIBLE) {
            if (cursor < windowStart) {
                windowStart = cursor;
            } else if (cursor >= windowStart + MAX_VISIBLE) {
                windowStart = cursor - MAX_VISIBLE + 1;
            }
        }
        player.playSound(ModSounds.ITEM_RECIPE_BINDER_FLIP, 1.0F,
                0.95F + player.level().getRandom().nextFloat() * 0.1F);
    }

    public static void confirmAndClose(LocalPlayer player) {
        if (!open) {
            return;
        }
        if (cursor >= 0 && cursor < entries.size()) {
            int selectedSlot = entries.get(cursor).slotIndex();
            ItemStack binder = player.getMainHandItem();
            if (binder.is(ModItems.RECIPE_BINDER)) {
                RecipeBinderItem.setSelectedIndex(binder, selectedSlot);
                sendSelection(selectedSlot);
            }
        }
        close(player, true);
    }

    public static void clearSelectionAndClose(LocalPlayer player) {
        if (!open) {
            return;
        }
        ItemStack binder = player.getMainHandItem();
        if (binder.is(ModItems.RECIPE_BINDER)) {
            RecipeBinderItem.setSelectedIndex(binder, -1);
            sendSelection(-1);
        }
        close(player, true);
    }

    public static void close(@Nullable LocalPlayer player, boolean playSound) {
        if (!open) {
            return;
        }
        open = false;
        trackedHotbarSlot = -1;
        entries = List.of();
        cursor = 0;
        windowStart = 0;
        openProgress = 0.0F;
        previousOpenProgress = 0.0F;
        cardLift = new float[0];
        previousCardLift = new float[0];
        if (playSound && player != null) {
            player.playSound(ModSounds.ITEM_RECIPE_BINDER_CLOSE, 1.0F, 1.0F);
        }
    }

    public static void tick() {
        if (!open) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.gui.screen() != null
                || player.getInventory().getSelectedSlot() != trackedHotbarSlot
                || !player.getMainHandItem().is(ModItems.RECIPE_BINDER)) {
            close(player, false);
            return;
        }

        previousOpenProgress = openProgress;
        openProgress = Math.min(1.0F, openProgress + 0.25F);
        for (int index = 0; index < cardLift.length; index++) {
            previousCardLift[index] = cardLift[index];
            float target = index == cursor ? 1.0F : 0.0F;
            cardLift[index] += (target - cardLift[index]) * 0.45F;
            if (Math.abs(target - cardLift[index]) < 0.01F) {
                cardLift[index] = target;
            }
        }
    }

    private static void sendSelection(int selectedSlot) {
        if (ClientPlayNetworking.canSend(RecipeBinderSelectMessage.TYPE)) {
            ClientPlayNetworking.send(new RecipeBinderSelectMessage(selectedSlot));
        }
    }

    private static List<RecipeEntry> collectEntries(ItemStack binder) {
        List<RecipeEntry> result = new ArrayList<>(32);
        var recipes = RecipeBinderItem.getRecipes(binder);
        for (int slot = 0; slot < recipes.getSlots(); slot++) {
            ItemStack recipe = recipes.getStackInSlot(slot);
            RecipeItem.RecipeRecord record = RecipeItem.getRecipe(recipe);
            if (record != null && !record.output().isEmpty()) {
                result.add(new RecipeEntry(slot, recipe.copy(), record));
            }
        }
        return result;
    }

    private static void render(GuiGraphicsExtractor graphics) {
        if (!open) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.gui.screen() != null || minecraft.gui.hud.isHidden()) {
            return;
        }

        int total = entries.size();
        int visibleCount = Math.min(total, MAX_VISIBLE);
        int maxStart = Math.max(0, total - visibleCount);
        windowStart = Math.clamp(windowStart, 0, maxStart);
        DeltaTracker deltaTracker = minecraft.getDeltaTracker();
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(false);
        float anim = Mth.lerp(partialTick, previousOpenProgress, openProgress);
        float ease = 1.0F - (1.0F - anim) * (1.0F - anim) * (1.0F - anim);
        float slideOffsetY = (1.0F - ease) * 36.0F;
        float spreadFactor = 0.35F + 0.65F * ease;
        float centerX = graphics.guiWidth() / 2.0F;
        float baseY = graphics.guiHeight() - 56.0F - CARD_SIZE + slideOffsetY;

        if (entries.isEmpty()) {
            float cardY = baseY - getSmoothLift(0, partialTick) * SELECTED_LIFT;
            renderCard(graphics, ItemStack.EMPTY, centerX, cardY, true);
            renderLabel(graphics, minecraft.font, NO_RECORDS_LABEL, centerX, cardY - 4.0F);
            return;
        }

        int selectedVisibleIndex = cursor - windowStart;
        for (int visibleIndex = 0; visibleIndex < visibleCount; visibleIndex++) {
            int entryIndex = windowStart + visibleIndex;
            if (entryIndex != cursor) {
                float relative = visibleIndex - (visibleCount - 1) / 2.0F;
                float cardCenterX = centerX + relative * CARD_STEP * spreadFactor;
                float cardY = baseY - getSmoothLift(entryIndex, partialTick) * SELECTED_LIFT;
                renderCard(graphics, entries.get(entryIndex).record().output(), cardCenterX, cardY, false);
            }
        }

        if (selectedVisibleIndex >= 0 && selectedVisibleIndex < visibleCount) {
            float relative = selectedVisibleIndex - (visibleCount - 1) / 2.0F;
            float cardCenterX = centerX + relative * CARD_STEP * spreadFactor;
            float cardY = baseY - getSmoothLift(cursor, partialTick) * SELECTED_LIFT;
            RecipeEntry selected = entries.get(cursor);
            renderCard(graphics, selected.record().output(), cardCenterX, cardY, true);
            Component label = total > 1
                    ? Component.literal("").append(selected.recipeStack().getHoverName()).append(StringUtils.SPACE)
                    .append("(%d/%d)".formatted(cursor + 1, total))
                    : selected.recipeStack().getHoverName();
            renderLabel(graphics, minecraft.font, label, cardCenterX, cardY - 4.0F);
        }
    }

    private static float getSmoothLift(int entryIndex, float partialTick) {
        if (entryIndex < 0 || entryIndex >= cardLift.length) {
            return 0.0F;
        }
        return Mth.lerp(partialTick, previousCardLift[entryIndex], cardLift[entryIndex]);
    }

    private static void renderCard(GuiGraphicsExtractor graphics, ItemStack output, float centerX, float topY, boolean selected) {
        int x = Math.round(centerX - CARD_SIZE / 2.0F);
        int y = Math.round(topY);
        graphics.blit(GuiPipeline.TEXTURED, CARD_TEXTURE, x, y, 0.0F, 0.0F,
                CARD_SIZE, CARD_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE, TEXTURE_SIZE,
                selected ? -1 : 0xFFE0DCD2);
        if (!output.isEmpty()) {
            graphics.pose().pushMatrix();
            try {
                graphics.pose().translate(x + 12.0F, y + 9.0F);
                graphics.pose().scale(ITEM_SCALE, ITEM_SCALE);
                graphics.fakeItem(output, 0, 0);
                graphics.itemDecorations(Minecraft.getInstance().font, output, 0, 0);
            } finally {
                graphics.pose().popMatrix();
            }
        }
    }

    private static void renderLabel(GuiGraphicsExtractor graphics, Font font, Component label, float centerX, float bottomY) {
        int paddingX = 6;
        int paddingY = 4;
        int width = Math.max(24, font.width(label) + paddingX * 2);
        int height = font.lineHeight + paddingY * 2;
        int x = Math.round(centerX - width / 2.0F);
        int y = Math.round(bottomY - height);
        drawNineSlice(graphics, TEXT_BG_TEXTURE, x, y, width, height, 4);
        graphics.text(font, label, x + paddingX, y + paddingY + 1, TEXT_COLOR, false);
    }

    private static void drawNineSlice(GuiGraphicsExtractor graphics, Identifier texture,
                                      int x, int y, int width, int height, int border) {
        int innerWidth = Math.max(0, width - border * 2);
        int innerHeight = Math.max(0, height - border * 2);
        int sourceInnerSize = TEXTURE_SIZE - border * 2;

        blitSlice(graphics, texture, x, y, border, border, 0, 0, border, border);
        blitSlice(graphics, texture, x + width - border, y, border, border,
                TEXTURE_SIZE - border, 0, border, border);
        blitSlice(graphics, texture, x, y + height - border, border, border,
                0, TEXTURE_SIZE - border, border, border);
        blitSlice(graphics, texture, x + width - border, y + height - border, border, border,
                TEXTURE_SIZE - border, TEXTURE_SIZE - border, border, border);

        if (innerWidth > 0) {
            blitSlice(graphics, texture, x + border, y, innerWidth, border,
                    border, 0, sourceInnerSize, border);
            blitSlice(graphics, texture, x + border, y + height - border, innerWidth, border,
                    border, TEXTURE_SIZE - border, sourceInnerSize, border);
        }
        if (innerHeight > 0) {
            blitSlice(graphics, texture, x, y + border, border, innerHeight,
                    0, border, border, sourceInnerSize);
            blitSlice(graphics, texture, x + width - border, y + border, border, innerHeight,
                    TEXTURE_SIZE - border, border, border, sourceInnerSize);
        }
        if (innerWidth > 0 && innerHeight > 0) {
            blitSlice(graphics, texture, x + border, y + border, innerWidth, innerHeight,
                    border, border, sourceInnerSize, sourceInnerSize);
        }
    }

    private static void blitSlice(GuiGraphicsExtractor graphics, Identifier texture,
                                  int x, int y, int width, int height,
                                  int u, int v, int sourceWidth, int sourceHeight) {
        graphics.blit(GuiPipeline.TEXTURED, texture, x, y, u, v,
                width, height, sourceWidth, sourceHeight, TEXTURE_SIZE, TEXTURE_SIZE, -1);
    }

    private record RecipeEntry(int slotIndex, ItemStack recipeStack, RecipeItem.RecipeRecord record) {
    }
}
