package com.yoroshi.auracore.client;

// Run with java -ea after compiling this and HealthGauge with Java 17.
public final class HealthGaugeTest {
    public static void main(String[] args) {
        assert HealthGauge.label(20,20).equals("100/100");
        assert HealthGauge.label(19.6f,20).equals("98/100");
        assert HealthGauge.label(20,20).equals("100/100");
        assert HealthGauge.label(0,20).equals("0/100");
        assert HealthGauge.label(1,0).equals("0/0");
        assert HealthGauge.label(.01f,200).equals("1/1000");
        assert HealthGauge.label(50,20).equals("100/100");
        assert HealthGauge.width(20,20.02f)==79;
        assert HealthGauge.width(10.01f,20.02f)==40;
        assert HealthGauge.width(0,20)==0;
        assert HealthGauge.width(1,0)==0;
        assert HealthGauge.width(50,20)==79;
        assert HealthGauge.shield(4).equals("+20");
        assert HealthGauge.shield(2.5f).equals("+12.5");
        assert HealthGauge.shield(0).isEmpty();
        assert HealthGauge.label(20,20.1f).equals("100/100.5");
        assert HealthGauge.label(20.1f,20.1f).equals("100.5/100.5");
        assert HealthGauge.label(20.6f,21).equals("103/105");
        assert HealthGauge.label(21,21).equals("105/105");
        for(int i=0;i<=10000;i++) {
            float max=(float)(20*(1+i*.01));
            assert HealthGauge.width(max,max)==79;
            String[] parts=HealthGauge.label(max,max).split("/");
            assert parts[0].equals(parts[1]) && Math.abs(Float.parseFloat(parts[1])-5*max)<.51;
        }
    }
}
