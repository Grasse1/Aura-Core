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
                assert tree.length==4 && Arrays.stream(tree).distinct().count()==4;
                assert visible(t).getIntArray("Tree"+i)[0]==n && path(t,i)==n;
                assert t.getInt("Use"+i)==300;
            }
            var saved=t.copy(); seed(t,id);assert saved.equals(t);
        }
        var t=new CompoundTag();
        seed(t,id);
        for(int i=0;i<6;i++) assert Arrays.equals(visible(t).getIntArray("Tree"+i),new int[4]);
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
