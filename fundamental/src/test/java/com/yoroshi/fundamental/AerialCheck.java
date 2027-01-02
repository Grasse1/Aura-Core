package com.yoroshi.fundamental;

import java.util.*;
import net.minecraft.world.phys.Vec3;
import com.yoroshi.auracore.api.AuraEntityData;
import static com.yoroshi.fundamental.Mastery.*;
import static com.yoroshi.fundamental.Practice.*;

public class AerialCheck {
    public static void main(String[] args) {
        var sizes=new HashSet<Integer>();
        for(int i=0;i<128;i++) {
            var d=new AuraEntityData();
            var t=stats(d);
            var id=new UUID(33,i);
            seed(t,id);
            for(int a=6;a<8;a++) {
                t.remove("Tree"+a);
                t.remove("Affinity"+a);
            }
            var old=t.copy();
            seed(t,id);
            t.putInt("BonusPoints",1000);
            for(int a=0;a<6;a++) assert Arrays.equals(old.getIntArray("Tree"+a),t.getIntArray("Tree"+a));
            {
                int a=6+i%2;
                int[] tree=t.getIntArray("Tree"+a);
                sizes.add(tree.length);
                assert Arrays.stream(tree).distinct().count()==tree.length;
                assert Arrays.stream(visible(t).getIntArray("Tree"+a)).sum()==0;
                assert !choose(d,a,-2);
                for(int r=1;r<=3;r++) assert choose(d,a,-r);
                assert airChoice(t)==a && !choose(d,13-a,-1) && !choose(d,13-a,-4);
                assert !choose(d,a,0);
                for(int j=0;j<tree.length;j++) {
                    for(int k=0;k<45;k++) train(t,a,tree[j]);
                    assert choose(d,a,j)==(j<limit(tree.length));
                }
            }
            var saved=t.copy();
            seed(t,id);
            assert saved.equals(t);
            t.remove("AirChoice");
            t.putInt("Rank6",3);
            t.putInt("Rank7",3);
            assert airChoice(t)==-1;
            int before=points(t);
            assert choose(d,7,-4) && airChoice(t)==7 && !choose(d,6,-4) && points(t)==before;
            var state=new Practice();
            state.testAll(true);
            assert state.selectTestAir(6) && airChoice(state.techniques(t))==6;
            state.testAll(false);
            assert airChoice(state.techniques(t))==7;
        }
        assert sizes.equals(Set.of(3,4,5,6,7));
        var tag=new net.minecraft.nbt.CompoundTag();
        var look=new Vec3(1,0,0);
        tag.putInt("Rank6",1);
        var slow=Aerial.speed(tag,0,false,false);
        tag.putInt("Rank6",3);
        assert Aerial.speed(tag,0,false,false)>slow;
        var jumps=new Aerial.Jumps();
        assert jumps.update(6,true,true)==null;
        assert jumps.update(6,true,false)==null;
        assert jumps.update(6,false,false)==null;
        assert jumps.update(6,true,false)==Fundamental.Action.FLIGHT;
        jumps.reset();
        assert jumps.update(6,true,true)==null;
        for(int n=0;n<9;n++) assert jumps.update(6,false,false)==null;
        assert jumps.update(6,true,false)==null;
        jumps.reset();
        assert jumps.update(7,true,true)==null;
        assert jumps.update(7,true,false)==null;
        for(int n=0;n<8;n++) {
            assert jumps.update(7,false,false)==null;
            assert jumps.update(7,true,false)==Fundamental.Action.STEP;
        }
        assert Aerial.stepCost(tag,true)==7 && Aerial.cooldown(tag)==5;
        tag.putInt("Owned7",510);
        assert Aerial.stepCost(tag,true)==5 && Aerial.cooldown(tag)==3;
        assert Aerial.step(tag,FLOW,look).x>Aerial.step(tag,0,look).x;
        assert Aerial.flightCost(false,true)==3;
        assert Aerial.flightCost(true,false)==5;
        assert Aerial.flightCost(true,true)==7;
        for(int mask=0;mask<256;mask++) {
            tag.putInt("Owned6",mask<<1);
            tag.putInt("Owned7",mask<<1);
            double last=0;
            for(int control=0;control<=300;control++) {
                tag.putInt("Control",control);
                double discount=Aerial.flightDiscount(tag,.05,true);
                assert discount>=last && discount<=.60;
                last=discount;
                assert Aerial.stepCost(tag,true)>=4 && Aerial.stepCost(tag,false)<=7;
            }
            assert Aerial.speed(tag,FLOW|SENSE,true,false)<=.065f;
            assert Aerial.step(tag,FLOW,look).x<=1.601;
            assert Aerial.cooldown(tag)>=3;
        }
        assert Aerial.stepCost(tag,true)==4;
        System.out.println("PASS aerial migration, purchases and movement");
    }
}
