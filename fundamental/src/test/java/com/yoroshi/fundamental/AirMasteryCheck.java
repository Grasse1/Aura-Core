package com.yoroshi.fundamental;

import net.minecraft.nbt.CompoundTag;
import static com.yoroshi.fundamental.AirMastery.*;
import static com.yoroshi.fundamental.Mastery.*;

public class AirMasteryCheck {
    public static void main(String[] args) {
        for(int tech=6;tech<=7;tech++) for(int size=3;size<=7;size++) {
            var t=new CompoundTag();
            t.putIntArray("Tree"+tech,java.util.stream.IntStream.rangeClosed(1,size).toArray());
            t.putInt("Rank"+tech,3);
            int full=(1<<limit(size))-1;
            t.putInt("Owned"+tech,(full-1)&full);
            assert !eligible(t,tech);
            t.putInt("Owned"+tech,full<<1);
            assert eligible(t,tech);
            t.putInt("Rank"+tech,2);
            assert progress(t,tech)==-1;
            t.putInt("Rank"+tech,3);
            int[] costs={20,10,5,1};
            for(int i=1;i<=goal(tech);i++) {
                int n=train(t,tech);
                assert n==(i%(goal(tech)/3)==0?3*i/goal(tech):0);
                assert units(t,tech)==costs[i*3/goal(tech)];
                assert train(t,13-tech)==0;
            }
            assert train(t,tech)==0 && count(t,tech)==limit(size);
            assert visible(t).getInt("SkyProgress"+tech)==goal(tech);
            if(tech==6) {
                assert Math.abs(5*(1-discount(t,0))-.25)<1e-9;
                assert discount(t,.60)<1;
            } else {
                int total=0;
                for(int i=0;i<100;i++) {
                    int bill=stepBill(t,7);
                    total+=bill/20;
                    t.putInt("StepRemainder",bill%20);
                    t=t.copy();
                }
                assert total==35;
            }
        }
        var state=new Practice();
        var saved=new CompoundTag();
        state.testAll(true);
        assert units(state.techniques(saved),6)==1;
        assert state.selectTestAir(7) && units(state.techniques(saved),7)==1;
        state.testAll(false);
        assert saved.isEmpty();
        System.out.println("PASS mastery tiers, eligible trees, fractional charges, test isolation");
    }
}
