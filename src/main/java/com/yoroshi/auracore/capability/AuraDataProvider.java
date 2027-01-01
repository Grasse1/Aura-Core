package com.yoroshi.auracore.capability;

import com.yoroshi.auracore.api.AuraCapabilities;
import com.yoroshi.auracore.api.AuraEntityData;
import com.yoroshi.auracore.api.IAuraData;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public final class AuraDataProvider implements ICapabilitySerializable<CompoundTag> {
    private final AuraEntityData data = new AuraEntityData();
    private LazyOptional<IAuraData> optional = LazyOptional.of(() -> data);

    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull net.minecraftforge.common.capabilities.Capability<T> capability,
                                              @Nullable Direction side) {
        return AuraCapabilities.ENTITY_AURA.orEmpty(capability, optional);
    }

    @Override public CompoundTag serializeNBT() { return data.serializeNBT(); }
    @Override public void deserializeNBT(CompoundTag tag) { data.deserializeNBT(tag); }
    public void invalidate() {
        var old = optional;
        // Forge can revive the same provider during player cloning.
        optional = LazyOptional.of(() -> data);
        old.invalidate();
    }
}

