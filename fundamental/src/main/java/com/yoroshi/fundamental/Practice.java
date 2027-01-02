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
import static com.yoroshi.fundamental.Mastery.*;

@Mod.EventBusSubscriber(modid=ID)
public final class Practice {
    static final int FLOW=1, SENSE=2, VEIL=4, REST=8, AIR=16;
    private int testAir, stepCooldown, stepRecovery, previewRemainder;
    private void advanceAir(ServerPlayer p,CompoundTag tag,int tech) {
        if(testing) return;
        int tier=AirMastery.train(tag,tech);
        if(tier>0) say(p,AirMastery.name(tech)+" "+"I".repeat(tier));
    }

    boolean selectTestAir(int technique) {
        if(!testing || (technique!=6 && technique!=7)) return false;
        flags&=~AIR;
        testAir=technique;
        return true;
    }
    private static final Map<Player,Practice> sessions = new WeakHashMap<>();
    private int flags, burstTicks;
    private final int[] debounce=new int[Action.values().length];
    private Vec3 last, anchor, meditationLast;
    private View sent;
    private int restTime;
    private double savings;
    private boolean stationary;
    private int veilPower;
    private Vec3 lastStep;

    @SubscribeEvent(priority=net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void damage(net.minecraftforge.event.entity.living.LivingDamageEvent event) {
        if(!(event.getAmount()>0)) return;
        if(event.getEntity() instanceof ServerPlayer hit) expose(hit,30);
        if(event.getSource().getEntity() instanceof ServerPlayer attacker) expose(attacker,60);
    }

    private static void expose(ServerPlayer p,int ticks) {
        AuraDataAccess.withData(p,d -> Concealment.expose(stats(d),ticks));
    }
    private boolean appliedFlow;
    Developer.Settings developer;
    private boolean testing;

    private int delay(int ticks) {
        return developer==null?ticks:Math.round(ticks*developer.cooldown);
    }

    private void refill(AuraEnergy e) {
        if(developer!=null && developer.unlimited) e.receive(e.getCapacity()-e.getEnergy(),false);
    }

    void startCreator() { flags=FLOW; }

    void testAll(boolean enabled) {
        if(testing==enabled) return;
        testing=enabled;
        testAir=0;
        flags=burstTicks=veilPower=restTime=0;
        sent=null;
    }

    // Only project ranks and paths onto a temporary copy. Keep real timers and XP in the save.
    CompoundTag techniques(CompoundTag saved) {
        if(!testing) return saved;
        var copy=saved.copy();
        int choice=airChoice(saved);
        copy.putInt("StepRemainder",previewRemainder);
        for(int i=6;i<=7;i++) copy.putInt("SkyPractice"+i,AirMastery.goal(i));
        copy.putInt("AirChoice",testAir!=0?testAir:choice>0?choice:6);
        for(int i=0;i<TECH.length;i++) {
            int n=PATHS[i].length;
            copy.putIntArray("Tree"+i,java.util.stream.IntStream.rangeClosed(1,n).toArray());
            copy.putInt("Rank"+i,3);
            copy.putInt("Seen"+i,(1<<n)-1);
            copy.putInt("Owned"+i,((1<<n)-1)<<1);
        }
        return copy;
    }


    static Practice session(Player p) { return sessions.computeIfAbsent(p, k -> new Practice()); }
    static CompoundTag stats(IAuraData data) { return data.getExtensionData(ID); }
    @SubscribeEvent
    public static void breakSpeed(PlayerEvent.BreakSpeed event) {
        var p=event.getEntity();
        if(p instanceof ServerPlayer) AuraDataAccess.withData(p,d ->
            boostMining(event,stats(d).getInt("Strength")));
    }
    static void boostMining(PlayerEvent.BreakSpeed event,int points) {
        if(points>0 && event.getNewSpeed()>0)
            event.setNewSpeed((float)(event.getNewSpeed()*(1+points*Rules.read(Rules.MINING)/100)));
    }
    static final int MAX_LEVEL=300, MAX_XP=(MAX_LEVEL-1)*100;
    static int level(CompoundTag tag) { return Math.min(MAX_LEVEL,1 + tag.getInt("Practice") / 100); }
    static void setXP(CompoundTag tag,long xp) {
        tag.putInt("Practice",(int)Math.min(MAX_XP,Math.max(0L,xp)));
        AuraTypes.assign(tag);
    }
    public static boolean flowing(ServerPlayer p) { return (session(p).flags&FLOW)!=0; }
    static int rank(CompoundTag tag,String key) { return stage(tag,key.equals("Sense")?2:3); }
    static int range(int rank) { return rank>=3?125:25*rank; }
    static boolean hidden(int sensing, int veil) { return veil > 0 && veil >= sensing; }

    static double savingsFor(CompoundTag tag,int flags,boolean sprint,double aptitude) {
        double base=Math.max(0,aptitude)+.70*Math.tanh(.025*Math.max(0,tag.getInt("Control")));
        boolean flow=(flags&FLOW)!=0, sense=(flags&SENSE)!=0, veil=(flags&VEIL)!=0;
        double saved=0;
        if(flow) {
            double bonus=.04*Math.max(0,stage(tag,0)-1)+(has(tag,0,3)?.15:0);
            if((sense || veil) && has(tag,0,8)) bonus+=.10;
            saved+=Math.min(.85,base+bonus);
        }
        if(sense) saved+=Math.min(.85,base+(has(tag,2,6)?.15:0));
        if(veil) {
            double bonus=(has(tag,3,4)?.15:0)+(flow && has(tag,3,8)?.10:0);
            saved+=(sprint?2:1)*Math.min(.85,base+bonus);
        }
        return saved;
    }

    static int toggleFlow(int flags,boolean veiledFlow) {
        if((flags&FLOW)==0) {
            flags|=FLOW;
            flags&=~REST;
            if(!veiledFlow) flags&=~VEIL;
        } else flags&=~FLOW;
        return flags;
    }

    static int toggleVeil(int flags,boolean veiledFlow) {
        if((flags&VEIL)==0) {
            flags|=VEIL;
            flags&=~REST;
            if(!veiledFlow) flags&=~FLOW;
        } else flags&=~VEIL;
        return flags;
    }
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
        return transfer(from,to,15);
    }
    static int transfer(AuraEnergy from,AuraEnergy to,int limit) {
        if (from == to) return 0;
        int amount = to.receive(from.extract(limit,true),true);
        return to.receive(from.extract(amount,false),false);
    }
    static void say(Player p,String s) { p.displayClientMessage(Component.literal(s),true); }

