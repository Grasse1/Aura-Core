package com.yoroshi.fundamental;

import net.minecraft.client.gui.GuiGraphics;
import com.yoroshi.auracore.client.AuraPanel;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import static com.yoroshi.fundamental.Mastery.*;
import static com.yoroshi.fundamental.Fundamental.*;

final class MasteryScreen extends Screen {
    private static final int MINT=0x83F4D7, GOLD=0xFFDC98, TEXT=0xD0DFEA;
    private int x,y,tab=0,tech,page;
    private boolean abilities;
    private int quoted;
    private CompoundTag state;
    private Choice pending;
    private String question, benefit;
    private final String[] tabs={"Attributes","Basics","Principles","Aura Types"};
    private final boolean techniques;
    private int ticks;
    MasteryScreen(boolean techniques) {
        super(Component.literal(techniques?"Technique Paths":"Aura Mastery"));
        this.techniques=techniques;
        tab=techniques?1:0;
    }

    @Override public boolean isPauseScreen() { return false; }

    private void button(int u,int v,int w,String label,boolean enabled,Runnable action) {
        addRenderableWidget(AuraPanel.button(font,x+u,y+v,w,label,enabled,action));
    }

    private void confirm(Choice choice,String name,String effect) {
        pending=choice;
        quoted=choice.price();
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
        if(pending!=null && pending.technique()>=0 && quoted!=quote(pending.technique(),pending.slot())) pending=null;
        if(pending!=null) {
            button(42,151,105,"Cancel",true,()->{pending=null;init();});
            button(163,151,105,"Commit",true,()->{
                NET.sendToServer(pending);
                pending=null;
                init();
            });
            return;
        }
        for(int i=0;i<2;i++) {
            int k=techniques?i+1:i*3;
            button(8+149*i,28,145,(tab==k?"§b":"")+tabs[k],true,()->{
                tab=k;abilities=false;page=0;tech=k==2?4:0;init();
            });
        }
        if(tab==3) {
            if(Display.movesets!=null) button(92,139,126,abilities?"Equip moves":"Movesets",true,Display.movesets);
            button(92,164,126,abilities?"Back":"Abilities",state.contains("Primary"),()->{
                abilities=!abilities;page=0;init();
            });
            if(abilities) {
                button(20,164,50,"<",page>0,()->{page--;init();});
                button(240,164,50,">",state.contains("Ability"+(page*5+5)),()->{page++;init();});
            }
            return;
        }
        if(tab==0) {
            for(int i=0;i<STATS.length;i++) {
                int k=i;
                button(8+i/4*150,78+i%4*28,144,STATS[i]+"   "+state.getInt(STATS[i])+"   +",
                    state.getInt("Points")>state.getInt("Reserve"),()->confirm(new Choice(-1,k,1),STATS[k]+" +1",k<3?state.getString("Benefit"+k):BENEFITS[k]));
            }
            return;
        }
        int start=tab==1?0:4;
        for(int i=start;i<(tab==1?4:TECH.length);i++) {
            int k=i;
            button(8,71+(i-start)*25,83,(tech==i?"§b":"")+TECH[i],true,()->{tech=k;init();});
        }
        int[] tree=state.getIntArray("Tree"+tech);
        int rank=state.getInt("Stage"+tech);
        int free=state.getInt("Points")-state.getInt("Reserve");
        boolean locked=(tech==2 || tech==3) && !state.getBoolean("Testing") && Display.view.level()<10;
        if(tech>=6) {
            int chosen=state.getInt("AirChoice");
            boolean test=state.getBoolean("Testing");
            if(chosen==-1 || test) {
                button(102,67,92,test?"Test this":"Keep this",chosen!=tech,()->
                    confirm(new Choice(tech,-4,0),TECH[tech],test?"Temporary test selection":"Permanently locks "+TECH[13-tech]));
            }
            locked=chosen!=0 && chosen!=tech;
        }
        for(int r=1;r<=3;r++) {
            int step=r, fee=r*5;
            String label="I".repeat(r)+(rank>=r?"  +":"  "+fee+" pts");
            button(102,88+25*(r-1),92,label,!locked && rank+1==r &&
                free+(tech==0?state.getInt("Reserve"):0)>=fee,()->
                confirm(new Choice(tech,-step,fee),TECH[tech]+" "+"I".repeat(step),switch(tech) {
                    case 0 -> step==1?"Activate Flow":"Reduce sustained drain";
                    case 1 -> "Meditation recovery +"+(10+2*(step-1))+" per second";
                    case 2 -> "Sense within "+Practice.range(step)+" blocks";
                    case 3 -> "Base veil strength "+step+" / 5";
                    case 4 -> step==1?"Release a shockwave":"Increase knockback";
                    case 6 -> step==1?"Permanently locks Air Step":"Flight speed rank "+step;
                    case 7 -> step==1?"Permanently locks Flight":"Dash distance rank "+step;
                    default -> "Share up to "+(15+2*(step-1))+" aura";
                }));
        }
        int price=state.getInt("Cost"+tech);
        for(int i=0;i<tree.length;i++) {
            int slot=i,id=tree[i];
            boolean owned=id>0 && has(state,tech,id);
            String name=id==0?"???":PATHS[tech][id-1];
            button(209,branchY(i,tree.length),93,(owned?"§b+ ":"")+font.plainSubstrByWidth(name,owned?77:87),
                !locked && id>0 && !owned && rank==3 && count(state,tech)<limit(tree.length) && free>=price,
                ()->confirm(new Choice(tech,slot,price),name,EFFECT[tech][id-1]));
        }
    }

