package com.github.ysbbbbbb.kaleidoscopecookery.mixin.accessor;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.pig.PigVariant;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.animal.wolf.WolfVariant;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Invoker;

public interface VariantAccessor {
    @Mixin(Wolf.class)
    interface WolfAccess {
       @Invoker("getVariant")
       Holder<WolfVariant> kaleidoscopeCookery$getVariant();

       @Mutable
       @Invoker("setVariant")
       void kaleidoscopeCookery$setVariant(final Holder<WolfVariant> variant);
   }
    @Mixin(Pig.class)
    interface PigAccess {
        @Mutable
        @Invoker("setVariant")
        void kaleidoscopeCookery$setVariant(final Holder<PigVariant> variant);
    }
}
