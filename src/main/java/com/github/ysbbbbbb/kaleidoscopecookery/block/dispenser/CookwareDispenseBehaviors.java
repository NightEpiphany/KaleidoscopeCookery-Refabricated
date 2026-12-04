package com.github.ysbbbbbb.kaleidoscopecookery.block.dispenser;

import com.github.ysbbbbbb.kaleidoscopecookery.api.recipe.soupbase.ISoupBase;
import com.github.ysbbbbbb.kaleidoscopecookery.crafting.soupbase.SoupBaseManager;
import com.github.ysbbbbbb.kaleidoscopecookery.init.ModItems;
import net.minecraft.core.BlockSource;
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

        DispenserBlock.registerBehavior(Items.BUCKET, new SoupBaseBehavior(existingBehavior(Items.BUCKET)));
        DispenserBlock.registerBehavior(ModItems.STOCKPOT_LID, new StockpotLidBehavior(existingBehavior(ModItems.STOCKPOT_LID)));

        Item[] takeoutItems = {
                Items.BOWL, Items.FLOWER_POT, ModItems.KITCHEN_SHOVEL,
                ModItems.GLOW_BERRY_SKEWER, ModItems.SWEET_BERRY_SKEWER, ModItems.CHORUS_FRUIT_SKEWER,
                ModItems.APPLE_SKEWER, ModItems.CATERPILLAR_SKEWER
        };
        for (Item item : takeoutItems) {
            DispenserBlock.registerBehavior(item, new TakeoutBehavior(existingBehavior(item)));
        }
    }

    private static DispenseItemBehavior existingBehavior(Item item) {
        return DispenserBlock.DISPENSER_REGISTRY.getOrDefault(item, DEFAULT);
    }

    static void playSuccess(BlockSource source, Direction facing) {
        source.getLevel().levelEvent(LevelEvent.SOUND_DISPENSER_DISPENSE, source.getPos(), 0);
        source.getLevel().levelEvent(LevelEvent.PARTICLES_SHOOT, source.getPos(), facing.get3DDataValue());
    }
}
