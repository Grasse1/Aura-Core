package com.yoroshi.fundamental;

import com.yoroshi.auracore.api.*;
import java.util.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import static com.yoroshi.fundamental.Fundamental.*;

@Mod.EventBusSubscriber(modid=ID)
public final class Practice {
    static final int FLOW=1, SENSE=2, VEIL=4, REST=8;
    private static final Map<Player,Practice> sessions = new WeakHashMap<>();
    private int flags, debounce, burstTicks;
    private Vec3 last, anchor;
    private View sent;

    static Practice session(Player p) { return sessions.computeIfAbsent(p, k -> new Practice()); }
    static CompoundTag stats(IAuraData data) { return data.getExtensionData(ID); }
    static int level(CompoundTag tag) { return 1 + tag.getInt("Practice") / 100; }
    static int rank(CompoundTag tag,String key) { return Math.min(5,1 + tag.getInt(key)/120); }
    static int range(int rank) { return 25 * rank; }
    static boolean hidden(int sensing, int veil) { return veil > 0 && veil >= sensing; }
    // Linear prediction for a short dodge warning. Ignore shots moving away.
    static boolean incoming(Vec3 offset,Vec3 velocity) {
        double speed=velocity.lengthSqr();
        if(speed<0.01) return false;
        double ticks=-offset.dot(velocity)/speed;
        return ticks>0 && ticks<=12 && offset.add(velocity.scale(ticks)).lengthSqr()<2.25;
    }
    static void initialize(IAuraData data) {
        var e = data.getEnergyStorage();
        if (e.getCapacity()==0 && !stats(data).getBoolean("Initialized")) {
            e.setCapacity(100);
            e.receive(100,false);
        }
        stats(data).putBoolean("Initialized",true);
    }
    static int transfer(AuraEnergy from, AuraEnergy to) {
        if (from == to) return 0;
        int amount = to.receive(from.extract(15,true),true);
        return to.receive(from.extract(amount,false),false);
    }
    static void say(Player p,String s) { p.displayClientMessage(Component.literal(s),true); }

    static void act(ServerPlayer p,Action action) {
        if (p==null || !p.isAlive() || p.isSpectator()) return;
        var state=session(p);
        if (state.debounce>0) return;
        state.debounce=4;
        AuraDataAccess.withData(p,d -> state.perform(p,d,action));
    }

