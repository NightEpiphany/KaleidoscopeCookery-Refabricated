package com.github.ysbbbbbb.kaleidoscopecookery.mixin.client;

import com.github.ysbbbbbb.kaleidoscopecookery.config.ConfigGetter;
import com.github.ysbbbbbb.kaleidoscopecookery.item.LiftBlockItem;
import com.github.ysbbbbbb.kaleidoscopecookery.item.LiftBlockItem.AnimDisplayType;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {

    @Shadow
    @Final
    public ModelPart rightArm;

    @Shadow
    @Final
    public ModelPart leftArm;

    // Apply after both vanilla arm poses so the second arm cannot undo a two-handed lift.
    @Inject(method = "setupAttackAnimation", at = @At("HEAD"))
    private void kaleidoscopeCookery$applyLiftPose(HumanoidRenderState state, CallbackInfo ci) {
        if (!(state instanceof AvatarRenderState)) {
            return;
        }

        AnimDisplayType right = kaleidoscopeCookery$getLiftPose(state.rightHandItemStack);
        AnimDisplayType left = kaleidoscopeCookery$getLiftPose(state.leftHandItemStack);
        if ((right == AnimDisplayType.TWO_HANDS_LIFT_POSE || left == AnimDisplayType.TWO_HANDS_LIFT_POSE)
                && ConfigGetter.Client.getShowTwoHandsLiftPose()) {
            rightArm.setRotation(-Mth.HALF_PI, -24.0F * Mth.DEG_TO_RAD, 0.0F);
            leftArm.setRotation(-Mth.HALF_PI, 24.0F * Mth.DEG_TO_RAD, 0.0F);
            return;
        }

        if (right == AnimDisplayType.LIFT_POSE && ConfigGetter.Client.getShowLiftPose()) {
            rightArm.setRotation(-Mth.PI, 0.0F, -Mth.PI * 0.025F);
        }
        if (left == AnimDisplayType.LIFT_POSE && ConfigGetter.Client.getShowLiftPose()) {
            leftArm.setRotation(-Mth.HALF_PI, 0.0F, Mth.PI * 0.025F);
        }
    }

    @Unique
    private static AnimDisplayType kaleidoscopeCookery$getLiftPose(ItemStack stack) {
        return stack.getItem() instanceof LiftBlockItem lift ? lift.getDisplayType() : AnimDisplayType.NONE;
    }
}
