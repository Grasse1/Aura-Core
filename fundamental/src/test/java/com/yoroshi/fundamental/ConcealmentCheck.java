package com.yoroshi.fundamental;

import net.minecraft.nbt.CompoundTag;
import static com.yoroshi.fundamental.Concealment.*;
import static com.yoroshi.fundamental.Concealment.Reading.*;

public class ConcealmentCheck {
    public static void main(String[] args) {
        for(int rank=1;rank<=3;rank++) {
            assert power(rank,false,false,0)==rank;
            assert power(rank,false,true,0)==rank+1;
            assert power(rank,true,false,0)==rank-1;
            assert power(rank,false,true,7)<=5;
            for(int sense=0;sense<=4;sense++) {
                assert read(sense,rank,0,1)==OPEN;
                if(sense<=rank) assert read(sense,rank,0,0)==HIDDEN;
                else {
                    int r=8*(sense-rank);
                    assert read(sense,rank,r*r,0)==TRACE;
                    assert read(sense,rank,r*r+1,0)==HIDDEN;
                }
            }
        }
        var tag=new CompoundTag();
        expose(tag,60);
        expose(tag,20);
        var saved=tag.copy();
        for(int i=0;i<59;i++) tick(saved);
        assert read(1,3,100,saved.getInt("Exposure"))==OPEN;
        tick(saved);
        assert read(1,3,100,saved.getInt("Exposure"))==HIDDEN;
        System.out.println("PASS veil power, distance, exposure and persistence");
    }
}
