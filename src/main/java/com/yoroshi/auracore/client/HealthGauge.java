package com.yoroshi.auracore.client;

final class HealthGauge {
    static final int INNER=79;

    static int width(float current,float maximum) {
        if(!(maximum>0) || !(current>0)) return 0;
        // Round tiny capacity upgrades to the same pixel at full health.
        return Math.max(1,Math.round(INNER*Math.min(1f,current/maximum)));
    }

    static String label(float current,float maximum) {
        if(!(maximum>0)) return "0/0";
        // Vanilla's 20 HP maps to 100. Keep tenths while they fit beside absorption.
        int scale=maximum<200 ? 10 : 1;
        int max=Math.max(1,Math.round(maximum*5*scale));
        int hp=!(current>0)?0:current>=maximum?max:
                Math.max(1,Math.min(max-1,Math.round(current*5*scale)));
        return number(hp,scale)+"/"+number(max,scale);
    }

    private static String number(int units,int scale) {
        return units%scale==0 ? Integer.toString(units/scale) : units/scale+"."+units%scale;
    }

    static String shield(float absorption) {
        if(!(absorption>0)) return "";
        int tenths=Math.max(1,Math.round(absorption*50));
        return "+"+tenths/10+(tenths%10==0?"":"."+tenths%10);
    }
}