    static void act(ServerPlayer p,Action action) {
        if (p==null || !p.isAlive() || p.isSpectator()) return;
        var state=session(p);
        if (state.debounce[action.ordinal()]>0) return;
        state.debounce[action.ordinal()]=action==Action.STEP?1:4;
        AuraDataAccess.withData(p,d -> state.perform(p,d,action));
    }

    private void perform(ServerPlayer p, IAuraData d, Action action) {
        initialize(d);
        var saved=stats(d);
        seed(saved,p.getUUID());
        AuraTypes.bindProfile(d,saved);
        var tag=techniques(saved);
        var e=d.getEnergyStorage();
        refill(e);
        if ((action==Action.SENSE || action==Action.VEIL) && !testing && level(tag)<10) {
            say(p,"Train Aura Mastery to level 10 first");
            return;
        }
        int technique=switch(action) { case FLOW->0; case REST->1; case SENSE->2; case VEIL->3; case BURST->4; case GIVE->5; case FLIGHT->6; case STEP->7; };
        if(technique>=6 && airChoice(tag)!=technique) return;
        if(stage(tag,technique)==0) { say(p,"Unlock "+TECH[technique]+" I in Technique Paths"); return; }
        if (action!=Action.REST && e.getEnergy()==0) { say(p,"Meditate to restore aura"); return; }
        switch(action) {
            case FLIGHT -> {
                if((flags&AIR)!=0) { flags&=~AIR; say(p,"Flight released"); return; }
                int cost=has(tag,6,5)?1:3;
                if(!Aerial.allowed(p) || p.getAbilities().mayfly || e.getEnergy()<=cost) { say(p,"Flight unavailable"); return; }
                e.extract(cost,false);
                flags=(flags&~REST)|AIR;
                var abilities=p.getAbilities();
                saved.putFloat("FlightGrant",abilities.getFlyingSpeed());
                abilities.mayfly=abilities.flying=true;
                abilities.setFlyingSpeed(Aerial.speed(tag,flags,false,false));
                p.onUpdateAbilities();
                say(p,"Flight active");
            }
            case STEP -> {
                if(p.onGround() || p.getAbilities().mayfly) return;
                int bill=AirMastery.stepBill(tag,Aerial.stepCost(tag,p.getHealth()<p.getMaxHealth()/2));
                int cost=bill/20;
                if(!Aerial.allowed(p) || stepCooldown>0 || e.getEnergy()<cost) {
                    say(p,stepCooldown>0?"Air Step recovering":"Air Step needs clear movement and "+cost+" aura");
                    return;
                }
                e.extract(cost,false);
                if(testing) previewRemainder=bill%20;
                else saved.putInt("StepRemainder",bill%20);
                flags&=~REST;
                stepRecovery=20;
                stepCooldown=delay(Aerial.cooldown(tag));
                Aerial.move(p,Aerial.step(tag,flags,p.getLookAngle()),has(tag,7,5));
                practice(p,tag,7,habit(p,e));
                advanceAir(p,tag,7);
            }
            case FLOW -> {
                flags=toggleFlow(flags,has(tag,3,8));
                say(p,(flags&FLOW)!=0?"Aura Flow active":"Aura Flow released");
            }
            case SENSE -> flags=(flags ^ SENSE) & ~REST;
            case VEIL -> {
                // Veiled Flow is a discovered Principle, not a free rank bonus.
                flags=toggleVeil(flags,has(tag,3,8));
                veilPower=rank(tag,"Veil");
                say(p,(flags&VEIL)!=0?"Concealment active":"Concealment released");
            }
            case REST -> {
                if(flags==REST) {
                    flags=0;
                    meditationLast=null;
                } else {
                    flags=REST;
                    anchor=p.position();
                    meditationLast=p.position();
                }
            }
            case BURST -> {
                int cost=has(tag,4,6)?19:25;
                int radius=Math.round(((has(tag,4,1)?7:5)+(has(tag,4,8)?2:0))*(developer==null?1:developer.range));
                if (saved.getInt("Recovery")>0 || e.getEnergy()<cost) {
                    say(p,"Burst needs "+cost+" aura and full recovery"); return;
                }
                e.extract(cost,false);
                flags &= ~(REST|VEIL);
                saved.putInt("Recovery",delay(has(tag,4,7)?75:100));
                practice(p,tag,4,habit(p,e));
                if(has(tag,4,2)) {
                    p.push(p.getLookAngle().x,.18,p.getLookAngle().z);
                    p.hurtMarked=true;
                }
                if(has(tag,4,3)) reflect(p);
                burstTicks=15;
                Concealment.expose(saved,60);
                for (var target:p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(radius),
                        t -> t!=p && t.isAlive() && !t.isSpectator() && !p.isAlliedTo(t)
                            && p.distanceToSqr(t)<=radius*radius && p.hasLineOfSight(t)
                            && (!(t instanceof Player other) || p.canHarmPlayer(other)))) {
                    if(has(tag,4,5)) saved.putInt("Recovery",delay(65));
                    double force=.9+.1*(stage(tag,4)-1)+.8*Math.tanh(tag.getInt("Output")*.025)+(has(tag,4,4)?.45:0);
                    target.knockback(force,p.getX()-target.getX(),p.getZ()-target.getZ());
                    target.hurtMarked=true;
                }
            }
            case GIVE -> {
                int reach=Math.round(((has(tag,5,4)?10:5)+(has(tag,5,8)?5:0))*(developer==null?1:developer.range));
                var target=p.level().getEntitiesOfClass(ServerPlayer.class,p.getBoundingBox().inflate(reach),
                    t -> t!=p && t.isAlive() && !t.isSpectator() && p.distanceToSqr(t)<=reach*reach
                        && p.hasLineOfSight(t) && p.getLookAngle().dot(t.getEyePosition()
                            .subtract(p.getEyePosition()).normalize())>0.94)
                    .stream().min(Comparator.comparingDouble(t -> p.distanceToSqr(t))).orElse(null);
                if (target==null) { say(p,"Face a player within "+reach+" blocks"); return; }
                AuraDataAccess.withData(target,other -> {
                    var dest=other.getEnergyStorage();
                    int limit=15+2*(stage(tag,5)-1);
                    if(has(tag,5,1)) limit+=8;
                    if(has(tag,5,3) && target.getHealth()<target.getMaxHealth()/2) limit+=17;
                    if(has(tag,5,5) && p.distanceTo(target)<2) limit+=15;
                    if(has(tag,5,6) && dest.getEnergy()<10) limit+=20;
                    if(has(tag,5,7) && e.getEnergy()>e.getCapacity()*.75) limit+=13;
                    int n=transfer(e,dest,limit);
                    if(n>0) {
                        Concealment.expose(saved,20);
                        practice(p,tag,5,habit(p,e));
                        if(has(tag,5,2) && n>=10) target.heal(.5f);
                    }
                    say(p,"Shared "+n+" aura");
                    if (n>0) say(target,"Received "+n+" aura");
                });
            }
        }
    }

    static int habit(ServerPlayer p,AuraEnergy e) {
        if(p.getHealth()<p.getMaxHealth()/2) return 6;
        if(p.isShiftKeyDown()) return 1;
        if(p.isSprinting()) return 2;
        if(e.getEnergy()<e.getCapacity()/3) return 3;
        if(p.isInWater()) return 5;
        if(p.level().isNight()) return 7;
        return 4;
    }

    private static void reflect(ServerPlayer p) {
        for(var shot:p.level().getEntitiesOfClass(net.minecraft.world.entity.projectile.Projectile.class,
                p.getBoundingBox().inflate(5))) {
            if(shot.getOwner()==p || !p.hasLineOfSight(shot)
                    || !incoming(shot.position().subtract(p.getBoundingBox().getCenter()),shot.getDeltaMovement())) continue;
            shot.setDeltaMovement(shot.getDeltaMovement().reverse());
            shot.setOwner(p);
            shot.hurtMarked=true;
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        sessions.remove(e.getEntity());
        if(e.getEntity() instanceof ServerPlayer p) AuraDataAccess.withData(p,d->Aerial.release(p,stats(d)));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)
                || p instanceof FakePlayer) return;
        if (!p.isAlive() || p.isSpectator()) {
            AuraDataAccess.withData(p,d->Aerial.release(p,stats(d)));
            var old=sessions.remove(p);
            if(old!=null && old.developer!=null) Developer.refresh(p);
            return;
        }
        AuraDataAccess.withData(p,d -> session(p).update(p,d));
    }

    void update(ServerPlayer p, IAuraData d) {
        initialize(d);
        var saved=stats(d);
        seed(saved,p.getUUID());
        AuraTypes.bindProfile(d,saved);
        var tag=techniques(saved);
        var energy=d.getEnergyStorage();
        for(int i=0;i<debounce.length;i++) if(debounce[i]>0) debounce[i]--;
        refill(energy);
        if (burstTicks>0) burstTicks--;
        if(stepCooldown>0) stepCooldown--;
        if(stepRecovery>0) stepRecovery--;
        if((flags&AIR)!=0) {
            var abilities=p.getAbilities();
            if(!Aerial.allowed(p) || !abilities.flying || energy.getEnergy()==0 || airChoice(tag)!=6)
                flags&=~AIR;
            else {
                p.fallDistance=0;
                float speed=Aerial.speed(tag,flags,p.getXRot()<-20,p.isShiftKeyDown());
                if(abilities.getFlyingSpeed()!=speed) {
                    abilities.setFlyingSpeed(speed);
                    p.onUpdateAbilities();
                }
            }
        }
        Concealment.tick(saved);
        if (saved.getInt("Recovery")>0) saved.putInt("Recovery",saved.getInt("Recovery")-1);
        if(flags==REST) {
            if(has(tag,1,8) && meditationLast!=null && !p.isSprinting()
                    && p.position().distanceToSqr(meditationLast)<=.08) anchor=p.position();
            double meditationDrift=has(tag,1,2)?.49:.04;
            boolean interrupted=p.position().distanceToSqr(anchor)>meditationDrift
                || has(tag,1,8)&&p.isSprinting() || p.hurtTime>0 || p.isPassenger()
                || p.isSwimming() || p.isSleeping() || p.isFallFlying();
            meditationLast=p.position();
            if(interrupted) {
                flags=0;
                meditationLast=null;
            }
        } else {
            meditationLast=null;
            restTime=0;
        }
        if((flags&VEIL)!=0) {
            boolean still=lastStep!=null && p.position().distanceToSqr(lastStep)<.0001;
            lastStep=p.position();
            int bonus=0;
            if(has(tag,3,1)&&still) bonus++;
            if(has(tag,3,2)&&!still&&!p.isSprinting()) bonus++;
            if(has(tag,3,3)&&p.level().getMaxLocalRawBrightness(p.blockPosition())<7) bonus++;
            if(has(tag,3,5)&&p.level().isNight()) bonus++;
            if(has(tag,3,6)&&p.isShiftKeyDown()) bonus++;
            if(has(tag,3,7)&&p.getHealth()<p.getMaxHealth()/2) bonus++;
            veilPower=Concealment.power(rank(tag,"Veil"),p.isSprinting(),p.isShiftKeyDown(),bonus);
        } else {
            lastStep=null;
            veilPower=0;
        }
        if (p.tickCount%20==0) {
            boolean moving=last!=null && last.distanceToSqr(p.position())>1 && !p.isPassenger();
            stationary=!moving;
            last=p.position();
            int cost=Integer.bitCount(flags & (FLOW|SENSE|VEIL));
            if ((flags&VEIL)!=0 && p.isSprinting()) cost++;
            if((flags&AIR)!=0) {
                int flight=Aerial.flightCost(moving,p.isSprinting());
                cost+=flight;
                savings+=flight*AirMastery.discount(tag,Aerial.flightDiscount(tag,
                    AuraProfile.scan(d).map(AuraProfile::efficiency).orElse(0.0),
                    energy.getEnergy()*2L<energy.getCapacity()));
            }
            if (cost>0) {
                savings+=savingsFor(tag,flags,p.isSprinting(),
                    AuraProfile.scan(d).map(AuraProfile::efficiency).orElse(0.0));
                int discount=Math.min(cost,(int)Math.floor(savings));
                savings-=discount;
                energy.extract(cost-discount,false);
                if (energy.getEnergy()==0) { flags=0; say(p,"Aura exhausted"); }
            } else if(stepRecovery==0 || flags==REST) {
                int gain=2;
                if(flags==REST) {
                    restTime++;
                    if(energy.getEnergy()<energy.getCapacity()) practice(p,tag,1,habit(p,energy));
                    gain=10+2*(stage(tag,1)-1);
                    if(has(tag,1,1)) gain+=4;
                    if(has(tag,1,5)&&energy.getEnergy()<energy.getCapacity()/2) gain+=8;
                    if(has(tag,1,7)&&restTime>5) gain+=10;
                    if(has(tag,1,4) && restTime%4==0) p.heal(1);
                    if(has(tag,1,6)) saved.putInt("Recovery",Math.max(0,saved.getInt("Recovery")-12));
                }
                int stamina=tag.getInt("Stamina");
                energy.receive(gain+stamina/5+(p.tickCount/20%5<stamina%5?1:0),false);
            }
            if((flags&VEIL)!=0 && !moving && p.isShiftKeyDown() && saved.getInt("Exposure")==0)
                practice(p,tag,3,8);
            if (moving && flags!=0 && flags!=REST) {
                int habit=habit(p,energy);
                if((flags&AIR)!=0) {
                    practice(p,tag,6,habit);
                    advanceAir(p,tag,6);
                }
                if((flags&FLOW)!=0) practice(p,tag,0,habit);
                if((flags&SENSE)!=0) practice(p,tag,2,habit);
                if((flags&VEIL)!=0 && saved.getInt("Exposure")==0) practice(p,tag,3,habit);
                int before=level(tag);
                AuraProfile.trainSecond(d);
                if(before<MAX_LEVEL) setXP(saved,(long)tag.getInt("Practice")+Rules.read(Rules.XP));
                if ((flags&SENSE)!=0) tag.putInt("Sense",tag.getInt("Sense")+1);
                if ((flags&VEIL)!=0) tag.putInt("Veil",tag.getInt("Veil")+1);
                if (before!=level(saved)) say(p,level(saved)==10 ? "Sensing and Concealment available in Technique Paths"
                    : level(saved)==11 ? "Aura awakened" : "Aura Mastery "+level(saved));
            }
        }
        // Reapply on every transition, including exhaustion on this tick.
        if(energy.getEnergy()==0) flags &= ~(FLOW|SENSE|VEIL|AIR);
        if((flags&AIR)==0) Aerial.release(p,saved);
        boolean active=(flags&FLOW)!=0;
        if(p.tickCount%5==0 || active!=appliedFlow) {
            apply(p,tag,active,energy.getEnergy()>=energy.getCapacity()*.75);
            appliedFlow=active;
        }
        if (p.tickCount%5!=0 || p instanceof FakePlayer) return;
        if(testing) tag=techniques(saved);
        if(p.tickCount%10==0) observe(p,tag);
        var snapshot=AuraTypes.snapshot(p,tag);
        if(testing) {
            snapshot.putBoolean("Testing",true);
            snapshot.putInt("Points",points(saved));
            snapshot.putInt("Reserve",reserve(saved));
        }
        if((flags&VEIL)!=0) {
            snapshot.putInt("VeilPower",veilPower);
            snapshot.putInt("ExposedSeconds",(saved.getInt("Exposure")+19)/20);
        }
        var view=new View(level(tag),tag.getInt("Practice")%100,flags,Math.min(3,rank(tag,"Sense")),
            rank(tag,"Veil"),(saved.getInt("Recovery")+19)/20,scan(p,tag),seatedNear(p),snapshot);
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

    // A private bounded list of signatures. Only a recognition bit goes to the client.
    static void remember(CompoundTag tag,UUID signature) {
        if(!tag.contains("Known")) tag.put("Known",new CompoundTag());
        var known=tag.getCompound("Known");
        String id=signature.toString();
        if(known.contains(id)) return;
        int slot=tag.getInt("NextKnown")&255;
        String key="Slot"+slot;
        if(known.contains(key)) known.remove(known.getString(key));
        known.putString(key,id);
        known.putBoolean(id,true);
        tag.putInt("NextKnown",(slot+1)&255);
    }

    private static void observe(ServerPlayer p,CompoundTag tag) {
        int distance=has(tag,2,1)?32:16;
        var look=p.getLookAngle();
        var eye=p.getEyePosition();
        for(var target:p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(distance),
            t -> t!=p && t.isAlive() && !t.isSpectator() && !t.isInvisibleTo(p)
                && p.distanceToSqr(t)<=distance*distance)) {
            if(look.dot(target.getEyePosition().subtract(eye).normalize())<.82 || !p.hasLineOfSight(target)) continue;
            if(target instanceof ServerPlayer other && (session(other).flags&VEIL)!=0) continue;
            AuraDataAccess.get(target).resolve().flatMap(AuraProfile::scan)
                .ifPresent(profile -> remember(tag,profile.signature()));
        }
    }

    static boolean recognizes(CompoundTag tag,int skill,UUID signature) {
        return skill>=2 && tag.getCompound("Known").getBoolean(signature.toString());
    }

    private static boolean familiar(CompoundTag tag,LivingEntity target,int skill) {
        return skill>=2 && tag.contains("Known") && AuraDataAccess.get(target).resolve().flatMap(AuraProfile::scan)
            .map(profile -> recognizes(tag,skill,profile.signature())).orElse(false);
    }

    private static int colorOf(LivingEntity entity) {
        return AuraDataAccess.get(entity).resolve().map(AuraProfile::color).orElse(0x59EEDF);
    }

    List<Trace> scan(ServerPlayer p,CompoundTag tag) {
        int skill=(flags&SENSE)!=0 ? rank(tag,"Sense") : 0;
        boolean aware=flags==REST && has(tag,1,3);
        int radius=Math.max(20,range(skill));
        if(skill>0 && (has(tag,2,2) || has(tag,2,5) && stationary)) radius=radius+(has(tag,2,2)?15:0)+(has(tag,2,5)&&stationary?25:0);
        if(skill>0 && has(tag,2,8)) radius+=20;
        final int limit=radius*radius;
        var targets=p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(radius),
            t -> t!=p && t.isAlive() && !t.isSpectator() && p.distanceToSqr(t)<=limit
                && (aware || skill>0 || t instanceof Player));
        targets.sort(Comparator.comparingDouble(t -> p.distanceToSqr(t)));
        var result=new ArrayList<Trace>();
        double observer=AuraSignal.player(level(tag),(flags&FLOW)!=0);
        boolean own=(flags&FLOW)!=0 || burstTicks>0;
        if(own) result.add(new Trace(p.getId(),0,burstTicks>0,colorOf(p),AuraSignal.light(observer),false));
        for (var t:targets) {

            boolean burst=false;
            double strength=AuraSignal.mob(t);
            if (t instanceof ServerPlayer other) {
                if (other.isInvisibleTo(p)) continue;
                var state=session(other);
                burst=state.burstTicks>0;
                if (!aware && skill==0 && !burst && (state.flags&FLOW)==0) continue;
                var data=AuraDataAccess.get(other).resolve().orElse(null);
                if (data==null) continue;
                var their=stats(data);
                if(!burst && (state.flags&VEIL)!=0) {
                    int penetration=skill+(skill>0 && has(tag,2,4)?1:0);
                    var reading=Concealment.read(penetration,state.veilPower,
                            p.distanceToSqr(other),their.getInt("Exposure"));
                    if(reading==Concealment.Reading.HIDDEN) continue;
                    if(reading==Concealment.Reading.TRACE) {
                        result.add(new Trace(t.getId(),0,false,Concealment.TRACE_COLOR,
                                Concealment.TRACE_LIGHT,false,true));
                        continue;
                    }
                }
                strength=AuraSignal.player(level(their),(state.flags&FLOW)!=0);
            } else if (!aware && skill==0) continue;
            double ratio=strength/observer;
            int pressure=ratio>=3 ? 2 : ratio>1.15 ? 1 : ratio<0.65 ? -1 : 0;
            result.add(new Trace(t.getId(),pressure,burst,colorOf(t),AuraSignal.light(strength),familiar(tag,t,skill)));
        }
        if(result.size()>48) {
            // Strong signatures first, nearest first within each tier. Keep the own trace.
            result.subList(own?1:0,result.size()).sort(Comparator.comparingInt(
                (Trace t) -> t.light()>=80?t.light():0).reversed());
            result.subList(48,result.size()).clear();
        }
        return result;
    }
}
