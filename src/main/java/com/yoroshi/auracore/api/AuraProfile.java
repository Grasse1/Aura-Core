package com.yoroshi.auracore.api;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.nbt.CompoundTag;

/** Server-only biological measurements. Never send this record to tracking clients. */
public record AuraProfile(UUID signature, int rgb, int frequency, int density,
                          int natural, int trainingSeconds, int reserve, int capacity,
                          Optional<Affinity> primary, Optional<Affinity> secondary) {
    public enum Affinity { BODY_ENHANCER, EMITTER, CREATOR, TRANSFORMER, MANIPULATOR, SPECIAL }
    private static final String KEY="auracore:biology";
    private static final Affinity[] TYPES=Affinity.values();

    public static void initialize(IAuraData data,boolean player,float maxHealth) {
        var t=data.getExtensionData(KEY);
        if(t.hasUUID("Signature")) return;
        var rng=ThreadLocalRandom.current();
        t.putUUID("Signature",UUID.randomUUID());
        t.putInt("RGB",net.minecraft.util.Mth.hsvToRgb(rng.nextFloat(),.62f,1f));
        t.putInt("Frequency",rng.nextInt(10000,1000000));
        t.putInt("Density",rng.nextInt(80,121));
        t.putInt("Natural",rng.nextInt(1,101));
        if(!player) {
            int roll=rng.nextInt(1000);
            Affinity first=roll<30?Affinity.SPECIAL:TYPES[rng.nextInt(5)];
            t.putString("Primary",first.name());
            if(roll<5 || (roll>=30 && roll<100))
                t.putString("Secondary",TYPES[rng.nextInt(5)].name());
            var e=data.getEnergyStorage();
            if(e.getCapacity()==0) {
                e.setCapacity(Math.max(1,Math.round(maxHealth*5)));
                e.receive(e.getCapacity(),false);
            }
        }
    }

    public static void bind(IAuraData data,Affinity primary,Optional<Affinity> secondary) {
        if(primary==Affinity.SPECIAL && secondary.orElse(null)==primary)
            throw new IllegalArgumentException("Duplicate Special");
        var t=data.getExtensionData(KEY);
        t.putString("Primary",primary.name());
        t.remove("Secondary");
        secondary.ifPresent(a -> t.putString("Secondary",a.name()));
    }

    private static Optional<Affinity> affinity(CompoundTag t,String key) {
        return t.contains(key)?Optional.of(Affinity.valueOf(t.getString(key))):Optional.empty();
    }

    public static Optional<AuraProfile> scan(IAuraData data) {
        var t=data.getExtensionData(KEY);
        if(!t.hasUUID("Signature")) return Optional.empty();
        var e=data.getEnergyStorage();
        return Optional.of(new AuraProfile(t.getUUID("Signature"),t.getInt("RGB"),t.getInt("Frequency"),
            t.getInt("Density"),t.getInt("Natural"),t.getInt("Training"),e.getEnergy(),e.getCapacity(),
            affinity(t,"Primary"),affinity(t,"Secondary")));
    }

    public static int color(IAuraData data) {
        var t=data.getExtensionData(KEY);
        return t.contains("RGB")?t.getInt("RGB"):0x59EEDF;
    }

    public static void trainSecond(IAuraData data) {
        var t=data.getExtensionData(KEY);
        int seconds=t.getInt("Training");
        if(seconds<Integer.MAX_VALUE) t.putInt("Training",seconds+1);
    }

    public double developed() { return 100.0*trainingSeconds/(3600.0+trainingSeconds); }
    public double efficiency() { return (natural+developed())*.0005; }
    public double volume() { return reserve*100.0/density; }
    public double fraction(Affinity type) {
        return ((primary.orElse(null)==type?1:0)+(secondary.orElse(null)==type?1:0))
                /(secondary.isPresent()?2.0:1.0);
    }
}
