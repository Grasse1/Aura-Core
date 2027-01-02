package com.yoroshi.fundamental;

import net.minecraft.nbt.CompoundTag;
import java.util.*;

public class RollCheck {
    public static void main(String[] args) {
        for(var type:AuraTypes.Type.values()) {
            var tag=new CompoundTag();
            tag.putString("Primary",type.name());
            if(type!=AuraTypes.Type.SPECIAL) tag.putString("Secondary",type.name());
            AuraTypes.assign(tag);
            assert !tag.contains("PowerSeed");
            tag.putInt("Practice",1000);
            tag.putLong("PowerSeed",1);
            AuraTypes.assign(tag);
            assert tag.getLong("PowerSeed")==1 && !tag.getBoolean("ExpandedPool");
            var id=AuraTypes.readIdentity(tag).orElseThrow();
            Set<Integer> previous=type==AuraTypes.Type.SPECIAL?Set.of(1):Set.of(0,1);
            Set<Integer> seen=new HashSet<>();
            for(int i=0;i<1000;i++) {
                AuraTypes.rollPowers(tag,tag.copy());
                assert AuraTypes.readIdentity(tag).orElseThrow().equals(id);
                long seed=tag.getLong("PowerSeed");
                Set<Integer> next=new HashSet<>();
                for(int j=0;j<id.affinity(type);j++) {
                    int slot=AuraTypes.slot(id,seed,true,j);
                    assert !previous.contains(slot);
                    assert next.add(slot);
                }
                previous=next;
                seen.addAll(next);
            }
            assert seen.size()==7;
        }
        System.out.println("PASS 6000 rerolls");
    }
}
