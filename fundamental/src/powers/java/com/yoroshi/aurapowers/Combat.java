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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.nbt.CompoundTag;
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
        HOOK("Hook",9,25,3.5,.85,5),
        LUNGE("Lunge",10,35,0,0,0),
        CRUSH("Crush",22,80,3,.9,9),
        EMPTY("Empty",0,0,0,0,0);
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
    record Hold(boolean up) {}
    record Pose(int id,boolean up,int stamina,boolean broken) {}
    record Edit(int slot,int move) {}
    record Layout(int[] moves) {}
    static SimpleChannel channel;

    static Move equipped(CompoundTag tag,int slot) {
        if(slot<0 || slot>=6) return Move.EMPTY;
        String name=tag.getString("Slot"+slot);
        for(var m:Move.values()) if(m.name().equals(name)) return m;
        return Move.values()[slot];
    }

    static boolean assign(CompoundTag tag,int slot,int move) {
        if(slot<0 || slot>=6 || move<0 || move>=Move.values().length) return false;
        tag.putString("Slot"+slot,Move.values()[move].name());
        return true;
    }

    static void edit(int slot,int move) { channel.sendToServer(new Edit(slot,move)); }
    private static void edit(ServerPlayer p,Edit e) {
        if(p==null || !p.isAlive() || p.isSpectator()) return;
        AuraDataAccess.withData(p,data -> {
            var tag=data.getExtensionData("aurapowers");
            if(e.slot!=-1 && !assign(tag,e.slot,e.move)) return;
            int[] slots=new int[6];
            for(int i=0;i<6;i++) slots[i]=equipped(tag,i).ordinal();
            channel.send(PacketDistributor.PLAYER.with(()->p),new Layout(slots));
        });
    }
    static void register() {
        channel=NetworkRegistry.newSimpleChannel(new ResourceLocation("aurapowers","combat"),
            () -> "2","2"::equals,"2"::equals);
        channel.messageBuilder(Hold.class,1,NetworkDirection.PLAY_TO_SERVER)
            .encoder((m,b)->b.writeBoolean(m.up)).decoder(b->new Hold(b.readBoolean()))
            .consumerMainThread((m,c)->Guard.input(c.get().getSender(),m.up)).add();
        channel.messageBuilder(Pose.class,2,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((m,b)->b.writeVarInt(m.id).writeBoolean(m.up).writeByte(m.stamina).writeBoolean(m.broken))
            .decoder(b->new Pose(b.readVarInt(),b.readBoolean(),b.readUnsignedByte(),b.readBoolean()))
            .consumerMainThread((m,c)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->CombatKeys.pose(m))).add();
        channel.messageBuilder(Edit.class,3,NetworkDirection.PLAY_TO_SERVER)
            .encoder((m,b)->b.writeByte(m.slot).writeByte(m.move)).decoder(b->new Edit(b.readByte(),b.readByte()))
            .consumerMainThread((m,c)->edit(c.get().getSender(),m)).add();
        channel.messageBuilder(Layout.class,4,NetworkDirection.PLAY_TO_CLIENT)
            .encoder((m,b)->b.writeVarIntArray(m.moves)).decoder(b->new Layout(b.readVarIntArray(6)))
            .consumerMainThread((m,c)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->Movesets.receive(m.moves))).add();
        channel.messageBuilder(Request.class,0,NetworkDirection.PLAY_TO_SERVER)
            .encoder((m,b) -> b.writeByte(m.slot()))
            .decoder(b -> new Request(b.readUnsignedByte()))
            .consumerMainThread((m,c) -> perform(c.get().getSender(),m.slot())).add();
    }
    static void send(int slot) { channel.sendToServer(new Request(slot)); }

    static final class State {
        final long[] ready=new long[Move.values().length];
        long next;
        boolean available(Move move,long now) { return now>=ready[move.ordinal()]; }
        void start(Move move,long now,float multiplier) {
            ready[move.ordinal()]=now+Math.round(move.cooldown*multiplier);

        }
    }
    private static final Map<ServerPlayer,State> states=new WeakHashMap<>();

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { states.remove(e.getEntity()); }

    static void feedback(ServerPlayer p,String text) {
        p.displayClientMessage(Component.literal(text),true);
    }

    static void perform(ServerPlayer p,int slot) {
        if(slot<0 || slot>=6 || p==null || !p.isAlive() || p.isSpectator()
            || p.isSleeping() || p.isPassenger() || Guard.active(p)) return;
        var state=states.computeIfAbsent(p,ignored -> new State());
        long now=p.level().getGameTime();
        if(now<state.next) return;
        state.next=now+3;
        var dev=Developer.get(p);
        if(dev==null && AuraTypes.powerSeed(p).isEmpty()) { feedback(p,"Aura dormant"); return; }
        if(!Practice.flowing(p)) { feedback(p,"Activate Flow"); return; }
        var data=AuraDataAccess.get(p).resolve().orElse(null);
        if(data==null) return;
        Move move=equipped(data.getExtensionData("aurapowers"),slot);
        if(move==Move.EMPTY) return;
        if(!state.available(move,now)) {
            long left=state.ready[move.ordinal()]-now;
            feedback(p,move.label+" • "+((left+1)/2/10.0)+"s"); return;
        }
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
        if(move==Move.BACKSTEP || move==Move.LUNGE) {
            Vec3 back=Vec3.directionFromRotation(0,p.getYRot()).scale(move==Move.LUNGE?1.1:-.85);
            p.setDeltaMovement(back.x,p.onGround()?.22:Math.min(0,p.getDeltaMovement().y),back.z);
            p.hurtMarked=true;
        }
        for(var target:targets) {
            if(!target.hurt(p.damageSources().playerAttack(p),move.damage)) continue;
            if(move==Move.HOOK) {
                Vec3 side=Vec3.directionFromRotation(0,p.getYRot()+90).scale(.65);
                target.push(side.x,.1,side.z);
                target.hurtMarked=true;
            } else if(move==Move.UPPERCUT) {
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

}
