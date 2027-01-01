package com.yoroshi.auracore.event;

import com.yoroshi.auracore.api.AuraDataAccess;
import com.yoroshi.auracore.api.AuraProfile;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="auracore")
public final class BiologyEvents {
    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if(event.getLevel().isClientSide || !(event.getEntity() instanceof LivingEntity living)) return;
        AuraDataAccess.withData(living,data ->
            AuraProfile.initialize(data,living instanceof Player,living.getMaxHealth()));
    }
}
