package com.yoroshi.aurapowers;

import java.util.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.*;
import static net.minecraft.world.effect.MobEffects.*;
import com.yoroshi.aurapowers.Awakening.Power;

final class Gifts {
    private static final Map<ServerPlayer,EnumMap<Power,Long>> timers=new WeakHashMap<>();

    private static void effect(LivingEntity entity,MobEffect kind,int ticks,int amplifier) {
        entity.addEffect(new MobEffectInstance(kind,ticks,amplifier,false,false,true));
    }

    private static void push(ServerPlayer p,LivingEntity target,double speed,double lift) {
        var v=target.position().subtract(p.position()).normalize().scale(speed);
        target.push(v.x,lift,v.z);
        target.hurtMarked=true;
    }

    static float trigger(Power power,ServerPlayer p,LivingEntity target,boolean attack,boolean direct) {
        boolean touch=attack && direct && p.distanceToSqr(target)<=36;
        boolean shot=attack && !direct && p.distanceToSqr(target)>=36;
        boolean critical=p.getHealth()<=p.getMaxHealth()*.3f;
        boolean ready=switch(power) {
            case RUSH,TITAN,SPRING,DRAIN,DRAG,CHILL,WEAKEN,BLIND,HONEY -> touch;
            case DIAMOND,FADE,SHELL,MEND -> !attack;
            case THORNS -> !attack && direct;
            case LANCE,BEACON,GALE,PIN,SNIPER -> shot;
            case FANG -> touch && !p.getMainHandItem().isEmpty();
            case NET -> attack && !direct;
            case HAMMER -> touch && p.isSprinting();
            case TIDE -> attack && p.isInWater();
            case INFERNO,FROST -> attack;
            case FATE -> !attack && critical;
            case REVERSAL -> !attack && !direct;
            case ECLIPSE -> attack && target.getHealth()>=target.getMaxHealth()*.9f;
            case RIFT -> touch && !p.onGround();
            case OMEN -> attack && target.getHealth()<=target.getMaxHealth()*.25f;
            default -> false;
        };
        if(!ready) return 0;
        var clock=timers.computeIfAbsent(p,key -> new EnumMap<>(Power.class));
        long now=p.level().getGameTime();
        if(clock.getOrDefault(power,0L)>now) return 0;
        clock.put(power,now+switch(power) {
            case FATE -> 600;
            case FADE,SHELL,DIAMOND,MEND -> 240;
            case LANCE,SNIPER,FANG,TIDE,OMEN -> 20;
            default -> 100;
        });
        switch(power) {
            case RUSH -> effect(p,MOVEMENT_SPEED,60,1);
            case DIAMOND -> effect(p,DAMAGE_RESISTANCE,60,0);
            case TITAN -> push(p,target,.18,.55);
            case FADE -> effect(p,INVISIBILITY,60,0);
            case SPRING -> effect(p,JUMP,100,2);
            case LANCE -> { return .22f; }
            case BEACON -> effect(target,GLOWING,90,0);
            case GALE -> push(p,target,1,.25);
            case PIN -> effect(target,MOVEMENT_SLOWDOWN,25,4);
            case SNIPER -> { return Math.min(.4f,p.distanceTo(target)*.012f); }
            case THORNS -> effect(target,POISON,50,0);
            case SHELL -> effect(p,ABSORPTION,100,0);
            case FANG -> { return target.getArmorValue()>0?.18f:.06f; }
            case NET -> { effect(target,MOVEMENT_SLOWDOWN,60,1); effect(target,DIG_SLOWDOWN,60,0); }
            case HAMMER -> { push(p,target,.6,.2); return .18f; }
            case INFERNO -> target.setSecondsOnFire(4);
            case TIDE -> { effect(p,DOLPHINS_GRACE,80,0); effect(p,WATER_BREATHING,100,0); return .15f; }
            case FROST -> effect(target,MOVEMENT_SLOWDOWN,60,2);
            case HONEY -> { effect(target,MOVEMENT_SLOWDOWN,40,3); effect(p,MOVEMENT_SPEED,40,0); }
            case MEND -> effect(p,REGENERATION,65,0);
            case DRAIN -> p.heal(1);
            case DRAG -> push(p,target,-.65,.08);
            case CHILL -> target.setTicksFrozen(Math.min(200,target.getTicksFrozen()+150));
            case WEAKEN -> effect(target,WEAKNESS,50,0);
            case BLIND -> effect(target,BLINDNESS,35,0);
            case FATE -> { return -.75f; }
            case REVERSAL -> { effect(target,GLOWING,60,0); return -.35f; }
            case ECLIPSE -> { return .3f; }
            case RIFT -> effect(target,LEVITATION,30,1);
            case OMEN -> { return .25f; }
            default -> throw new IllegalArgumentException(power.name());
        }
        return 0;
    }
}
