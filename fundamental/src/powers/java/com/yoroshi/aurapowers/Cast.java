package com.yoroshi.aurapowers;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import static net.minecraft.world.effect.MobEffects.*;

final class Cast {
    private static void buff(LivingEntity target,MobEffect effect,int ticks,int level) {
        target.addEffect(new MobEffectInstance(effect,ticks,level,false,false,true));
    }

    static void self(ServerPlayer p,Combat.Move move) {
        switch(move) {
            case SKIN -> buff(p,DAMAGE_RESISTANCE,90,0);
            case BOLT -> { buff(p,ABSORPTION,80,0); buff(p,MOVEMENT_SPEED,60,0); }
            case AEGIS -> buff(p,ABSORPTION,120,1);
            case SHIFT -> { buff(p,NIGHT_VISION,400,0); buff(p,MOVEMENT_SPEED,60,0); }
            case ECHO -> { p.heal(2); buff(p,DAMAGE_BOOST,60,0); }
            case VOID -> { buff(p,INVISIBILITY,55,0); buff(p,DAMAGE_RESISTANCE,55,0); }
            case RUSH -> buff(p,MOVEMENT_SPEED,80,2);
            case DIAMOND -> { buff(p,DAMAGE_RESISTANCE,80,1); buff(p,MOVEMENT_SLOWDOWN,80,0); }
            case FADE -> buff(p,INVISIBILITY,120,0);
            case SPRING -> { buff(p,JUMP,80,3); buff(p,SLOW_FALLING,100,0); }
            case SHELL -> { buff(p,ABSORPTION,90,0); buff(p,FIRE_RESISTANCE,90,0); }
            case TIDE -> { buff(p,DOLPHINS_GRACE,120,0); buff(p,WATER_BREATHING,240,0); }
            case MEND -> { p.heal(3); buff(p,REGENERATION,80,0); }
            case FATE -> buff(p,DAMAGE_RESISTANCE,35,3);
            default -> throw new IllegalArgumentException(move.name());
        }
    }

    static void hit(ServerPlayer p,LivingEntity target,Combat.Move move) {
        switch(move) {
            case PUNCH,LANCE,SNIPER -> {}
            case FIST -> push(p,target,.6,.15);
            case PULSE -> push(p,target,.45,.1);
            case EDGE -> buff(p,DIG_SPEED,50,0);
            case FLAME -> target.setSecondsOnFire(3);
            case GRIP -> buff(target,MOVEMENT_SLOWDOWN,45,5);
            case REPEL -> push(p,target,1.35,.25);
            case GRAVITY -> { push(p,target,-1,.2); buff(target,LEVITATION,40,1); }
            case TITAN -> push(p,target,.2,.85);
            case BEACON -> buff(target,GLOWING,180,0);
            case GALE -> push(p,target,1,.45);
            case PIN -> buff(target,MOVEMENT_SLOWDOWN,30,5);
            case THORNS -> buff(target,POISON,70,0);
            case FANG -> buff(target,POISON,30,0);
            case NET -> { buff(target,MOVEMENT_SLOWDOWN,65,2); buff(target,DIG_SLOWDOWN,65,1); }
            case HAMMER -> push(p,target,.9,.35);
            case INFERNO -> { target.setSecondsOnFire(5); buff(p,FIRE_RESISTANCE,80,0); }
            case FROST -> buff(target,MOVEMENT_SLOWDOWN,75,2);
            case HONEY -> { buff(target,MOVEMENT_SLOWDOWN,50,3); buff(p,MOVEMENT_SPEED,50,0); }
            case DRAIN -> p.heal(2);
            case DRAG -> push(p,target,-1,.12);
            case CHILL -> target.setTicksFrozen(Math.max(180,target.getTicksFrozen()));
            case WEAKEN -> buff(target,WEAKNESS,80,0);
            case BLIND -> buff(target,BLINDNESS,45,0);
            case REVERSAL -> { push(p,target,.9,.1); buff(p,DAMAGE_RESISTANCE,40,0); }
            case ECLIPSE -> buff(target,DARKNESS,60,0);
            case RIFT -> buff(target,LEVITATION,40,1);
            case OMEN -> buff(target,WITHER,50,0);
            default -> throw new IllegalArgumentException(move.name());
        }
    }

    private static void push(ServerPlayer p,LivingEntity target,double force,double lift) {
        var delta=target.position().subtract(p.position()).normalize().scale(force);
        target.push(delta.x,lift,delta.z);
        target.hurtMarked=true;
    }
}
