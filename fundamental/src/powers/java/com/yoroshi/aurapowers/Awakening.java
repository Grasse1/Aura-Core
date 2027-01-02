package com.yoroshi.aurapowers;

import com.yoroshi.fundamental.AuraTypes;
import com.yoroshi.fundamental.Practice;
import java.util.*;
import com.yoroshi.fundamental.Developer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod("aurapowers")
@Mod.EventBusSubscriber(modid="aurapowers")
public final class Awakening {
    public Awakening() {
        Combat.register();
        AuraTypes.registerAbilities((player,id) -> powers(player,id).stream().map(p -> p.label).toList());
    }

    enum Power {
        FIST("Iron Fist"), SKIN("Stone Skin"), PULSE("Far Pulse"), BOLT("Bolt Ward"),
        EDGE("Forged Edge"), AEGIS("Woven Aegis"), SHIFT("Night Shift"), FLAME("Emberform"),
        GRIP("Ground Bind"), REPEL("Repulsion"), ECHO("Last Echo"), VOID("Void Mantle"), GRAVITY("Gravity"),
        RUSH("Rush"), DIAMOND("Diamond Hide"), TITAN("Titan Lift"), FADE("Fade"), SPRING("Spring Tendons"),
        LANCE("Sky Lance"), BEACON("Beacon Shot"), GALE("Gale Arrow"), PIN("Pin Shot"), SNIPER("Horizon"),
        THORNS("Briar Armor"), SHELL("Crystal Shell"), FANG("Sawtooth"), NET("Silk Net"), HAMMER("Forge Hammer"),
        INFERNO("Inferno"), TIDE("Tide"), FROST("Frost"), HONEY("Honey"), MEND("Mending Light"),
        DRAIN("Siphon"), DRAG("Marionette"), CHILL("Cold Touch"), WEAKEN("Wither Grip"), BLIND("Blackout"),
        FATE("Fate Breaker"), REVERSAL("Reversal"), ECLIPSE("Eclipse"), RIFT("Rift"), OMEN("Omen");
        final String label;
        Power(String label) { this.label=label; }
    }

    // Keep each pair in save order. Twin affinities get both powers.
    static Power pick(AuraTypes.Type type,boolean second) {
        return switch(type) {
            case BODY_ENHANCER -> second?Power.SKIN:Power.FIST;
            case EMITTER -> second?Power.BOLT:Power.PULSE;
            case CREATOR -> second?Power.AEGIS:Power.EDGE;
            case TRANSFORMER -> second?Power.FLAME:Power.SHIFT;
            case MANIPULATOR -> second?Power.REPEL:Power.GRIP;
            case SPECIAL -> second?Power.VOID:Power.ECHO;
        };
    }

    static List<Power> select(AuraTypes.Identity id,long seed) {
        return select(id,seed,false);
    }

    private static final Power[] CATALOG=Power.values();
    static Power entry(AuraTypes.Type type,int slot) {
        return slot<2?pick(type,slot==1):CATALOG[Power.RUSH.ordinal()+5*type.ordinal()+slot-2];
    }

    static List<Power> select(AuraTypes.Identity id,long seed,boolean modern) {
        Power first=entry(id.primary(),AuraTypes.slot(id,seed,modern,0));
        if(id.secondary().isEmpty()) return List.of(first);
        return List.of(first,entry(id.secondary().get(),AuraTypes.slot(id,seed,modern,1)));
    }

    static List<Power> powers(ServerPlayer p,AuraTypes.Identity id) {
        var dev=Developer.get(p);
        if(dev==null) return id==null?List.of():AuraTypes.powerSeed(p).map(seed -> select(id,seed,AuraTypes.expanded(p))).orElse(List.of());
        Set<Power> active=new LinkedHashSet<>();
        if(dev.all) active.addAll(EnumSet.allOf(Power.class));
        else if(dev.type!=null) {
            for(int i=0;i<AuraTypes.POOL_SIZE;i++) active.add(entry(dev.type,i));
        } else if(id!=null) AuraTypes.powerSeed(p).ifPresent(seed -> active.addAll(select(id,seed,AuraTypes.expanded(p))));
        for(String key:dev.added) active.add(Power.valueOf(key));
        active.removeIf(power -> dev.removed.contains(power.name()));
        return List.copyOf(active);
    }

    @SubscribeEvent
    public static void hurt(LivingHurtEvent event) {
        if(!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        var target=event.getEntity();
        if(target==attacker) return;
        boolean direct=event.getSource().getDirectEntity()==attacker;
        if(attacker instanceof ServerPlayer p && Practice.flowing(p))
            apply(event,p,target,true,direct);
        if(target instanceof ServerPlayer p && Practice.flowing(p))
            apply(event,p,attacker,false,direct);
    }

    private static void apply(LivingHurtEvent event,ServerPlayer p,LivingEntity other,boolean attack,boolean direct) {
        var identity=AuraTypes.awakened(p);
        var dev=Developer.get(p);
        if(identity.isEmpty() && dev==null) return;
        float factor=1;
        for(var power:powers(p,identity.orElse(null))) {
            factor+=switch(power) {
                default -> Gifts.trigger(power,p,other,attack,direct);
                case GRAVITY -> {
                    if(dev!=null && attack && p.distanceToSqr(other)<=144*dev.range*dev.range) {
                        var pull=p.position().subtract(other.position()).normalize().scale(.65);
                        other.push(pull.x,.12,pull.z);
                        other.hurtMarked=true;
                    }
                    yield 0;
                }
                case FIST -> attack && direct?.08f:0;
                case SKIN -> !attack && direct?-.08f:0;
                case PULSE -> attack && p.distanceToSqr(other)>=36?.15f:0;
                case BOLT -> !attack && !direct?-.15f:0;
                case EDGE -> attack && direct && !p.getMainHandItem().isEmpty()?.09f:0;
                case AEGIS -> !attack && !p.getOffhandItem().isEmpty()?-.08f:0;
                case SHIFT -> attack && !p.level().isDay()?.12f:0;
                case FLAME -> attack && other.isOnFire()?.16f:0;
                case GRIP -> attack && other.onGround()?.07f:0;
                case REPEL -> !attack && p.distanceToSqr(other)<9?-.09f:0;
                case ECHO -> attack && p.getHealth()<p.getMaxHealth()/2?.2f:0;
                case VOID -> !attack && p.getHealth()<p.getMaxHealth()/2?-.2f:0;
            };
        }
        if(attack && dev!=null) factor*=dev.damage;
        if(factor!=1) event.setAmount(event.getAmount()*Math.max(0,factor));
    }
}
