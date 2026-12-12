package com.github.ysbbbbbb.kaleidoscopecookery.item;

import com.github.ysbbbbbb.kaleidoscopecookery.init.ModDataComponents;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.tooltip.RecipeBinderTooltip;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.KitchenShelfBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.util.neo.ItemStackHandler;
import com.mojang.serialization.Codec;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@SuppressWarnings("BooleanMethodIsAlwaysInverted")
public class RecipeBinderItem extends Item {
    private static final int MAX_SIZE = 32;

    public RecipeBinderItem(Item.Properties properties) {
        super(properties.stacksTo(1));
    }

    public static boolean hasRecipes(ItemStack binder) {
        return binder.has(ModDataComponents.RECIPE_BINDER_ITEMS);
    }

    public static ItemStackHandler getRecipes(ItemStack binder) {
        ItemContainer container = binder.get(ModDataComponents.RECIPE_BINDER_ITEMS);
        return container == null ? new ItemStackHandler(MAX_SIZE) : ItemContainer.of(container.items()).items();
    }

    public static void setRecipes(ItemStack binder, ItemStackHandler items) {
        boolean allEmpty = true;
        for (int slot = 0; slot < items.getSlots(); slot++) {
            if (!items.getStackInSlot(slot).isEmpty()) {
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
        if (selected != null && (selected < 0 || selected >= MAX_SIZE || !canAdd(items.getStackInSlot(selected)))) {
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
        if (index < 0 || index >= MAX_SIZE || !canAdd(getRecipes(binder).getStackInSlot(index))) {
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
        ItemStack recipeStack = getSelectedRecipeStack(context.getItemInHand());
        RecipeItem.RecipeRecord record = RecipeItem.getRecipe(recipeStack);
        if (record == null) {
            return super.useOn(context);
        }

        Level level = context.getLevel();
        BlockEntity blockEntity = level.getBlockEntity(context.getClickedPos());
        if (blockEntity instanceof KitchenShelfBlockEntity shelf) {
            if (!level.isClientSide()) {
                shelf.dispenseMatching(record.input(), context.isSecondaryUseActive());
            }
            return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
        }

        Player player = context.getPlayer();
        return player == null
                ? InteractionResult.PASS
                : RecipeItem.tryPutRecipeOnCookware(recipeStack, level, player, blockEntity);
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack binder, @NonNull Slot slot, @NonNull ClickAction action, @NonNull Player player) {
        if (binder.getCount() != 1 || action != ClickAction.SECONDARY) {
            return false;
        }

        ItemStack clicked = slot.getItem();
        if (clicked.isEmpty()) {
            removeOne(binder).ifPresent(stack -> {
                playRemoveOneSound(player);
                add(binder, slot.safeInsert(stack));
            });
        } else if (clicked.getItem().canFitInsideContainerItems() && canAdd(clicked)) {
            int count = add(binder, clicked, true);
            if (count > 0) {
                ItemStack taken = slot.safeTake(clicked.getCount(), count, player);
                if (!taken.isEmpty()) {
                    add(binder, taken);
                }
                playInsertSound(player);
            }
        }
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack binder, @NonNull ItemStack other, @NonNull Slot slot,
                                            @NonNull ClickAction action, @NonNull Player player,
                                            @NonNull SlotAccess access) {
        if (binder.getCount() != 1) {
            return false;
        }
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) {
            return false;
        }

        if (other.isEmpty()) {
            removeOne(binder).ifPresent(stack -> {
                playRemoveOneSound(player);
                access.set(stack);
            });
        } else {
            int count = add(binder, other);
            if (count > 0) {
                playInsertSound(player);
                other.shrink(count);
            }
        }
        return true;
    }

    public static boolean canAdd(ItemStack recipe) {
        return !recipe.isEmpty() && recipe.is(ModItems.RECIPE_ITEM) && RecipeItem.hasRecipe(recipe);
    }

    private static Optional<ItemStack> removeOne(ItemStack binder) {
        if (!hasRecipes(binder)) {
            return Optional.empty();
        }
        ItemStackHandler recipes = getRecipes(binder);
        for (int slot = 0; slot < recipes.getSlots(); slot++) {
            ItemStack extracted = recipes.extractItem(slot, 1, false);
            if (!extracted.isEmpty()) {
                setRecipes(binder, recipes);
                return Optional.of(extracted);
            }
        }
        return Optional.empty();
    }

    private static int add(ItemStack binder, ItemStack recipe) {
        return add(binder, recipe, false);
    }

    private static int add(ItemStack binder, ItemStack recipe, boolean simulate) {
        if (recipe.isEmpty() || !recipe.getItem().canFitInsideContainerItems() || !canAdd(recipe)) {
            return 0;
        }

        ItemStackHandler recipes = getRecipes(binder);
        for (int slot = 0; slot < recipes.getSlots(); slot++) {
            ItemStack stored = recipes.getStackInSlot(slot);
            if (!stored.isEmpty() && ItemStack.isSameItemSameComponents(stored, recipe)) {
                return 0;
            }
        }

        for (int slot = 0; slot < recipes.getSlots(); slot++) {
            if (recipes.getStackInSlot(slot).isEmpty()) {
                recipes.setStackInSlot(slot, recipe.copyWithCount(1));
                if (!simulate) {
                    setRecipes(binder, recipes);
                }
                return 1;
            }
        }
        return 0;
    }

    private static void playRemoveOneSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_REMOVE_ONE, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    private static void playInsertSound(Entity entity) {
        entity.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + entity.level().getRandom().nextFloat() * 0.4F);
    }

    @Override
    public @NonNull Optional<TooltipComponent> getTooltipImage(@NonNull ItemStack stack) {
        if (!hasRecipes(stack)) {
            return Optional.empty();
        }
        return Optional.of(new RecipeBinderTooltip(getRecipes(stack), getSelectedIndex(stack)));
    }

    @SuppressWarnings("deprecation")
    @Override
    public void appendHoverText(@NonNull ItemStack stack, @NonNull TooltipContext context,
                                @NonNull TooltipDisplay display, @NonNull Consumer<Component> tooltip,
                                @NonNull TooltipFlag flag) {
        ItemStack selected = getSelectedRecipeStack(stack);
        if (!selected.isEmpty()) {
            tooltip.accept(Component.translatable("tooltip.kaleidoscope_cookery.recipe_binder.selected", selected.getHoverName())
                    .withStyle(ChatFormatting.GOLD));
        }
        tooltip.accept(Component.translatable("tooltip.kaleidoscope_cookery.recipe_binder").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }

    public record ItemContainer(ItemStackHandler items) {
        public static ItemContainer of(ItemStackHandler items) {
            ItemStackHandler copy = new ItemStackHandler(MAX_SIZE);
            for (int slot = 0; slot < Math.min(items.getSlots(), MAX_SIZE); slot++) {
                copy.setStackInSlot(slot, items.getStackInSlot(slot).copy());
            }
            return new ItemContainer(copy);
        }

        public static final Codec<ItemContainer> CODEC = ItemStack.OPTIONAL_CODEC.listOf().xmap(
                list -> {
                    ItemStackHandler handler = new ItemStackHandler(MAX_SIZE);
                    for (int slot = 0; slot < Math.min(list.size(), MAX_SIZE); slot++) {
                        handler.setStackInSlot(slot, list.get(slot));
                    }
                    return ItemContainer.of(handler);
                },
                container -> {
                    List<ItemStack> result = new ArrayList<>(MAX_SIZE);
                    for (int slot = 0; slot < MAX_SIZE; slot++) {
                        result.add(container.items().getStackInSlot(slot));
                    }
                    return result;
                }
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, ItemContainer> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public @NonNull ItemContainer decode(RegistryFriendlyByteBuf buffer) {
                CompoundTag tag = buffer.readNbt();
                ItemStackHandler handler = new ItemStackHandler(MAX_SIZE);
                if (tag != null) {
                    handler.deserializeNBT(TagValueInput.create(ProblemReporter.DISCARDING, buffer.registryAccess(), tag));
                }
                return ItemContainer.of(handler);
            }

            @Override
            public void encode(RegistryFriendlyByteBuf buffer, ItemContainer value) {
                CompoundTag tag = value.items().serializeNBT(
                        TagValueOutput.createWithContext(ProblemReporter.DISCARDING, buffer.registryAccess()));
                buffer.writeNbt(tag);
            }
        };
    }
}
