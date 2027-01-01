package com.yoroshi.fundamental.mixin;

import com.yoroshi.fundamental.Display;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerRenderer.class)
abstract class MeditationOffset {
    @Inject(method={"getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;",
                    "m_7860_(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;"},
            at=@At("RETURN"),cancellable=true,remap=false)
    private void fundamental$sit(AbstractClientPlayer player,float partial,CallbackInfoReturnable<Vec3> cir) {
        float t=Display.meditation(player);
        if(t>0) cir.setReturnValue(cir.getReturnValue().add(0,-.505*t,0));
    }
}
