package com.yoroshi.aurapowers;

import com.yoroshi.auracore.client.AuraPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import static com.yoroshi.aurapowers.Combat.Move;

final class Movesets extends Screen {
    private final Screen parent;
    private int x,y,slot;
    private int[] layout,allowed;
    private int page;
    Movesets(Screen parent) { super(Component.literal("Movesets")); this.parent=parent; }
    static void open() {
        var mc=Minecraft.getInstance();
        mc.setScreen(new Movesets(mc.screen));
        Combat.edit(-1,0);
    }
    static void receive(int[] slots,int[] allowed) {
        if(!(Minecraft.getInstance().screen instanceof Movesets s) || slots.length!=6) return;
        for(int id:slots) if(id<0 || id>=Move.values().length) return;
        for(int id:allowed) if(id<0 || id>=Move.values().length) return;
        s.allowed=allowed;
        s.page=Math.min(s.page,Math.max(0,(allowed.length-1)/5));
        s.layout=slots;
        s.rebuildWidgets();
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override protected void init() {
        x=(width-310)/2; y=(height-224)/2;
        addRenderableWidget(AuraPanel.button(font,x+237,y+24,65,"Done",true,this::onClose));
        if(layout==null) return;
        for(int i=0;i<6;i++) {
            int j=i;
            String key=(i>=3?"Ctrl+":"")+CombatKeys.name(i%3);
            String name=key+"  "+Move.values()[layout[i]].label;
            addRenderableWidget(AuraPanel.button(font,x+9,y+55+i*23,132,
                (slot==i?"§b":"")+font.plainSubstrByWidth(name,122),true,()->{slot=j; rebuildWidgets();}));
        }
        for(int row=0;row<5 && page*5+row<allowed.length;row++) {
            int i=allowed[page*5+row];
            addRenderableWidget(AuraPanel.button(font,x+150,y+55+row*23,151,
                Move.values()[i].label,layout[slot]!=i,()->Combat.edit(slot,i)));
        }
        if(allowed.length>5) {
            addRenderableWidget(AuraPanel.button(font,x+150,y+170,66,"<",page>0,()->{page--;rebuildWidgets();}));
            addRenderableWidget(AuraPanel.button(font,x+235,y+170,66,">",page*5+5<allowed.length,()->{page++;rebuildWidgets();}));
        }
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        renderBackground(g);
        AuraPanel.draw(g,x,y,minecraft.player==null?0:minecraft.player.tickCount+dt);
        g.drawString(font,"MOVESETS",x+28,y+10,0xFF83F4D7);
        g.drawString(font,"Slot",x+12,y+31,0xFFFFDC98);
        g.drawString(font,"Replace with",x+151,y+31,0xFFFFDC98);
        if(layout!=null) {
            Move move=Move.values()[layout[slot]];
            g.drawString(font,move.label+"   /   "+move.cost+" aura   /   "+move.cooldown/20f+" s",x+10,y+205,0xFF83F4D7);
            if(allowed.length<=5) g.drawString(font,"M2   Guard",x+153,y+177,0xFFFFDC98);
        }
        super.render(g,mx,my,dt);
    }
}
