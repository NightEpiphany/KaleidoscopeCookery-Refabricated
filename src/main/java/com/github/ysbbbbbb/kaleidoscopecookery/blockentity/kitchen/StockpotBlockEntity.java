package com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen;

import com.github.ysbbbbbb.kaleidoscopecookery.advancements.critereon.ModEventTriggerType;
import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IStockpot;
import com.github.ysbbbbbb.kaleidoscopecookery.api.event.StockpotMatchRecipeEvent;
import com.github.ysbbbbbb.kaleidoscopecookery.api.recipe.soupbase.ISoupBase;
import com.github.ysbbbbbb.kaleidoscopecookery.block.kitchen.StockpotBlock;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.container.StockpotInput;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.FlexStockpotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.StockpotRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.StockpotVisuals;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.serializer.StockpotRecipeSerializer;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.soupbase.FluidSoupBase;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.soupbase.MobSoupBase;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.soupbase.SoupBaseManager;
import com.github.ysbbbbbb.kaleidoscopecookery.init.*;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.inventory.itemhandler.StockpotInputStorage;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.Quality;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.QualityEvaluator;
import com.github.ysbbbbbb.kaleidoscopecookery.item.quality.QualityUtils;
import com.github.ysbbbbbb.kaleidoscopecookery.particle.StockpotParticleOptions;
import com.github.ysbbbbbb.kaleidoscopecookery.util.BlockDrop;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import com.github.ysbbbbbb.kaleidoscopecookery.util.TropicalFishBucketUtils;
import com.mojang.datafixers.util.Either;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;


import java.util.List;

public class StockpotBlockEntity extends BaseBlockEntity implements IStockpot {
    /**
     * 最大数量限制
     */
    public static final int MAX_TAKEOUT_COUNT = 9;
    private static final String INPUTS = "Inputs";
    private static final String RECIPE_ID = "RecipeId";
    private static final String SOUP_BASE_ID = "SoupBaseId";
    private static final String SOUP_BASE_ITEM = "SoupBaseItem";
    private static final String RESULT = "Result";
    private static final String STATUS = "Status";
    private static final String CURRENT_TICK = "CurrentTick";
    private static final String TAKEOUT_COUNT = "TakeoutCount";
    private static final String SYRUP_USES = "SyrupUses";
    private static final String LID_ITEM = "LidItem";

    private final RecipeManager.CachedCheck<StockpotInput, StockpotRecipe> quickCheck = RecipeManager.createCheck(ModRecipes.STOCKPOT_RECIPE);
    private final RecipeManager.CachedCheck<StockpotInput, FlexStockpotRecipe> flexQuickCheck = RecipeManager.createCheck(ModRecipes.FLEX_STOCKPOT_RECIPE);
    private final StockpotInputStorage inputStorage = new StockpotInputStorage(this);

    /**
     * 仅用于客户端渲染的字段，缓存了数据包中定义的部分客户端渲染需要的东西
     */
    public @Nullable StockpotVisuals visuals;
    public @Nullable Entity renderEntity = null;

    private NonNullList<ItemStack> inputs = NonNullList.withSize(StockpotRecipe.RECIPES_SIZE, ItemStack.EMPTY);
    private ResourceLocation recipeId = StockpotRecipeSerializer.EMPTY_ID;
    private ResourceLocation soupBaseId = ModSoupBases.WATER;
    private ItemStack soupBaseItem = ItemStack.EMPTY;
    private ItemStack result = ItemStack.EMPTY;
    private int status = PUT_SOUP_BASE;
    private int currentTick = -1;
    private int takeoutCount = 0;
    private boolean useSyrup = false;
    private boolean needsPowerSync = true;
    /**
     * 盖子，因为盖子可以当做盾牌，所以会记录很多额外内容，需要专门保存
     */
    private ItemStack lidItem = ItemStack.EMPTY;

    public StockpotBlockEntity(BlockPos pPos, BlockState pBlockState) {
        super(ModBlocks.STOCKPOT_BE, pPos, pBlockState);
    }

    public void clientTick() {
        if (this.renderEntity != null) {
            this.renderEntity.tickCount++;
        }
    }

    @Override
    public boolean hasHeatSource(Level level) {
        BlockState belowState = level.getBlockState(worldPosition.below());
        if (belowState.hasProperty(BlockStateProperties.LIT)) {
            return belowState.getValue(BlockStateProperties.LIT);
        }
        return belowState.is(TagMod.HEAT_SOURCE_BLOCKS_WITHOUT_LIT);
    }

