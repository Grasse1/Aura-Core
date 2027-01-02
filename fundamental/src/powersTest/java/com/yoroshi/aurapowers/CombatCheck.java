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
            State state=new State();
            assert state.available(move,100);
            state.start(move,100,1);
            assert !state.available(move,100+move.cooldown-1);
            assert state.available(move,100+move.cooldown);
            for(var other:Move.values()) if(other!=move) assert state.available(other,100);
            assert state.guardUntil==(move==Move.GUARD?120:0);
            state.start(move,200,0);
            assert state.available(move,200);
            state.start(move,300,2);
            assert state.ready[move.ordinal()]==300+2*move.cooldown;
        }
        System.out.println("PASS 6 combat slots, modifiers, repeats, cooldowns, guard window");
    }
}
