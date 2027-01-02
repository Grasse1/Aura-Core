package com.yoroshi.aurapowers;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="aurapowers",value=Dist.CLIENT)
public final class CombatKeys {
    private static final KeyMapping[] KEYS=new KeyMapping[3];

    @Mod.EventBusSubscriber(modid="aurapowers",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class Bindings {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            for(int i=0;i<KEYS.length;i++) {
                KEYS[i]=new KeyMapping("Combat "+(i+1)+" / Ctrl alternate",
                    InputConstants.Type.KEYSYM,"ZXC".charAt(i),"Aura Powers");
                event.register(KEYS[i]);
            }
        }
    }

    @SubscribeEvent
    public static void key(InputEvent.Key event) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.screen!=null || !mc.isWindowActive() || mc.isPaused()) return;
        for(int i=0;i<KEYS.length;i++) {
            var binding=KEYS[i];
            if(binding==null || !binding.matches(event.getKey(),event.getScanCode())) continue;
            // Read GLFW modifiers on the press itself, even if Ctrl is released before the next tick.
            int slot=Combat.slot(i,event.getAction(),event.getModifiers());
            if(slot>=0) Combat.send(slot);
            return;
        }
    }
}
