package com.yoroshi.auracore.api;

import net.minecraft.nbt.CompoundTag;

/**
 * Persistent, entity-owned aura data shared by Aura ecosystem modules.
 * The core deliberately does not decide regeneration, aptitude, powers or skills.
 */
public interface IAuraData {
    AuraEnergyStorage getEnergyStorage();

    /** Namespaced extension data owned by an addon, e.g. "aurapowers". */
    CompoundTag getExtensionData(String namespace);

    CompoundTag serializeNBT();
    void deserializeNBT(CompoundTag tag);
}
