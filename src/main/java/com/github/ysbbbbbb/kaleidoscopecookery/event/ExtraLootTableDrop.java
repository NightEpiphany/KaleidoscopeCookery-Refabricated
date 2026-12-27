package com.github.ysbbbbbb.kaleidoscopecookery.event;

import com.github.ysbbbbbb.kaleidoscopecookery.compat.trinkets.aglets.StrawHatTrinketsLootCondition;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.trinkets.init.TrinketsCompatServer;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.loot.AdvanceBlockMatchTool;
import com.github.ysbbbbbb.kaleidoscopecookery.loot.AdvanceEntityMatchTool;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.fabricmc.fabric.api.loot.v2.LootTableSource;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootDataManager;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.LootingEnchantFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

public class ExtraLootTableDrop implements LootTableEvents.Modify {
    private static final ResourceLocation HOGLIN = new ResourceLocation("minecraft", "entities/hoglin");
    private static final ResourceLocation PIG = new ResourceLocation("minecraft", "entities/pig");
    private static final ResourceLocation PIGLIN = new ResourceLocation("minecraft", "entities/piglin");
    private static final ResourceLocation PIGLIN_BRUTE = new ResourceLocation("minecraft", "entities/piglin_brute");
    private static final ResourceLocation ZOGLIN = new ResourceLocation("minecraft", "entities/zoglin");
    private static final ResourceLocation ZOMBIFIED_PIGLIN = new ResourceLocation("minecraft", "entities/zombified_piglin");
    private static final ResourceLocation GRASS = new ResourceLocation("minecraft", "blocks/grass");

    public static void register() {
        LootTableEvents.MODIFY.register(new ExtraLootTableDrop());
    }

    @Override
    public void modifyLootTable(ResourceManager resourceManager, LootDataManager lootManager,
                                ResourceLocation id, LootTable.Builder tableBuilder,
                                LootTableSource source) {
        if (id.equals(PIG) || id.equals(ZOMBIFIED_PIGLIN)) {
            addOilDrop(tableBuilder, 1);
        } else if (id.equals(HOGLIN) || id.equals(ZOGLIN) || id.equals(PIGLIN) || id.equals(PIGLIN_BRUTE)) {
            addOilDrop(tableBuilder, 2);
        } else if (id.equals(GRASS)) {
            addSeedDrop(tableBuilder);
        }
    }

    private void addOilDrop(LootTable.Builder tableBuilder, int rolls) {
        // 厨具刀杀猪掉油
        ItemPredicate hasKnife = ItemPredicate.Builder.item().of(TagMod.KITCHEN_KNIFE).build();
        LootItemCondition.Builder toolMatches = AdvanceEntityMatchTool.toolMatches(EquipmentSlot.MAINHAND, hasKnife);
        var count = SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F));
        var looting = LootingEnchantFunction.lootingMultiplier(UniformGenerator.between(0.0F, 1.0F));
        var oil = LootItem.lootTableItem(ModItems.OIL).apply(count).apply(looting);

        tableBuilder.withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(rolls))
                .add(oil).when(toolMatches));
    }

    private void addSeedDrop(LootTable.Builder tableBuilder) {
        ItemPredicate hasHat = ItemPredicate.Builder.item().of(TagMod.STRAW_HAT).build();
        LootItemCondition.Builder hatMatches = AdvanceBlockMatchTool.toolMatches(EquipmentSlot.HEAD, hasHat);
        // 头部和饰品槽共用一次抽取，同时佩戴也只触发一个种子池。
        if (TrinketsCompatServer.IS_LOADED) {
            hatMatches = hatMatches.or(StrawHatTrinketsLootCondition.toolMatches(hasHat));
        }

        var fortune = Enchantments.BLOCK_FORTUNE;
        tableBuilder.withPool(LootPool.lootPool()
                .when(hatMatches)
                .setRolls(ConstantValue.exactly(1))
                .add(seed(ModItems.TOMATO_SEED, 0.125F))
                .add(seed(ModItems.CHILI_SEED, 0.125F))
                .add(seed(ModItems.LETTUCE_SEED, 0.125F))
                .add(seed(ModItems.WILD_RICE_SEED, 0.125F))
                .add(seed(ModItems.TEA_SEED, 0.125F))
                .add(seed(Items.BEETROOT_SEEDS, 0.02F))
                .add(seed(Items.PUMPKIN_SEEDS, 0.02F))
                .add(seed(Items.MELON_SEEDS, 0.02F))
                .apply(ApplyBonusCount.addUniformBonusCount(fortune, 2)));
    }

    private static LootPoolSingletonContainer.Builder<?> seed(ItemLike item, float chance) {
        return LootItem.lootTableItem(item).when(LootItemRandomChanceCondition.randomChance(chance));
    }
}
