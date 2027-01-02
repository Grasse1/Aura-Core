package com.yoroshi.aurapowers;

import com.yoroshi.fundamental.Developer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="aurapowers")
public final class Reality {
    private Reality() {}
    private static final java.util.Map<Mob,java.lang.ref.WeakReference<ServerPlayer>> frozen=new java.util.WeakHashMap<>();
    @SubscribeEvent
    public static void freeze(LivingEvent.LivingTickEvent e) {
        if(!(e.getEntity() instanceof Mob mob) || mob.level().isClientSide || !mob.isAlive()) return;
        var ref=frozen.get(mob);
        if(ref==null) return;
        var owner=ref.get();
        var settings=owner==null?null:Developer.get(owner);
        if(settings==null || owner.isRemoved() || owner.level()!=mob.level()
                || settings.frozenUntil<=mob.level().getGameTime()) {
            frozen.remove(mob);
            return;
        }
        mob.setDeltaMovement(Vec3.ZERO);
        e.setCanceled(true);
    }

    static int cast(CommandSourceStack source,String verb) {
        if(!Developer.enabled(source)) return 0;
        var p=(ServerPlayer)source.getEntity();
        var dev=Developer.get(p);
        if(!p.isAlive() || p.isSpectator() || dev==null) return 0;
        if(verb.equals("blink")) return blink(p);
        boolean stop=verb.equals("freeze");
        if(stop) dev.frozenUntil=p.level().getGameTime()+100;
        var targets=p.level().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(16),
            m -> m instanceof Enemy && m.isAlive() && !m.isAlliedTo(p) && m.distanceToSqr(p)<=256);
        for(var mob:targets) {
            if(stop) frozen.put(mob,new java.lang.ref.WeakReference<>(p));
            else mob.addEffect(new MobEffectInstance(MobEffects.LEVITATION,60,2),p);
        }
        p.sendSystemMessage(Component.literal((stop?"Time freeze":"Gravity reversal")+" • "+targets.size()+" targets"));
        return 1;
    }

    private static int blink(ServerPlayer p) {
        if(p.isPassenger() || p.isSleeping()) return 0;
        var world=p.level();
        Vec3 look=p.getLookAngle(), best=null;
        for(int i=1;i<=48;i++) {
            Vec3 delta=look.scale(i*.25), point=p.position().add(delta);
            var block=BlockPos.containing(point);
            var box=p.getBoundingBox().move(delta);
            if(!world.hasChunkAt(block) || !world.getWorldBorder().isWithinBounds(box)
                || !world.noCollision(p,box) || world.containsAnyLiquid(box)) break;
            if(i>=4 && !world.noCollision(p,box.move(0,-.15,0))) best=point;
        }
        if(best==null) {
            p.sendSystemMessage(Component.literal("No clear landing in sight"));
            return 0;
        }
        p.teleportTo(best.x,best.y,best.z);
        return 1;
    }
}
