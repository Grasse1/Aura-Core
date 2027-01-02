package com.yoroshi.fundamental;

import net.minecraft.nbt.CompoundTag;
import static com.yoroshi.fundamental.Mastery.*;

final class AirMastery {
    private AirMastery() {}
    static String name(int tech) { return tech==6?"Endless Sky":"Phantom Step"; }
    static int goal(int tech) { return tech==6?900:600; }

    // This is the final stage of the selected tree, never another purchased slot.
    static boolean eligible(CompoundTag t,int tech) {
        if((tech!=6 && tech!=7) || airChoice(t)!=tech || stage(t,tech)!=3) return false;
        int size=t.getIntArray("Tree"+tech).length;
        return size>=3 && count(t,tech)>=limit(size);
    }

    static int progress(CompoundTag t,int tech) {
        return eligible(t,tech)?Math.max(0,Math.min(goal(tech),t.getInt("SkyPractice"+tech))):-1;
    }

    static int tier(int progress,int tech) {
        return Math.max(0,Math.min(3,progress*3/goal(tech)));
    }

    static int train(CompoundTag t,int tech) {
        int old=progress(t,tech);
        if(old<0 || old>=goal(tech)) return 0;
        t.putInt("SkyPractice"+tech,old+1);
        int next=tier(old+1,tech);
        return next>tier(old,tech)?next:0;
    }

    // Twentieths keep small charges exact even if the player logs out between steps.
    static int units(CompoundTag t,int tech) {
        return switch(tier(progress(t,tech),tech)) {
            case 1 -> 10;
            case 2 -> 5;
            case 3 -> 1;
            default -> 20;
        };
    }

    static int stepBill(CompoundTag t,int base) {
        return base*units(t,7)+Math.floorMod(t.getInt("StepRemainder"),20);
    }

    static double discount(CompoundTag t,double ordinary) {
        return 1-(1-ordinary)*units(t,6)/20.0;
    }
}
