package com.github.ysbbbbbb.kaleidoscopecookery.compat.trinkets.init;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.trinkets.aglets.StrawHatTrinketItem;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.trinkets.aglets.StrawHatTrinketsLootCondition;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

import static com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.STRAW_HAT;
import static com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.STRAW_HAT_FLOWER;

public class ModTrinketsCompat {

    static void init() {
        STRAW_HAT_FLOWER = new StrawHatTrinketItem(true);
        STRAW_HAT = new StrawHatTrinketItem(false);
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, StrawHatTrinketsLootCondition.ID, new LootItemConditionType(new StrawHatTrinketsLootCondition.StrawHatTrinketsLootConditionSerializer()));
        Registry.register(BuiltInRegistries.ITEM, new ResourceLocation(KaleidoscopeCookery.MOD_ID, "straw_hat_flower"), STRAW_HAT_FLOWER);
        Registry.register(BuiltInRegistries.ITEM, new ResourceLocation(KaleidoscopeCookery.MOD_ID, "straw_hat"), STRAW_HAT);
    }
}
