package com.yoroshi.auracore.api;

/** Percent inputs, fractional MULTIPLY_TOTAL outputs. No player state or client dependency. */
public final class AuraAttributes {
    private AuraAttributes() {}

    public record Rates(double damage, double speed, double health, double toughness,
                        double damageCap, double speedCap) {}
    public record Bonuses(double damage, double speed, double health, double toughness) {}

    // Continuous with slope one at 100, then progressively smaller gains.
    public static double effective(int points) {
        return points <= 100 ? Math.max(0, points) : 20 * Math.sqrt(points) - 100;
    }

    public static Bonuses calculate(int strength, int speed, int endurance, boolean flow, Rates rates) {
        double attack = effective(strength) * rates.damage();
        double movement = effective(speed) * rates.speed();
        double defense = effective(endurance) / 100;
        return new Bonuses((flow ? attack : Math.min(attack, rates.damageCap())) / 100,
                (flow ? movement : Math.min(movement, rates.speedCap())) / 100,
                defense * rates.health(), defense * rates.toughness());
    }
}
