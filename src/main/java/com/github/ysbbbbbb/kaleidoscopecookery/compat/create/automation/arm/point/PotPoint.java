package com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.arm.point;

import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IPot;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.PotBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.util.AutomationArmPlayer;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.util.ItemHandlerUtils;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.create.automation.util.StackPredicate;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.FlexPotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.PotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.item.KitchenShovelItem;
import com.github.ysbbbbbb.kaleidoscopecookery.item.OilPotItem;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.zurrtum.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import com.zurrtum.create.infrastructure.items.ContainerExtension.CountFunc;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.function.Predicate;

public class PotPoint extends ArmInteractionPoint {
    public PotPoint(ArmInteractionPointType type, Level level, BlockPos pos, BlockState state) {
        super(type, level, pos, state);
    }

    @Override
    protected @NonNull Vec3 getInteractionPositionVector() {
        return Vec3.atLowerCornerOf(this.pos).add(0.5F, 0.3125F, 0.5F);
    }

    @Override
    public int countSpace(ArmBlockEntity armBlockEntity, ItemStack stack, int limit) {
        if (limit <= 0 || stack.isEmpty() || !(this.level instanceof ServerLevel serverLevel)) {
            return 0;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof PotBlockEntity pot) || !pot.hasHeatSource(this.level)) {
            return 0;
        }

        RecipeHolder<PotRecipe> holder = pot.getAutomationRecipe(serverLevel);
        RecipeHolder<FlexPotRecipe> flexHolder = holder == null ? pot.getAutomationFlexRecipe(serverLevel) : null;
        if (holder == null && flexHolder == null) {
            return 0;
        }