    private int quote(int technique,int slot) {
        if(slot==-4) return 0;
        return slot<0?(state.getInt("Stage"+technique)+1)*5:state.getInt("Cost"+technique);
    }

    private int branchY(int slot,int total) { return 119+18*slot-18*(total-1)/2; }

    private void text(GuiGraphics g,int u,int v,String s,int color) {
        g.drawString(font,s,x+u,y+v,color);
    }

    @Override public void tick() {
        ticks++;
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
        AuraPanel.draw(g,x,y,ticks+dt);
        text(g,28,11,getTitle().getString(),MINT);
        String summary="Lv "+Display.view.level()+"  "+(Display.view.level()==Practice.MAX_LEVEL?"MAX":Display.view.xp()+"/100 XP")+"  "+state.getInt("Points")+" pts";
        text(g,301-font.width(summary),11,summary,GOLD);
        if(pending!=null) {
            g.drawCenteredString(font,question,x+155,y+62,MINT);
            g.drawCenteredString(font,benefit,x+155,y+85,TEXT);
            g.drawCenteredString(font,pending.slot()==-4?"Confirm selection?":pending.technique()<0?"Spend one point permanently?":"Spend "+quoted+" points permanently?",x+155,y+116,GOLD);
        } else if(tab==3) {
            if(abilities) {
                g.drawCenteredString(font,"Abilities",x+155,y+58,MINT);
                if(!state.contains("Ability0")) g.drawCenteredString(font,"???",x+155,y+103,TEXT);
                for(int i=0;i<5;i++) g.drawCenteredString(font,font.plainSubstrByWidth(
                    state.getString("Ability"+(5*page+i)),270),x+155,y+72+i*13,TEXT);
            } else {
                text(g,20,65,state.contains("Primary")?"Awakened":"Dormant",MINT);
                text(g,20,97,"Primary",TEXT);
                text(g,165,97,"Secondary",TEXT);
                text(g,20,118,state.contains("Primary")?state.getString("Primary"):"???",GOLD);
                text(g,165,118,state.contains("Secondary")?state.getString("Secondary"):"???",GOLD);
            }
        } else if(tab==0) {
            text(g,10,56,"Physical gains slow after 100 points.",TEXT);
            text(g,10,187,state.getString("BaseCaps"),TEXT);
            text(g,10,204,"Spent points cannot be reset.",GOLD);
        } else {
            text(g,9,53,"Technique",TEXT);
            int rank=state.getInt("Stage"+tech);
            int n=state.getIntArray("Tree"+tech).length;
            boolean locked=(tech==2 || tech==3) && !state.getBoolean("Testing") && Display.view.level()<10;
            int air=state.getInt("AirChoice");
            text(g,102,53,tech>=6 && air!=0 && air!=tech?(air==-1?"Choose one":"Locked"):locked?"Level 10":rank==0?"Ranks":TECH[tech]+" "+"I".repeat(rank),MINT);
            if(tech>=6 && air==tech) {
                int amount=state.getInt("SkyProgress"+tech);
                int tier=AirMastery.tier(amount,tech);
                text(g,101,162,tier==0?"???":AirMastery.name(tech)+" "+"I".repeat(tier),tier==3?GOLD:MINT);
                if(amount>=0) {
                    int goal=AirMastery.goal(tech);
                    g.fill(x+102,y+174,x+194,y+177,0xFF354259);
                    g.fill(x+102,y+174,x+102+92*amount/goal,y+177,MINT);
                    text(g,102,181,amount+" / "+goal,TEXT);
                }
            }
            int line=0xFF567B89;
            g.fill(x+194,y+121,x+200,y+122,line);
            g.fill(x+199,y+branchY(0,n)+8,x+200,y+branchY(n-1,n)+9,line);
            for(int i=0;i<n;i++) g.fill(x+199,y+branchY(i,n)+8,x+209,y+branchY(i,n)+9,line);
            int used=count(state,tech),cap=state.getBoolean("Testing")?n:limit(n);
            text(g,9,205,"Paths  "+used+" / "+cap,GOLD);
            text(g,110,205,state.getInt("Reserve")>0?"5 pts reserved for Flow I":
                state.getBoolean("Testing")?"Test mode":used>=cap?"Limit reached":rank<3?"Rank III opens paths":"Next path  "+state.getInt("Cost"+tech)+" pts",MINT);
        }
        super.render(g,mx,my,dt);
        if(techniques && pending==null) {
            int[] tree=state.getIntArray("Tree"+tech);
            for(int i=0;i<tree.length;i++) {
                int top=y+branchY(i,tree.length);
                if(tree[i]>0 && mx>=x+209 && mx<x+302 && my>=top && my<top+17)
                    g.renderTooltip(font,Component.literal(EFFECT[tech][tree[i]-1]),mx,my);
            }
        }
    }
}
