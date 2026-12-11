package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.client.gui.overlay.RecipeBinderOverlay;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.tooltip.RecipeBinderTooltip;
import com.github.ysbbbbbb.kaleidoscopecookery.util.forge.ItemStackHandler;
import net.minecraft.ChatFormatting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

@SuppressWarnings("all")
public class RecipeBinderItem extends Item {
    public static final ResourceLocation RECIPE_BINDER_STATE_PROPERTY = new ResourceLocation(KaleidoscopeCookery.MOD_ID, "recipe_binder_state");
    public static final float NORMAL = 0.0F;
    public static final float SELECTED = 0.5F;
    public static final float OPEN = 1.0F;

    private static final String TAG_RECIPES = "Recipes";
    private static final String TAG_SELECTED = "Selected";
    private static final int MAX_SIZE = 32;

    public RecipeBinderItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Environment(EnvType.CLIENT)
    public static float getTexture(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
        if (RecipeBinderOverlay.isOpenFor(stack, entity)) {
            return OPEN;
        }
        if (getSelectedIndex(stack) >= 0) {
            return SELECTED;
        }
        return NORMAL;
    }

    public static boolean hasRecipes(ItemStack binder) {
        CompoundTag tag = binder.getTag();
        return tag != null && tag.contains(TAG_RECIPES, Tag.TAG_COMPOUND);
    }

    public static ItemStackHandler getRecipes(ItemStack binder) {
        ItemStackHandler handler = new ItemStackHandler(MAX_SIZE);
        CompoundTag tag = binder.getTag();
        if (tag != null && tag.contains(TAG_RECIPES, Tag.TAG_COMPOUND)) {
            CompoundTag itemsTag = tag.getCompound(TAG_RECIPES);
            handler.deserializeNBT(itemsTag);
        }
        return handler;
    }

    public static void setRecipes(ItemStack binder, ItemStackHandler items) {
        boolean allEmpty = true;
        for (int i = 0; i < items.getSlots(); i++) {
            if (!items.getStackInSlot(i).isEmpty()) {
                allEmpty = false;
                break;
            }
        }
        if (allEmpty) {
            binder.removeTagKey(TAG_RECIPES);
            binder.removeTagKey(TAG_SELECTED);
        } else {
            CompoundTag tag = binder.getOrCreateTag();
            tag.put(TAG_RECIPES, items.serializeNBT());
            if (tag.contains(TAG_SELECTED, Tag.TAG_INT)) {
                int selected = tag.getInt(TAG_SELECTED);
                if (selected < 0 || selected >= items.getSlots() || !canAdd(items.getStackInSlot(selected))) {
                    binder.removeTagKey(TAG_SELECTED);
                }
            }
        }
    }

    public static int getSelectedIndex(ItemStack binder) {
        CompoundTag tag = binder.getTag();
        if (tag == null || !tag.contains(TAG_SELECTED, Tag.TAG_INT)) {
            return -1;
        }
        int index = tag.getInt(TAG_SELECTED);
        if (index < 0 || index >= MAX_SIZE) {
            return -1;
        }
        ItemStackHandler items = getRecipes(binder);
        return canAdd(items.getStackInSlot(index)) ? index : -1;
    }

    public static void setSelectedIndex(ItemStack binder, int index) {
        if (index < 0 || index >= MAX_SIZE) {
            binder.removeTagKey(TAG_SELECTED);
            return;
        }
        ItemStackHandler items = getRecipes(binder);
        if (canAdd(items.getStackInSlot(index))) {
            binder.getOrCreateTag().putInt(TAG_SELECTED, index);
        } else {
            binder.removeTagKey(TAG_SELECTED);
        }
    }

    public static ItemStack getSelectedRecipeStack(ItemStack binder) {
        int index = getSelectedIndex(binder);
        if (index < 0) {
            return ItemStack.EMPTY;
        }
        return getRecipes(binder).getStackInSlot(index);
    }

