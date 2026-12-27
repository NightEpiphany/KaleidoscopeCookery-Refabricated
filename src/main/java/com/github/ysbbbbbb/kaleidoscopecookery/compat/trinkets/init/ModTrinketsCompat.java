package com.github.ysbbbbbb.kaleidoscopecookery.compat.trinkets.init;

import com.github.ysbbbbbb.kaleidoscopecookery.KaleidoscopeCookery;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.trinkets.aglets.arch.StrawHatTrinketItem;
import com.github.ysbbbbbb.kaleidoscopecookery.compat.trinkets.aglets.StrawHatTrinketsLootCondition;
import com.github.ysbbbbbb.kaleidoscopecookery.util.PortHelper;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

import static com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems.*;

public class ModTrinketsCompat {

    static void init() {
        STRAW_HAT = registerStrawHatsTrinket("straw_hat", new StrawHatTrinketItem(false, new Item.Properties().setId(PortHelper.createItemId("straw_hat"))));
        STRAW_HAT_FLOWER = registerStrawHatsTrinket("straw_hat_flower", new StrawHatTrinketItem(true, new Item.Properties().setId(PortHelper.createItemId("straw_hat_flower"))));
        Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, StrawHatTrinketsLootCondition.ID, StrawHatTrinketsLootCondition.CODEC);
    }

    public static Supplier<Item> registerStrawHatsTrinket(String string, Item item) {
        return () -> {
            if (BuiltInRegistries.ITEM.containsKey(Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, string)))
                return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, string));
            else return Registry.register(BuiltInRegistries.ITEM, Identifier.fromNamespaceAndPath(KaleidoscopeCookery.MOD_ID, string), item);
        };
    }
}
