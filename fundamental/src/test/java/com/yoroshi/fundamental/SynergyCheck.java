package com.yoroshi.fundamental;

import net.minecraft.nbt.CompoundTag;
import static com.yoroshi.fundamental.Practice.*;

public class SynergyCheck {
    public static void main(String[] args) {
        var normal=new CompoundTag();
        normal.putInt("Rank0",1);
        normal.putInt("Owned3",4);
        var original=normal.copy();
        var state=new Practice();
        state.testAll(true);
        var preview=state.techniques(normal);
        for(int t=0;t<6;t++) {
            assert Mastery.stage(preview,t)==3;
            assert preview.getIntArray("Tree"+t).length==8;
            assert preview.getInt("Seen"+t)==255;
            for(int path=1;path<=8;path++) assert Mastery.has(preview,t,path);
        }
        state.testAll(false);
        assert state.techniques(normal).equals(original);
        int both=FLOW|VEIL|SENSE;
        for(boolean trained:new boolean[]{false,true}) {
            assert toggleVeil(FLOW|SENSE,trained)==(trained?both:VEIL|SENSE);
            assert toggleFlow(VEIL|SENSE,trained)==(trained?both:FLOW|SENSE);
        }
        assert toggleVeil(both,true)==(FLOW|SENSE);
        assert toggleFlow(both,true)==(VEIL|SENSE);
        var tag=new CompoundTag();
        tag.putInt("Rank0",3);
        tag.putInt("Owned0",264);
        tag.putInt("Owned3",272);
        tag.putInt("Owned2",64);
        assert Math.abs(savingsFor(tag,FLOW,false,0)-.23)<1e-9;
        double last=0;
        for(int i=0;i<=300;i++) {
            tag.putInt("Control",i);
            double saved=savingsFor(tag,both,true,.05);
            assert saved>=last && saved<=3.4;
            assert 4-saved>2-savingsFor(tag,FLOW|SENSE,false,.05);
            last=saved;
        }
        assert last>3;
    }
}