    private void perform(ServerPlayer p, IAuraData d, Action action) {
        initialize(d);
        var tag=stats(d);
        var e=d.getEnergyStorage();
        if ((action==Action.SENSE || action==Action.VEIL) && level(tag)<10) {
            say(p,"Train Aura Control to level 10 first");
            return;
        }
        if (action!=Action.REST && e.getEnergy()==0) { say(p,"Meditate to restore aura"); return; }
        switch(action) {
            case FLOW -> flags=(flags ^ FLOW) & ~(REST|VEIL);
            case SENSE -> flags=(flags ^ SENSE) & ~REST;
            case VEIL -> flags=(flags ^ VEIL) & ~(FLOW|REST);
            case REST -> {
                flags=flags==REST ? 0 : REST;
                anchor=p.position();
            }
            case BURST -> {
                if (tag.getInt("Recovery")>0 || e.getEnergy()<25) {
                    say(p,"Burst needs 25 aura and full recovery"); return;
                }
                e.extract(25,false);
                flags &= ~(REST|VEIL);
                tag.putInt("Recovery",100);
                burstTicks=15;
                for (var target:p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(5),
                        t -> t!=p && t.isAlive() && !t.isSpectator() && !p.isAlliedTo(t)
                            && p.distanceToSqr(t)<=25 && p.hasLineOfSight(t)
                            && (!(t instanceof Player other) || p.canHarmPlayer(other)))) {
                    target.knockback(0.9,p.getX()-target.getX(),p.getZ()-target.getZ());
                    target.hurtMarked=true;
                }
            }
            case GIVE -> {
                var target=p.level().getEntitiesOfClass(ServerPlayer.class,p.getBoundingBox().inflate(5),
                    t -> t!=p && t.isAlive() && !t.isSpectator() && p.distanceToSqr(t)<=25
                        && p.hasLineOfSight(t) && p.getLookAngle().dot(t.getEyePosition()
                            .subtract(p.getEyePosition()).normalize())>0.94)
                    .stream().min(Comparator.comparingDouble(t -> p.distanceToSqr(t))).orElse(null);
                if (target==null) { say(p,"Face a player within 5 blocks"); return; }
                AuraDataAccess.withData(target,other -> {
                    int n=transfer(e,other.getEnergyStorage());
                    say(p,"Shared "+n+" aura");
                    if (n>0) say(target,"Received "+n+" aura");
                });
            }
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { sessions.remove(e.getEntity()); }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)
                || p instanceof FakePlayer) return;
        if (!p.isAlive() || p.isSpectator()) { sessions.remove(p); return; }
        AuraDataAccess.withData(p,d -> session(p).update(p,d));
    }

    void update(ServerPlayer p, IAuraData d) {
        initialize(d);
        var tag=stats(d);
        var energy=d.getEnergyStorage();
        if (debounce>0) debounce--;
        if (burstTicks>0) burstTicks--;
        if (tag.getInt("Recovery")>0) tag.putInt("Recovery",tag.getInt("Recovery")-1);
        if (flags==REST && (p.position().distanceToSqr(anchor)>0.04 || p.hurtTime>0 || p.isPassenger() || p.isSwimming() || p.isSleeping() || p.isFallFlying())) flags=0;
        if (p.tickCount%20==0) {
            boolean moving=last!=null && last.distanceToSqr(p.position())>1 && !p.isPassenger();
            last=p.position();
            int cost=Integer.bitCount(flags & (FLOW|SENSE|VEIL));
            if (cost>0) {
                energy.extract(cost,false);
                if (energy.getEnergy()==0) { flags=0; say(p,"Aura exhausted"); }
            } else energy.receive(flags==REST ? 10 : 2,false);
            if (moving && flags!=0 && flags!=REST) {
                int before=level(tag);
                tag.putInt("Practice",tag.getInt("Practice")+5);
                if ((flags&SENSE)!=0) tag.putInt("Sense",tag.getInt("Sense")+1);
                if ((flags&VEIL)!=0) tag.putInt("Veil",tag.getInt("Veil")+1);
                if (before!=level(tag)) say(p,level(tag)==10 ? "Sensing and Concealment unlocked"
                    : "Aura Control "+level(tag));
            }
        }
        if (p.tickCount%5!=0 || p instanceof FakePlayer) return;
        var view=new View(level(tag),tag.getInt("Practice")%100,flags,rank(tag,"Sense"),
            rank(tag,"Veil"),(tag.getInt("Recovery")+19)/20,scan(p,tag),seatedNear(p));
        if (!view.equals(sent)) {
            NET.send(PacketDistributor.PLAYER.with(() -> p),view);
            sent=view;
        }
    }

    static List<UUID> seatedNear(ServerPlayer viewer) {
        return viewer.serverLevel().players().stream()
            .filter(other -> other!=viewer && viewer.distanceToSqr(other)<=64*64
                && other.isAlive() && !other.isSpectator() && !other.isInvisibleTo(viewer)
                && session(other).flags==REST)
            .map(Player::getUUID).toList();
    }

    List<Trace> scan(ServerPlayer p,CompoundTag tag) {
        int skill=(flags&SENSE)!=0 ? rank(tag,"Sense") : 0;
        int radius=Math.max(20,range(skill));
        var targets=p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(radius),
            t -> t!=p && t.isAlive() && !t.isSpectator() && p.distanceToSqr(t)<=radius*radius
                && (skill>0 || t instanceof Player));
        targets.sort(Comparator.comparingDouble(t -> p.distanceToSqr(t)));
        var result=new ArrayList<Trace>();
        if ((flags&FLOW)!=0 || burstTicks>0) result.add(new Trace(p.getId(),0,burstTicks>0));
        for (var t:targets) {
            if (result.size()>=48) break;
            boolean burst=false;
            double strength=t.getMaxHealth()/20.0;
            if (t instanceof ServerPlayer other) {
                if (other.isInvisibleTo(p)) continue;
                var state=session(other);
                burst=state.burstTicks>0;
                if (skill==0 && !burst && (state.flags&FLOW)==0) continue;
                var data=AuraDataAccess.get(other).resolve().orElse(null);
                if (data==null) continue;
                var their=stats(data);
                if (!burst && (state.flags&VEIL)!=0 && hidden(skill,rank(their,"Veil"))) continue;
                strength=(1+level(their)/10.0)*((state.flags&FLOW)!=0 ? 1.5 : 1);
            } else if (skill==0) continue;
            double ratio=strength/(1+level(tag)/10.0);
            int pressure=ratio>=3 ? 2 : ratio>1.15 ? 1 : ratio<0.65 ? -1 : 0;
            result.add(new Trace(t.getId(),pressure,burst));
        }
        return result;
    }
}
