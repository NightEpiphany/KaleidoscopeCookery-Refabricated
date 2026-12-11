package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.client.gui.overlay.RecipeBinderOverlay;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModDataComponents;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.tooltip.RecipeBinderTooltip;
import com.github.ysbbbbbb.kaleidoscopecookery.util.neo.ItemStackHandler;
import com.mojang.serialization.Codec;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.ContainerHelper;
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
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public class RecipeBinderItem extends Item {
    public static final ResourceLocation RECIPE_BINDER_STATE_PROPERTY =
            ResourceLocation.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "recipe_binder_state");
    public static final float NORMAL = 0.0F;
    public static final float SELECTED = 0.5F;
    public static final float OPEN = 1.0F;

    private static final int MAX_SIZE = 32;

    public RecipeBinderItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @SuppressWarnings("unused")
    @Environment(EnvType.CLIENT)
    public static float getTexture(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
        if (RecipeBinderOverlay.isOpenFor(stack, entity)) {
            return OPEN;
        }
        return getSelectedIndex(stack) >= 0 ? SELECTED : NORMAL;
    }

    public static boolean hasRecipes(ItemStack binder) {
        return binder.has(ModDataComponents.RECIPE_BINDER_ITEMS);
    }

    public static ItemStackHandler getRecipes(ItemStack binder) {
        ItemContainer container = binder.get(ModDataComponents.RECIPE_BINDER_ITEMS);
        if (container == null) {
            return new ItemStackHandler(MAX_SIZE);
        }
        return new ItemStackHandler(ItemContainer.copyItems(container.items()));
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
            binder.remove(ModDataComponents.RECIPE_BINDER_ITEMS);
            binder.remove(ModDataComponents.RECIPE_BINDER_SELECTED);
            return;
        }

        binder.set(ModDataComponents.RECIPE_BINDER_ITEMS, ItemContainer.of(items));
        Integer selected = binder.get(ModDataComponents.RECIPE_BINDER_SELECTED);
        if (selected != null && (selected < 0 || selected >= items.getSlots()
                || !canAdd(items.getStackInSlot(selected)))) {
            binder.remove(ModDataComponents.RECIPE_BINDER_SELECTED);
        }
    }

    public static int getSelectedIndex(ItemStack binder) {
        Integer selected = binder.get(ModDataComponents.RECIPE_BINDER_SELECTED);
        if (selected == null || selected < 0 || selected >= MAX_SIZE) {
            return -1;
        }
        return canAdd(getRecipes(binder).getStackInSlot(selected)) ? selected : -1;
    }

    public static void setSelectedIndex(ItemStack binder, int index) {
        if (index < 0 || index >= MAX_SIZE || !hasRecipes(binder)
                || !canAdd(getRecipes(binder).getStackInSlot(index))) {
            binder.remove(ModDataComponents.RECIPE_BINDER_SELECTED);
            return;
        }
        binder.set(ModDataComponents.RECIPE_BINDER_SELECTED, index);
    }

    public static ItemStack getSelectedRecipeStack(ItemStack binder) {
        int index = getSelectedIndex(binder);
        return index < 0 ? ItemStack.EMPTY : getRecipes(binder).getStackInSlot(index);
    }

    @Override
    public @NonNull InteractionResult useOn(UseOnContext context) {
        ItemStack selectedRecipe = getSelectedRecipeStack(context.getItemInHand());
        if (!selectedRecipe.isEmpty()) {
            InteractionResult result = RecipeItem.useRecipeOn(context, selectedRecipe);
            if (result != InteractionResult.PASS) {
                return result;
            }
        }
        return super.useOn(context);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack binder, Slot slot, ClickAction action, Player player) {
        if (binder.getCount() != 1 || action != ClickAction.SECONDARY) {
            return false;
        }
        ItemStack clicked = slot.getItem();
        if (clicked.isEmpty()) {
            if (removeOne(binder, stack -> slot.safeInsert(stack).isEmpty())) {
                playRemoveOneSound(player);
            }
        } else if (clicked.getItem().canFitInsideContainerItems() && canAdd(clicked)) {
            int insertCount = add(binder, clicked, true);
            if (insertCount > 0) {
                ItemStack inserted = slot.safeTake(clicked.getCount(), insertCount, player);
                if (!inserted.isEmpty()) {
                    add(binder, inserted);
                }
                playInsertSound(player);
            }
        }
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack binder, ItemStack other, Slot slot, ClickAction action,
                                            Player player, SlotAccess access) {
        if (binder.getCount() != 1 || action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }
        if (other.isEmpty()) {
            if (removeOne(binder, access::set)) {
                playRemoveOneSound(player);
            }
        } else {
            int added = add(binder, other);
            if (added > 0) {
                playInsertSound(player);
                other.shrink(added);
            }
        }
        return true;
    }

    public static boolean canAdd(ItemStack recipe) {
        return !recipe.isEmpty() && recipe.is(ModItems.RECIPE_ITEM) && RecipeItem.hasRecipe(recipe);
    }

    private static boolean removeOne(ItemStack binder, Predicate<ItemStack> transfer) {
        if (!hasRecipes(binder)) {
            return false;
        }
        ItemStackHandler items = getRecipes(binder);
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack extracted = items.extractItem(slot, 1, false);
            if (extracted.isEmpty()) {
                continue;
            }
            if (!transfer.test(extracted)) {
                return false;
            }
            setRecipes(binder, items);
            return true;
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
            if (!stored.isEmpty() && ItemStack.isSameItemSameComponents(stored, recipe)) {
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
        entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F,
                0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private void playInsertSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8F,
                0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    @Override
    public @NonNull Optional<TooltipComponent> getTooltipImage(ItemStack stack) {
        if (!hasRecipes(stack)) {
            return Optional.empty();
        }
        return Optional.of(new RecipeBinderTooltip(getRecipes(stack), getSelectedIndex(stack)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ItemStack selected = getSelectedRecipeStack(stack);
        if (!selected.isEmpty()) {
            tooltip.add(Component.translatable("tooltip.kaleidoscope_cookery.recipe_binder.selected", selected.getHoverName())
                    .withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("tooltip.kaleidoscope_cookery.recipe_binder")
                .withStyle(ChatFormatting.GRAY));
    }

    public record ItemContainer(NonNullList<ItemStack> items) {
        public static ItemContainer of(ItemStackHandler items) {
            return new ItemContainer(copyItems(items.getStacks()));
        }

        private static NonNullList<ItemStack> copyItems(List<ItemStack> items) {
            NonNullList<ItemStack> copy = NonNullList.withSize(MAX_SIZE, ItemStack.EMPTY);
            for (int i = 0; i < Math.min(items.size(), MAX_SIZE); i++) {
                copy.set(i, items.get(i).copy());
            }
            return copy;
        }

        public static final Codec<ItemContainer> CODEC = ItemStack.OPTIONAL_CODEC.listOf().xmap(
                ItemContainer::newContainer,
                ItemContainer::items
        );

        private static ItemContainer newContainer(List<ItemStack> items) {
            return new ItemContainer(copyItems(items));
        }

        public static final StreamCodec<RegistryFriendlyByteBuf, ItemContainer> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public @NonNull ItemContainer decode(RegistryFriendlyByteBuf buffer) {
                CompoundTag tag = buffer.readNbt();
                NonNullList<ItemStack> items = NonNullList.withSize(MAX_SIZE, ItemStack.EMPTY);
                if (tag != null) {
                    ContainerHelper.loadAllItems(tag, items, buffer.registryAccess());
                }
                return new ItemContainer(items);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buffer, ItemContainer value) {
                buffer.writeNbt(ContainerHelper.saveAllItems(new CompoundTag(), value.items(), buffer.registryAccess()));
            }
        };
    }
}