    @Override
    public @NonNull InteractionResult useOn(UseOnContext context) {
        ItemStack binder = context.getItemInHand();
        ItemStack selectedRecipe = getSelectedRecipeStack(binder);
        if (!selectedRecipe.isEmpty()) {
            InteractionResult result = RecipeItem.useRecipeOn(context, selectedRecipe);
            if (result != InteractionResult.PASS) {
                return result;
            }
        }
        return super.useOn(context);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack binder, @NonNull Slot slot, @NonNull ClickAction action, @NonNull Player player) {
        if (binder.getCount() != 1 || action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack clickItem = slot.getItem();
        if (clickItem.isEmpty()) {
            // 当点击的地方为空，那么取出物品
            if (removeOne(binder, stack -> slot.safeInsert(stack).isEmpty())) {
                this.playRemoveOneSound(player);
            }
        } else if (clickItem.getItem().canFitInsideContainerItems() && canAdd(clickItem)) {
            // 否则，放入菜谱
            int addCount = add(binder, clickItem, true);
            if (addCount > 0) {
                ItemStack takeout = slot.safeTake(clickItem.getCount(), addCount, player);
                if (!takeout.isEmpty()) {
                    add(binder, takeout);
                    this.playInsertSound(player);
                }
            }
        }
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack binder, @NonNull ItemStack other, @NonNull Slot slot, @NonNull ClickAction action,
                                            @NonNull Player player, @NonNull SlotAccess access) {
        if (binder.getCount() != 1) {
            return false;
        }
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (other.isEmpty()) {
            if (removeOne(binder, access::set)) {
                this.playRemoveOneSound(player);
            }
        } else {
            int added = add(binder, other);
            if (added > 0) {
                this.playInsertSound(player);
                other.shrink(added);
            }
        }
        return true;
    }

    public static boolean canAdd(ItemStack recipe) {
        if (recipe.isEmpty()) {
            return false;
        }
        if (!recipe.is(ModItems.RECIPE_ITEM)) {
            return false;
        }
        return RecipeItem.hasRecipe(recipe);
    }

    private static boolean removeOne(ItemStack binder, Predicate<ItemStack> accept) {
        if (!hasRecipes(binder)) {
            return false;
        }
        ItemStackHandler items = getRecipes(binder);
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack extracted = items.extractItem(slot, 1, false);
            if (!extracted.isEmpty()) {
                if (!accept.test(extracted)) {
                    return false;
                }
                setRecipes(binder, items);
                return true;
            }
        }
        return false;
    }

    private static int add(ItemStack binder, ItemStack recipe) {
        return add(binder, recipe, false);
    }

    private static int add(ItemStack binder, ItemStack recipe, boolean simulate) {
        if (recipe.isEmpty() || !recipe.getItem().canFitInsideContainerItems() || !canAdd(recipe)) {
            return 0;
        }
        ItemStackHandler items = getRecipes(binder);
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stored = items.getStackInSlot(slot);
            if (!stored.isEmpty() && ItemStack.isSameItemSameTags(stored, recipe)) {
                return 0;
            }
        }

        for (int slot = 0; slot < items.getSlots(); slot++) {
            if (items.getStackInSlot(slot).isEmpty()) {
                if (!simulate) {
                    items.setStackInSlot(slot, recipe.copyWithCount(1));
                    setRecipes(binder, items);
                }
                return 1;
            }
        }
        return 0;
    }

    private void playRemoveOneSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private void playInsertSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    @Override
    public @NonNull Optional<TooltipComponent> getTooltipImage(@NonNull ItemStack stack) {
        if (!hasRecipes(stack)) {
            return Optional.empty();
        }
        RecipeBinderTooltip value = new RecipeBinderTooltip(getRecipes(stack), getSelectedIndex(stack));
        return Optional.of(value);
    }

    @Override
    public void appendHoverText(@NonNull ItemStack stack, @Nullable Level level, @NonNull List<Component> tooltip, @NonNull TooltipFlag flag) {
        ItemStack selected = getSelectedRecipeStack(stack);
        if (!selected.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.kaleidoscope_cookery.recipe_binder.selected", selected.getHoverName())
                    .withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("tooltip.kaleidoscope_cookery.recipe_binder")
                .withStyle(ChatFormatting.GRAY));
    }
}
