package com.yoroshi.auracore;

import net.minecraftforge.fml.common.Mod;

@Mod(AuraCore.MOD_ID)
public final class AuraCore {
    public static final String MOD_ID = "auracore";

    public AuraCore() {
        AuraSync.register();
    }
}

