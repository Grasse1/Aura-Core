package com.yoroshi.auracore.event;

import com.yoroshi.auracore.AuraCore;
import com.yoroshi.auracore.api.AuraDataAccess;
import com.yoroshi.auracore.api.IAuraData;
import com.yoroshi.auracore.capability.AuraDataProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;

@Mod.EventBusSubscriber(modid = AuraCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class AuraCapabilityEvents {
    private AuraCapabilityEvents() {}

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(IAuraData.class);
    }

    @Mod.EventBusSubscriber(modid = AuraCore.MOD_ID)
    public static final class ForgeEvents {
        @SubscribeEvent
        public static void clonePlayer(PlayerEvent.Clone event) {
            if (event.getEntity().level().isClientSide) return;
            var original = event.getOriginal();
            original.reviveCaps();
            try {
                AuraDataAccess.withData(original, source ->
                    AuraDataAccess.withData(event.getEntity(), target ->
                        target.deserializeNBT(source.serializeNBT())));
            } finally {
                original.invalidateCaps();
            }
        }

        @SubscribeEvent
        public static void attach(AttachCapabilitiesEvent<Entity> event) {
            if (!(event.getObject() instanceof LivingEntity)) return;
            AuraDataProvider provider = new AuraDataProvider();
            event.addCapability(new ResourceLocation(AuraCore.MOD_ID, "entity_aura"), provider);
            event.addListener(provider::invalidate);
        }
    }
}

