package com.yoroshi.fundamental;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import static com.yoroshi.fundamental.Mastery.*;
import static com.yoroshi.fundamental.Practice.*;

final class Aerial {
    private Aerial() {}

    static boolean allowed(ServerPlayer p) {
        return !p.isPassenger() && !p.isSleeping() && !p.isFallFlying()
            && !p.isInWater() && !p.isInLava() && !p.getAbilities().flying;
    }

    static void move(ServerPlayer p,Vec3 velocity,boolean cushion) {
        p.setDeltaMovement(velocity);
        p.hurtMarked=true;
        if(cushion) p.fallDistance=0;
    }

    // A ten-tick pulse offsets gravity without granting creative flight permissions.
    static Vec3 flight(CompoundTag t,int flags,Vec3 look,boolean brake) {
        double speed=.38+.12*stage(t,6)+(has(t,6,1)?.12:0)
            +(has(t,6,4)&&(flags&FLOW)!=0?.10:0)+(has(t,6,6)&&(flags&SENSE)!=0?.08:0);
        if(brake) speed*=has(t,6,7)?0:.18;
        double lift=.37+look.y*(look.y>0?(has(t,6,2)?.30:.23):.65);
        return new Vec3(look.x*speed,lift,look.z*speed);
    }

    static int stepCost(CompoundTag t,boolean wounded) {
        return 12-(has(t,7,3)?3:0)-(has(t,7,8)&&wounded?3:0);
    }

    static int cooldown(CompoundTag t,int flags) {
        return 40-(has(t,7,2)?10:0)-(has(t,7,7)&&(flags&AIR)!=0?10:0);
    }

    static Vec3 step(CompoundTag t,int flags,Vec3 look) {
        double speed=.78+.22*stage(t,7)+(has(t,7,1)?.25:0)
            +(has(t,7,6)&&(flags&FLOW)!=0?.2:0);
        return new Vec3(look.x*speed,.16+look.y*.65+(has(t,7,4)?.24:0),look.z*speed);
    }
}
