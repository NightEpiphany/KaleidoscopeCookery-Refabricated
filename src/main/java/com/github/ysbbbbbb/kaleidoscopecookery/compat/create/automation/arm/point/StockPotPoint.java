package com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.arm.point;

import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IStockpot;
import com.github.ysbbbbbb.kaleidoscopecookery.api.recipe.soupbase.ISoupBase;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.StockpotBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.StockpotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.util.AutomationArmPlayer;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.util.ItemHandlerUtils;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.util.StackPredicate;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.FlexStockpotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.StockpotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.soupbase.SoupBaseManager;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import com.zurrtum.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import com.zurrtum.create.infrastructure.items.ContainerExtension.CountFunc;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.function.Predicate;

public class StockPotPoint extends AllArmInteractionPointTypes.TopFaceArmInteractionPoint {
    public StockPotPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    @Override
    public int countSpace(@NonNull ArmBlockEntity armBlockEntity, @NonNull ItemStack stack, int limit) {
        if (limit <= 0 || stack.isEmpty() || !(this.level instanceof ServerLevel serverLevel)) {
            return 0;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof StockpotBlockEntity pot) || pot.hasLid()) {
            return 0;
        }

        RecipeHolder<StockpotRecipe> holder = pot.getAutomationRecipe(serverLevel);
        RecipeHolder<FlexStockpotRecipe> flexHolder = holder == null ? pot.getAutomationFlexRecipe(serverLevel) : null;
        if (holder == null && flexHolder == null) {
            return 0;
        }

        ISoupBase soupBase = SoupBaseManager.getSoupBase(getSoupBase(holder, flexHolder));
        if (soupBase == null) {
            return 0;
        }

