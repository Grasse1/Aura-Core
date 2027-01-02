package com.yoroshi.aurapowers;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import com.yoroshi.fundamental.Display;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="aurapowers",value=Dist.CLIENT)
public final class CombatKeys {
    private static final KeyMapping[] KEYS=new KeyMapping[3];
    private static KeyMapping editor;

    @Mod.EventBusSubscriber(modid="aurapowers",value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class Bindings {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent event) {
            Display.movesets=Movesets::open;
            editor=new KeyMapping("Open Aura Movesets",InputConstants.Type.KEYSYM,82,"Aura Powers");
            event.register(editor);
            Display.guardPose=player -> weights.getOrDefault(player.getId(),0)/4.0;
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
        if(editor!=null && event.getAction()==1 && editor.matches(event.getKey(),event.getScanCode())) {
            Movesets.open();
            return;
        }
        for(int i=0;i<KEYS.length;i++) {
            var binding=KEYS[i];
            if(binding==null || !binding.matches(event.getKey(),event.getScanCode())) continue;
            // Read GLFW modifiers on the press itself, even if Ctrl is released before the next tick.
            int slot=Combat.slot(i,event.getAction(),event.getModifiers());
            if(slot>=0) Combat.send(slot);
            return;
        }
    }

    static String name(int slot) { return KEYS[slot].getTranslatedKeyMessage().getString(); }
    private static boolean held;
    private static int pulse,clock,stamina=100;
    private static boolean broken;
    private static final Map<Integer,Integer> raised=new HashMap<>(),weights=new HashMap<>();
    private static Object world;

    static void pose(Combat.Pose m) {
        var player=Minecraft.getInstance().player;
        if(player==null) return;
        if(m.up()) raised.put(m.id(),clock+15);
        else raised.remove(m.id());
        if(m.id()==player.getId()) { stamina=m.stamina(); broken=m.broken(); }
    }

    @SubscribeEvent public static void tick(TickEvent.ClientTickEvent e) {
        if(e.phase!=TickEvent.Phase.END) return;
        var mc=Minecraft.getInstance();
        if(world!=mc.level) {
            world=mc.level;
            raised.clear(); weights.clear();
            held=broken=false; stamina=100;
        }
        if(mc.player==null || mc.level==null) return;
        clock++;
        boolean down=mc.screen==null && mc.isWindowActive() && !mc.isPaused()
            && mc.options.keyUse.isDown() && Guard.allowed(mc.player);
        if(down!=held || down && clock>=pulse) {
            Combat.channel.sendToServer(new Combat.Hold(down));
            held=down; pulse=clock+5;
        }
        raised.values().removeIf(end->end<=clock);
        for(int id:raised.keySet()) weights.putIfAbsent(id,0);
        weights.replaceAll((id,w)->raised.containsKey(id)?Math.min(4,w+1):w-1);
        weights.values().removeIf(w->w<=0);
    }

    @SubscribeEvent public static void hud(RenderGuiEvent.Post e) {
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.options.hideGui || mc.screen!=null || (!held && stamina==100)) return;
        int x=mc.getWindow().getGuiScaledWidth()/2,y=mc.getWindow().getGuiScaledHeight()/2+18;
        var g=e.getGuiGraphics();
        g.fill(x-31,y-1,x+31,y+4,0xBB091527);
        g.fill(x-30,y,x-30+60*stamina/100,y+3,broken?0xFFFF7369:0xFF83F4D7);
        if(broken || held) g.drawCenteredString(mc.font,broken?"Broken":"Guard",x,y+6,0xFFFFDC98);
    }
}
