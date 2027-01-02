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
        PUNCH("Punch",5,12,3.5,4), EMPTY("Empty",0,0,0,0),
        FIST(12,36,3.5,8), SKIN(16,180), PULSE(14,45,18,6), BOLT(14,160),
        EDGE(12,35,5,7), AEGIS(20,240), SHIFT(12,140), FLAME(14,50,9,5),
        GRIP(14,80,4,4), REPEL(12,45,5,3), ECHO(18,200), VOID(20,200),
        GRAVITY(20,100,16,4),
        RUSH(15,140), DIAMOND(22,240), TITAN(15,55,4,6), FADE(16,200), SPRING(10,100),
        LANCE(18,60,24,8), BEACON(10,60,26,3), GALE(12,45,18,4), PIN(14,75,16,4), SNIPER(22,90,32,10),
        THORNS(13,70,6,4), SHELL(14,180), FANG(14,40,4,7), NET(15,90,12,3), HAMMER(20,70,4,9),
        INFERNO(20,80,12,6), TIDE(12,160), FROST(16,75,12,5), HONEY(12,60,6,3), MEND(20,200),
        DRAIN(16,100,4,4), DRAG(12,55,5,3), CHILL(14,65,4,4), WEAKEN(15,90,4,3), BLIND(18,120,4,3),
        FATE(22,240), REVERSAL(15,70,8,4), ECLIPSE(20,110,10,6), RIFT(18,90,10,4), OMEN(20,95,7,7);

        final String label;
        final int cost,cooldown,damage;
        final double reach;
        Move(int cost,int cooldown) { this(null,cost,cooldown,0,0); }
        Move(int cost,int cooldown,double reach,int damage) { this(null,cost,cooldown,reach,damage); }
        Move(String label,int cost,int cooldown,double reach,int damage) {
            this.label=label==null?Awakening.Power.valueOf(name()).label:label;
            this.cost=cost; this.cooldown=cooldown; this.reach=reach; this.damage=damage;
        }
    }

    static EnumSet<Move> options(List<Awakening.Power> powers) {
        var set=EnumSet.of(Move.PUNCH,Move.EMPTY);
        for(var power:powers) set.add(Move.valueOf(power.name()));
        return set;
    }

    private static EnumSet<Move> options(ServerPlayer p) {
        return options(Awakening.powers(p,AuraTypes.awakened(p).orElse(null)));
    }

    static int slot(int index,int action,int modifiers) {
        // GLFW_PRESS = 1, GLFW_MOD_CONTROL = 2. Ignore repeats and releases.
        return index<0 || index>=3 || action!=1 ? -1 : index+((modifiers&2)==0?0:3);
    }
    record Request(int slot) {}
    record Hold(boolean up) {}
    record Pose(int id,boolean up,int stamina,boolean broken) {}
    record Edit(int slot,int move) {}
    record Layout(int[] moves,int[] allowed) {}
    static SimpleChannel channel;

    static Move equipped(CompoundTag tag,int slot) {
        if(slot<0 || slot>=6) return Move.EMPTY;
        String name=tag.getString("Slot"+slot);
        for(var m:Move.values()) if(m.name().equals(name)) return m;
        return slot==0 || name.equals("JAB")?Move.PUNCH:Move.EMPTY;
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
            var allowed=options(p);
            if(e.slot!=-1 && (e.move<0 || e.move>=Move.values().length ||
                    !allowed.contains(Move.values()[e.move]) || !assign(tag,e.slot,e.move))) return;
            int[] slots=new int[6];
            for(int i=0;i<6;i++) {
                var move=equipped(tag,i);
                slots[i]=(allowed.contains(move)?move:Move.EMPTY).ordinal();
            }
            channel.send(PacketDistributor.PLAYER.with(()->p),new Layout(slots,allowed.stream().mapToInt(Enum::ordinal).toArray()));
        });
    }
    static void register() {
        channel=NetworkRegistry.newSimpleChannel(new ResourceLocation("aurapowers","combat"),
            () -> "3","3"::equals,"3"::equals);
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
            .encoder((m,b)->b.writeVarIntArray(m.moves).writeVarIntArray(m.allowed)).decoder(b->new Layout(b.readVarIntArray(6),b.readVarIntArray(Move.values().length)))
            .consumerMainThread((m,c)->DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->Movesets.receive(m.moves,m.allowed))).add();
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
        if(move==Move.EMPTY || !options(p).contains(move)) { feedback(p,"Equip a move in Abilities"); return; }
        if(!state.available(move,now)) {
            long left=state.ready[move.ordinal()]-now;
            feedback(p,move.label+" • "+((left+1)/2/10.0)+"s"); return;
        }
        var energy=data.getEnergyStorage();
        boolean free=dev!=null && dev.unlimited;
        if(!free && energy.getEnergy()<move.cost) { feedback(p,"Need "+move.cost+" aura"); return; }
        List<LivingEntity> targets=List.of();
        if(move.damage>0) {
            targets=targets(p,move.reach*(dev==null?1:dev.range));
            if(targets.isEmpty()) { feedback(p,"No target"); return; }
        }
        if(!free) energy.extract(move.cost,false);
        state.start(move,now,dev==null?1:dev.cooldown);
        p.swing(InteractionHand.MAIN_HAND,true);
        if(move.damage==0) Cast.self(p,move);
        for(var target:targets) {
            if(target.hurt(p.damageSources().playerAttack(p),move.damage)) Cast.hit(p,target,move);
        }
        feedback(p,move.label);
    }

    private static List<LivingEntity> targets(ServerPlayer p,double reach) {
        Vec3 eye=p.getEyePosition(), look=p.getLookAngle();
        var list=p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(reach),
            t -> t!=p && t.isAlive() && !t.isSpectator() && t.isAttackable() && !p.isAlliedTo(t)
                && (!(t instanceof Player other) || p.canHarmPlayer(other))
                && (!(t instanceof net.minecraft.world.entity.TamableAnimal pet) || !pet.isOwnedBy(p))
                && p.distanceToSqr(t)<=reach*reach && p.hasLineOfSight(t)
                && t.getBoundingBox().inflate(.25).clip(eye,eye.add(look.scale(reach))).isPresent());
        return list.stream().min(Comparator.comparingDouble(p::distanceToSqr)).stream().toList();
    }
}
