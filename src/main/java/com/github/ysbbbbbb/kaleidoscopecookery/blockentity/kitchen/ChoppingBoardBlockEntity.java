package com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen;

import com.github.ysbbbbbb.kaleidoscopecookery.api.annotations.ServerThreadSafe;
import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IChoppingBoard;
import com.github.ysbbbbbb.kaleidoscopecookery.api.event.ChoppingBoardEvent;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.ChoppingBoardRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModEnchantments;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import net.minecraft.CrashReportCategory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Optional;

public class ChoppingBoardBlockEntity extends BaseBlockEntity implements IChoppingBoard {
    private static final String MODEL_ID = "ModelId";
    private static final String CURRENT_CUT_STACK = "CurrentCutStack";
    private static final String RESULT_ITEM = "ResultItem";
    private static final String MAX_CUT_COUNT = "MaxCutCount";
    private static final String CURRENT_CUT_COUNT = "CurrentCutCount";
    /**
     * 仅用于客户端渲染
     */
    public @Nullable Identifier[] cacheModels = null;
    public @Nullable Identifier previousModel = null;
    /**
     * 服务端客户端共通数据
     */
    private @Nullable Identifier modelId = null;
    private int maxCutCount = 0;
    private int currentCutCount = 0;
    private ItemStack currentCutStack = ItemStack.EMPTY;
    private List<ItemStack> results = List.of();
    private static final Codec<List<ItemStack>> SAVED_RESULTS_CODEC = Codec.either(ItemStack.OPTIONAL_CODEC, ItemStack.CODEC.listOf()).xmap(
            either -> either.map(stack -> stack.isEmpty() ? List.of() : List.of(stack), List::copyOf), Either::right);

