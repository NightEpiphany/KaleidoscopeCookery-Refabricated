package com.github.ysbbbbbb.kaleidoscopecookery.api.event;

import com.github.ysbbbbbb.kaleidoscopecookery.util.event.CancellableKCEvent;
import net.minecraft.world.entity.LivingEntity;

@SuppressWarnings("unused")
public class LivingChangeTargetEvent extends CancellableKCEvent {
    private final LivingEntity entity;
    private final LivingTargetType targetType;
    private final LivingEntity originalTarget;
    private LivingEntity newTarget;


    public LivingChangeTargetEvent(LivingEntity entity, LivingEntity originalTarget, LivingTargetType targetType) {
        this.entity = entity;
        this.originalTarget = originalTarget;
        this.newTarget = originalTarget;
        this.targetType = targetType;
    }

    public LivingEntity getEntity() {
        return entity;
    }

    public LivingEntity getNewTarget()
    {
        return newTarget;
    }

    public void setNewTarget(LivingEntity newTarget)
    {
        this.newTarget = newTarget;
    }

    public LivingTargetType getTargetType()
    {
        return targetType;
    }

    public LivingEntity getOriginalTarget()
    {
        return originalTarget;
    }

    public enum LivingTargetType {
        MOB_TARGET,
        BEHAVIOR_TARGET
    }
}
