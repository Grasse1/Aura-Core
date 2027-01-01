package com.yoroshi.auracore;

import static com.yoroshi.auracore.api.AuraAttributes.*;

public class AuraAttributesTest {
    public static void main(String[] args) {
        Rates rates=new Rates(.5,.15,.5,.5,30,10);
        assert calculate(100,100,100,false,rates).equals(new Bonuses(.3,.1,.5,.5));
        assert calculate(100,100,100,true,rates).equals(new Bonuses(.5,.15,.5,.5));
        assert calculate(-1,-1,-1,true,rates).equals(new Bonuses(0,0,0,0));
        assert effective(400)==300;
        for(int i=101;i<10000;i++) {
            assert effective(i)>effective(i-1);
            assert effective(i)-effective(i-1)<effective(i-1)-effective(i-2);
        }
    }
}
