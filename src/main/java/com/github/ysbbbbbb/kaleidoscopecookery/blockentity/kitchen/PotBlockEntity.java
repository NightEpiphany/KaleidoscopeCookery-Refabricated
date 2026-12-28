package com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen;

import com.github.ysbbbbbb.kaleidoscopecookery.advancements.critereon.ModEventTriggerType;
import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IPot;
import com.github.ysbbbbbb.kaleidoscopecookery.api.annotations.ServerThreadSafe;
import com.github.ysbbbbbb.kaleidoscopecookery.api.event.PotShovelHitEvent;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.container.SimpleInput;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.FlexPotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.PotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.*;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagCommon;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.PotInputStorage;
import com.github.ysbbbbbb.kaleidoscopecookery.item.KitchenShovelItem;
import com.github.ysbbbbbb.kaleidoscopecookery.item.OilPotItem;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.Quality;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.QualityEvaluator;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.QualityUtils;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Iterator;

import static com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.PotBlock.HAS_OIL;
import static com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.PotBlock.SHOW_OIL;
import static com.github.ysbbbbbb.kaleidoscopecookery.init.registry.FoodBiteRegistry.*;

public class PotBlockEntity extends BaseBlockEntity implements IPot {
    private static final int PUT_INGREDIENT_TIME = 60 * 20;
    private static final int TAKEOUT_TIME = 40 * 20;
    private static final int BURNT_TIME = 20 * 20;

    private static final String INPUTS = "Inputs";
    private static final String CARRIER = "Carrier";
    private static final String RESULT = "Result";
    private static final String STATUS = "Status";
    private static final String CURRENT_TICK = "CurrentTick";
    private static final String STIR_FRY_COUNT = "StirFryCount";
    private static final String SEED = "Seed";
    private static final String AUTOMATION_RECIPE_ID = "AutomationRecipeId";

    private NonNullList<ItemStack> inputs = NonNullList.withSize(PotRecipe.RECIPES_SIZE, ItemStack.EMPTY);
    private @Nullable Ingredient carrier;
    private ItemStack result = ItemStack.EMPTY;
    private int status = PUT_INGREDIENT;
    private int currentTick = 0;
    private int stirFryCount = 0;
    private @Nullable Identifier automationRecipeId;
    private final PotInputStorage inputStorage = new PotInputStorage(this);

    /**
     * 用于渲染动画时数据
     */
    public long seed;
    public StirFryAnimationData animationData = new StirFryAnimationData();

