package com.yoroshi.fundamental;

public class SignalCheck {
    public static void main(String[] args) {
        double[] mobs={1,4,4,5,10,15,25};
        double combined=0;
        int previous=0;
        for(double strength:mobs) {
            int light=AuraSignal.light(strength);
            assert light>=previous;
            if(strength>=4) {
                assert light>=80;
                combined+=strength;
            }
            previous=light;
        }
        assert AuraSignal.player(300,false)>combined;
        assert AuraSignal.light(AuraSignal.player(300,false))>previous;
        assert AuraSignal.light(AuraSignal.player(300,true))<=255;
        assert AuraSignal.brighten(0x4080FF,242)>AuraSignal.brighten(0x4080FF,100);
        System.out.println("PASS sensing intensity");
    }
}
