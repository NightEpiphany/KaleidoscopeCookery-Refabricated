package com.github.ysbbbbbb.kaleidoscopecookery.api.event;

import com.github.ysbbbbbb.kaleidoscopecookery.blockentity.kitchen.PotBlockEntity;
import com.github.ysbbbbbb.kaleidoscopecookery.util.event.CancellableKCEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@SuppressWarnings("unused")
public abstract class PotShovelHitEvent extends CancellableKCEvent {
    private final Level level;
    private final LivingEntity executor;
    private final ItemStack shovel;
    private final PotBlockEntity blockEntity;

    public PotShovelHitEvent(Level level, LivingEntity user, ItemStack shovel, PotBlockEntity pot) {
        this.level = level;
        this.executor = user;
        this.shovel = shovel;
        this.blockEntity = pot;
    }

    public Level getLevel() {
        return this.level;
    }

    public LivingEntity getExecutor() {
        return this.executor;
    }

    public PotBlockEntity getBlockEntity() {
        return this.blockEntity;
    }

    public ItemStack getShovel() {
        return this.shovel;
    }

    /**
     * 在煎锅被锅铲点击之前触发
     * <p>
     * 可以取消，取消后不会执行煎锅的翻炒逻辑
     */
    public static class Pre extends PotShovelHitEvent {
        // 翻炒事件的执行者类型，区分自动化和人为
        private final StirType stirType;

        public Pre(Level level, LivingEntity executor, ItemStack shovel, PotBlockEntity pot, StirType stirType) {
            super(level, executor, shovel, pot);
            this.stirType = stirType;
        }

        public StirType getStirType() {
            return stirType;
        }
    }

    /**
     * 在煎锅被锅铲点击之后触发
     */
    public static class Post extends PotShovelHitEvent {
        public Post(Level level, LivingEntity executor, ItemStack shovel, PotBlockEntity pot) {
            super(level, executor, shovel, pot);
        }
    }

    public enum StirType {
        PLAYER,
        REDSTONE
    }
}
