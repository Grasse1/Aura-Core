package com.yoroshi.fundamental;

/** Animation timing in client ticks, independent of the camera and frame rate. */
public final class Meditation {
    private Meditation() {}
    static final int DURATION=12;

    static int step(int current,boolean resting) {
        return resting ? Math.min(DURATION,current+1) : Math.max(0,current-1);
    }

    static float weight(int ticks) {
        float t=(float)ticks/DURATION;
        return com.yoroshi.auracore.api.AuraMotion.ease(t);
    }

    public static float breath(float ticks) {
        return (float)Math.sin(ticks*Math.PI/40);
    }
}