        return switch (pot.getStatus()) {
            case IStockpot.PUT_SOUP_BASE -> soupBase.isSoupBase(stack) ? 1 : 0;
            case IStockpot.PUT_INGREDIENT -> {
                List<StackPredicate> required = getRequiredIngredients(holder, flexHolder, pot);
                if (!required.isEmpty()) {
                    yield required.stream().anyMatch(predicate -> predicate.test(stack)) ? 1 : 0;
                }
                yield stack.is(ModItems.STOCKPOT_LID) ? 1 : 0;
            }
            case IStockpot.FINISHED -> getCarrier(holder, flexHolder).test(stack) ? 1 : 0;
            default -> 0;
        };
    }

    @Override
    public int insert(@NonNull ArmBlockEntity armBlockEntity, @NonNull ItemStack stack, int limit) {
        if (limit <= 0 || stack.isEmpty() || !(this.level instanceof ServerLevel serverLevel)) {
            return 0;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof StockpotBlockEntity pot) || pot.hasLid()) {
            return 0;
        }

        RecipeHolder<StockpotRecipe> holder = pot.getAutomationRecipe(serverLevel);
        RecipeHolder<FlexStockpotRecipe> flexHolder = holder == null ? pot.getAutomationFlexRecipe(serverLevel) : null;
        if (holder == null && flexHolder == null) {
            return 0;
        }

        ISoupBase soupBase = SoupBaseManager.getSoupBase(getSoupBase(holder, flexHolder));
        if (soupBase == null) {
            return 0;
        }

        FakePlayer fakePlayer = AutomationArmPlayer.stockpot(serverLevel);
        switch (pot.getStatus()) {
            case IStockpot.PUT_SOUP_BASE -> {
                if (!soupBase.isSoupBase(stack)) {
                    break;
                }
                ItemStack toInsert = stack.copyWithCount(1);
                if (!pot.addSoupBase(this.level, fakePlayer, toInsert)) {
                    AutomationArmPlayer.clear(fakePlayer);
                    return 0;
                }
                this.dropItem = new ItemStack(ItemUtils.getContainerItem(stack));
                AutomationArmPlayer.clear(fakePlayer);
                return 1;
            }
            case IStockpot.PUT_INGREDIENT -> {
                List<StackPredicate> required = getRequiredIngredients(holder, flexHolder, pot);
                if (!required.isEmpty()) {
                    if (required.stream().noneMatch(predicate -> predicate.test(stack))) {
                        break;
                    }
                    if (!pot.addIngredient(this.level, fakePlayer, stack.copyWithCount(1))) {
                        AutomationArmPlayer.clear(fakePlayer);
                        return 0;
                    }
                    AutomationArmPlayer.clear(fakePlayer);
                    return 1;
                }

                if (stack.is(ModItems.STOCKPOT_LID)) {
                    pot.setLidItem(stack.copyWithCount(1));
                    pot.setChanged();
                    pot.refresh();
                    this.level.setBlockAndUpdate(pot.getBlockPos(), pot.getBlockState().setValue(StockpotBlock.HAS_LID, true));
                    AutomationArmPlayer.clear(fakePlayer);
                    return 1;
                }
            }
            case IStockpot.FINISHED -> {
                if (!getCarrier(holder, flexHolder).test(stack)) {
                    break;
                }

                if (!pot.takeOutProduct(this.level, fakePlayer, stack.copyWithCount(1))) {
                    AutomationArmPlayer.clear(fakePlayer);
                    return 0;
                }
                ItemStack result = fakePlayer.getMainHandItem().copy();
                this.dropItem = result.isEmpty() ? null : result;
                AutomationArmPlayer.clear(fakePlayer);
                return 1;
            }
        }

        AutomationArmPlayer.clear(fakePlayer);
        return 0;
    }

    @Override
    public boolean anyMatch(@NonNull ArmBlockEntity armBlockEntity, @NonNull Predicate<ItemStack> predicate) {
        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof StockpotBlockEntity pot)
                || pot.getStatus() != IStockpot.FINISHED || !pot.hasLid()) {
            return false;
        }

        ItemStack lid = getLidStack(pot);
        return predicate.test(lid);
    }

    @Override
    public @NonNull ItemStack extract(@NonNull ArmBlockEntity armBlockEntity, @NonNull CountFunc func) {
        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof StockpotBlockEntity pot)
                || pot.getStatus() != IStockpot.FINISHED || !pot.hasLid()) {
            return ItemStack.EMPTY;
        }

        ItemStack lid = getLidStack(pot);
        int remaining = Math.max(0, Math.min(1, func.compute(lid, 1)));
        if (remaining == 1) {
            return ItemStack.EMPTY;
        }

        pot.setLidItem(ItemStack.EMPTY);
        pot.setChanged();
        this.level.setBlockAndUpdate(pot.getBlockPos(), pot.getBlockState().setValue(StockpotBlock.HAS_LID, false));
        pot.refresh();
        return lid;
    }

    @Override
    public void dropItemIfNeeded() {
        super.dropItemIfNeeded();
        this.dropItem = null;
    }

    private List<StackPredicate> getRequiredIngredients(RecipeHolder<StockpotRecipe> holder,
                                                        RecipeHolder<FlexStockpotRecipe> flexHolder,
                                                        StockpotBlockEntity pot) {
        return ItemHandlerUtils.getRequired(
                getIngredients(holder, flexHolder).stream()
                        .filter(ingredient -> !ingredient.isEmpty())
                        .map(StackPredicate::new)
                        .toList(),
                pot.getInputs()
        );
    }

    private List<Ingredient> getIngredients(RecipeHolder<StockpotRecipe> holder,
                                            RecipeHolder<FlexStockpotRecipe> flexHolder) {
        if (holder != null) {
            return holder.value().ingredients();
        }
        return flexHolder.value().ingredients();
    }

    private Identifier getSoupBase(RecipeHolder<StockpotRecipe> holder,
                                   RecipeHolder<FlexStockpotRecipe> flexHolder) {
        if (holder != null) {
            return holder.value().soupBase();
        }
        return flexHolder.value().soupBase();
    }

    private Ingredient getCarrier(RecipeHolder<StockpotRecipe> holder,
                                  RecipeHolder<FlexStockpotRecipe> flexHolder) {
        if (holder != null) {
            return holder.value().carrier();
        }
        return flexHolder.value().carrier();
    }

    private ItemStack getLidStack(StockpotBlockEntity pot) {
        return pot.getLidItem().isEmpty() ? ModItems.STOCKPOT_LID.getDefaultInstance() : pot.getLidItem().copy();
    }
}
