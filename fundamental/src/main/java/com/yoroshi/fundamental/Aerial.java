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
            && !p.isInWater() && !p.isInLava() && !p.isCreative() && !p.isSpectator();
    }

    static void move(ServerPlayer p,Vec3 velocity,boolean cushion) {
        p.setDeltaMovement(velocity);
        p.hurtMarked=true;
        if(cushion) p.fallDistance=0;
    }

    static final class Jumps {
        private int window;
        private boolean held;
        void reset() { window=0; held=false; }
        Fundamental.Action update(int choice,boolean down,boolean grounded) {
            boolean press=down && !held;
            held=down;
            if(window>0) window--;
            if(choice!=6) window=0;
            if(!press) return null;
            if(choice==7 && !grounded) return Fundamental.Action.STEP;
            if(choice==6) {
                if(window>0) { window=0; return Fundamental.Action.FLIGHT; }
                window=8;
            }
            return null;
        }
    }

    static float speed(CompoundTag t,int flags,boolean climb,boolean sneak) {
        float speed=.028f+.007f*stage(t,6)+(has(t,6,1)?.006f:0)
            +(has(t,6,4)&&(flags&FLOW)!=0?.005f:0)+(has(t,6,6)&&(flags&SENSE)!=0?.006f:0)
            +(climb && has(t,6,2)?.005f:0);
        speed=Math.min(speed,.065f);
        return sneak && has(t,6,7)?speed*.4f:speed;
    }

    // Only revoke a grant this mod made. Keep a recovery marker across interrupted saves.
    static void release(ServerPlayer p,CompoundTag saved) {
        if(!saved.contains("FlightGrant")) return;
        var a=p.getAbilities();
        a.setFlyingSpeed(saved.getFloat("FlightGrant"));
        saved.remove("FlightGrant");
        if(!p.isCreative() && !p.isSpectator()) a.flying=a.mayfly=false;
        p.onUpdateAbilities();
    }

    static int flightCost(boolean moving,boolean sprinting) {
        return !moving?3:sprinting?7:5;
    }

    static double flightDiscount(CompoundTag t,double aptitude,boolean low) {
        double base=.4*Math.tanh(.025*Math.max(0,t.getInt("Control")))+Math.max(0,aptitude);
        return Math.min(.60,base+(has(t,6,3)?.12:0)+(has(t,6,8)&&low?.10:0));
    }

    static int stepCost(CompoundTag t,boolean wounded) {
        return 7-(has(t,7,3)?1:0)-(has(t,7,8)&&wounded?1:0)-(t.getInt("Control")>=50?1:0);
    }

    static int cooldown(CompoundTag t) {
        return 5-(has(t,7,2)?1:0)-(has(t,7,7)?1:0);
    }

    static Vec3 step(CompoundTag t,int flags,Vec3 look) {
        double speed=.92+.14*stage(t,7)+(has(t,7,1)?.14:0)
            +(has(t,7,6)&&(flags&FLOW)!=0?.12:0);
        return new Vec3(look.x*speed,.36+look.y*.46+(has(t,7,4)?.14:0),look.z*speed);
    }
}