    public PotBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(ModBlocks.POT_BE, pPos, pBlockState);
        this.seed = System.currentTimeMillis();
    }

    @Override
    public boolean hasHeatSource(Level level) {
        BlockState belowState = level.getBlockState(worldPosition.below());
        if (belowState.hasProperty(BlockStateProperties.LIT)) {
            return belowState.getValue(BlockStateProperties.LIT);
        }
        return belowState.is(TagMod.HEAT_SOURCE_BLOCKS_WITHOUT_LIT);
    }

    public void tick(Level level) {
        if (!this.hasHeatSource(level)) {
            return;
        }
        RandomSource random = level.getRandom();
        if (currentTick > 0) {
            this.currentTick--;
            // 每 5tick 刷新一次
            if (this.currentTick % 5 == 0) {
                this.refresh();
            }
            // 模拟油炸声音
            if (this.currentTick % 20 == 0) {
                level.playSound(null, this.worldPosition,
                        SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS,
                        0.5f + random.nextFloat() / 0.5f,
                        0.8f + random.nextFloat() / 0.5f);
            }
        }

        // 放素材阶段
        if (this.status == PUT_INGREDIENT) {
            tickPutIngredient(level, random);
            return;
        }
        // 炒菜阶段
        if (this.status == COOKING) {
            tickCooking(level, random);
            return;
        }
        // 出结果阶段
        if (this.status == FINISHED) {
            tickFinished(random);
            return;
        }
        // 炒糊
        if (this.status == BURNT) {
            tickBurnt(level, random);
        }
    }

    private void tickBurnt(Level level, RandomSource random) {
        int particleCount = 10 - this.currentTick / 5;
        // 依据过头情况，粒子数量逐渐增加
        if (this.currentTick % 2 == 0 && this.level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SMOKE,
                    worldPosition.getX() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                    worldPosition.getY() + 0.25 + random.nextDouble() / 3,
                    worldPosition.getZ() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                    particleCount, 0, 0, 0, 0.05);
        }
        if (currentTick == 0) {
            this.reset();
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1F,
                    (random.nextFloat() - random.nextFloat()) * 0.8F);
            if (level instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SMOKE,
                        worldPosition.getX() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                        worldPosition.getY() + 0.25 + random.nextDouble() / 3,
                        worldPosition.getZ() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                        8, 0, 0, 0, 0.05);
                int count = 1 + random.nextInt(3);
                Block.popResource(level, worldPosition, new ItemStack(Items.CHARCOAL, count));
            }
        }
    }

    private void tickFinished(RandomSource random) {
        if (this.currentTick % 10 == 0 && this.level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ModParticles.COOKING,
                    worldPosition.getX() + 0.5,
                    worldPosition.getY() + 0.1 + random.nextDouble() / 2,
                    worldPosition.getZ() + 0.5,
                    1, 0, 0, 0, 0);
        }
        if (this.currentTick == 0) {
            // 炒菜完成，进入出锅阶段
            this.status = BURNT;
            this.currentTick = BURNT_TIME;
            this.setChanged();
        }
    }

    private void tickCooking(Level level, RandomSource random) {
        if (this.currentTick == 0) {
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1F,
                    (random.nextFloat() - random.nextFloat()) * 0.8F);
            this.status = FINISHED;
            // 检查翻炒次数
            if (this.stirFryCount > 0) {
                this.result = getItem(SUSPICIOUS_STIR_FRY).getDefaultInstance();
                this.carrier = Ingredient.of(Items.BOWL);
            }
            this.currentTick = TAKEOUT_TIME;
            this.setChanged();
            BlockState state = level.getBlockState(worldPosition);
            level.setBlockAndUpdate(worldPosition, state.setValue(SHOW_OIL, false));
        }
    }

    private void tickPutIngredient(Level level, RandomSource random) {
        if (this.currentTick % 10 == 0 && level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ModParticles.COOKING,
                    worldPosition.getX() + 0.5 + random.nextDouble() / 5 * (random.nextBoolean() ? 1 : -1),
                    worldPosition.getY() + 0.1 + random.nextDouble() / 3,
                    worldPosition.getZ() + 0.5 + random.nextDouble() / 5 * (random.nextBoolean() ? 1 : -1),
                    1, 0, 0, 0, 0);
        }
        // 有菜，且炒菜时间超过了
        if (currentTick == 0) {
            if (this.isEmpty()) {
                // 清空
                this.reset();
                level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1F,
                        (random.nextFloat() - random.nextFloat()) * 0.8F);
                if (this.level instanceof ServerLevel serverLevel) {
                    serverLevel.sendParticles(ModParticles.COOKING,
                            worldPosition.getX() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                            worldPosition.getY() + 0.1 + random.nextDouble() / 3,
                            worldPosition.getZ() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                            8, 0, 0, 0, 0.05);
                }
            } else {
                // 自动切炒菜阶段
                this.startCooking(level);
            }
        }
    }

    @Override
    public boolean onPlaceOil(Level level, LivingEntity user, ItemStack stack) {
        if (stack.is(TagMod.OIL)) {
            // 普通情况油脂
            placeOil(level, user, level.getRandom());
            stack.consume(1, user);
            ModTrigger.EVENT.trigger(user, ModEventTriggerType.PUT_OIL_IN_POT);
            return true;
        } else if (stack.is(TagMod.KITCHEN_SHOVEL) && KitchenShovelItem.hasOil(stack)) {
            // 带油锅铲特判
            placeOil(level, user, level.getRandom());
            KitchenShovelItem.setHasOil(stack, false);
            ModTrigger.EVENT.trigger(user, ModEventTriggerType.PUT_OIL_IN_POT);
            return true;
        } else if (stack.is(ModItems.OIL_POT) && OilPotItem.hasOil(stack)) {
            // 油壶特判
            placeOil(level, user, level.getRandom());
            OilPotItem.shrinkOilCount(stack);
            ModTrigger.EVENT.trigger(user, ModEventTriggerType.PUT_OIL_IN_POT);
            return true;
        }
        return false;
    }

    private void placeOil(Level level, @Nullable LivingEntity user, RandomSource random) {
        this.currentTick = PUT_INGREDIENT_TIME;
        BlockState state = level.getBlockState(worldPosition);
        level.setBlockAndUpdate(worldPosition, state.setValue(HAS_OIL, true).setValue(SHOW_OIL, true));
        level.playSound(user, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1F,
                (random.nextFloat() - random.nextFloat()) * 0.8F);
        for (int i = 0; i < 10; i++) {
            level.addParticle(ParticleTypes.SMOKE,
                    worldPosition.getX() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                    worldPosition.getY() + 0.25 + random.nextDouble() / 3,
                    worldPosition.getZ() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                    0, 0.05, 0);
        }
    }

    public boolean canInsertOil(ItemStack stack) {
        return this.level instanceof ServerLevel && !this.isRemoved()
                && this.status == PUT_INGREDIENT && !this.getBlockState().getValue(HAS_OIL) && stack.is(TagMod.OIL)
                && this.hasHeatSource(this.level);
    }

    public boolean canInsertIngredient(ItemStack stack, boolean pendingOil) {
        return this.level instanceof ServerLevel && !this.isRemoved()
                && (pendingOil || this.getBlockState().getValue(HAS_OIL)) && this.status == PUT_INGREDIENT
                && !stack.isEmpty() && !stack.is(TagMod.OIL) && !stack.is(TagMod.INGREDIENT_BLOCKLIST);
    }

    public void commitAutomationInput(boolean addOil, List<ItemStack> ingredients) {
        if (!(this.level instanceof ServerLevel serverLevel) || this.isRemoved()
                || this.status != PUT_INGREDIENT) {
            return;
        }
        if (addOil) {
            if (this.getBlockState().getValue(HAS_OIL) || !this.hasHeatSource(serverLevel)) {
                return;
            }
        } else if (!this.getBlockState().getValue(HAS_OIL)) {
            return;
        }

        Iterator<ItemStack> inserted = ingredients.iterator();
        for (int i = 0; i < this.inputs.size() && inserted.hasNext(); i++) {
            if (this.inputs.get(i).isEmpty()) {
                this.storeAutomationIngredient(serverLevel, i, inserted.next());
            }
        }
        if (addOil) {
            this.placeOil(serverLevel, null, serverLevel.getRandom());
        }
        this.refresh();
    }

    private void storeAutomationIngredient(Level level, int slot, ItemStack ingredient) {
        this.inputs.set(slot, ingredient);
        ItemStack container = ItemUtils.getIngredientContainerStack(ingredient);
        if (!container.isEmpty()) {
            Block.popResource(level, this.worldPosition.above(), container);
        }
    }

    public boolean absorbIngredient(Level level, ItemStack stack) {
        if (this.canInsertOil(stack)) {
            this.placeOil(level, null, level.getRandom());
            stack.shrink(1);
            return true;
        }
        if (!this.canInsertIngredient(stack, false)) {
            return false;
        }

        int originalCount = stack.getCount();
        for (int i = 0; i < this.inputs.size() && !stack.isEmpty(); i++) {
            if (this.inputs.get(i).isEmpty()) {
                this.storeAutomationIngredient(level, i, stack.split(1));
            }
        }
        if (stack.getCount() == originalCount) {
            return false;
        }
        level.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.2F,
                ((level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);
        this.refresh();
        return true;
    }

    public void stirFryByRedstone(Level level) {
        if (!this.getBlockState().getValue(HAS_OIL) || !this.hasHeatSource(level)) {
            return;
        }
        RandomSource random = level.getRandom();
        PotShovelHitEvent.Pre preEvent = new PotShovelHitEvent.Pre(level, null, null, this, PotShovelHitEvent.StirType.REDSTONE);
        preEvent.post();
        this.stirFry(preEvent.getLevel(), null, null);
        level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                1F + (random.nextFloat() - random.nextFloat()) * 0.8F);
    }

    public ItemStack takeOutProductByDispenser(Level level, ItemStack stack) {
        if (level.isClientSide() || (this.status != FINISHED && this.status != BURNT)) {
            return ItemStack.EMPTY;
        }
        boolean finished = this.status == FINISHED;
        if (finished && this.result.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (this.carrier == null) {
            if (!stack.is(TagMod.KITCHEN_SHOVEL)) {
                return ItemStack.EMPTY;
            }
            ItemStack product = finished ? this.result.copy() : getItem(DARK_CUISINE).getDefaultInstance();
            this.reset();
            return product;
        }
        if (!this.carrier.test(stack)) {
            return ItemStack.EMPTY;
        }
        stack.shrink(1);
        ItemStack product = finished ? this.result.split(1) : getItem(DARK_CUISINE).getDefaultInstance();
        if (!finished || this.result.isEmpty()) {
            this.reset();
        } else {
            this.refresh();
        }
        return product;
    }

    public int countIngredients() {
        int count = 0;
        for (ItemStack ingredient : this.inputs) {
            if (!ingredient.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public Storage<ItemVariant> getInputStorage() {
        return this.inputStorage;
    }

    @Override
    public void onShovelHit(Level level, LivingEntity user, ItemStack shovel) {
        PotShovelHitEvent.Pre preEvent = new PotShovelHitEvent.Pre(level, user, shovel, this, PotShovelHitEvent.StirType.PLAYER);
        preEvent.post();
        this.stirFry(preEvent.getLevel(), preEvent.getExecutor(), preEvent.getShovel());
    }

    private void stirFry(Level level, @Nullable LivingEntity user, @Nullable ItemStack shovel) {
        if (!level.isClientSide()) {
            this.seed = System.currentTimeMillis();
            this.refresh();
        }

        // 每次翻炒给点粒子效果
        if (this.level instanceof ServerLevel serverLevel) {
            RandomSource random = serverLevel.getRandom();
            serverLevel.sendParticles(ModParticles.COOKING,
                    worldPosition.getX() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                    worldPosition.getY() + 0.1 + random.nextDouble() / 3,
                    worldPosition.getZ() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                    1, 0, 0, 0, 0.05);
        }

        // 起锅烧油，放入食材阶段
        if (this.status == PUT_INGREDIENT) {
            if (!this.isEmpty()) {
                this.startCooking(level);
                if (user != null) {
                    ModTrigger.EVENT.trigger(user, ModEventTriggerType.STIR_FRY_IN_POT);
                }
            }
        }

        // 炒菜阶段
        if (this.status == COOKING) {
            if (this.stirFryCount > 0) {
                this.stirFryCount--;
                if (user != null) {
                    ModTrigger.EVENT.trigger(user, ModEventTriggerType.STIR_FRY_IN_POT);
                }
            }
        }
        if (!level.isClientSide()) {
            this.refresh();
        }
        new PotShovelHitEvent.Post(level, user, shovel, this).post();
    }

    private void startCooking(Level level) {
        SimpleInput simpleInput = new SimpleInput(this.inputs);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.recipeAccess().getRecipeFor(ModRecipes.POT_RECIPE, simpleInput, level).ifPresentOrElse(recipe -> this.applyRecipe(level, simpleInput, recipe), () -> serverLevel.recipeAccess().getRecipeFor(ModRecipes.FLEX_POT_RECIPE, simpleInput, level).ifPresentOrElse(recipe -> this.applyFlexRecipe(serverLevel, simpleInput, recipe), () -> {
                // 不符合，进入迷之炒菜阶段
                this.carrier = Ingredient.of(Items.BOWL);
                this.result = getItem(SUSPICIOUS_STIR_FRY).getDefaultInstance();
                this.currentTick = 10 * 20; // 迷之炒菜时间
                this.stirFryCount = 0; // 迷之炒菜不计翻炒次数
            }));
            this.status = COOKING;
            this.refresh();
        }
    }

    private void applyRecipe(Level level, SimpleInput input, RecipeHolder<PotRecipe> recipe) {
        PotRecipe value = recipe.value();
        this.carrier = value.carrier();
        this.result = value.assemble(input, level.registryAccess());
        this.currentTick = value.time();
        this.stirFryCount = value.stirFryCount();
    }

    private void applyFlexRecipe(ServerLevel level, SimpleInput input, RecipeHolder<FlexPotRecipe> recipe) {
        FlexPotRecipe value = recipe.value();
        this.carrier = value.carrier();
        this.result = value.assemble(input, level.registryAccess());
        this.currentTick = value.time();
        this.stirFryCount = value.stirFryCount();

        List<ItemStack> nonEmptyInputs = this.inputs.stream().filter(stack -> !stack.isEmpty()).toList();
        Quality quality = QualityEvaluator.evaluate(nonEmptyInputs, value.ingredients(), recipe.id().identifier(), level.getSeed());
        QualityUtils.setQuality(this.result, quality);
    }

    @Override
    public boolean takeOutProduct(Level level, LivingEntity user, ItemStack stack) {
        // 仅在炒菜完成或炒糊阶段可以取出
        if (this.status != FINISHED && this.status != BURNT) {
            return false;
        }
        // 烧焦时取出的是黑暗料理
        ItemStack finallyResult = this.status == FINISHED ? this.result : getItem(DARK_CUISINE).getDefaultInstance();

        // 迷之炒菜盖饭特判逻辑
        if (finallyResult.is(getItem(SUSPICIOUS_STIR_FRY)) && stack.is(TagCommon.COOKED_RICE)) {
            stack.consume(1, user);
            ItemUtils.getItemToLivingEntity(user, ModItems.SUSPICIOUS_STIR_FRY_RICE_BOWL.getDefaultInstance());
            this.reset();
            return true;
        }

        if (this.carrier != null) {
            return this.takeOutWithCarrier(level, user, stack, finallyResult);
        } else {
            return this.takeOutWithoutCarrier(level, user, stack, finallyResult);
        }
    }

    @SuppressWarnings("deprecation")
    private boolean takeOutWithoutCarrier(Level level, LivingEntity user, ItemStack stack, ItemStack finallyResult) {
        if (stack.is(TagMod.KITCHEN_SHOVEL)) {
            // 如果是玩家，则需要判断是否潜行才能取出
            if (user instanceof Player player && !player.isSecondaryUseActive()) {
                return false;
            }
            ItemUtils.getItemToLivingEntity(user, finallyResult);
            this.reset();
            return true;
        } else {
            if (this.hasHeatSource(level)) {
                user.hurt(level.damageSources().inFire(), 1);
                ModTrigger.EVENT.trigger(user, ModEventTriggerType.HURT_WHEN_TAKEOUT_FROM_POT);
            }
            this.sendActionBarMessage(user, "need_kitchen_shovel");
            return false;
        }
    }

    @SuppressWarnings("deprecation")
    private boolean takeOutWithCarrier(Level level, LivingEntity user, ItemStack mainHandItem, ItemStack finallyResult) {
        if (this.carrier != null && this.carrier.test(mainHandItem)) {
            if (!mainHandItem.is(TagMod.INGREDIENT_CONTAINER)) {
                ItemUtils.getItemToLivingEntity(user, finallyResult.copy());
                this.reset();
                return true;
            }
            if (mainHandItem.getCount() < finallyResult.getCount()) {
                this.sendActionBarMessage(user, "carrier_count_not_enough", finallyResult.getCount());
                return false;
            } else {
                mainHandItem.consume(finallyResult.getCount(), user);
                ItemUtils.getItemToLivingEntity(user, finallyResult);
                this.reset();
                return true;
            }
        }
        // 没有锅铲时才会触发提示和伤害
        if (!mainHandItem.is(TagMod.KITCHEN_SHOVEL)) {
            if (this.hasHeatSource(level)) {
                user.hurt(level.damageSources().inFire(), 1);
                ModTrigger.EVENT.trigger(user, ModEventTriggerType.HURT_WHEN_TAKEOUT_FROM_POT);
            }
            if (!this.requiresServingContainer()) {
                this.sendActionBarMessage(user, "need_kitchen_shovel");
            } else if (this.carrier != null) {
                this.carrier.items().findFirst().ifPresent(item ->
                        this.sendActionBarMessage(user, "need_carrier", item.value().getDefaultInstance().getItemName()));
            }
        }
        return false;
    }

    private void sendActionBarMessage(LivingEntity user, String type, Object... args) {
        if (user instanceof ServerPlayer serverPlayer) {
            String key = "tip.kaleidoscope_cookery.pot." + type;
            MutableComponent message = Component.translatable(key, args);
            serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(message));
        }
    }

    @Override
    public boolean addIngredient(Level level, LivingEntity user, ItemStack itemStack) {
        if (itemStack.isEmpty() || this.status != PUT_INGREDIENT) {
            return false;
        }
        // 只允许食物和特定 tag 的东西放入
        // 黑名单物品不可放入
        if (itemStack.is(TagMod.INGREDIENT_BLOCKLIST)) {
            return false;
        }
        for (int i = 0; i < this.inputs.size(); i++) {
            ItemStack item = this.inputs.get(i);
            if (item.isEmpty()) {
                if (level.isClientSide()) {
                    return true;
                }
                ItemStack ingredient = ItemUtils.separate(itemStack, user, 1);
                this.inputs.set(i, ingredient);
                ItemUtils.returnIngredientContainers(user, ingredient);
                SoundEvents.LANTERN.placeSound().ifPresent(sound -> level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, 1.0F, 0.5F));
                this.refresh();
                return true;
            }
        }
        return false;
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean removeIngredient(Level level, LivingEntity user) {
        if (this.status != PUT_INGREDIENT) {
            return false;
        }
        for (int i = this.inputs.size() - 1; i >= 0; i--) {
            ItemStack stack = this.inputs.get(i);
            if (!stack.isEmpty()) {
                if (level.isClientSide()) {
                    return true;
                }
                if (!ItemUtils.consumeIngredientContainers(user, stack)) {
                    return false;
                }
                this.inputs.set(i, ItemStack.EMPTY);
                if (stack.has(ModDataComponents.SPECIAL_RENDER))
                    stack.remove(ModDataComponents.SPECIAL_RENDER);
                ItemUtils.getItemToLivingEntity(user, stack.copy());
                if (this.hasHeatSource(level)) {
                    user.hurt(level.damageSources().inFire(), 1);
                    ModTrigger.EVENT.trigger(user, ModEventTriggerType.HURT_WHEN_TAKEOUT_FROM_POT);
                }
                this.refresh();
                return true;
            }
        }
        return false;
    }

    public void reset() {
        this.inputs.clear();
        this.carrier = null;
        this.result = ItemStack.EMPTY;
        this.status = PUT_INGREDIENT;
        this.currentTick = 0;
        this.stirFryCount = 0;
        this.setChanged();
        if (level != null) {
            BlockState state = level.getBlockState(worldPosition);
            level.setBlockAndUpdate(worldPosition, state.setValue(HAS_OIL, false).setValue(SHOW_OIL, false));
        }
    }

    @ServerThreadSafe
    @Override
    protected void saveAdditional(@NonNull ValueOutput valueOutput) {
        super.saveAdditional(valueOutput);
        ValueOutput.TypedOutputList<ItemStackWithSlot> typedOutputList = valueOutput.list(INPUTS, ItemStackWithSlot.CODEC);

        for (int i = 0; i < this.inputs.size(); i++) {
            ItemStack itemStack = this.inputs.get(i);
            if (!itemStack.isEmpty()) {
                typedOutputList.add(new ItemStackWithSlot(i, itemStack));
            }
        }
        if (this.carrier != null)
            valueOutput.store(CARRIER, Ingredient.CODEC, this.carrier);
        if (!this.result.isEmpty())
            valueOutput.store(RESULT, ItemStack.CODEC, this.result);
        valueOutput.putInt(STATUS, this.status);
        valueOutput.putInt(CURRENT_TICK, this.currentTick);
        valueOutput.putInt(STIR_FRY_COUNT, this.stirFryCount);
        valueOutput.putLong(SEED, this.seed);
        if (this.automationRecipeId != null) {
            valueOutput.putString(AUTOMATION_RECIPE_ID, this.automationRecipeId.toString());
        }
    }

    @ServerThreadSafe
    @Override
    protected void loadAdditional(@NonNull ValueInput valueInput) {
        super.loadAdditional(valueInput);
        this.inputs = NonNullList.withSize(PotRecipe.RECIPES_SIZE, ItemStack.EMPTY);
        for (ItemStackWithSlot itemStackWithSlot : valueInput.listOrEmpty(INPUTS, ItemStackWithSlot.CODEC)) {
            if (itemStackWithSlot.isValidInContainer(this.inputs.size())) {
                this.inputs.set(itemStackWithSlot.slot(), itemStackWithSlot.stack());
            }
        }
        this.carrier = valueInput.read(CARRIER, Ingredient.CODEC).orElse(null);
        this.result = valueInput.read(RESULT, ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.status = valueInput.getIntOr(STATUS, PUT_INGREDIENT);
        this.currentTick = valueInput.getIntOr(CURRENT_TICK, 0);
        this.stirFryCount = valueInput.getIntOr(STIR_FRY_COUNT, 0);
        this.seed = valueInput.getLongOr(SEED, 0);
        this.automationRecipeId = valueInput.contains(AUTOMATION_RECIPE_ID)
                ? Identifier.tryParse(valueInput.getString(AUTOMATION_RECIPE_ID).orElse(""))
                : null;
    }


    public List<ItemStack> getInputs() {
        return inputs;
    }

    public SimpleInput getInput() {
        return new SimpleInput(this.inputs);
    }

    public void addAllIngredients(List<ItemStack> ingredients, LivingEntity user) {
        if (this.level == null) {
            return;
        }
        if (this.status != PUT_INGREDIENT) {
            return;
        }
        for (int i = 0; i < Math.min(ingredients.size(), this.inputs.size()); i++) {
            ItemStack stack = ingredients.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack ingredient = stack.copyWithCount(1);
            this.inputs.set(i, ingredient);
            ItemUtils.returnIngredientContainers(user, ingredient);
        }
        SoundEvents.LANTERN.placeSound().ifPresent(sound -> level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, 1.0F, 0.5F));
        this.refresh();
    }

    public SimpleContainer getContainer() {
        SimpleContainer container = new SimpleContainer(PotRecipe.RECIPES_SIZE);
        for (int i = 0; i < this.inputs.size(); i++) {
            ItemStack stack = this.inputs.get(i);
            if (!stack.isEmpty()) {
                container.setItem(i, stack);
            }
        }
        return container;
    }

    public boolean isEmpty() {
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public int getStatus() {
        return status;
    }

    public boolean hasCarrier() {
        return carrier != null;
    }

    @SuppressWarnings("all")
    public boolean requiresServingContainer() {
        // 未指定盛具的配方默认用锅铲取菜，锅铲本身不算盛具。
        return hasCarrier() && !this.carrier.acceptsItem(ModItems.KITCHEN_SHOVEL.builtInRegistryHolder());
    }

    public ItemStack getResult() {
        return result;
    }

    public void setAutomationRecipeId(@Nullable Identifier automationRecipeId) {
        this.automationRecipeId = automationRecipeId;
        this.setChanged();
    }

    @Nullable
    public RecipeHolder<PotRecipe> getAutomationRecipe(ServerLevel level) {
        if (this.automationRecipeId == null) {
            return null;
        }
        ResourceKey<Recipe<?>> recipeKey = ResourceKey.create(Registries.RECIPE, this.automationRecipeId);
        return level.recipeAccess().byKeyTyped(ModRecipes.POT_RECIPE, recipeKey);
    }

    @Nullable
    public RecipeHolder<FlexPotRecipe> getAutomationFlexRecipe(ServerLevel level) {
        if (this.automationRecipeId == null) {
            return null;
        }
        ResourceKey<Recipe<?>> recipeKey = ResourceKey.create(Registries.RECIPE, this.automationRecipeId);
        return level.recipeAccess().byKeyTyped(ModRecipes.FLEX_POT_RECIPE, recipeKey);
    }

    public long getSeed() {
        return seed;
    }

    public int getCurrentTick() {
        return currentTick;
    }

    public static class StirFryAnimationData {
        public long preSeed = -1L;
        public long timestamp = -1L;
        public float[] randomHeights = new float[]{};
    }
}
