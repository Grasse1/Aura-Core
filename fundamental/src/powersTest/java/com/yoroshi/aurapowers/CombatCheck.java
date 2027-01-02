package com.yoroshi.aurapowers;

import static com.yoroshi.aurapowers.Combat.*;

public class CombatCheck {
    public static void main(String[] args) {
        for(int i=0;i<3;i++) {
            assert slot(i,1,0)==i;
            assert slot(i,1,2)==i+3;
            assert slot(i,1,3)==i+3;
            for(int mods:new int[]{0,2}) {
                assert slot(i,0,mods)==-1;
                assert slot(i,2,mods)==-1;
            }
        }
        assert slot(-1,1,0)==-1 && slot(3,1,2)==-1;
        for(var move:Move.values()) {
            if(move==Move.EMPTY) continue;
            State state=new State();
            assert state.available(move,100);
            state.start(move,100,1);
            assert !state.available(move,100+move.cooldown-1);
            assert state.available(move,100+move.cooldown);
            for(var other:Move.values()) if(other!=move) assert state.available(other,100);
            state.start(move,200,0);
            assert state.available(move,200);
            state.start(move,300,2);
            assert state.ready[move.ordinal()]==300+2*move.cooldown;
        }
        var tag=new net.minecraft.nbt.CompoundTag();
        for(int i=0;i<6;i++) {
            assert equipped(tag,i)==Move.EMPTY;
            for(String old:java.util.List.of("PUNCH","JAB")) {
                tag.putString("Slot"+i,old);
                assert equipped(tag,i)==Move.EMPTY;
            }
        }
        tag.putString("Slot1","SWEEP");
        assert equipped(tag,1)==Move.EMPTY;
        var rolls=options(java.util.List.of(Awakening.Power.TIDE,Awakening.Power.FROST));
        assert rolls.equals(java.util.EnumSet.of(Move.EMPTY,Move.TIDE,Move.FROST));
        assert options(java.util.List.of(Awakening.Power.values())).size()==44;
        assert !assign(tag,-1,0) && !assign(tag,6,0) && !assign(tag,0,255);
        for(int slot=0;slot<6;slot++) for(var m:Move.values()) {
            assert assign(tag,slot,m.ordinal()) && equipped(tag.copy(),slot)==m;
        }
        var guard=new Guard.Meter();
        guard.hold(100);
        assert guard.block(103,10,false,0)==0 && guard.stamina==100;
        assert guard.block(104,10,false,0)==6;
        guard.lower();
        assert guard.block(105,10,false,0)==10;
        guard.hold(106);
        assert guard.block(106,10,true,0)==4;
        assert guard.block(107,10,true,100)==10 && guard.broken==147;
        guard.hold(120);
        assert !guard.raised(120);
        for(int tick=108;tick<=147;tick++) guard.tick(tick);
        assert guard.stamina==21;
        guard.hold(147);
        assert guard.raised(158) && !guard.raised(159);
        guard.hold(160);
        assert guard.block(160,1,false,100)==.45f;
        System.out.println("PASS editable slots, cooldowns, parry, break, recovery, timeout and mitigation");
    }
}
