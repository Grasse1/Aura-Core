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
            for(int a=6;a<8;a++) {
                int[] tree=t.getIntArray("Tree"+a);
                sizes.add(tree.length);
                assert Arrays.stream(tree).distinct().count()==tree.length;
                assert Arrays.stream(visible(t).getIntArray("Tree"+a)).sum()==0;
                assert !choose(d,a,-2);
                for(int r=1;r<=3;r++) assert choose(d,a,-r);
                assert !choose(d,a,0);
                for(int j=0;j<tree.length;j++) {
                    for(int k=0;k<45;k++) train(t,a,tree[j]);
                    assert choose(d,a,j)==(j<limit(tree.length));
                }
            }
            var saved=t.copy();
            seed(t,id);
            assert saved.equals(t);
        }
        assert sizes.equals(Set.of(3,4,5,6,7));
        var tag=new net.minecraft.nbt.CompoundTag();
        var look=new Vec3(1,0,0);
        tag.putInt("Rank6",1);
        var slow=Aerial.flight(tag,0,look,false);
        tag.putInt("Rank6",3);
        assert Aerial.flight(tag,0,look,false).x>slow.x;
        assert Aerial.flight(tag,0,new Vec3(0,-1,0),false).y<0;
        assert Aerial.stepCost(tag,true)==12 && Aerial.cooldown(tag,AIR)==40;
        tag.putInt("Owned7",510);
        assert Aerial.stepCost(tag,true)==6 && Aerial.cooldown(tag,AIR)==20;
        assert Aerial.step(tag,FLOW,look).x>Aerial.step(tag,0,look).x;
        System.out.println("PASS aerial migration, purchases and movement");
    }
}
