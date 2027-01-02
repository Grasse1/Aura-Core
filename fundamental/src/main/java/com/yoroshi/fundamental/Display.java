package com.yoroshi.fundamental;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import java.util.*;
import static com.yoroshi.fundamental.Fundamental.*;

@Mod.EventBusSubscriber(modid=ID,value=Dist.CLIENT)
public final class Display {
    public static Runnable movesets;
    public static java.util.function.ToDoubleFunction<net.minecraft.world.entity.LivingEntity> guardPose=entity -> 0;
    private static final Minecraft MC=Minecraft.getInstance();
    private static final List<KeyMapping> keys=new ArrayList<>();
    static View view;

    private static final Map<Integer,Integer> waves=new HashMap<>();
    private static final Map<UUID,Integer> settling=new HashMap<>();
    public static float meditation(net.minecraft.world.entity.LivingEntity player) {
        if(player.getDeltaMovement().horizontalDistanceSqr()>.0001) return 0;
        return Meditation.weight(settling.getOrDefault(player.getUUID(),0));
    }

    private static void settle() {
        Set<UUID> active=new HashSet<>();
        if(view!=null) {
            active.addAll(view.seated());
            if((view.flags()&8)!=0 && MC.player.isAlive()) active.add(MC.player.getUUID());
        }
        for(UUID id:active) settling.putIfAbsent(id,0);
        settling.replaceAll((id,t) -> Meditation.step(t,active.contains(id)));
        settling.values().removeIf(t -> t<=0);

    }
    private static int clock, warningUntil;
    private static Vec3 threat;
    private static String bearing(Vec3 pos) {
        Vec3 dir=pos.subtract(MC.player.position()).multiply(1,0,1).normalize();
        Vec3 look=Vec3.directionFromRotation(0,MC.player.getYRot());
        return look.dot(dir)>0.7?"ahead":look.dot(dir)<-0.7?"behind":look.cross(dir).y>0?"left":"right";
    }

