package com.yoroshi.fundamental;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import static com.yoroshi.fundamental.Mastery.*;
import static com.yoroshi.fundamental.Fundamental.*;

final class MasteryScreen extends Screen {
    private static final int MINT=0x83F4D7, GOLD=0xFFDC98, TEXT=0xD0DFEA;
    private int x,y,tab=1,tech;
    private CompoundTag state;
    private Choice pending;
    private String question, benefit;
    private final String[] tabs={"Attributes","Basics","Principles"};
    MasteryScreen() { super(Component.literal("Aura Mastery")); }

    @Override public boolean isPauseScreen() { return false; }

    private void button(int u,int v,int w,String label,boolean enabled,Runnable action) {
        var b=Button.builder(Component.literal(label),ignored -> action.run())
            .bounds(x+u,y+v,w,17).build();
        b.active=enabled;
        addRenderableWidget(b);
    }

    private void confirm(Choice choice,String name,String effect) {
        pending=choice;
        question=name;
        benefit=effect;
        init();
    }

    @Override protected void init() {
        clearWidgets();
        if(Display.view==null) return;
        state=Display.view.mastery();
        x=(width-310)/2;
        y=(height-224)/2;
        if(pending!=null) {
            button(42,151,105,"Cancel",true,()->{pending=null;init();});
            button(163,151,105,"Commit",true,()->{
                NET.sendToServer(pending);
                pending=null;
                init();
            });
            return;
        }
        for(int i=0;i<3;i++) {
            int k=i;
            button(8+99*i,28,96,(tab==i?"§b":"")+tabs[i],true,()->{
                tab=k;tech=k==2?4:0;init();
            });
        }
        if(tab==0) {
            for(int i=0;i<8;i++) {
                int k=i;
                button(8+i/4*150,78+i%4*28,144,STATS[i]+"   "+state.getInt(STATS[i])+"   +",
                    state.getInt("Points")>0,()->confirm(new Choice(-1,k),STATS[k]+" +1",BENEFITS[k]));
            }
            return;
        }
        int start=tab==1?0:4;
        for(int i=start;i<(tab==1?4:6);i++) {
            int k=i;
            button(8,71+(i-start)*25,83,(tech==i?"§b":"")+TECH[i],true,()->{tech=k;init();});
        }
        int[] tree=state.getIntArray("Tree"+tech);
        int chosen=path(state,tech);
        for(int i=0;i<tree.length;i++) {
            int slot=i,id=tree[i];
            String name=id==0?"???":PATHS[tech][id-1];
            button(209,branchY(i,tree.length),93,(id!=0 && id==chosen?"§b":"")+name,
                id>0 && chosen==0,()->confirm(new Choice(tech,slot),name,EFFECT[tech][id-1]));
        }
    }

    private int branchY(int slot,int total) { return 119+19*slot-19*(total-1)/2; }

    private void text(GuiGraphics g,int u,int v,String s,int color) {
        g.drawString(font,s,x+u,y+v,color);
    }

    @Override public void tick() {
        if(Display.view==null || minecraft.player==null || !minecraft.player.isAlive()) onClose();
        else if(!state.equals(Display.view.mastery())) init();
    }

    @Override public boolean keyPressed(int key,int scan,int mods) {
        if(key==256 && pending!=null) { pending=null;init();return true; }
        return super.keyPressed(key,scan,mods);
    }

    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        if(state==null || Display.view==null) return;
        renderBackground(g);
        g.fill(x,y,x+310,y+224,0xFA0D1929);
        g.fill(x,y,x+310,y+2,0xFF75E9D3);
        text(g,9,11,"Aura Mastery",MINT);
        text(g,139,11,"Lv "+Display.view.level()+"   "+Display.view.xp()+"/100 XP   "+state.getInt("Points")+" pts",GOLD);
        if(pending!=null) {
            g.drawCenteredString(font,question,x+155,y+62,MINT);
            g.drawCenteredString(font,benefit,x+155,y+85,TEXT);
            g.drawCenteredString(font,pending.technique()<0?"Spend one point permanently?":"Permanently lock the other paths here?",x+155,y+116,GOLD);
        } else if(tab==0) {
            text(g,10,56,"Select an attribute to review its effect.",TEXT);
            text(g,10,204,"Spent points cannot be reset.",GOLD);
        } else {
            text(g,9,53,"Technique",TEXT);
            int rank=state.getInt("Stage"+tech), chosen=path(state,tech);
            int n=state.getIntArray("Tree"+tech).length;
            text(g,101,53,TECH[tech]+(rank==0?"   Locked":"   "+"I".repeat(rank)),MINT);
            int line=0xFF567B89;
            g.fill(x+101,y+127,x+200,y+128,line);
            g.fill(x+199,y+branchY(0,n)+8,x+200,y+branchY(n-1,n)+9,line);
            for(int i=0;i<n;i++) g.fill(x+199,y+branchY(i,n)+8,x+209,y+branchY(i,n)+9,line);
            for(int i=0;i<3;i++) {
                int u=x+101+i*32;
                g.fill(u,y+118,u+25,y+137,i<rank?0xFF165550:0xFF28364C);
                g.drawCenteredString(font,"I".repeat(i+1),u+12,y+124,i<rank?MINT:TEXT);
            }
            text(g,9,205,chosen==0?"No path chosen":"Chosen  "+PATHS[tech][chosen-1],GOLD);
            if(chosen>0) text(g,140,205,EFFECT[tech][chosen-1],TEXT);
        }
        super.render(g,mx,my,dt);
    }
}
