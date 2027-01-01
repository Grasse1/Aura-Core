package com.yoroshi.auracore;
import com.yoroshi.auracore.api.*;
import java.util.*;
import static com.yoroshi.auracore.api.AuraProfile.*;

public final class ProfileTest {
    public static void main(String[] args) {
        var data=new AuraEntityData();
        var e=data.getEnergyStorage();
        e.setCapacity(150);
        e.receive(92,false);
        initialize(data,true,20);
        bind(data,Affinity.CREATOR,Optional.of(Affinity.CREATOR));
        var a=scan(data).orElseThrow();
        assert a.reserve()==92 && a.capacity()==150 && a.fraction(Affinity.CREATOR)==1;
        for(int i=0;i<3600;i++) trainSecond(data);
        var copy=new AuraEntityData();
        copy.deserializeNBT(data.serializeNBT().copy());
        initialize(copy,true,25);
        var b=scan(copy).orElseThrow();
        assert b.signature().equals(a.signature()) && b.natural()==a.natural();
        assert b.developed()==50 && b.efficiency()>a.efficiency();
        assert b.rgb()==a.rgb() && b.frequency()==a.frequency() && b.volume()==a.volume();
        bind(copy,Affinity.SPECIAL,Optional.of(Affinity.EMITTER));
        assert scan(copy).orElseThrow().fraction(Affinity.SPECIAL)==.5;
        try {
            bind(copy,Affinity.SPECIAL,Optional.of(Affinity.SPECIAL));
            throw new AssertionError();
        } catch(IllegalArgumentException expected) {}
        var ids=new HashSet<UUID>();
        for(int i=0;i<10000;i++) {
            var mob=new AuraEntityData();
            initialize(mob,false,20);
            var m=scan(mob).orElseThrow();
            assert ids.add(m.signature()) && m.reserve()==100 && m.volume()>0;
            assert m.primary().isPresent();
            assert !(m.primary().get()==Affinity.SPECIAL && m.secondary().orElse(null)==Affinity.SPECIAL);
            mob.getEnergyStorage().extract(100,false);
            initialize(mob,false,80);
            assert scan(mob).orElseThrow().reserve()==0;
        }
        System.out.println("PASS biology");
    }
}