        return switch (pot.getStatus()) {
            case IPot.PUT_INGREDIENT -> {
                if (!pot.getBlockState().getValue(PotBlock.HAS_OIL)) {
                    yield isOilItem(stack) ? 1 : 0;
                }

                List<StackPredicate> required = getRequiredIngredients(holder, flexHolder, pot);
                if (!required.isEmpty()) {
                    yield required.stream().anyMatch(predicate -> predicate.test(stack)) ? 1 : 0;
                }
                yield stack.is(TagMod.KITCHEN_SHOVEL) ? 1 : 0;
            }
            case IPot.COOKING -> stack.is(TagMod.KITCHEN_SHOVEL) ? 1 : 0;
            case IPot.FINISHED, IPot.BURNT -> {
                if (!pot.hasCarrier()) {
                    yield 0;
                }
                int carrierCount = Math.max(1, pot.getResult().getCount());
                yield getCarrier(holder, flexHolder).test(stack) && stack.getCount() >= carrierCount
                        ? Math.min(limit, carrierCount) : 0;
            }
            default -> 0;
        };
    }

    @Override
    public int insert(ArmBlockEntity armBlockEntity, ItemStack stack, int limit) {
        if (limit <= 0 || stack.isEmpty() || !(this.level instanceof ServerLevel serverLevel)) {
            return 0;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof PotBlockEntity pot) || !pot.hasHeatSource(this.level)) {
            return 0;
        }

        RecipeHolder<PotRecipe> holder = pot.getAutomationRecipe(serverLevel);
        RecipeHolder<FlexPotRecipe> flexHolder = holder == null ? pot.getAutomationFlexRecipe(serverLevel) : null;
        if (holder == null && flexHolder == null) {
            return 0;
        }

        FakePlayer fakePlayer = AutomationArmPlayer.pot(serverLevel);
        switch (pot.getStatus()) {
            case IPot.PUT_INGREDIENT -> {
                if (!pot.getBlockState().getValue(PotBlock.HAS_OIL)) {
                    if (!isOilItem(stack)) {
                        break;
                    }
                    if (!pot.onPlaceOil(this.level, fakePlayer, new ItemStack(ModItems.OIL))) {
                        AutomationArmPlayer.clear(fakePlayer);
                        return 0;
                    }
                    ItemStack oilContainer = getPlaceOilReturn(stack);
                    this.dropItem = oilContainer.isEmpty() ? null : oilContainer;
                    AutomationArmPlayer.clear(fakePlayer);
                    return 1;
                }

                List<StackPredicate> required = getRequiredIngredients(holder, flexHolder, pot);
                if (!required.isEmpty()) {
                    if (required.stream().anyMatch(predicate -> predicate.test(stack))) {
                        ItemStack toInsert = stack.copyWithCount(1);
                        if (!pot.addIngredient(this.level, fakePlayer, toInsert)) {
                            AutomationArmPlayer.clear(fakePlayer);
                            return 0;
                        }
                        AutomationArmPlayer.clear(fakePlayer);
                        return 1;
                    }
                    break;
                }

                if (stack.is(TagMod.KITCHEN_SHOVEL)) {
                    ItemStack shovel = stack.copy();
                    shovel.setDamageValue(shovel.getDamageValue() + 1);
                    pot.onShovelHit(this.level, fakePlayer, shovel);
                    this.dropItem = shovel;
                    AutomationArmPlayer.clear(fakePlayer);
                    return 1;
                }
            }
            case IPot.COOKING -> {
                if (stack.is(TagMod.KITCHEN_SHOVEL)) {
                    pot.onShovelHit(this.level, fakePlayer, stack);
                    this.dropItem = stack.copy();
                    AutomationArmPlayer.clear(fakePlayer);
                    return 1;
                }
            }
            case IPot.FINISHED, IPot.BURNT -> {
                if (!pot.hasCarrier()) {
                    break;
                }
                int carrierCount = Math.max(1, pot.getResult().getCount());
                if (stack.getCount() < carrierCount || !getCarrier(holder, flexHolder).test(stack)) {
                    break;
                }

                ItemStack carrierStack = stack.copyWithCount(carrierCount);
                if (!pot.takeOutProduct(this.level, fakePlayer, carrierStack)) {
                    AutomationArmPlayer.clear(fakePlayer);
                    return 0;
                }
                ItemStack result = fakePlayer.getMainHandItem().copy();
                this.dropItem = result.isEmpty() ? null : result;
                AutomationArmPlayer.clear(fakePlayer);
                return carrierCount;
            }
        }

        AutomationArmPlayer.clear(fakePlayer);
        return 0;
    }

    @Override
    public boolean anyMatch(ArmBlockEntity armBlockEntity, Predicate<ItemStack> predicate) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return false;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof PotBlockEntity pot) || !pot.hasHeatSource(this.level)) {
            return false;
        }

        RecipeHolder<PotRecipe> holder = pot.getAutomationRecipe(serverLevel);
        RecipeHolder<FlexPotRecipe> flexHolder = holder == null ? pot.getAutomationFlexRecipe(serverLevel) : null;
        boolean needsCarrier = (holder != null || flexHolder != null) && pot.hasCarrier();
        if (needsCarrier || (pot.getStatus() != IPot.FINISHED && pot.getStatus() != IPot.BURNT)) {
            return false;
        }

        ItemStack result = pot.getResult();
        return !result.isEmpty() && predicate.test(result);
    }

    @Override
    public @NonNull ItemStack extract(ArmBlockEntity armBlockEntity, CountFunc func) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return ItemStack.EMPTY;
        }

        BlockEntity blockEntity = this.level.getBlockEntity(this.pos);
        if (!(blockEntity instanceof PotBlockEntity pot) || !pot.hasHeatSource(this.level)) {
            return ItemStack.EMPTY;
        }

        RecipeHolder<PotRecipe> holder = pot.getAutomationRecipe(serverLevel);
        RecipeHolder<FlexPotRecipe> flexHolder = holder == null ? pot.getAutomationFlexRecipe(serverLevel) : null;
        boolean needsCarrier = (holder != null || flexHolder != null) && pot.hasCarrier();
        if (needsCarrier || (pot.getStatus() != IPot.FINISHED && pot.getStatus() != IPot.BURNT)) {
            return ItemStack.EMPTY;
        }

        ItemStack result = pot.getResult();
        if (result.isEmpty()) {
            return ItemStack.EMPTY;
        }

        int count = result.getCount();
        int remaining = Math.max(0, Math.min(count, func.compute(result, count)));
        int extracted = count - remaining;
        if (extracted == 0) {
            return ItemStack.EMPTY;
        }

        ItemStack output = result.copyWithCount(extracted);
        if (extracted == count) {
            pot.reset();
        } else {
            result.shrink(extracted);
            pot.setChanged();
            pot.refresh();
        }
        return output;
    }

    @Override
    public void dropItemIfNeeded() {
        super.dropItemIfNeeded();
        this.dropItem = null;
    }

    private List<StackPredicate> getRequiredIngredients(RecipeHolder<PotRecipe> holder,
                                                        RecipeHolder<FlexPotRecipe> flexHolder,
                                                        PotBlockEntity pot) {
        return ItemHandlerUtils.getRequired(
                getIngredients(holder, flexHolder).stream()
                        .filter(ingredient -> !ingredient.isEmpty())
                        .map(StackPredicate::new)
                        .toList(),
                pot.getInputs()
        );
    }

    private List<Ingredient> getIngredients(RecipeHolder<PotRecipe> holder, RecipeHolder<FlexPotRecipe> flexHolder) {
        if (holder != null) {
            return holder.value().ingredients();
        }
        return flexHolder.value().ingredients();
    }

    private Ingredient getCarrier(RecipeHolder<PotRecipe> holder, RecipeHolder<FlexPotRecipe> flexHolder) {
        if (holder != null) {
            return holder.value().carrier();
        }
        return flexHolder.value().carrier();
    }

    private ItemStack getPlaceOilReturn(ItemStack stack) {
        if (stack.is(TagMod.KITCHEN_SHOVEL) && KitchenShovelItem.hasOil(stack)) {
            ItemStack remainder = stack.copy();
            KitchenShovelItem.setHasOil(remainder, false);
            return remainder;
        }
        if (stack.is(ModItems.OIL_POT) && OilPotItem.hasOil(stack)) {
            ItemStack remainder = stack.copy();
            OilPotItem.shrinkOilCount(remainder);
            return remainder;
        }
        return ItemStack.EMPTY;
    }

    private boolean isOilItem(ItemStack stack) {
        return stack.is(TagMod.OIL)
                || (stack.is(ModItems.KITCHEN_SHOVEL) && KitchenShovelItem.hasOil(stack))
                || (stack.is(ModItems.OIL_POT) && OilPotItem.hasOil(stack));
    }
}
