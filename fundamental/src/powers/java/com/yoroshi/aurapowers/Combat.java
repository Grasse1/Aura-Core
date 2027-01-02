package com.yoroshi.aurapowers;

import com.yoroshi.auracore.api.AuraDataAccess;
import com.yoroshi.fundamental.AuraTypes;
import com.yoroshi.fundamental.Developer;
import com.yoroshi.fundamental.Practice;
import java.util.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid="aurapowers")
public final class Combat {
    private Combat() {}
    enum Move {
        JAB("Jab",5,12,3.5,.90,4),
        SWEEP("Sweep",12,40,4,.35,3),
        UPPERCUT("Uppercut",14,55,3.5,.82,5),
        DRIVE("Driving Strike",18,65,5,.94,7),
        BACKSTEP("Backstep",8,30,0,0,0),
        GUARD("Guard",10,70,0,0,0);
        final String label;
        final int cost, cooldown, damage;
        final double reach, aim;
        Move(String label,int cost,int cooldown,double reach,double aim,int damage) {
            this.label=label; this.cost=cost; this.cooldown=cooldown;
            this.reach=reach; this.aim=aim; this.damage=damage;
        }
    }
    static int slot(int index,int action,int modifiers) {
        // GLFW_PRESS = 1, GLFW_MOD_CONTROL = 2. Ignore repeats and releases.
        return index<0 || index>=3 || action!=1 ? -1 : index+((modifiers&2)==0?0:3);
    }
    record Request(int slot) {}
    private static SimpleChannel channel;
    static void register() {
        channel=NetworkRegistry.newSimpleChannel(new ResourceLocation("aurapowers","combat"),
            () -> "1","1"::equals,"1"::equals);
        channel.messageBuilder(Request.class,0,NetworkDirection.PLAY_TO_SERVER)
            .encoder((m,b) -> b.writeByte(m.slot()))
            .decoder(b -> new Request(b.readUnsignedByte()))
            .consumerMainThread((m,c) -> perform(c.get().getSender(),m.slot())).add();
    }
    static void send(int slot) { channel.sendToServer(new Request(slot)); }

    static final class State {
        final long[] ready=new long[Move.values().length];
        long next,guardUntil;
        boolean available(Move move,long now) { return now>=ready[move.ordinal()]; }
        void start(Move move,long now,float multiplier) {
            ready[move.ordinal()]=now+Math.round(move.cooldown*multiplier);
            if(move==Move.GUARD) guardUntil=now+20;
        }
    }
    private static final Map<ServerPlayer,State> states=new WeakHashMap<>();

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { states.remove(e.getEntity()); }

    private static void feedback(ServerPlayer p,String text) {
        p.displayClientMessage(Component.literal(text),true);
    }

    static void perform(ServerPlayer p,int slot) {
        if(slot<0 || slot>=Move.values().length || p==null || !p.isAlive() || p.isSpectator()
            || p.isSleeping() || p.isPassenger()) return;
        var state=states.computeIfAbsent(p,ignored -> new State());
        long now=p.level().getGameTime();
        if(now<state.next) return;
        state.next=now+3;
        var dev=Developer.get(p);
        if(dev==null && AuraTypes.powerSeed(p).isEmpty()) { feedback(p,"Aura dormant"); return; }
        if(!Practice.flowing(p)) { feedback(p,"Activate Flow"); return; }
        Move move=Move.values()[slot];
        if(!state.available(move,now)) {
            long left=state.ready[slot]-now;
            feedback(p,move.label+" • "+((left+1)/2/10.0)+"s"); return;
        }
        var data=AuraDataAccess.get(p).resolve().orElse(null);
        if(data==null) return;
        var energy=data.getEnergyStorage();
        boolean free=dev!=null && dev.unlimited;
        if(!free && energy.getEnergy()<move.cost) { feedback(p,"Need "+move.cost+" aura"); return; }
        List<LivingEntity> targets=List.of();
        if(move.damage>0) {
            targets=targets(p,move,move.reach*(dev==null?1:dev.range));
            if(targets.isEmpty()) { feedback(p,"No target"); return; }
        }
        if(!free) energy.extract(move.cost,false);
        state.start(move,now,dev==null?1:dev.cooldown);
        p.swing(InteractionHand.MAIN_HAND,true);
        if(move==Move.BACKSTEP) {
            Vec3 back=Vec3.directionFromRotation(0,p.getYRot()).scale(-.85);
            p.setDeltaMovement(back.x,p.onGround()?.22:Math.min(0,p.getDeltaMovement().y),back.z);
            p.hurtMarked=true;
        }
        for(var target:targets) {
            if(!target.hurt(p.damageSources().playerAttack(p),move.damage)) continue;
            if(move==Move.UPPERCUT) {
                target.push(0,.62,0);
                target.hurtMarked=true;
            } else if(move==Move.DRIVE) {
                target.knockback(1.3,p.getX()-target.getX(),p.getZ()-target.getZ());
                target.hurtMarked=true;
            }
        }
        feedback(p,move.label);
    }

    private static List<LivingEntity> targets(ServerPlayer p,Move move,double reach) {
        Vec3 eye=p.getEyePosition(), look=p.getLookAngle();
        var list=p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(reach),
            t -> t!=p && t.isAlive() && !t.isSpectator() && t.isAttackable() && !p.isAlliedTo(t)
                && (!(t instanceof Player other) || p.canHarmPlayer(other))
                && (!(t instanceof net.minecraft.world.entity.TamableAnimal pet) || !pet.isOwnedBy(p))
                && p.distanceToSqr(t)<=reach*reach && p.hasLineOfSight(t)
                && (move==Move.SWEEP ? look.dot(t.getBoundingBox().getCenter().subtract(eye).normalize())>=move.aim
                    : t.getBoundingBox().inflate(.25).clip(eye,eye.add(look.scale(reach))).isPresent()));
        list.sort(Comparator.comparingDouble(t -> p.distanceToSqr(t)));
        return list.subList(0,Math.min(list.size(),move==Move.SWEEP?5:1));
    }

    @SubscribeEvent
    public static void guard(LivingHurtEvent event) {
        if(!(event.getEntity() instanceof ServerPlayer p)) return;
        var state=states.get(p);
        if(state==null || state.guardUntil<=p.level().getGameTime() || !Practice.flowing(p)) return;
        var source=event.getSource().getEntity();
        if(source instanceof LivingEntity && source!=p
                && p.getLookAngle().dot(source.position().subtract(p.position()).normalize())>0) {
            event.setAmount(event.getAmount()*.35f);
            state.guardUntil=0;
            feedback(p,"Guarded");
        }
    }
}
