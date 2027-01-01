package com.yoroshi.auracore.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/** Client-only shared frame and controls for Aura screens. */
public final class AuraPanel {
    private AuraPanel() {}

    public static void draw(GuiGraphics g,int x,int y,float time) {
        g.fill(x-3,y-3,x+313,y+227,0xA8070719);
        g.fill(x,y,x+310,y+224,0xFF536096);
        g.fillGradient(x+1,y+1,x+309,y+223,0xFF1F2043,0xFF080E22);
        g.fillGradient(x+2,y+47,x+308,y+198,0xFF10192F,0xFF171832);
        g.fill(x+6,y+199,x+304,y+200,0xFF554774);
        for(int side:new int[]{-1,1}) {
            int edge=x+(side==1?0:309);
            for(int row:new int[]{y,y+223}) {
                int end=edge+side*35;
                g.fill(Math.min(edge,end),row,Math.max(edge,end)+1,row+1,0xFFFFD59A);
                for(int i=0;i<9;i++) {
                    int u=edge+i*side,v=row+(row==y?i:-i);
                    g.fill(u,v,u+1,v+1,0xFFE5B775);
                }
            }
        }
        int cx=x+155,cy=y+121;
        for(int i=0;i<72;i++) {
            double a=i*Math.PI/36+time*.003;
            int r=i%6==0?63:59;
            int u=cx+(int)(Math.cos(a)*r),v=cy+(int)(Math.sin(a)*r);
            g.fill(u,v,u+2,v+2,i%6==0?0x8064C7E4:0x544673AB);
        }
        for(int i=-5;i<=5;i++) {
            int half=5-Math.abs(i);
            g.fill(x+16-half,y+15+i,x+17+half,y+16+i,Math.abs(i)<3?0xFF93FFEF:0xFFAB9AFF);
        }
    }

    public static Button button(Font font,int x,int y,int width,String text,boolean enabled,Runnable action) {
        Button button=new Button(x,y,width,17,Component.literal(text),b -> action.run(),supplier -> supplier.get()) {
            @Override public void renderWidget(GuiGraphics g,int mx,int my,float dt) {
                boolean lit=active && isHoveredOrFocused();
                int u=getX(),v=getY(),w=getWidth();
                g.fill(u,v,u+w,v+17,lit?0xFF88EEDB:active?0xFF515986:0xFF303552);
                g.fillGradient(u+1,v+1,u+w-1,v+16,lit?0xFF23566A:0xFF293050,0xFF141B33);
                if(lit) g.fill(u,v+3,u+2,v+14,0xFFFFCE82);
                g.drawCenteredString(font,getMessage(),u+w/2,v+5,active?0xFFEDF7FF:0xFF929EBD);
            }
        };
        button.active=enabled;
        return button;
    }
}
