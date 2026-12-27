package com.github.ysbbbbbb.kaleidoscopecookery.event;

import com.github.ysbbbbbb.kaleidoscopecookery.compat.trinkets.aglets.StrawHatTrinketsLootCondition;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.trinkets.init.TrinketsCompatServer;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import com.github.ysbbbbbb.kaleidoscopecookery.init.tag.TagMod;
import com.github.ysbbbbbb.kaleidoscopecookery.loot.AdvanceBlockMatchTool;
import com.github.ysbbbbbb.kaleidoscopecookery.loot.AdvanceEntityMatchTool;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolSingletonContainer;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.EnchantedCountIncreaseFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

public class ExtraLootTableDrop {
    private static final Identifier HOGLIN = Identifier.fromNamespaceAndPath("minecraft", "entities/hoglin");
    private static final Identifier PIG = Identifier.fromNamespaceAndPath("minecraft", "entities/pig");
    private static final Identifier PIGLIN = Identifier.fromNamespaceAndPath("minecraft", "entities/piglin");
    private static final Identifier PIGLIN_BRUTE = Identifier.fromNamespaceAndPath("minecraft", "entities/piglin_brute");
    private static final Identifier ZOGLIN = Identifier.fromNamespaceAndPath("minecraft", "entities/zoglin");
    private static final Identifier ZOMBIFIED_PIGLIN = Identifier.fromNamespaceAndPath("minecraft", "entities/zombified_piglin");
    private static final Identifier GRASS = Identifier.fromNamespaceAndPath("minecraft", "blocks/short_grass");

    public static void register() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, wrapperLookup) -> {
            Identifier id = key.identifier();
            if (id.equals(PIG) || id.equals(ZOMBIFIED_PIGLIN)) {
                addOilDrop(tableBuilder, 1, wrapperLookup);
            } else if (id.equals(HOGLIN) || id.equals(ZOGLIN) || id.equals(PIGLIN) || id.equals(PIGLIN_BRUTE)) {
                addOilDrop(tableBuilder, 2, wrapperLookup);
            } else if (id.equals(GRASS)) {
                addSeedDrop(tableBuilder, wrapperLookup);
            }
        });
    }

    private static void addOilDrop(LootTable.Builder tableBuilder, int rolls, HolderLookup.Provider registries) {
        // 厨具刀杀猪掉油
        HolderLookup<Item> holderLookup = registries.lookupOrThrow(Registries.ITEM);
        ItemPredicate hasKnife = ItemPredicate.Builder.item().of(holderLookup, TagMod.KITCHEN_KNIFE).build();
        LootItemCondition.Builder toolMatches = AdvanceEntityMatchTool.toolMatches(EquipmentSlot.MAINHAND, hasKnife);
        var count = SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 2.0F));
        var looting = EnchantedCountIncreaseFunction.lootingMultiplier(registries, UniformGenerator.between(0.0F, 1.0F));
        var oil = LootItem.lootTableItem(ModItems.OIL).apply(count).apply(looting);

        tableBuilder.withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(rolls))
                .add(oil).when(toolMatches));
    }

    private static void addSeedDrop(LootTable.Builder tableBuilder, HolderLookup.Provider registries) {
        ItemPredicate hasHat = ItemPredicate.Builder.item().of(registries.lookupOrThrow(Registries.ITEM), TagMod.STRAW_HAT).build();
        LootItemCondition.Builder hatMatches = AdvanceBlockMatchTool.toolMatches(EquipmentSlot.HEAD, hasHat);
        // 头部和饰品槽共用一次抽取，同时佩戴也只触发一个种子池。
        if (TrinketsCompatServer.IS_LOADED) {
            hatMatches = hatMatches.or(StrawHatTrinketsLootCondition.toolMatches(hasHat));
        }

        var fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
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
