package com.yoroshi.aurapowers;

import com.yoroshi.auracore.api.AuraDataAccess;
import com.yoroshi.fundamental.Practice;
import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid="aurapowers")
public final class Guard {
    private Guard() {}
    static boolean allowed(Player p) {
        var main=p.getMainHandItem();
        return p.isAlive() && !p.isSpectator() && !p.isUsingItem() && !p.isSleeping()
            && p.getOffhandItem().isEmpty()
            && (main.isEmpty() || main.getItem() instanceof SwordItem || main.getItem() instanceof AxeItem);
    }

    static final class Meter {
        int stamina=100;
        long until,broken,perfect,nextParry,lastHit=-100;
        boolean raised(long now) { return now<until && now>=broken; }
        void hold(long now) {
            if(now<broken) return;
            if(!raised(now) && now>=nextParry) {
                perfect=now+4;
                nextParry=now+24;
            }
            until=now+12;
        }
        void lower() { until=perfect=0; }
        void tick(long now) {
            if(!raised(now) && now-lastHit>=20) stamina=Math.min(100,stamina+1);
        }
        float block(long now,float amount,boolean flow,int endurance) {
            if(!raised(now) || amount<=0) return amount;
            if(now<perfect) { perfect=0; return 0; }
            lastHit=now;
            stamina=Math.max(0,stamina-(int)Math.ceil(Math.min(100,6+amount*3)));
            if(stamina==0) {
                lower();
                broken=now+40;
                return amount;
            }
            double reduction=.4+(flow?.2:0)+Math.min(.15,Math.max(0,endurance)*.0015);
            return (float)(amount*(1-reduction));
        }
    }

    private static final Map<ServerPlayer,Meter> meters=new WeakHashMap<>();
    static void input(ServerPlayer p,boolean up) {
        if(p==null) return;
        var m=meters.computeIfAbsent(p,key -> new Meter());
        if(up && allowed(p)) m.hold(p.level().getGameTime());
        else m.lower();
    }
    static boolean active(ServerPlayer p) {
        var m=meters.get(p);
        return m!=null && m.raised(p.level().getGameTime()) && allowed(p);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) { meters.remove(e.getEntity()); }
    @SubscribeEvent public static void attack(AttackEntityEvent e) {
        if(e.getEntity() instanceof ServerPlayer p && active(p)) e.setCanceled(true);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        var m=meters.get(p);
        if(m==null) return;
        long now=p.level().getGameTime();
        if(!allowed(p)) m.lower();
        m.tick(now);
        if(now%4==0) {
            boolean up=m.raised(now);
            Combat.channel.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(()->p),
                new Combat.Pose(p.getId(),up,m.stamina,now<m.broken));
            if(!up && m.stamina==100 && now>=m.nextParry && now>=m.broken) meters.remove(p);
        }
    }
    @SubscribeEvent public static void hurt(LivingHurtEvent e) {
        if(!(e.getEntity() instanceof ServerPlayer p) || !active(p) || e.getAmount()<=0) return;
        if(!(e.getSource().getEntity() instanceof LivingEntity attacker) || attacker==p) return;
        Vec3 origin=e.getSource().getSourcePosition();
        if(origin==null) origin=attacker.position();
        Vec3 dir=origin.subtract(p.position());
        if(p.getLookAngle().dot(new Vec3(dir.x,0,dir.z).normalize())<=0) return;
        int endurance=AuraDataAccess.get(p).resolve()
            .map(d -> d.getExtensionData("aurafundamental").getInt("Endurance")).orElse(0);
        var m=meters.get(p);
        float result=m.block(p.level().getGameTime(),e.getAmount(),Practice.flowing(p),endurance);
        if(result==0) {
            e.setCanceled(true);
            Combat.feedback(p,"Parry");
            if(e.getSource().getDirectEntity()==attacker)
                attacker.knockback(.7,p.getX()-attacker.getX(),p.getZ()-attacker.getZ());
        } else {
            e.setAmount(result);
            if(m.stamina==0) Combat.feedback(p,"Guard broken");
        }
    }
}
