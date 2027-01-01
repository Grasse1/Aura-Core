package com.yoroshi.auracore.api;

import net.minecraftforge.fml.ModList;
import java.util.function.DoubleUnaryOperator;

/** Shared transition for entering or leaving a pose. Load only on first use. */
public final class AuraMotion {
    private AuraMotion() {}
    private static final DoubleUnaryOperator CURVE = ModList.get().isLoaded("geckolib")
            ? Gecko.curve() : t -> t*t*(3-2*t);

    public static float ease(float progress) {
        if (progress <= 0) return 0;
        if (progress >= 1) return 1;
        return (float) CURVE.applyAsDouble(progress);
    }

    private static final class Gecko {
        static DoubleUnaryOperator curve() {
            return software.bernie.geckolib.core.animation.EasingType.EASE_IN_OUT_SINE
                    .buildTransformer(null)::get;
        }
    }
}
