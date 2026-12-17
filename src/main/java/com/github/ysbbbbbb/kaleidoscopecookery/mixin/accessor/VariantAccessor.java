package com.github.ysbbbbbb.kaleidoscopecookery.mixin.accessor;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.equine.Markings;
import net.minecraft.world.entity.animal.equine.Variant;
import net.minecraft.world.entity.animal.feline.Cat;
import net.minecraft.world.entity.animal.feline.CatVariant;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.pig.PigVariant;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.animal.wolf.WolfVariant;
import net.minecraft.world.entity.decoration.ArmorStand;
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
    @Mixin(Horse.class)
    interface HorseAccess {
        @Invoker("getVariant")
        Variant kaleidoscopeCookery$getVariant();

        @Invoker("getMarkings")
        Markings kaleidoscopeCookery$getMarkings();

        @Mutable
        @Invoker("setVariantAndMarkings")
        void kaleidoscopeCookery$setVariantAndMarkings(final Variant variant, final Markings markings);
    }
    @Mixin(Pig.class)
    interface PigAccess {
        @Mutable
        @Invoker("setVariant")
        void kaleidoscopeCookery$setVariant(final Holder<PigVariant> variant);
    }
    @Mixin(MushroomCow.class)
    interface MushroomCowAccess {
        @Mutable
        @Invoker("setVariant")
        void kaleidoscopeCookery$setVariant(final MushroomCow.Variant variant);
    }
    @Mixin(Fox.class)
    interface FoxAccess {
        @Mutable
        @Invoker("setVariant")
        void kaleidoscopeCookery$setVariant(final Fox.Variant variant);
    }
    @Mixin(Cat.class)
    interface CatAccess {
        @Mutable
        @Invoker("setVariant")
        void kaleidoscopeCookery$setVariant(final Holder<CatVariant>variant);
    }
    @Mixin(Axolotl.class)
    interface AxolotlAccess {
        @Mutable
        @Invoker("setVariant")
        void kaleidoscopeCookery$setVariant(final Axolotl.Variant variant);
    }
    @Mixin(Rabbit.class)
    interface RabbitAccess {
        @Mutable
        @Invoker("setVariant")
        void kaleidoscopeCookery$setVariant(final Rabbit.Variant variant);
    }
    @Mixin(Llama.class)
    interface LlamaAccess {
        @Mutable
        @Invoker("setVariant")
        void kaleidoscopeCookery$setVariant(final Llama.Variant variant);
    }
    @Mixin(ArmorStand.class)
    interface ArmorStandAccess {
        @Mutable
        @Invoker("setSmall")
        void kaleidoscopeCookery$setSmall(final boolean value);
    }
}
