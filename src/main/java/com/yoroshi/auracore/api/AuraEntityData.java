package com.yoroshi.auracore.api;

import net.minecraft.nbt.CompoundTag;

import java.util.Objects;

/** Default persistent implementation of the shared entity aura data contract. */
public final class AuraEntityData implements IAuraData {
    private final AuraEnergyStorage energy = new AuraEnergyStorage(100);
    private final CompoundTag extensions = new CompoundTag();

    @Override public AuraEnergyStorage getEnergyStorage() { return energy; }

    @Override public CompoundTag getExtensionData(String namespace) {
        Objects.requireNonNull(namespace, "namespace");
        if (namespace.isBlank()) throw new IllegalArgumentException("Namespace cannot be blank");
        return extensions.getCompound(namespace);
    }

    @Override public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.put("EnergyStorage", energy.serializeNBT());
        tag.put("Extensions", extensions.copy());
        return tag;
    }

    @Override public void deserializeNBT(CompoundTag tag) {
        if (tag.contains("EnergyStorage", 10)) energy.deserializeNBT(tag.getCompound("EnergyStorage"));
        extensions.copyFrom(tag.getCompound("Extensions"));
    }
}
