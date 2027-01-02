package com.yoroshi.fundamental.mixin;

import com.yoroshi.fundamental.Display;
import net.minecraft.client.model.PlayerModel;
import com.yoroshi.fundamental.SeatedPose;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class MeditationModel {
    // Development and production names for the 1.20.1 non-bridge overload.
    @Inject(method={"setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V",
                    "m_6973_(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V"},
            at=@At("TAIL"),remap=false)
    private void fundamental$rest(LivingEntity player,float stride,float speed,float age,
                                  float yaw,float pitch,CallbackInfo ci) {
        float guard=(float)Display.guardPose.applyAsDouble(player);
        if(guard>0) {
            PlayerModel<?> model=(PlayerModel<?>)(Object)this;
            model.leftArm.xRot+=(-1.62f-model.leftArm.xRot)*guard;
            model.rightArm.xRot+=(-1.62f-model.rightArm.xRot)*guard;
            model.leftArm.yRot=.62f*guard;
            model.rightArm.yRot=-.62f*guard;
            model.leftSleeve.copyFrom(model.leftArm);
            model.rightSleeve.copyFrom(model.rightArm);
            return;
        }
        float t=Display.meditation(player);
        if(t==0 || age==0) return;
        PlayerModel<?> m=(PlayerModel<?>)(Object)this;
        SeatedPose.apply(m,t,age);
    }
}
