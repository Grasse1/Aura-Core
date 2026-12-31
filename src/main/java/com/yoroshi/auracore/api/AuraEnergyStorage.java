package com.yoroshi.auracore.api;

import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.util.INBTSerializable;

public final class AuraEnergyStorage implements AuraEnergy, INBTSerializable<CompoundTag> {
    private int energy;
    private int capacity;

    public AuraEnergyStorage(int capacity) {
        setCapacity(capacity);
    }

    @Override public int getEnergy() { return energy; }
    @Override public int getCapacity() { return capacity; }

    public void setCapacity(int capacity) {
        if (capacity < 0) throw new IllegalArgumentException("Negative capacity");
        this.capacity = capacity;
        energy = Math.min(energy, capacity);
    }

    @Override public int receive(int amount, boolean simulate) {
        int accepted = Math.min(Math.max(0, amount), capacity - energy);
        if (!simulate) energy += accepted;
        return accepted;
    }

    @Override public int extract(int amount, boolean simulate) {
        int extracted = Math.min(Math.max(0, amount), energy);
        if (!simulate) energy -= extracted;
        return extracted;
    }

    @Override public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Capacity", capacity);
        tag.putInt("Energy", energy);
        return tag;
    }

    @Override public void deserializeNBT(CompoundTag tag) {
        capacity = Math.max(0, tag.getInt("Capacity"));
        energy = Math.max(0, Math.min(capacity, tag.getInt("Energy")));
    }
}