    @Override
    public boolean hasLid() {
        if (level == null) {
            return false;
        }
        BlockState blockState = level.getBlockState(worldPosition);
        return level != null && blockState.hasProperty(StockpotBlock.HAS_LID)
               && blockState.getValue(StockpotBlock.HAS_LID);
    }

    public void tick(Level level) {
        // 旧存档的通电状态可能已过期，首次服务端 tick 只校准信号，不弹盖。
        if (this.needsPowerSync) {
            this.needsPowerSync = false;
            BlockState state = this.getBlockState();
            boolean powered = level.hasNeighborSignal(this.worldPosition);
            if (state.getValue(StockpotBlock.POWERED) != powered) {
                level.setBlock(this.worldPosition, state.setValue(StockpotBlock.POWERED, powered),
                        Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        // 补齐旧存档和直接修改方块实体数据时的方块渲染状态。
        this.syncFinishedState(level);
        // 没放入汤底时，不进行任何 tick
        if (this.status == PUT_SOUP_BASE) {
            return;
        }
        // 下方没有火源
        if (!this.hasHeatSource(level)) {
            return;
        }

        boolean hasLid = this.hasLid();
        // 音效播放
        if (level.getGameTime() % 15 == 0) {
            float volume = hasLid ? 0.075f : 0.2f;
            float pitch = hasLid ? 0.1f + level.random.nextFloat() * 0.05f : 1f + level.random.nextFloat() * 0.1f;
            level.playSound(null,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                    ModSounds.BLOCK_STOCKPOT, SoundSource.BLOCKS, volume, pitch);
        }
        // 没有盖子时，不进行任何 tick，只生成粒子
        if (!hasLid) {
            this.spawnParticleWithoutLid(level);
            // 不在进行后续逻辑计算
            return;
        } else {
            // 有盖子时，生成白色粒子
            this.spawnParticleWithLid(level);
        }

        // 如果当前状态是放入素材，且素材不为空
        // 因为 isEmpty() 可能耗时，所以每隔 5 tick 检查一次
        if (status == PUT_INGREDIENT && level.getGameTime() % 5 == 0 && !this.isEmpty()) {
            this.setRecipe(level);
            status = COOKING;
            this.refresh();
            return;
        }

        // 如果当前状态是烹饪中，递减当前 tick
        if (status == COOKING) {
            if (currentTick > 0) {
                currentTick--;
                return;
            }
            status = FINISHED;
            currentTick = -1;
            this.inputs.clear();
            this.refresh();
        }
    }

    @Override
    public void refresh() {
        if (this.level instanceof ServerLevel serverLevel && !this.isRemoved()) {
            this.syncFinishedState(serverLevel);
        }
        super.refresh();
    }

    private void syncFinishedState(Level level) {
        BlockState state = this.getBlockState();
        boolean finished = this.status == FINISHED;
        if (state.getValue(StockpotBlock.FINISHED) != finished) {
            level.setBlock(this.worldPosition, state.setValue(StockpotBlock.FINISHED, finished),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private void spawnParticleWithLid(Level level) {
        if (level instanceof ServerLevel serverLevel && level.random.nextFloat() < 0.05F) {
            RandomSource random = serverLevel.random;
            boolean finished = this.status == FINISHED;
            serverLevel.sendParticles(ModParticles.COOKING,
                    worldPosition.getX() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                    worldPosition.getY() + 0.375 + random.nextDouble() / 3,
                    worldPosition.getZ() + 0.5 + random.nextDouble() / 3 * (random.nextBoolean() ? 1 : -1),
                    finished ? 3 : 1, 0, 0, 0, 0.05);
            if (finished) {
                serverLevel.playSound(null, worldPosition, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.4F,
                        0.8F + random.nextFloat() * 0.2F);
            }
        }
    }

    private void spawnParticleWithoutLid(Level level) {
        if (level instanceof ServerLevel serverLevel && serverLevel.random.nextFloat() < 0.25F) {
            int color = this.getBubbleColor();
            serverLevel.sendParticles(new StockpotParticleOptions(Vec3.fromRGB24(color).toVector3f(), 1f),
                    worldPosition.getX() + 0.25 + (level.random.nextFloat() * 0.5F),
                    worldPosition.getY() + 0.375,
                    worldPosition.getZ() + 0.25 + (level.random.nextFloat() * 0.5F),
                    2,
                    (level.random.nextFloat() - 0.5) * 0.1F,
                    0,
                    (level.random.nextFloat() - 0.5) * 0.1F,
                    0);
        }
    }

    private int getBubbleColor() {
        // 需要检查下 recipe 是否更新
        if (this.level != null && this.recipeId != StockpotRecipeSerializer.EMPTY_ID && this.visuals == null) {
            var recipe = this.getRecipeById(this.level, this.recipeId);
            if (recipe != null) {
                recipe.ifLeft(r -> this.visuals = r.value().visuals())
                        .ifRight(r -> this.visuals = r.value().visuals());
            }
        }
        if (this.visuals == null) {
            this.visuals = StockpotVisuals.DEFAULT;
        }
        if (status == COOKING) {
            return this.visuals.cookingBubbleColor();
        }
        if (status == FINISHED) {
            return this.visuals.finishedBubbleColor();
        }
        ISoupBase soup = this.getSoupBase();
        if (soup != null) {
            return soup.getBubbleColor();
        }
        return 0xffffff;
    }

    @Override
    public boolean onLidClick(Level level, LivingEntity user, ItemStack stack) {
        BlockState state = level.getBlockState(worldPosition);
        if (!state.hasProperty(StockpotBlock.HAS_LID)) {
            return false;
        }
        boolean closed = state.getValue(StockpotBlock.HAS_LID);
        boolean hasStoredLid = !this.lidItem.isEmpty();
        boolean placing = !closed && !hasStoredLid && stack.is(ModItems.STOCKPOT_LID);
        boolean opening = stack.isEmpty() ? closed || hasStoredLid : closed && hasStoredLid;
        if (!placing && !opening) {
            return false;
        }
        if (level.isClientSide) {
            return true;
        }

        if (placing) {
            this.lidItem = ItemUtils.separate(stack, user, 1);
        } else if (hasStoredLid) {
            ItemStack removedLid = this.lidItem;
            this.lidItem = ItemStack.EMPTY;
            if (stack.isEmpty()) {
                user.setItemInHand(InteractionHand.MAIN_HAND, removedLid);
            } else {
                BlockDrop.popResource(level, worldPosition, 0.5, removedLid);
            }
        }
        if (closed != placing) {
            level.setBlockAndUpdate(worldPosition, state.setValue(StockpotBlock.HAS_LID, placing));
        }
        this.refresh();
        level.playSound(null, worldPosition,
                placing ? SoundEvents.LANTERN_PLACE : SoundEvents.LANTERN_BREAK,
                SoundSource.BLOCKS, 0.5F, 0.5F);
        if (placing) {
            ModTrigger.EVENT.trigger(user, ModEventTriggerType.USE_LID_ON_STOCKPOT);
        }
        return true;
    }

    public StockpotInput getInput() {
        return new StockpotInput(this.inputs, this.soupBaseId);
    }

    public void setRecipe(Level levelIn) {
        StockpotInput input = this.getInput();

        // 触发事件，允许其他 mod 修改配方
        StockpotMatchRecipeEvent.Pre preEvent = new StockpotMatchRecipeEvent.Pre(levelIn, this, input);
        preEvent.post();
        if (preEvent.getOutput() != null) {
            this.applyRecipe(levelIn, input, preEvent.getOutput());
        }

        var stockpotRecipe = this.quickCheck.getRecipeFor(input, levelIn);
        if (stockpotRecipe.isPresent()) {
            this.applyRecipe(levelIn, input, stockpotRecipe.get());
            this.postEvent(levelIn, input);
            return;
        }

        var flexStockpotRecipe = this.flexQuickCheck.getRecipeFor(input, levelIn);
        if (flexStockpotRecipe.isPresent()) {
            this.applyFlexRecipe(levelIn, input, flexStockpotRecipe.get());
            this.postEvent(levelIn, input);
            return;
        }

        this.applySuspiciousRecipe();
        this.postEvent(levelIn, input);
    }

    private void postEvent(Level levelIn, StockpotInput input) {
        // 触发事件，允许其他 mod 在配方匹配后进行操作
        StockpotMatchRecipeEvent.Post postEvent = new StockpotMatchRecipeEvent.Post(levelIn, this, input, this.recipeId);
        postEvent.post();
        if (postEvent.getOutput() != null) {
            this.applyRecipe(levelIn, input, postEvent.getOutput());
        }
    }

    private void applySuspiciousRecipe() {
        this.recipeId = StockpotRecipeSerializer.EMPTY_ID;
        this.visuals = StockpotVisuals.DEFAULT;
        this.result = Items.SUSPICIOUS_STEW.getDefaultInstance();
        this.currentTick = StockpotRecipeSerializer.DEFAULT_TIME;
        this.takeoutCount = 1;
        this.useSyrup = false;
    }

    private void applyRecipe(Level level, StockpotInput input, RecipeHolder<StockpotRecipe> recipe) {
        StockpotRecipe value = recipe.value();

        this.recipeId = recipe.id();
        this.visuals = value.visuals();
        this.result = value.assemble(input, level.registryAccess());
        this.currentTick = value.time();
        this.useSyrup = value.syrup();
        int servings = this.useSyrup
                ? (int) this.inputs.stream().filter(stack -> !stack.isEmpty()).count()
                : this.result.getCount();
        this.takeoutCount = Math.min(servings, MAX_TAKEOUT_COUNT);
    }

    private void applyFlexRecipe(Level level, StockpotInput input, RecipeHolder<FlexStockpotRecipe> recipe) {
        FlexStockpotRecipe value = recipe.value();

        this.recipeId = recipe.id();
        this.visuals = value.visuals();
        this.result = value.assemble(input, level.registryAccess());
        this.currentTick = value.time();
        this.takeoutCount = Math.min(this.result.getCount(), MAX_TAKEOUT_COUNT);
        this.useSyrup = false;

        // 计算品质
        if (level instanceof ServerLevel serverLevel) {
            // 计算品质
            Quality quality = QualityEvaluator.evaluate(this.inputs, value.ingredients(), recipe.id(), serverLevel.getSeed());
            // 将品质保存在 NBT 里，供客户端渲染使用
            QualityUtils.setQuality(this.result, quality);
        }
    }

    @Nullable
    private Either<RecipeHolder<StockpotRecipe>, RecipeHolder<FlexStockpotRecipe>> getRecipeById(Level level, ResourceLocation recipeId) {
        RecipeManager manager = level.getRecipeManager();
        RecipeHolder<StockpotRecipe> stockpotRecipe = manager.byKeyTyped(ModRecipes.STOCKPOT_RECIPE, recipeId);
        if (stockpotRecipe != null) {
            return Either.left(stockpotRecipe);
        }
        RecipeHolder<FlexStockpotRecipe> flexStockpotRecipe = manager.byKeyTyped(ModRecipes.FLEX_STOCKPOT_RECIPE, recipeId);
        if (flexStockpotRecipe != null) {
            return Either.right(flexStockpotRecipe);
        }
        return null;
    }

    @Override
    public boolean addSoupBase(Level level, LivingEntity user, ItemStack bucket) {
        // 必须打开盖子才能放入汤底
        if (this.hasLid()) {
            return false;
        }
        // 当前状态是放入汤底
        if (this.status != PUT_SOUP_BASE) {
            return false;
        }
        for (var entry : SoupBaseManager.getAllSoupBases().entrySet()) {
            ResourceLocation key = entry.getKey();
            ISoupBase soupBase = entry.getValue();
            if (soupBase.isSoupBase(bucket)) {
                if (level.isClientSide && soupBase instanceof MobSoupBase) {
                    return true;
                }
                this.setSoupBase(level, key, bucket);

                ItemStack container = soupBase.getReturnContainer(level, user, bucket);
                if (user instanceof Player player && !player.isCreative())
                    bucket.consume(1, user);
                ItemUtils.getItemToLivingEntity(user, container);
                return true;
            }
        }
        return false;
    }

    @Nullable
    public ItemStack addSoupBaseByDispenser(Level level, ItemStack bucket) {
        if (this.hasLid() || this.status != PUT_SOUP_BASE) {
            return null;
        }
        for (var entry : SoupBaseManager.getAllSoupBases().entrySet()) {
            ISoupBase soupBase = entry.getValue();
            if (!soupBase.isSoupBase(bucket)) {
                continue;
            }
            ItemStack container = soupBase.getReturnContainer(level, null, bucket);
            this.setSoupBase(level, entry.getKey(), bucket);
            if (soupBase instanceof FluidSoupBase fluidSoupBase) {
                var sound = FluidVariantAttributes.getEmptySound(FluidVariant.of(fluidSoupBase.getFluid()));
                if (sound != null) {
                    level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, 1, 1);
                }
            }
            return container;
        }
        return null;
    }

    private void setSoupBase(Level level, ResourceLocation id, ItemStack soupBase) {
        this.soupBaseId = id;
        this.soupBaseItem = soupBase.copyWithCount(1);
        TropicalFishBucketUtils.initializeVariant(this.soupBaseItem, level.random);
        this.renderEntity = null;
        this.status = PUT_INGREDIENT;
        this.refresh();
    }

    @Override
    public boolean removeSoupBase(Level level, LivingEntity user, ItemStack bucket) {
        // 当前是放入食材，但是还没放
        if (this.status == PUT_INGREDIENT && this.isEmpty() && SoupBaseManager.containsSoupBase(this.soupBaseId)) {
            ISoupBase soupBase = this.getSoupBase();
            if (soupBase == null || !soupBase.isContainer(bucket)) {
                return false;
            }
            ItemStack sourceSoupBase = this.soupBaseItem.copy();
            this.renderEntity = null;
            this.soupBaseId = ModSoupBases.WATER;
            this.status = PUT_SOUP_BASE;
            this.soupBaseItem = ItemStack.EMPTY;
            this.refresh();

            ItemStack container = soupBase.getReturnSoupBase(level, user, bucket);
            restoreSoupBaseComponents(sourceSoupBase, container);
            if (user instanceof Player player && !player.isCreative())
                bucket.consume(1, user);
            ItemUtils.getItemToLivingEntity(user, container);
            return true;
        }
        return false;
    }

    @Nullable
    public ItemStack removeSoupBaseByDispenser(Level level, ItemStack bucket) {
        if (this.status != PUT_INGREDIENT || !this.isEmpty()
                || !SoupBaseManager.containsSoupBase(this.soupBaseId)) {
            return null;
        }
        ISoupBase soupBase = this.getSoupBase();
        if (soupBase == null || !soupBase.isContainer(bucket)) {
            return null;
        }

        ItemStack sourceSoupBase = this.soupBaseItem.copy();
        this.renderEntity = null;
        this.soupBaseId = ModSoupBases.WATER;
        this.status = PUT_SOUP_BASE;
        this.soupBaseItem = ItemStack.EMPTY;
        this.refresh();

        ItemStack returnedSoupBase = soupBase.getReturnSoupBase(level, null, bucket);
        restoreSoupBaseComponents(sourceSoupBase, returnedSoupBase);
        bucket.shrink(1);
        if (soupBase instanceof FluidSoupBase fluidSoupBase) {
            var sound = FluidVariantAttributes.getFillSound(FluidVariant.of(fluidSoupBase.getFluid()));
            if (sound != null) {
                level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, 1, 1);
            }
        }
        return returnedSoupBase;
    }

    static void restoreSoupBaseComponents(ItemStack sourceSoupBase, ItemStack returnedSoupBase) {
        if (!sourceSoupBase.isEmpty()
                && !returnedSoupBase.isEmpty()
                && sourceSoupBase.is(returnedSoupBase.getItem())) {
            returnedSoupBase.applyComponents(sourceSoupBase.getComponentsPatch());
        }
    }

    public Storage<ItemVariant> getInputStorage() {
        return this.inputStorage;
    }

    public boolean canInsertIngredient(ItemStack stack) {
        return this.status == PUT_INGREDIENT && !this.hasLid()
                && !stack.isEmpty() && !stack.is(ModItems.STOCKPOT_LID) && !stack.is(TagMod.INGREDIENT_BLOCKLIST);
    }

    public void onIngredientInserted(ItemStack stack) {
        if (this.level instanceof ServerLevel serverLevel) {
            this.dropIngredientContainer(serverLevel, stack);
            this.refresh();
        }
    }

    private void dropIngredientContainer(Level level, ItemStack stack) {
        ItemStack container = ItemUtils.getIngredientContainerStack(stack);
        if (!container.isEmpty()) {
            Block.popResource(level, this.worldPosition.above(), container);
        }
    }

    public boolean absorbIngredient(Level level, ItemStack stack) {
        if (!this.canInsertIngredient(stack)) {
            return false;
        }
        int originalCount = stack.getCount();
        for (int i = 0; i < this.inputs.size() && !stack.isEmpty(); i++) {
            if (!this.inputs.get(i).isEmpty()) {
                continue;
            }
            ItemStack ingredient = stack.split(1);
            this.inputs.set(i, ingredient);
            this.dropIngredientContainer(level, ingredient);
        }
        if (stack.getCount() == originalCount) {
            return false;
        }
        level.playSound(null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.2F,
                ((level.random.nextFloat() - level.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
        this.refresh();
        return true;
    }

    public void addAllIngredients(List<ItemStack> ingredients, LivingEntity user) {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        if (this.hasLid()) {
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
        level.playSound(null, this.worldPosition,
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
                ((level.random.nextFloat() - level.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
        this.refresh();
    }

    @Override
    public boolean addIngredient(Level level, LivingEntity user, ItemStack itemStack) {
        if (itemStack.isEmpty() || this.hasLid()) {
            return false;
        }
        if (this.status != PUT_INGREDIENT) {
            return false;
        }
        if (itemStack.is(TagMod.INGREDIENT_BLOCKLIST)) {
            return false;
        }
        // 检查是否有足够的空间放入食材
        for (int i = 0; i < this.inputs.size(); i++) {
            if (!this.inputs.get(i).isEmpty()) {
                continue;
            }
            if (level.isClientSide) {
                return true;
            }
            ItemStack ingredient = ItemUtils.separate(itemStack, user, 1);
            this.inputs.set(i, ingredient);
            ItemUtils.returnIngredientContainers(user, ingredient);
            level.playSound(null, user.getX(), user.getY() + 0.5, user.getZ(),
                    SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
                    ((level.random.nextFloat() - level.random.nextFloat()) * 0.7F + 1.0F) * 2.0F);
            this.refresh();
            return true;
        }
        return false;
    }

    @Override
    public boolean removeIngredient(Level level, LivingEntity user) {
        if (hasLid()) {
            return false;
        }
        if (status != PUT_INGREDIENT) {
            return false;
        }
        for (int i = this.inputs.size() - 1; i >= 0; i--) {
            ItemStack stack = this.inputs.get(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (level.isClientSide) {
                return true;
            }
            // 检查容器是否符合取出条件
            if (!ItemUtils.consumeIngredientContainers(user, stack)) {
                return false;
            }
            this.inputs.set(i, ItemStack.EMPTY);
            ItemUtils.getItemToLivingEntity(user, stack.copy());
            // 如果是流体汤底，且温度过高，玩家会受到伤害
            ISoupBase soupBase = this.getSoupBase();
            if (soupBase instanceof FluidSoupBase fluidSoupBase
                    && FluidVariantAttributes.getTemperature(FluidVariant.of(fluidSoupBase.getFluid())) > 500) {
                user.hurt(level.damageSources().inFire(), 1);
                ModTrigger.EVENT.trigger(user, ModEventTriggerType.HURT_WHEN_TAKEOUT_FROM_STOCKPOT);
            }
            this.refresh();
            return true;
        }
        return false;
    }

    @Override
    public boolean takeOutProduct(Level level, LivingEntity user, ItemStack stack) {
        if (this.hasLid()) {
            return false;
        }
        // 如果当前状态是烹饪完成
        if (status != FINISHED || this.result.isEmpty() || this.takeoutCount <= 0) {
            return false;
        }

        if (this.useSyrup) {
            return this.dipSkewer(level, user, stack);
        }

        Ingredient carrier;
        if (this.recipeId.equals(StockpotRecipeSerializer.EMPTY_ID)) {
            carrier = StockpotRecipeSerializer.DEFAULT_CARRIER;
        } else {
            var recipe = this.getRecipeById(level, this.recipeId);
            if (recipe == null) {
                carrier = StockpotRecipeSerializer.DEFAULT_CARRIER;
            } else {
                carrier = recipe.map(
                        left -> left.value().carrier(),
                        right -> right.value().carrier()
                );
            }
        }

        // 兼容容器是否正确
        if (!carrier.isEmpty() && !carrier.test(stack)) {
            Component carrierName = carrier.getItems()[0].getHoverName();
            this.sendActionBarMessage(user, "tip.kaleidoscope_cookery.pot.need_carrier", carrierName);
            return false;
        }
        if (!carrier.isEmpty()) {
            stack.consume(1, user);
        }

        ItemStack resultCopy = this.result.copyWithCount(1);
        ItemUtils.getItemToLivingEntity(user, resultCopy);
        this.finishServing();
        return true;
    }

    public Ingredient getCarrier(Level level) {
        if (this.recipeId == null || this.recipeId.equals(StockpotRecipeSerializer.EMPTY_ID)) {
            return StockpotRecipeSerializer.DEFAULT_CARRIER;
        }
        var recipe = this.getRecipeById(level, this.recipeId);
        return recipe == null ? StockpotRecipeSerializer.DEFAULT_CARRIER
                : recipe.map(left -> left.value().carrier(), right -> right.value().carrier());
    }

    public ItemStack takeOutProductByDispenser(Level level, ItemStack carrierStack) {
        if (this.hasLid() || this.status != FINISHED || this.result.isEmpty() || this.takeoutCount <= 0) {
            return ItemStack.EMPTY;
        }
        if (this.getSyrupUses() > 0) {
            ItemStack candiedSkewer = this.getSyrupResult(level, carrierStack);
            if (candiedSkewer.isEmpty()) {
                return ItemStack.EMPTY;
            }
            carrierStack.shrink(1);
            level.playSound(null, this.worldPosition, SoundEvents.HONEY_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 1.0F);
            this.finishServing();
            return candiedSkewer;
        }
        Ingredient carrier = this.getCarrier(level);
        if (carrier.isEmpty() || !carrier.test(carrierStack)) {
            return ItemStack.EMPTY;
        }
        carrierStack.shrink(1);
        ItemStack resultCopy = this.result.copyWithCount(1);
        this.finishServing();
        return resultCopy;
    }

    private ItemStack getSyrupResult(Level level, ItemStack carrier) {
        for (RecipeHolder<StockpotRecipe> holder : level.getRecipeManager().getAllRecipesFor(ModRecipes.STOCKPOT_RECIPE)) {
            StockpotRecipe recipe = holder.value();
            if (recipe.syrup() && recipe.soupBase().equals(this.soupBaseId) && recipe.carrier().test(carrier)) {
                return recipe.result().copyWithCount(1);
            }
        }
        return ItemStack.EMPTY;
    }

    private boolean dipSkewer(Level level, LivingEntity user, ItemStack stack) {
        if (!stack.isEmpty()) {
            ItemStack candiedSkewer = this.getSyrupResult(level, stack);
            if (!candiedSkewer.isEmpty()) {
                stack.consume(1, user);
                ItemUtils.getItemToLivingEntity(user, candiedSkewer);
                level.playSound(null, this.worldPosition, SoundEvents.HONEY_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 1.0F);
                this.finishServing();
                return true;
            }
        }
        this.sendActionBarMessage(user, "tip.kaleidoscope_cookery.stockpot.need_fruit_skewer");
        return false;
    }

    private void finishServing() {
        if (--this.takeoutCount <= 0) {
            this.status = PUT_SOUP_BASE;
            this.inputs.clear();
            this.recipeId = StockpotRecipeSerializer.EMPTY_ID;
            this.soupBaseId = ModSoupBases.WATER;
            this.soupBaseItem = ItemStack.EMPTY;
            this.result = ItemStack.EMPTY;
            this.currentTick = -1;
            this.takeoutCount = 0;
            this.useSyrup = false;
            this.visuals = null;
            this.renderEntity = null;
        }
        this.refresh();
    }

    private void sendActionBarMessage(LivingEntity user, String key, Object... args) {
        if (user instanceof ServerPlayer serverPlayer) {
            MutableComponent message = Component.translatable(key, args);
            serverPlayer.connection.send(new ClientboundSetActionBarTextPacket(message));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(INPUTS, ContainerHelper.saveAllItems(new CompoundTag(), this.inputs, registries));
        tag.put(SOUP_BASE_ITEM, soupBaseItem.saveOptional(registries));
        tag.putString(RECIPE_ID, this.recipeId.toString());
        tag.putString(SOUP_BASE_ID, this.soupBaseId.toString());
        tag.put(RESULT, this.result.saveOptional(registries));
        tag.putInt(STATUS, this.status);
        tag.putInt(CURRENT_TICK, this.currentTick);
        tag.putInt(TAKEOUT_COUNT, this.takeoutCount);
        tag.putInt(SYRUP_USES, this.getSyrupUses());
        tag.put(LID_ITEM, this.lidItem.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.soupBaseItem = ItemStack.EMPTY;
        if (tag.contains(INPUTS)) {
            this.inputs = NonNullList.withSize(StockpotRecipe.RECIPES_SIZE, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(tag.getCompound(INPUTS), this.inputs, registries);
        }
        if (tag.contains(RECIPE_ID)) {
            this.recipeId = ResourceLocation.tryParse(tag.getString(RECIPE_ID));
            if (this.level != null && this.recipeId != null) {
                var recipe = this.getRecipeById(this.level, this.recipeId);
                if (recipe != null) {
                    recipe.ifLeft(r -> this.visuals = r.value().visuals())
                            .ifRight(r -> this.visuals = r.value().visuals());
                }
            }
        }
        if (tag.contains(SOUP_BASE_ID)) {
            this.soupBaseId = ResourceLocation.tryParse(tag.getString(SOUP_BASE_ID));
            if (ModFluids.VANILLA_MILK_ID.equals(this.soupBaseId)) {
                this.soupBaseId = ModFluids.MILK_ID;
            }
        }
        if (tag.contains(SOUP_BASE_ITEM)) {
            this.soupBaseItem = ItemStack.parseOptional(registries, tag.getCompound(SOUP_BASE_ITEM));
        }
        if (tag.contains(RESULT)) {
            this.result = ItemStack.parseOptional(registries, tag.getCompound(RESULT));
        }
        this.status = tag.getInt(STATUS);
        this.currentTick = tag.getInt(CURRENT_TICK);
        this.takeoutCount = tag.getInt(TAKEOUT_COUNT);
        this.useSyrup = tag.getInt(SYRUP_USES) > 0;
        if (tag.contains(LID_ITEM)) {
            this.lidItem = ItemStack.parseOptional(registries, tag.getCompound(LID_ITEM));
        }
    }

    public boolean isEmpty() {
        for (ItemStack stack : this.inputs) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public boolean liquidMerged() {
        for (ItemStack stack : this.inputs.stream().filter(s -> !s.is(TagMod.SPECIAL)).toList()) {
            if (!ItemUtils.getContainerItem(stack).getDefaultInstance().isEmpty())
                return true;
        }
        return false;
    }

    public NonNullList<ItemStack> getInputs() {
        return inputs;
    }

    public int countIngredients() {
        int count = 0;
        for (ItemStack input : this.inputs) {
            if (!input.isEmpty()) {
                count++;
            }
        }
        return Math.min(count, MAX_TAKEOUT_COUNT);
    }

    @Override
    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public int getTakeoutCount() {
        return takeoutCount;
    }

    public int getSyrupUses() {
        return this.useSyrup ? this.takeoutCount : 0;
    }

    public ItemStack getResult() {
        return result;
    }

    public ItemStack getSoupBaseItem() {
        return soupBaseItem;
    }

    public ResourceLocation getSoupBaseId() {
        return soupBaseId;
    }

    @Nullable
    public ISoupBase getSoupBase() {
        return SoupBaseManager.getSoupBase(this.soupBaseId);
    }

    public boolean extractLidFromDispenser(ServerLevel level, DispenserBlockEntity dispenser) {
        BlockState state = level.getBlockState(this.worldPosition);
        if (!dispenser.isEmpty() || !state.hasProperty(StockpotBlock.HAS_LID)
                || !state.getValue(StockpotBlock.HAS_LID) || this.lidItem.isEmpty()) {
            return false;
        }
        dispenser.setItem(0, this.lidItem.copy());
        this.lidItem = ItemStack.EMPTY;
        level.setBlockAndUpdate(this.worldPosition, state.setValue(StockpotBlock.HAS_LID, false));
        this.refresh();
        level.playSound(null, this.worldPosition, SoundEvents.LANTERN_BREAK, SoundSource.BLOCKS, 0.5F, 0.5F);
        return true;
    }

    public boolean putLidFromDispenser(ServerLevel level, ItemStack stack) {
        BlockState state = level.getBlockState(this.worldPosition);
        if (!stack.is(ModItems.STOCKPOT_LID) || !state.hasProperty(StockpotBlock.HAS_LID)
                || state.getValue(StockpotBlock.HAS_LID) || !this.lidItem.isEmpty()) {
            return false;
        }
        this.lidItem = stack.copyWithCount(1);
        level.setBlockAndUpdate(this.worldPosition, state.setValue(StockpotBlock.HAS_LID, true));
        this.refresh();
        level.playSound(null, this.worldPosition, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 0.5F, 0.5F);
        return true;
    }

    public ItemStack getLidItem() {
        return lidItem;
    }

    public void setLidItem(ItemStack lidItem) {
        this.lidItem = lidItem;
    }
}