    public ChoppingBoardBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlocks.CHOPPING_BOARD_BE, pos, blockState);
    }

    public static void popResource(Level level, BlockPos pos, ItemStack stack) {
        if (!level.isClientSide() && !stack.isEmpty()) {
            ItemEntity entity = new ItemEntity(level,
                    pos.getX() + 0.5,
                    pos.getY() + 0.25,
                    pos.getZ() + 0.5,
                    stack, 0, 0, 0);
            entity.setDefaultPickUpDelay();
            level.addFreshEntity(entity);
        }
    }

    @Override
    public boolean onPutItem(Level level, @Nullable LivingEntity user, ItemStack putOnItem) {
        if (!this.currentCutStack.isEmpty()) {
            return false;
        }
        SingleRecipeInput container = new SingleRecipeInput(putOnItem);
        if (level.isClientSide()) {
            // 客户端只预测交互结果，物品和方块实体数据由服务端修改。
            return level.recipeAccess().getSynchronizedRecipes()
                    .getFirstMatch(ModRecipes.CHOPPING_BOARD_RECIPE, container, level).isPresent();
        }
        if (level instanceof ServerLevel serverLevel) {
            Optional<RecipeHolder<ChoppingBoardRecipe>> recipeOptional = serverLevel.recipeAccess()
                    .getRecipeFor(ModRecipes.CHOPPING_BOARD_RECIPE, container, level);
            if (recipeOptional.isPresent()) {
                ChoppingBoardRecipe recipe = recipeOptional.get().value();
                this.modelId = recipe.getModelId();
                this.maxCutCount = recipe.getCutCount();
                this.currentCutCount = 0;
                this.currentCutStack = ItemUtils.separate(putOnItem, user, 1);
                this.results = recipe.getResults().stream().map(ItemStackTemplate::create).toList();
                this.refresh();
                SoundEvents.WOOD.placeSound().ifPresent(sound -> level.playSound(null, this.worldPosition,
                        sound,
                        SoundSource.BLOCKS,
                        1, 1.2F));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean onCutItem(Level level, @Nullable LivingEntity user, ItemStack cutterItem) {
        if (this.currentCutStack.isEmpty()) {
            return false;
        }
        // 如果已经切完，执行取出逻辑
        if (this.currentCutCount >= this.maxCutCount) {
            for (ItemStack result : this.results) {
                popResource(level, worldPosition, result.copy());
            }
            this.resetBoardData();
            SoundEvents.WOOD.placeSound().ifPresent(sound -> level.playSound(null, this.worldPosition,
                    sound,
                    SoundSource.BLOCKS,
                    1, 2 + level.getRandom().nextFloat() * 0.2f));
            return true;
        } else if (cutterItem.is(TagMod.KITCHEN_KNIFE)) {
            // 客户端只预测交互，进度和效果由服务端在确认未取消后更新。
            if (!(level instanceof ServerLevel)) {
                return true;
            }
            ChoppingBoardEvent.Pre pre = new ChoppingBoardEvent.Pre(this, user, cutterItem);
            pre.post();
            if (pre.isCanceled()) {
                return false;
            }

            int enchantmentLevel = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                    .get(ModEnchantments.QUICK_KNIFE)
                    .map(enchantment -> EnchantmentHelper.getItemEnchantmentLevel(enchantment, cutterItem)).orElse(0);
            this.currentCutCount = (int) Math.min(this.maxCutCount,
                    (long) this.currentCutCount + (1L << Math.clamp(enchantmentLevel, 0, 2)));
            this.playParticlesSound();
            ChoppingBoardEvent.Modify event = new ChoppingBoardEvent.Modify(this, cutterItem, this.results, this.modelId);
            event.post();
            this.results = event.getResults();
            this.modelId = event.getModelId();
            this.refresh();
            new ChoppingBoardEvent.Post(this, user, cutterItem, this.results).post();
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean onTakeOut(Level level, LivingEntity user) {
        if (this.currentCutCount == 0 && !this.currentCutStack.isEmpty()) {
            if (user instanceof Player player) {
                ItemUtils.giveItemToPlayer(player, this.currentCutStack);
            } else {
                popResource(level, this.worldPosition, this.currentCutStack);
            }
            this.resetBoardData();
            level.playSound(null, this.worldPosition,
                    SoundEvents.ITEM_FRAME_REMOVE_ITEM,
                    SoundSource.BLOCKS,
                    1, 1.2f + level.getRandom().nextFloat() * 0.2f);
            return true;
        }
        return false;
    }

    @Override
    public void playParticlesSound() {
        if (this.level instanceof ServerLevel serverLevel) {
            RandomSource random = serverLevel.getRandom();
            serverLevel.sendParticles(ParticleTypes.CRIT,
                    this.worldPosition.getX() + 0.25 + random.nextDouble() / 2,
                    this.worldPosition.getY() + 0.25,
                    this.worldPosition.getZ() + 0.25 + random.nextDouble() / 2,
                    2, 0, 0, 0, 0.1);
            SoundEvents.WOOD.placeSound().ifPresent(sound -> serverLevel.playSound(null, this.worldPosition,
                    sound,
                    SoundSource.BLOCKS,
                    1, 1.5f + level.getRandom().nextFloat() * 0.4f));
        }
    }

    @Override
    public boolean hasItemOnBoard() {
        return !this.currentCutStack.isEmpty();
    }

    private void resetBoardData() {
        this.modelId = null;
        this.results = List.of();
        this.currentCutStack = ItemStack.EMPTY;
        this.currentCutCount = 0;
        this.maxCutCount = 0;
        if (this.level instanceof ServerLevel) {
            new ChoppingBoardEvent.Reset(this).post();
        }
        this.refresh();
    }

    @ServerThreadSafe
    @Override
    protected void saveAdditional(@NonNull ValueOutput valueOutput) {
        super.saveAdditional(valueOutput);
        if (this.modelId != null) {
            valueOutput.putString(MODEL_ID, this.modelId.toString());
        }
        valueOutput.putInt(MAX_CUT_COUNT, this.maxCutCount);
        valueOutput.putInt(CURRENT_CUT_COUNT, this.currentCutCount);
        if (!this.currentCutStack.isEmpty())
            valueOutput.storeNullable(CURRENT_CUT_STACK, ItemStack.CODEC, this.currentCutStack);
        valueOutput.store(RESULT_ITEM, SAVED_RESULTS_CODEC, this.results);
    }

    @ServerThreadSafe
    @Override
    protected void loadAdditional(@NonNull ValueInput valueInput) {
        super.loadAdditional(valueInput);
        this.modelId = valueInput.read(MODEL_ID, Identifier.CODEC).orElse(null);
        this.maxCutCount = valueInput.getIntOr(MAX_CUT_COUNT, 0);
        this.currentCutCount = valueInput.getIntOr(CURRENT_CUT_COUNT, 0);
        this.currentCutStack = valueInput.read(CURRENT_CUT_STACK, ItemStack.CODEC).orElse(ItemStack.EMPTY);
        this.results = valueInput.read(RESULT_ITEM, SAVED_RESULTS_CODEC).orElse(List.of());
    }

    @Nullable
    public Identifier getModelId() {
        return modelId;
    }

    public int getMaxCutCount() {
        return maxCutCount;
    }

    @Override
    public void fillCrashReportCategory(@NonNull CrashReportCategory category) {
        super.fillCrashReportCategory(category);
        category.setDetail("Cookery cutting progress", () -> currentCutCount + "/" + maxCutCount);
        category.setDetail("Cookery cutting input", () -> currentCutStack.toString());
        category.setDetail("Cookery cutting outputs", () -> results.toString());
    }

    public int getCurrentCutCount() {
        return currentCutCount;
    }

    public ItemStack getCurrentCutStack() {
        return currentCutStack;
    }
}
