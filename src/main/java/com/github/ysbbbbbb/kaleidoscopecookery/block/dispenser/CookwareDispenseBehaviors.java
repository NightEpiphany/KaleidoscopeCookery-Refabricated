package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.api.recipe.soupbase.ISoupBase;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.soupbase.SoupBaseManager;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.LevelEvent;

import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public final class CookwareDispenseBehaviors {
    private static final DispenseItemBehavior DEFAULT = new DefaultDispenseItemBehavior();

    public static void register() {
        Collection<ISoupBase> soupBases = SoupBaseManager.getAllSoupBases().values();
        Set<Item> registered = Collections.newSetFromMap(new IdentityHashMap<>(soupBases.size()));
        for (ISoupBase base : soupBases) {
            ItemStack display = base.getDisplayStack();
            Item item = display.getItem();
            if (!display.isEmpty() && registered.add(item)) {
                DispenserBlock.registerBehavior(item, new SoupBaseBehavior(existingBehavior(item)));
            }
        }

        DispenserBlock.registerBehavior(ModItems.STOCKPOT_LID,
                new StockpotLidBehavior(existingBehavior(ModItems.STOCKPOT_LID)));

        Item[] takeoutItems = {
                Items.BOWL, Items.FLOWER_POT, ModItems.KITCHEN_SHOVEL,
                ModItems.GLOW_BERRY_SKEWER, ModItems.SWEET_BERRY_SKEWER, ModItems.CHORUS_FRUIT_SKEWER,
                ModItems.APPLE_SKEWER, ModItems.CATERPILLAR_SKEWER
        };
        for (Item item : takeoutItems) {
            DispenserBlock.registerBehavior(item, new TakeoutBehavior(existingBehavior(item)));
        }

        Item lid = ModItems.STOCKPOT_LID;
        DispenserBlock.registerBehavior(lid, new StockpotLidBehavior(existingBehavior(lid)));
    }

    private static DispenseItemBehavior existingBehavior(Item item) {
        return DispenserBlock.DISPENSER_REGISTRY.getOrDefault(item, DEFAULT);
    }

    static void playSuccess(BlockSource source, Direction facing) {
        source.level().levelEvent(LevelEvent.SOUND_DISPENSER_DISPENSE, source.pos(), 0);
        source.level().levelEvent(LevelEvent.PARTICLES_SHOOT_SMOKE, source.pos(), facing.get3DDataValue());
    }
}
