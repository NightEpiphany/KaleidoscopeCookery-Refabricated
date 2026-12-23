package com.github.ysbbbbbb.kaleidoscopecookery.mixin.client;

import com.github.ysbbbbbb.kaleidoscopecookery.config.ClientConfig;
import com.github.ysbbbbbb.kaleidoscopecookery.item.LiftBlockItem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> extends AgeableListModel<T> {

    @Shadow
    @Final
    public ModelPart rightArm;

    @Shadow
    @Final
    public ModelPart leftArm;

    @Inject(method = "poseRightArm", at = @At("HEAD"), cancellable = true)
    public void kaleidoscopeCookery$poseRightArm(T livingEntity, CallbackInfo ci) {
        if (kaleidoscopeCookery$applyLiftPose(livingEntity, HumanoidArm.RIGHT)) {
            ci.cancel();
        }
    }

    @Inject(method = "poseLeftArm", at = @At("HEAD"), cancellable = true)
    public void kaleidoscopeCookery$poseLeftArm(T livingEntity, CallbackInfo ci) {
        if (kaleidoscopeCookery$applyLiftPose(livingEntity, HumanoidArm.LEFT)) {
            ci.cancel();
        }
    }

    @Unique
    private boolean kaleidoscopeCookery$applyLiftPose(T livingEntity, HumanoidArm arm) {
        if (!(livingEntity instanceof AbstractClientPlayer player)) {
            return false;
        }
        InteractionHand hand = player.getMainArm() == arm ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        if (!(player.getItemInHand(hand).getItem() instanceof LiftBlockItem lift)) {
            return false;
        }

        return switch (lift.getDisplayType()) {
            case LIFT_POSE -> {
                if (!ClientConfig.SHOW_LIFT_POSE.get()) {
                    yield false;
                }
                if (arm == HumanoidArm.RIGHT) {
                    rightArm.xRot = -Mth.PI;
                    rightArm.zRot = -Mth.PI * 0.025F;
                } else {
                    leftArm.xRot = -Mth.PI * 0.5F;
                    leftArm.zRot = Mth.PI * 0.025F;
                }
                yield true;
            }
            case TWO_HANDS_LIFT_POSE -> {
                if (!ClientConfig.SHOW_TWO_HANDS_LIFT_POSE.get()) {
                    yield false;
                }
                rightArm.xRot = -Mth.PI * 0.5F;
                rightArm.yRot = -24.0F * Mth.DEG_TO_RAD;
                rightArm.zRot = 0.0F;
                leftArm.xRot = -Mth.PI * 0.5F;
                leftArm.yRot = 24.0F * Mth.DEG_TO_RAD;
                leftArm.zRot = 0.0F;
                yield true;
            }
            case NONE -> false;
        };
    }
}
