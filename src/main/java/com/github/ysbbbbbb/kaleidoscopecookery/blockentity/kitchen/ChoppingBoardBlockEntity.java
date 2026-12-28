package com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen;

import com.github.ysbbbbbb.kaleidoscopecookery.api.blockentity.IChoppingBoard;
import com.github.ysbbbbbb.kaleidoscopecookery.api.event.ChoppingBoardEvent;
import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.BaseBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.recipe.ChoppingBoardRecipe;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModBlocks;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModEnchantments;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModRecipes;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.util.ItemUtils;
import com.google.common.collect.Lists;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static net.minecraft.world.level.block.Block.popResource;

public class ChoppingBoardBlockEntity extends BaseBlockEntity implements IChoppingBoard {
    private static final String MODEL_ID = "ModelId";
    private static final String CURRENT_CUT_STACK = "CurrentCutStack";
    private static final String RESULT_ITEM = "ResultItem";
    private static final String MAX_CUT_COUNT = "MaxCutCount";
    private static final String CURRENT_CUT_COUNT = "CurrentCutCount";
    /**
     * 仅用于客户端渲染
     */
    public @Nullable ResourceLocation[] cacheModels = null;
    public @Nullable ResourceLocation previousModel = null;
    /**
     * 服务端客户端共通数据
     */
    private @Nullable ResourceLocation modelId = null;
    private int maxCutCount = 0;
    private int currentCutCount = 0;
    private ItemStack currentCutStack = ItemStack.EMPTY;
    private List<ItemStack> results = Lists.newArrayList();

    public ChoppingBoardBlockEntity(BlockPos pos, BlockState blockState) {
        super(ModBlocks.CHOPPING_BOARD_BE, pos, blockState);
    }

    @Override
    public boolean onPutItem(Level level, @Nullable LivingEntity user, ItemStack putOnItem) {
        if (!this.results.isEmpty()) {
            return false;
        }
        SimpleContainer container = new SimpleContainer(putOnItem);
        Optional<ChoppingBoardRecipe> recipeOptional = level.getRecipeManager()
                .getRecipeFor(ModRecipes.CHOPPING_BOARD_RECIPE, container, level);
        if (recipeOptional.isPresent()) {
            ChoppingBoardRecipe recipe = recipeOptional.get();
            this.modelId = recipe.getModelId();
            this.maxCutCount = recipe.getCutCount();
            this.currentCutCount = 0;
            this.currentCutStack = ItemUtils.separate(putOnItem, user, 1);
            this.results = recipe.getResults();
            this.refresh();
            level.playSound(null, this.worldPosition,
                    SoundEvents.WOOD_PLACE,
                    SoundSource.BLOCKS,
                    1, 1.2F);
            return true;
        }
        return false;
    }

    @Override
    public boolean onCutItem(Level level, @Nullable LivingEntity user, ItemStack cutterItem) {
        if (this.results.isEmpty()) {
            return false;
        }
        // 如果已经切完，执行取出逻辑
        if (this.currentCutCount >= this.maxCutCount) {
            for (ItemStack result : this.results) {
                popResource(level, worldPosition, result.copy());
            }
            this.resetBoardData();
            level.playSound(null, this.worldPosition,
                    SoundEvents.WOOD_PLACE,
                    SoundSource.BLOCKS,
                    1, 2 + level.random.nextFloat() * 0.2f);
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

            Enchantment quickKnife = ModEnchantments.QUICK_KNIFE;
            int enchantmentLevel = EnchantmentHelper.getItemEnchantmentLevel(quickKnife, cutterItem);
            enchantmentLevel = Mth.clamp(enchantmentLevel, 0, quickKnife.getMaxLevel());
            this.currentCutCount = Math.min(this.maxCutCount, this.currentCutCount + (1 << enchantmentLevel));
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
                player.getInventory().placeItemBackInInventory(this.currentCutStack);
            } else {
                popResource(level, this.worldPosition, this.currentCutStack);
            }
            this.resetBoardData();
            level.playSound(null, this.worldPosition,
                    SoundEvents.ITEM_FRAME_REMOVE_ITEM,
                    SoundSource.BLOCKS,
                    1, 1.2f + level.random.nextFloat() * 0.2f);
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
            serverLevel.playSound(null, this.worldPosition,
                    SoundEvents.WOOD_PLACE,
                    SoundSource.BLOCKS,
                    1, 1.5f + level.random.nextFloat() * 0.4f);
        }
    }

    @Override
    public boolean hasItemOnBoard() {
        return !this.currentCutStack.isEmpty();
    }

    private void resetBoardData() {
        this.modelId = null;
        this.results = Lists.newArrayList();
        this.currentCutStack = ItemStack.EMPTY;
        this.currentCutCount = 0;
        this.maxCutCount = 0;
        if (this.level instanceof ServerLevel) {
            ChoppingBoardEvent.Reset event = new ChoppingBoardEvent.Reset(this);
            event.post();
        }
        this.refresh();
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);

        if (this.modelId != null) {
            tag.putString(MODEL_ID, this.modelId.toString());
        }

        tag.putInt(MAX_CUT_COUNT, this.maxCutCount);
        tag.putInt(CURRENT_CUT_COUNT, this.currentCutCount);
        tag.put(CURRENT_CUT_STACK, this.currentCutStack.save(new CompoundTag()));

        ListTag resultTag = new ListTag();
        for (ItemStack result : this.results) {
            resultTag.add(result.save(new CompoundTag()));
        }
        tag.put(RESULT_ITEM, resultTag);
    }

    @Override
    public void load(@NotNull CompoundTag tag) {

        super.load(tag);

        if (tag.contains(MODEL_ID)) {
            this.modelId = new ResourceLocation(tag.getString(MODEL_ID));
        } else {
            this.modelId = null;
        }

        this.maxCutCount = tag.getInt(MAX_CUT_COUNT);
        this.currentCutCount = tag.getInt(CURRENT_CUT_COUNT);

        if (tag.contains(CURRENT_CUT_STACK)) {
            this.currentCutStack = ItemStack.of(tag.getCompound(CURRENT_CUT_STACK));
        }

        if (tag.contains(RESULT_ITEM, Tag.TAG_LIST)) {
            ListTag resultTag = tag.getList(RESULT_ITEM, Tag.TAG_COMPOUND);
            this.results = IntStream.range(0, resultTag.size())
                    .mapToObj(index -> ItemStack.of(resultTag.getCompound(index)))
                    .toList();
        } else if (tag.contains(RESULT_ITEM, Tag.TAG_COMPOUND)) {
            this.results = Lists.newArrayList(ItemStack.of(tag.getCompound(RESULT_ITEM)));
        }
    }

    @Nullable
    public ResourceLocation getModelId() {
        return modelId;
    }

    public int getMaxCutCount() {
        return maxCutCount;
    }

    public int getCurrentCutCount() {
        return currentCutCount;
    }

    public ItemStack getCurrentCutStack() {
        return currentCutStack;
    }
}
