package com.yoroshi.auracore.api;

/**
 * Server-authoritative aura energy storage contract.
 * Amounts are nonnegative integer units.
 * Implementations must keep stored energy between zero and capacity.
 */
public interface AuraEnergy {
    int getEnergy();
    int getCapacity();

    /** Returns the amount actually accepted. */
    int receive(int amount, boolean simulate);

    /** Returns the amount actually extracted. */
    int extract(int amount, boolean simulate);
}
