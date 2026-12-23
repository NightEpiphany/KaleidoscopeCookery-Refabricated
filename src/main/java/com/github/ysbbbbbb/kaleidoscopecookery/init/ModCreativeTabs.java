package com.github.ysbbbbbb.kaleidoscopecookery.init;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.patchouli.PatchouliCompat;
import com.github.ysbbbbbb.kaleidoscopecookery.init.registry.FoodBiteRegistry;
import com.github.ysbbbbbb.kaleidoscopecookery.init.registry.PlateRegistry;
import com.github.ysbbbbbb.kaleidoscopecookery.init.registry.TeacupRegistry;
import com.github.ysbbbbbb.kaleidoscopecookery.item.OilPotItem;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;

public final class ModCreativeTabs {
    private static final Identifier MAIN_ICON_ID = Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "iron_kitchen_knife");
    private static final Identifier FOOD_ICON_ID = Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "red_chili");

    private static final ResourceKey<CreativeModeTab> COOKERY_MAIN_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
            Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "cookery_main"));
    private static final ResourceKey<CreativeModeTab> COOKERY_FOOD_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB,
            Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, "cookery_food"));

    public static void registerTabs() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, COOKERY_MAIN_TAB, FabricCreativeModeTab.builder()
                .title(Component.translatable("item_group.kaleidoscope_cookery.cookery_main.name"))
                .icon(() -> BuiltInRegistries.ITEM.getValue(MAIN_ICON_ID).getDefaultInstance())
                .displayItems((_, output) -> {
                    if (FabricLoader.getInstance().isModLoaded(PatchouliCompat.ID)) {
                        PatchouliCompat.addBookToCreativeTab(output);
                    }
                    // 厨具与杂项
                    output.accept(ModItems.STOVE);
                    output.accept(ModItems.KITCHEN_SHELF);
                    output.accept(ModItems.SHAWARMA_SPIT);
                    output.accept(ModItems.STRAW_BLOCK);
                    output.accept(ModItems.OIL_BLOCK);
                    output.accept(ModItems.POT);
                    output.accept(ModItems.STOCKPOT);
                    output.accept(ModItems.STOCKPOT_LID);
                    output.accept(ModItems.CHOPPING_BOARD);
                    output.accept(ModItems.BAMBOO_TRAY);
                    output.accept(ModItems.MILLSTONE);
                    output.accept(ModItems.STEAMER);
                    output.accept(ModItems.TEAPOT);
                    output.accept(ModItems.TRASH_CAN);
                    output.accept(ModItems.KITCHENWARE_RACKS);
                    output.accept(ModItems.FRUIT_BASKET);
                    output.accept(ModItems.SCARECROW);
                    output.accept(ModItems.ENAMEL_BASIN);
                    output.accept(ModItems.OIL_POT);
                    output.accept(OilPotItem.getFullOilPot());
                    output.accept(ModItems.OIL);
                    output.accept(ModItems.RECIPE_ITEM);
                    output.accept(ModItems.RECIPE_BINDER);
                    output.accept(ModItems.TRANSMUTATION_LUNCH_BAG);
                    output.accept(ModItems.TEA_BANNER);
                    // 原材料
                    output.accept(ModItems.FLOUR);
                    output.accept(ModItems.RAW_DOUGH);
                    output.accept(ModItems.RAW_NOODLES);
                    output.accept(ModItems.STUFFED_DOUGH_FOOD);
                    output.accept(ModItems.RAW_ZONGZI);
                    output.accept(ModItems.RAW_BAMBOO_TUBE_RICE);
                    output.accept(ModItems.CHILI_RISTRA);
                    output.accept(ModItems.STRUNG_MUSHROOMS);
                    output.accept(ModItems.RICE_SEED);
                    output.accept(ModItems.WILD_RICE_SEED);
                    output.accept(ModItems.TOMATO_SEED);
                    output.accept(ModItems.CHILI_SEED);
                    output.accept(ModItems.LETTUCE_SEED);
                    output.accept(ModItems.TEA_SEED);
                    // 工具
                    output.accept(ModItems.KITCHEN_SHOVEL);
                    output.accept(ModItems.COPPER_KITCHEN_KNIFE);
                    output.accept(ModItems.GOLD_KITCHEN_KNIFE);
                    output.accept(ModItems.IRON_KITCHEN_KNIFE);
                    output.accept(ModItems.DIAMOND_KITCHEN_KNIFE);
                    output.accept(ModItems.NETHERITE_KITCHEN_KNIFE);
                    output.accept(ModItems.SICKLE);
                    // 服装
                    output.accept(ModItems.STRAW_HAT.get());
                    output.accept(ModItems.STRAW_HAT_FLOWER.get());
                    output.accept(ModItems.FARMER_CHEST_PLATE);
                    output.accept(ModItems.FARMER_LEGGINGS);
                    output.accept(ModItems.FARMER_BOOTS);
                    // 凳子
                    output.accept(ModItems.COOK_STOOL_OAK);
                    output.accept(ModItems.COOK_STOOL_PALE_OAK);
                    output.accept(ModItems.COOK_STOOL_SPRUCE);
                    output.accept(ModItems.COOK_STOOL_ACACIA);
                    output.accept(ModItems.COOK_STOOL_BAMBOO);
                    output.accept(ModItems.COOK_STOOL_BIRCH);
                    output.accept(ModItems.COOK_STOOL_POPLAR);
                    output.accept(ModItems.COOK_STOOL_CHERRY);
                    output.accept(ModItems.COOK_STOOL_CRIMSON);
                    output.accept(ModItems.COOK_STOOL_DARK_OAK);
                    output.accept(ModItems.COOK_STOOL_JUNGLE);
                    output.accept(ModItems.COOK_STOOL_MANGROVE);
                    output.accept(ModItems.COOK_STOOL_WARPED);
                    output.accept(ModItems.COOK_STOOL_ICE);
                    // 椅子
                    output.accept(ModItems.CHAIR_OAK);
                    output.accept(ModItems.CHAIR_PALE_OAK);
                    output.accept(ModItems.CHAIR_SPRUCE);
                    output.accept(ModItems.CHAIR_ACACIA);
                    output.accept(ModItems.CHAIR_BAMBOO);
                    output.accept(ModItems.CHAIR_BIRCH);
                    output.accept(ModItems.CHAIR_POPLAR);
                    output.accept(ModItems.CHAIR_CHERRY);
                    output.accept(ModItems.CHAIR_CRIMSON);
                    output.accept(ModItems.CHAIR_DARK_OAK);
                    output.accept(ModItems.CHAIR_JUNGLE);
                    output.accept(ModItems.CHAIR_MANGROVE);
                    output.accept(ModItems.CHAIR_WARPED);
                    output.accept(ModItems.CHAIR_ICE);
                    // 桌子
                    output.accept(ModItems.TABLE_OAK);
                    output.accept(ModItems.TABLE_PALE_OAK);
                    output.accept(ModItems.TABLE_SPRUCE);
                    output.accept(ModItems.TABLE_ACACIA);
                    output.accept(ModItems.TABLE_BAMBOO);
                    output.accept(ModItems.TABLE_BIRCH);
                    output.accept(ModItems.TABLE_POPLAR);
                    output.accept(ModItems.TABLE_CHERRY);
                    output.accept(ModItems.TABLE_CRIMSON);
                    output.accept(ModItems.TABLE_DARK_OAK);
                    output.accept(ModItems.TABLE_JUNGLE);
                    output.accept(ModItems.TABLE_MANGROVE);
                    output.accept(ModItems.TABLE_WARPED);
                    output.accept(ModItems.TABLE_ICE);
                    output.accept(ModItems.LONG_BENCH);
                    output.accept(ModItems.EIGHT_IMMORTALS_TABLE);
                    output.accept(ModItems.RED_LANTERN);
                    output.accept(ModItems.RED_LANTERN_STRING);
                    output.accept(ModItems.STRAW_BED);
                }).build());

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, COOKERY_FOOD_TAB, FabricCreativeModeTab.builder()
                .title(Component.translatable("item_group.kaleidoscope_cookery.cookery_food.name"))
                .icon(() -> BuiltInRegistries.ITEM.getValue(FOOD_ICON_ID).getDefaultInstance())
                .displayItems((_, output) -> {
                    // 原材料
                    output.accept(ModItems.TOMATO);
                    output.accept(ModItems.RED_CHILI);
                    output.accept(ModItems.GREEN_CHILI);
                    output.accept(ModItems.LETTUCE);
                    output.accept(ModItems.RICE_PANICLE);
                    output.accept(ModItems.FRESH_TEA_LEAVES);
                    output.accept(ModItems.DRIED_TEA_LEAVES);
                    output.accept(ModItems.CATERPILLAR);
                    // 肉类
                    output.accept(ModItems.SASHIMI);
                    output.accept(ModItems.RAW_LAMB_CHOPS);
                    output.accept(ModItems.COOKED_LAMB_CHOPS);
                    output.accept(ModItems.RAW_COW_OFFAL);
                    output.accept(ModItems.COOKED_COW_OFFAL);
                    output.accept(ModItems.RAW_PORK_BELLY);
                    output.accept(ModItems.COOKED_PORK_BELLY);
                    output.accept(ModItems.RAW_DONKEY_MEAT);
                    output.accept(ModItems.COOKED_DONKEY_MEAT);
                    output.accept(ModItems.RAW_CUT_SMALL_MEATS);
                    output.accept(ModItems.COOKED_CUT_SMALL_MEATS);
                    output.accept(ModItems.RAW_MEATBALL);
                    output.accept(ModItems.COOKED_MEATBALL);
                    // 基础食物
                    output.accept(ModItems.DONKEY_BURGER);
                    output.accept(ModItems.MANTOU);
                    output.accept(ModItems.BAOZI);
                    output.accept(ModItems.SHENGJIAN_MANTOU);
                    output.accept(ModItems.SAMSA);
                    output.accept(ModItems.MEAT_PIE);
                    output.accept(ModItems.DUMPLING);
                    output.accept(ModItems.FRIED_EGG);
                    output.accept(ModItems.TEA_EGG);
                    output.accept(ModItems.STICKY_CANDY);
                    output.accept(ModItems.STICKY_RICE_CAKE);
                    output.accept(ModItems.BAMBOO_TUBE_RICE);
                    output.accept(ModItems.ZONGZI);
                    output.accept(ModItems.QINGTUAN);
                    output.accept(ModItems.GLOW_BERRY_SKEWER);
                    output.accept(ModItems.SWEET_BERRY_SKEWER);
                    output.accept(ModItems.CHORUS_FRUIT_SKEWER);
                    output.accept(ModItems.APPLE_SKEWER);
                    output.accept(ModItems.CATERPILLAR_SKEWER);
                    output.accept(ModItems.CANDIED_GLOW_BERRY_SKEWER);
                    output.accept(ModItems.CANDIED_SWEET_BERRY_SKEWER);
                    output.accept(ModItems.CANDIED_CHORUS_FRUIT_SKEWER);
                    output.accept(ModItems.CANDIED_APPLE_SKEWER);
                    output.accept(ModItems.CANDIED_CATERPILLAR_SKEWER);
                    // 小碗菜和盖饭
                    output.accept(ModItems.COOKED_RICE);
                    output.accept(ModItems.EGG_FRIED_RICE);
                    output.accept(ModItems.DELICIOUS_EGG_FRIED_RICE);
                    output.accept(ModItems.SCRAMBLE_EGG_WITH_TOMATOES);
                    output.accept(ModItems.SCRAMBLE_EGG_WITH_TOMATOES_RICE_BOWL);
                    output.accept(ModItems.STIR_FRIED_BEEF_OFFAL);
                    output.accept(ModItems.STIR_FRIED_BEEF_OFFAL_RICE_BOWL);
                    output.accept(ModItems.BRAISED_BEEF);
                    output.accept(ModItems.BRAISED_BEEF_RICE_BOWL);
                    output.accept(ModItems.STIR_FRIED_PORK_WITH_PEPPERS);
                    output.accept(ModItems.STIR_FRIED_PORK_WITH_PEPPERS_RICE_BOWL);
                    output.accept(ModItems.SWEET_AND_SOUR_PORK);
                    output.accept(ModItems.SWEET_AND_SOUR_PORK_RICE_BOWL);
                    output.accept(ModItems.COUNTRY_STYLE_MIXED_VEGETABLES);
                    output.accept(ModItems.FISH_FLAVORED_SHREDDED_PORK);
                    output.accept(ModItems.FISH_FLAVORED_SHREDDED_PORK_RICE_BOWL);
                    output.accept(ModItems.BRAISED_FISH_RICE_BOWL);
                    output.accept(ModItems.SPICY_CHICKEN_RICE_BOWL);
                    output.accept(ModItems.SUSPICIOUS_STIR_FRY_RICE_BOWL);
                    // 汤类
                    output.accept(ModItems.PORK_BONE_SOUP);
                    output.accept(ModItems.SEAFOOD_MISO_SOUP);
                    output.accept(ModItems.FEARSOME_THICK_SOUP);
                    output.accept(ModItems.LAMB_AND_RADISH_SOUP);
                    output.accept(ModItems.BRAISED_BEEF_WITH_POTATOES);
                    output.accept(ModItems.WILD_MUSHROOM_RABBIT_SOUP);
                    output.accept(ModItems.TOMATO_BEEF_BRISKET_SOUP);
                    output.accept(ModItems.PUFFERFISH_SOUP);
                    output.accept(ModItems.BORSCHT);
                    output.accept(ModItems.BEEF_MEATBALL_SOUP);
                    output.accept(ModItems.CHICKEN_AND_MUSHROOM_STEW);
                    output.accept(ModItems.DONKEY_SOUP);
                    output.accept(ModItems.LABA_CONGEE);
                    // 面条
                    output.accept(ModItems.BEEF_NOODLE);
                    output.accept(ModItems.HUI_NOODLE);
                    output.accept(ModItems.UDON_NOODLE);
                    output.accept(ModItems.HOT_DRY_NOODLES);
                    // 硬菜
                    FoodBiteRegistry.FOOD_DATA_MAP.keySet().forEach(foodName -> {
                        // 疙瘩汤之前加入厚切火腿片
                        if (foodName.equals(FoodBiteRegistry.DOUGH_DROP_SOUP)) {
                            output.accept(ModItems.COLD_CUT_HAM_SLICES);
                            output.accept(ModItems.HERCULES_HAM_BAT);
                        }
                        var foodItem = BuiltInRegistries.ITEM.getValue(foodName);
                        output.accept(foodItem);
                    });

                    // 盘装食物
                    PlateRegistry.PLATE_DATA_MAP.keySet().forEach(plateName -> {
                        var plateItem = BuiltInRegistries.ITEM.getValue(plateName);
                        output.accept(plateItem);
                    });

                    // 茶水
                    output.accept(ModItems.TIEGUANYIN_TEA_BAG);
                    output.accept(ModItems.BILUOCHUN_TEA_BAG);
                    output.accept(ModItems.OOLONG_TEA_BAG);
                    output.accept(ModItems.SAKURA_FUBUKI_TEA_BAG);
                    output.accept(ModItems.SNOWCAP_TEA_BAG);
                    output.accept(ModItems.BARLEY_TEA_BAG);
                    output.accept(ModItems.BUTTER_TEA_BAG);
                    output.accept(ModItems.CLAY_POT_MILK_TEA);
                    output.accept(ModItems.EMPTY_CUP);
                    TeacupRegistry.TEACUP_DATA_MAP.keySet().forEach(teacupName -> {
                        var teacupItem = BuiltInRegistries.ITEM.getValue(teacupName);
                        output.accept(teacupItem);
                    });
                }).build());
    }
}