    private static void checkShots() {
        var p=MC.player;
        if(view==null || (view.flags()&2)==0) { threat=null; return; }
        var center=p.getBoundingBox().getCenter();
        for(var shot:MC.level.getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class,
                p.getBoundingBox().inflate(Mastery.has(view.mastery(),2,8)?34:Mastery.has(view.mastery(),2,3)?26:view.senseRank()==1?8:16))) {
            if(shot.getOwner()==p || !Practice.incoming(shot.position().subtract(center),
                    shot.getDeltaMovement().subtract(p.getDeltaMovement()).scale(Mastery.has(view.mastery(),2,3)?1.6:1))) continue;
            threat=shot.position();
            warningUntil=clock+8;
            break;
        }
    }

    @Mod.EventBusSubscriber(modid=ID,value=Dist.CLIENT,bus=Mod.EventBusSubscriber.Bus.MOD)
    public static class Bindings {
        @SubscribeEvent
        public static void register(RegisterKeyMappingsEvent e) {
            String[] names={"Aura flow","Sensing","Concealment","Meditation","Burst","Transfer","Aura Mastery","Technique Paths"};
            String defaults="GHJMBVKN";
            for(int i=0;i<names.length;i++) {
                var key=new KeyMapping(names[i],InputConstants.Type.KEYSYM,defaults.charAt(i),"Aura Fundamental");
                keys.add(key);
                e.register(key);
            }
        }
    }

    @SubscribeEvent
    public static void breakSpeed(net.minecraftforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        if(view!=null && event.getEntity()==MC.player)
            Practice.boostMining(event,view.mastery().getInt("Strength"));
    }

    private static final Aerial.Jumps jumps=new Aerial.Jumps();
    static void receive(View v) {
        view=v;
        for(var t:v.traces()) if(t.burst()) waves.putIfAbsent(t.id(),clock);
    }

    @SubscribeEvent
    public static void leave(ClientPlayerNetworkEvent.LoggingOut e) {
        view=null;
        jumps.reset();
        threat=null;

        waves.clear();
        settling.clear();
    }

    @SubscribeEvent
    public static void input(TickEvent.ClientTickEvent e) {
        if(e.phase!=TickEvent.Phase.END) return;
        if(MC.player==null || MC.isPaused()) { jumps.reset(); return; }
        var player=MC.player;
        if(view==null || MC.screen!=null || !MC.isWindowActive() || !player.isAlive()
                || player.getAbilities().mayfly || player.isPassenger() || player.isFallFlying()
                || player.isInWater() || player.isInLava()) jumps.reset();
        else {
            Action jump=jumps.update(view.mastery().getInt("AirChoice"),MC.options.keyJump.isDown(),player.onGround());
            if(jump!=null) NET.sendToServer(jump);
        }
        clock++;
        settle();
        checkShots();
        waves.values().removeIf(start -> clock-start>17);
        for(int i=0;i<keys.size();i++) while(keys.get(i).consumeClick()) {
            if(MC.screen!=null) continue;
            if(i>=6) { if(view!=null) MC.setScreen(new MasteryScreen(i==7)); }
            else NET.sendToServer(Action.values()[i]);
        }
    }

    @SubscribeEvent
    public static void hud(RenderGuiOverlayEvent.Post e) {
        if(MC.screen instanceof MasteryScreen || !e.getOverlay().id().equals(net.minecraftforge.client.gui.overlay.VanillaGuiOverlay.HOTBAR.id())
                || MC.options.hideGui || MC.player==null || MC.player.isSpectator() || view==null) return;
        var g=e.getGuiGraphics();
        var data=com.yoroshi.auracore.api.AuraDataAccess.get(MC.player).resolve().orElse(null);
        if(data==null) return;
        var energy=data.getEnergyStorage();
        int flags=view.flags();
        if(view.mastery().contains("CreatorHP")) {
            int hp=view.mastery().getInt("CreatorHP");
            g.fill(7,55,189,73,0xDF170D30);
            g.fill(8,70,8+180*hp/1000000,72,0xFFC884FF);
            g.drawString(MC.font,"Creator HP  "+hp+" / 1000000",13,59,0xFFE5CBFF);
        }
        if(flags==0 && view.cooldown()==0 && energy.getEnergy()==energy.getCapacity()) return;
        if((flags&2)!=0 && MC.player.isShiftKeyDown()) focus(g);
        int height=(flags&4)!=0?51:37;
        g.fill(7,7,189,height,0xC00B1422);
        g.fill(7,7,9,height,0xFF68F6E1);
        g.drawString(MC.font,"AURA   "+energy.getEnergy()+" / "+energy.getCapacity()
            +(view.cooldown()>0 ? "    Burst "+view.cooldown()+"s" : ""),15,12,0xB9FFF9);
        g.fill(15,23,180,25,0xFF234253);
        g.fill(15,23,15+(int)(165L*energy.getEnergy()/Math.max(1,energy.getCapacity())),25,0xFF65EADA);
        String mode;
        if(flags==8) mode="Meditating";
        else if(flags==0) mode="Resting";
        else {
            var active=new ArrayList<String>();
            if((flags&1)!=0) active.add("Flow");
            if((flags&2)!=0) active.add("Sense "+"I".repeat(view.senseRank()));
            if((flags&4)!=0) active.add((flags&16)!=0?"Veil":"Concealment");
            if((flags&16)!=0) active.add("Flight");
            mode=String.join((flags&16)!=0?"  ":" + ",active);
        }
        g.drawString(MC.font,mode,15,27,0xDBECFF);
        if((flags&4)!=0) {
            int power=view.mastery().getInt("VeilPower");
            int left=view.mastery().getInt("ExposedSeconds");
            int tint=left>0?0xFF907A:power==0?0xFFCD72:0x9DF4DE;
            String status=left>0?"Exposed  "+left+"s":power==0?"Leaking":"Veil  "+"I".repeat(view.veilRank());
            g.drawString(MC.font,status,15,39,tint);
            for(int i=0;i<5;i++) {
                int x=104+i*15;
                g.fill(x,41,x+12,45,left==0 && i<power?0xFF000000|tint:0xFF344158);
            }
        }
        if(flags==8) {
            int span=8+Math.round(5*Meditation.breath(clock));
            g.fill(160-span,31,161+span,33,0xFF89F6DC);
        }
        if((flags&2)==0) return;
        int highest=0;
        String alert="";
        for(var t:view.traces()) {
            var entity=MC.level.getEntity(t.id());
            if(entity==null || t.pressure()<=highest) continue;
            highest=t.pressure();
            String side=bearing(entity.position());
            alert=(t.familiar()?entity.getName().getString()+"  /  ":"")+(highest==2?"Overwhelming":"Stronger")+"  /  "+side+"  /  "+Math.round(entity.distanceTo(MC.player))+" m";
        }
        if(threat!=null && clock<warningUntil) {
            String label=view.senseRank()==1?"Danger":"Incoming projectile";
            g.drawCenteredString(MC.font,label+"  /  "+bearing(threat),g.guiWidth()/2,g.guiHeight()-80,0xFFBA72);
        }
        if(highest>0) g.drawCenteredString(MC.font,alert,g.guiWidth()/2,g.guiHeight()-66,highest==2?0xFF9675:0xF8D38D);
    }

    // Top-down sensory field. Forward is up, radial distance is compressed.
    private static void focus(net.minecraft.client.gui.GuiGraphics g) {
        int w=g.guiWidth(), h=g.guiHeight();
        g.fill(0,0,w,h,0xEA010107);
        Vec3 front=Vec3.directionFromRotation(0,MC.player.getYRot());
        double range=Practice.range(view.senseRank())+(Mastery.has(view.mastery(),2,8)?20:0);
        for(var t:view.traces()) {
            var entity=MC.level.getEntity(t.id());
            if(entity==null || entity==MC.player || !entity.isAlive()) continue;
            Vec3 d=entity.position().subtract(MC.player.position()).multiply(1,0,1);
            double scale=0.39*Math.min(w,h)/Math.sqrt(range*Math.max(1,d.length()));
            int x=w/2-(int)Math.round(front.cross(d).y*scale);
            int y=h/2-(int)Math.round(front.dot(d)*scale);
            if(t.faint()) {
                star(g,x,y,2,Concealment.TRACE_COLOR,false);
                continue;
            }
            boolean powerful=t.pressure()>0;
            float pulse=(float)Math.sin(clock*(powerful?0.12:0.24)+t.id());
            int size=(int)((3+t.light()*.060+0.45*pulse)*(1.35-0.65*Math.min(1,d.length()/range)));
            int color=powerful?0xE457FF:t.pressure()<0?0x66A4E8:0xBDFF49;
            star(g,x,y,Math.max(2,size),AuraSignal.brighten(color,t.light()),t.light()>=80);
            
            if(t.familiar() && view.senseRank()>=2)
                g.drawCenteredString(MC.font,MC.font.plainSubstrByWidth(entity.getName().getString(),92),Math.max(48,Math.min(w-48,x)),Math.min(h-11,y+8),0xFBE7C9);
            if(Mastery.has(view.mastery(),2,7) && d.length()<30)
                g.drawCenteredString(MC.font,Math.round(entity.distanceTo(MC.player))+" m",x,y+(t.familiar()?19:8),0xFBE7C9);
        }
        g.drawCenteredString(MC.font,"^",w/2,h/2-3,0xFFFFFF);
        g.drawCenteredString(MC.font,"AHEAD",w/2,8,0xA7C0D7);
    }

    private static void star(net.minecraft.client.gui.GuiGraphics g,int x,int y,int r,int color,boolean round) {
        for(int i=0;i<3;i++) {
            int radius=Math.max(1,i==0?r:i==1?r/2:r/4);
            int tint=i==2?0xFFFFFFFF:color|(i==0?0x44000000:0xCA000000);
            for(int row=-radius;row<=radius;row++) {
                int half=(int)Math.sqrt(radius*radius-row*row);
                g.fill(x-half,y+row,x+half+1,y+row+1,tint);
            }
        }
        int rays=round?16:8;
        for(int i=0;i<rays;i++) {
            double angle=i*2*Math.PI/rays+clock*0.013;
            int length=round?r+i%3:r*2;
            for(int j=1;j<=length;j++) {
                int u=x+(int)Math.round(j*Math.cos(angle)), v=y+(int)Math.round(j*Math.sin(angle));
                g.fill(u,v,u+1,v+1,(j<=r/2?0xFFFFFF:color)|((255-j*240/length)<<24));
            }
        }
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent e) {
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES || view==null || MC.level==null
                || MC.player==null || MC.player.isSpectator()) return;
        var buffers=MC.renderBuffers().bufferSource();
        var type=RenderType.lightning();
        var out=buffers.getBuffer(type);
        var pose=e.getPoseStack();
        float time=clock+e.getPartialTick();
        for(var t:view.traces()) {
            var entity=MC.level.getEntity(t.id());
            if(entity==null || !entity.isAlive()) continue;
            boolean self=entity==MC.player && MC.options.getCameraType().isFirstPerson();
            var delta=entity.getPosition(e.getPartialTick()).subtract(e.getCamera().getPosition());
            pose.pushPose();
            pose.translate(delta.x,delta.y,delta.z);
            var matrix=pose.last().pose();
            boolean far=delta.lengthSqr()>400;
            float radius=entity.getBbWidth()*0.62f+0.09f;
            float height=entity.getBbHeight();
            int color=AuraSignal.brighten(t.rgb(),t.light());
            float glow=t.light()/255f;
            if(!self) {
                int count=t.faint()?2:far?2+t.light()/30:5+t.light()/11;
                for(int i=0;i<count;i++) {
                    double a=i*2.4+time*0.019+t.id();
                    float phase=(time*0.028f+i*0.618f)%1;
                    float y=phase*height;
                    float length=height*(far?0.08f+glow*.30f:0.26f+glow*.32f)*(1-phase);
                    float width=radius*(far?0.045f+glow*.25f:0.11f+glow*.22f)*(1-phase);
                    float x=(float)Math.cos(a)*radius, z=(float)Math.sin(a)*radius;
                    int alpha=(int)((far?34+200*glow:65+190*glow)*Math.sin(phase*Math.PI));
                    float bend=(float)Math.sin(a*3+time*0.15)*width;
                    float dx=width*(float)Math.sin(a), dz=width*(float)Math.cos(a);
                    point(out,matrix,x,y,z,color,0);
                    point(out,matrix,x-dx,y+length*.32f,z+dz,color,alpha);
                    point(out,matrix,x+bend,y+length,z,color,0);
                    point(out,matrix,x+dx,y+length*.32f,z-dz,color,alpha);
                }
                if(!far && !t.faint()) ring(out,matrix,radius,0.025f,0.04f,color,50+t.light()/2);
                if(t.light()>=80) {
                    // A camera-facing corona above the silhouette, even on tiny distant mobs.
                    pose.pushPose();
                    pose.translate(0,height+.15f,0);
                    pose.mulPose(e.getCamera().rotation());
                    float scale=(float)Math.max(.42,Math.sqrt(delta.lengthSqr())*.018);
                    float size=scale*(.6f+1.8f*glow)*(1+.05f*(float)Math.sin(time*.12+t.id()));
                    halo(out,pose.last().pose(),size,color,30+t.light()/2);
                    halo(out,pose.last().pose(),size*.38f,0xFFFFFF,40+4*t.light()/5);
                    pose.popPose();
                }
            }
            if(waves.containsKey(t.id())) {
                float progress=Math.min(1,(time-waves.get(t.id()))/15);
                ring(out,matrix,progress*5,0.17f,0.12f,0xDAFFFF,(int)(225*(1-progress)));
            }
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    private static void halo(VertexConsumer out,Matrix4f m,float radius,int rgb,int alpha) {
        for(int i=0;i<16;i++) {
            double a=i*Math.PI/8,b=(i+1)*Math.PI/8;
            point(out,m,0,0,0,rgb,alpha);
            point(out,m,radius*(float)Math.cos(a),radius*(float)Math.sin(a),0,rgb,0);
            point(out,m,radius*(float)Math.cos(b),radius*(float)Math.sin(b),0,rgb,0);
            point(out,m,0,0,0,rgb,alpha);
        }
    }

    private static void ring(VertexConsumer out, Matrix4f m,float r,float w,float y,int color,int alpha) {
        for(int i=0;i<40;i++) {
            double a=i*Math.PI/20,b=(i+1)*Math.PI/20;
            for(int j=0;j<4;j++) {
                double angle=j<2?a:b;
                float radius=j==0||j==3?r:r+w;
                point(out,m,(float)Math.cos(angle)*radius,y,(float)Math.sin(angle)*radius,color,alpha);
            }
        }
    }

    private static void point(VertexConsumer out,Matrix4f m,float x,float y,float z,int c,int a) {
        out.vertex(m,x,y,z).color(c>>16,(c>>8)&255,c&255,a).endVertex();
    }
}
