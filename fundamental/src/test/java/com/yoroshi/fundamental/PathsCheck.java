package com.yoroshi.fundamental;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import static com.yoroshi.fundamental.Practice.*;
import static com.yoroshi.fundamental.Mastery.*;

public class PathsCheck {
    public static void main(String[] args) {
        var id=UUID.randomUUID();
        for(int n=3;n<=7;n++) {
            var t=new CompoundTag();
            for(int i=0;i<6;i++) {
                t.putIntArray("Tree"+i,java.util.stream.IntStream.rangeClosed(1,n).toArray());
                t.putInt("Path"+i,n);
                t.putInt("Seen"+i,(1<<n)-1);
                t.putInt("Use"+i,300);
            }
            seed(t,id);
            for(int i=0;i<6;i++) {
                int[] tree=t.getIntArray("Tree"+i);
                assert tree.length>=n && Arrays.stream(tree).distinct().count()==tree.length;
                assert visible(t).getIntArray("Tree"+i)[0]==n && has(t,i,n);
                assert t.getInt("Use"+i)==300;
            }
            var saved=t.copy(); seed(t,id);assert saved.equals(t);
        }
        var t=new CompoundTag();
        seed(t,id);
        for(int i=0;i<6;i++) assert Arrays.stream(visible(t).getIntArray("Tree"+i)).sum()==0;
        for(int n=3;n<=20;n++) assert limit(n)==(n<=4?2:n<=6?3:4);
        for(int size=3;size<=7;size++) {
            var data=new com.yoroshi.auracore.api.AuraEntityData();
            var tag=stats(data);
            seed(tag,id);
            assert points(tag)==5 && !choose(data,-1,0) && !choose(data,1,-1);
            assert choose(data,0,-1) && points(tag)==0;
            tag.putInt("BonusPoints",5000);
            assert !choose(data,2,-1) && !choose(data,3,-1);
            setXP(tag,900);
            for(int i=0;i<6;i++) {
                tag.putIntArray("Tree"+i,java.util.stream.IntStream.rangeClosed(1,size).toArray());
                for(int j=0;j<300;j++) train(tag,i,1);
                assert stage(tag,i)==(i==0?1:0);
                assert !choose(data,i,-3);
                for(int r=stage(tag,i)+1;r<=3;r++) {
                    int before=points(tag);
                    assert choose(data,i,-r) && before-points(tag)==5*r;
                    assert !choose(data,i,-r);
                }
                assert !choose(data,i,0);
                for(int j=0;j<500;j++) train(tag,i,1);
                for(int j=0;j<size;j++) {
                    int before=points(tag);
                    boolean ok=choose(data,i,j);
                    assert ok==(j<limit(size));
                    assert before-points(tag)==(ok?25+15*j:0);
                    assert !choose(data,i,j);
                }
                assert count(tag,i)==limit(size);
            }
            var restored=new com.yoroshi.auracore.api.AuraEntityData();
            restored.deserializeNBT(data.serializeNBT().copy());
            seed(stats(restored),id);
            assert stats(restored).equals(tag);
        }
        remember(t,id);
        assert !recognizes(t,1,id) && recognizes(t.copy(),2,id) && recognizes(t,3,id);
        assert !recognizes(t,3,UUID.randomUUID());
        assert !visible(t).contains("Known");
        for(int i=0;i<256;i++) remember(t,UUID.randomUUID());
        assert !recognizes(t,3,id);
        assert range(1)==25 && range(2)==50 && range(3)==125;
        System.out.println("PASS migration, paths and recognition");
    }
}
