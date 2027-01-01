package com.yoroshi.fundamental;

import net.minecraftforge.common.ForgeConfigSpec;

final class Rules {
    private static final ForgeConfigSpec.Builder B=new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.IntValue LIMIT=B.defineInRange("pathLimit",4,1,6);
    static final ForgeConfigSpec.IntValue FIRST=B.defineInRange("firstCost",25,0,100000);
    static final ForgeConfigSpec.IntValue STEP=B.defineInRange("additionalCost",15,0,100000);
    static final ForgeConfigSpec.IntValue LEVEL=B.defineInRange("awakeningLevel",11,1,10000);
    static final ForgeConfigSpec.IntValue XP=B.defineInRange("practiceXP",5,1,100);
    static final ForgeConfigSpec.IntValue SINGLE=B.defineInRange("ordinaryWeight",900,0,100000);
    static final ForgeConfigSpec.IntValue DOUBLE=B.defineInRange("dualWeight",70,0,100000);
    static final ForgeConfigSpec.IntValue RARE=B.defineInRange("specialWeight",25,0,100000);
    static final ForgeConfigSpec.IntValue MIX=B.defineInRange("specialHybridWeight",5,0,100000);
    static final ForgeConfigSpec.DoubleValue DAMAGE=percent("balancedDamage",.5);
    static final ForgeConfigSpec.DoubleValue MINING=percent("mining",.02);
    static final ForgeConfigSpec.DoubleValue SPEED=percent("balancedSpeed",.15);
    static final ForgeConfigSpec.DoubleValue HP=percent("balancedHealth",.5);
    static final ForgeConfigSpec.DoubleValue TOUGH=percent("balancedToughness",.5);
    static final ForgeConfigSpec.DoubleValue DAMAGE_CAP=B.defineInRange("baseDamageCapPercent",30.0,0,100000);
    static final ForgeConfigSpec.DoubleValue SPEED_CAP=B.defineInRange("baseSpeedCapPercent",10.0,0,100000);
    static final ForgeConfigSpec.BooleanValue OPEN_REROLLS=B.define("allowPlayerRerolls",false);
    static final ForgeConfigSpec SPEC=B.build();
    private static ForgeConfigSpec.DoubleValue percent(String name,double amount) {
        return B.defineInRange(name+"PercentPerPoint",amount,0,100);
    }
    static <V> V read(ForgeConfigSpec.ConfigValue<V> option) {
        return SPEC.isLoaded()?option.get():option.getDefault();
    }
}
