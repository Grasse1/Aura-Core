package com.yoroshi.auracore.api;

import net.minecraftforge.fml.ModList;
import java.util.function.DoubleUnaryOperator;

/** Shared transition for entering or leaving a pose. Load only on first use. */
public final class AuraMotion {
    private AuraMotion() {}
    private static final DoubleUnaryOperator DEFAULT = t -> t*t*(3-2*t);
    private static volatile DoubleUnaryOperator curve = load();

    private static DoubleUnaryOperator load() {
        try {
            var mods = ModList.get();
            if (mods != null && mods.isLoaded("geckolib")) return Gecko.curve();
        } catch (RuntimeException | LinkageError failure) {
            warn(failure);
        }
        return DEFAULT;
    }

    private static void warn(Throwable failure) {
        System.getLogger(AuraMotion.class.getName()).log(System.Logger.Level.WARNING,
                "GeckoLib easing unavailable, using built-in animation", failure);
    }

    public static float ease(float progress) {
        if (!(progress > 0)) return 0;
        if (progress >= 1) return 1;
        try {
            double value = curve.applyAsDouble(progress);
            if (Double.isFinite(value)) return (float)Math.max(0, Math.min(1, value));
            throw new IllegalStateException("Non-finite easing result");
        } catch (RuntimeException | LinkageError failure) {
            curve = DEFAULT;
            warn(failure);
            return (float)DEFAULT.applyAsDouble(progress);
        }
    }

    private static final class Gecko {
        static DoubleUnaryOperator curve() {
            return software.bernie.geckolib.core.animation.EasingType.EASE_IN_OUT_SINE
                    .buildTransformer(null)::get;
        }
    }
}
