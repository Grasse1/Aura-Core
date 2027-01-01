package com.yoroshi.fundamental;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;

final class AuraSignal {
    static double player(int level,boolean flow) {
        return (1+level*.05+level*level*.001)*(flow?1.5:1);
    }

    static double mob(LivingEntity entity) {
        double strength=entity.getMaxHealth()/20.0;
        if(entity instanceof Creeper creeper && creeper.isPowered()) strength=Math.max(4,strength);
        return strength;
    }

    // Compress the dynamic range for a single unsigned byte on the wire.
    static int light(double strength) {
        return Math.min(255,(int)Math.round(36*Math.log1p(Math.max(0,strength))/Math.log(2)));
    }

    static int brighten(int rgb,int light) {
        int white=Math.min(200,light*light/300);
        int result=0;
        for(int shift=0;shift<=16;shift+=8) {
            int component=(rgb>>shift)&255;
            result|=(component+(255-component)*white/255)<<shift;
        }
        return result;
    }
}
