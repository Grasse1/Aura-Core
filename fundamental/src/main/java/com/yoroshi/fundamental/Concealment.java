package com.yoroshi.fundamental;

import net.minecraft.nbt.CompoundTag;

/** Server-side concealment rules. Never send the hidden signature to a sensor. */
final class Concealment {
    static final int TRACE_COLOR=0x8394AE;
    static final int TRACE_LIGHT=20;
    enum Reading { HIDDEN, TRACE, OPEN }

    static int power(int rank,boolean sprint,boolean crouch,int conditions) {
        if(rank<1) return 0;
        return Math.min(5,rank+(crouch?1:0)+Math.min(2,conditions)-(sprint?1:0));
    }

    static Reading read(int sense,int power,double squaredDistance,int exposed) {
        if(exposed>0) return Reading.OPEN;
        if(sense<=power) return Reading.HIDDEN;
        int reach=8*(sense-power);
        return squaredDistance<=reach*reach?Reading.TRACE:Reading.HIDDEN;
    }

    static void expose(CompoundTag tag,int ticks) {
        tag.putInt("Exposure",Math.max(ticks,tag.getInt("Exposure")));
    }

    static void tick(CompoundTag tag) {
        int left=tag.getInt("Exposure");
        if(left>1) tag.putInt("Exposure",left-1);
        else if(left!=0) tag.remove("Exposure");
    }
}
