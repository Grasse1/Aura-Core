package com.yoroshi.auracore.client;

final class HealthGauge {
    static final int INNER=79;

    static int width(float current,float maximum) {
        if(!(maximum>0) || !(current>0)) return 0;
        // Round tiny capacity upgrades to the same pixel at full health.
        return Math.max(1,Math.round(INNER*Math.min(1f,current/maximum)));
    }

    static String label(float current,float maximum) {
        if(!(current>0) || !(maximum>0)) return "0/100";
        if(current>=maximum) return "100/100";
        // Reserve zero for death and 100 for true full health.
        int units=Math.round(100f*current/maximum);
        return Math.max(1,Math.min(99,units))+"/100";
    }

    static String shield(float absorption) {
        if(!(absorption>0)) return "";
        int tenths=Math.max(1,Math.round(absorption*10));
        return "+"+tenths/10+(tenths%10==0?"":"."+tenths%10);
    }
}
