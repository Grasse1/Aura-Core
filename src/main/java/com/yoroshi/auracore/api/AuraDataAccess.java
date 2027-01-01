package com.yoroshi.auracore.api;

import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.common.util.LazyOptional;

/** Convenience accessors for addon mods reading entity aura data. */
public final class AuraDataAccess {
    private AuraDataAccess() {}

    public static LazyOptional<IAuraData> get(LivingEntity entity) {
        return entity.getCapability(AuraCapabilities.ENTITY_AURA);
    }

    public static void withData(LivingEntity entity, java.util.function.Consumer<IAuraData> action) {
        get(entity).ifPresent(action::accept);
    }
}

