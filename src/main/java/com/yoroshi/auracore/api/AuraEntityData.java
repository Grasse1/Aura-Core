package com.yoroshi.auracore.api;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.Objects;

/** Default persistent implementation of the shared entity aura data contract. */
public final class AuraEntityData implements IAuraData {
    private final AuraEnergyStorage energy = new AuraEnergyStorage(0);
    private CompoundTag extensions = new CompoundTag();

    @Override public AuraEnergyStorage getEnergyStorage() { return energy; }

    @Override public CompoundTag getExtensionData(String namespace) {
        Objects.requireNonNull(namespace, "namespace");
        if (namespace.isBlank()) throw new IllegalArgumentException("Namespace cannot be blank");
        if (!extensions.contains(namespace, Tag.TAG_COMPOUND)) {
            extensions.put(namespace, new CompoundTag());
        }
        return extensions.getCompound(namespace);
    }

    @Override public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.put("EnergyStorage", energy.serializeNBT());
        tag.put("Extensions", extensions.copy());
        return tag;
    }

    @Override public void deserializeNBT(CompoundTag tag) {
        energy.deserializeNBT(tag.getCompound("EnergyStorage"));
        extensions = tag.getCompound("Extensions").copy();
    }
}
