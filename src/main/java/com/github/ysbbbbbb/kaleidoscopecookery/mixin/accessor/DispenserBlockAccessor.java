package com.github.ysbbbbbb.kaleidoscopecookery.mixin.accessor;

import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DispenserBlock.class)
public interface DispenserBlockAccessor {
    @Invoker("getDefaultDispenseMethod")
    static DispenseItemBehavior invokeGetDefaultDispenseMethod(ItemStack stack) {
        throw new AssertionError();
    }
}
