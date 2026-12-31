package com.yoroshi.auracore.api;

import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;

/** Shared Forge capability handle for aura data attached to living entities. */
public final class AuraCapabilities {
    public static final Capability<IAuraData> ENTITY_AURA =
            CapabilityManager.get(new CapabilityToken<>() {});

    private AuraCapabilities() {}
}
