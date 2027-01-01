package com.yoroshi.auracore.client;

import com.yoroshi.auracore.AuraCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=AuraCore.MOD_ID,value=Dist.CLIENT)
public final class HealthHud {
    private HealthHud() {}

    @SubscribeEvent(priority=EventPriority.LOW)
    public static void replaceHearts(RenderGuiOverlayEvent.Pre event) {
        if(!event.getOverlay().id().equals(VanillaGuiOverlay.PLAYER_HEALTH.id())) return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.options.hideGui || !(mc.gui instanceof ForgeGui gui) || !gui.shouldDrawSurvivalElements()
                || !(mc.getCameraEntity() instanceof Player player) || player.isSpectator()) return;
        GuiGraphics g=event.getGuiGraphics();
        int x=g.guiWidth()/2-91, y=g.guiHeight()-gui.leftHeight-3;
        event.setCanceled(true);
        gui.leftHeight+=13;
        draw(g,mc.font,player,x,y);
    }

    static void draw(GuiGraphics g,net.minecraft.client.gui.Font font,Player player,int x,int y) {
        float max=player.getMaxHealth();
        int fill=HealthGauge.width(player.getHealth(),max);
        int red=0xFFA72841, shine=0xFFFE7179;
        if(player.hasEffect(MobEffects.WITHER)) {
            red=0xFF493B60; shine=0xFFB59AD3;
        } else if(player.hasEffect(MobEffects.POISON)) {
            red=0xFF45671E; shine=0xFFA7DA50;
        } else if(player.isFullyFrozen()) {
            red=0xFF225B88; shine=0xFF80E0FF;
        }
        g.fill(x,y,x+81,y+12,player.hurtTime>5?0xFFFFBBBB:0xFF090D16);
        g.fill(x+1,y+1,x+80,y+11,0xFF42212C);
        if(fill>0) {
            g.fill(x+1,y+1,x+1+fill,y+11,red);
            g.fill(x+1,y+1,x+1+fill,y+2,shine);
        }
        String health=HealthGauge.label(player.getHealth(),max);
        String shield=HealthGauge.shield(player.getAbsorptionAmount());
        int available=75;
        int label=font.width(health), bonus=font.width(shield);
        int left=x+3;
        if(label+bonus+font.width("HP")+5<=available) {
            g.drawString(font,"HP",left,y+2,0xFFFFFFFF);
            left+=font.width("HP")+2;
        }
        if(!shield.isEmpty()) {
            int room=x+76-left-label;
            if(bonus>room) shield="+";
            g.drawString(font,shield,x+78-font.width(shield),y+2,0xFFFFDA72);
        }
        int right=x+78-(shield.isEmpty()?0:font.width(shield)+2);
        g.drawString(font,health,left+Math.max(0,(right-left-label)/2),y+2,0xFFFFFFFF);
    }
}
