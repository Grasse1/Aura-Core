package com.yoroshi.fundamental;

import com.yoroshi.auracore.api.IAuraData;
import com.yoroshi.auracore.api.AuraAttributes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.*;
import java.util.*;
import static com.yoroshi.fundamental.Rules.*;
import static com.yoroshi.fundamental.Practice.*;

final class Mastery {
    static final String[] STATS={"Strength","Speed","Endurance","Stamina","Capacity","Output","Control"};
    static final String[] BENEFITS={"Melee and mining","Movement speed","Health and toughness","Resting recovery","Aura reserve","Burst force","Sustained efficiency"};
    static final String[] TECH={"Flow","Meditation","Sensing","Concealment","Burst","Transfer"};
    // Stable one-based IDs. Saved slots are never sorted by strength.
    static final String[][] PATHS={
        {"Reinforcement","Acceleration","Efficiency","Heavy Hand","Anchor","Second Wind","Surge"},
        {"Recovery","Focus","Awareness","Mending","Deep Rest","Still Heart","Patience"},
        {"Perception","Detection","Instinct","Clarity","Farsight","Vigil","Insight"},
        {"Stillness","Quiet Step","Shadow","Low Profile","Nightfall","Mask","Fade"},
        {"Shockwave","Impulse","Repulsion","Impact","Rebound","Economy","Tempo"},
        {"Channeling","Resonance","Lifeline","Reach","Touch","Last Gift","Overflow"}
    };
    static final String[][] EFFECT={
        {"More armor","Move faster","Lower drain","Harder strikes","Resist knockback","Speed at low health","Power at high aura"},
        {"Faster recovery","Tolerate small movements","Sense nearby life","Heal slowly","Rapid refill below half","Recover after bursting","Gain more after 5 seconds"},
        {"Recognize at longer range","Wider, denser scan","Earlier projectile alerts","Pierce one veil rank","Better scan while still","Lower drain","Read nearby distances"},
        {"Stronger while still","Stronger while walking","Stronger in darkness","Lower drain","Stronger at night","Stronger while sneaking","Stronger at low health"},
        {"Wider blast","Dash forward","Reflect incoming shots","Greater force","Faster cooldown on hit","Lower cost","Shorter cooldown"},
        {"Larger transfers","Restore a little health","Give more to injured","Longer reach","Share more up close","Boost depleted allies","Give more at high aura"}
    };

    static void migrate(CompoundTag t) {
        if(t.contains("Durability") || t.contains("Vitality")) {
            t.putInt("Endurance",t.getInt("Endurance")+t.getInt("Durability")+t.getInt("Vitality"));
            t.remove("Durability");
            t.remove("Vitality");
        }
    }
    static int count(CompoundTag t) {
        int n=0;
        for(int i=0;i<TECH.length;i++) if(path(t,i)!=0) n++;
        return n;
    }
    static int cost(CompoundTag t) {
        return read(FIRST)+count(t)*read(STEP);
    }
    static int points(CompoundTag t) {
        int lv=level(t), total=10*(lv-1)+20*(lv/5)+t.getInt("BonusPoints")+t.getInt("LegacyPoints");
        for(String stat:STATS) total-=t.getInt(stat);
        return total-t.getInt("PathSpent")-t.getInt("Durability")-t.getInt("Vitality");
    }

    static void seed(CompoundTag t,UUID identity) {
        if(t.getInt("Practice")>MAX_XP) {
            int oldLevel=1+t.getInt("Practice")/100;
            t.putInt("LegacyPoints",10*(oldLevel-MAX_LEVEL)+20*(oldLevel/5-MAX_LEVEL/5));
            t.putInt("Practice",MAX_XP);
        }
        migrate(t);
        AuraTypes.assign(t);
        if(t.getBoolean("FourPaths")) return;
        boolean legacy=t.contains("Tree0");
        Random rng=new Random(identity.getMostSignificantBits() ^ Long.rotateLeft(identity.getLeastSignificantBits(),17));
        for(int i=0;i<6;i++) {
            var paths=new ArrayList<>(List.of(1,2,3,4,5,6,7));
            Collections.shuffle(paths,rng);
            int[] old=t.getIntArray("Tree"+i), affinity=t.getIntArray("Affinity"+i);
            int mask=t.getInt("Seen"+i), chosen=path(t,i);
            var keep=new LinkedHashSet<Integer>();
            if(chosen>0) keep.add(chosen);
            for(int j=0;j<old.length;j++) if((mask&(1<<j))!=0) keep.add(old[j]);
            for(int id:old) keep.add(id);
            keep.addAll(paths);
            int[] tree=keep.stream().limit(4).mapToInt(Integer::intValue).toArray();
            int[] progress=new int[4];
            int seen=0;
            for(int j=0;j<4;j++) {
                if(tree[j]==chosen) seen|=1<<j;
                for(int k=0;k<old.length;k++) if(tree[j]==old[k]) {
                    if((mask&(1<<k))!=0) seen|=1<<j;
                    if(k<affinity.length) progress[j]=affinity[k];
                }
            }
            t.putIntArray("Tree"+i,tree);
            t.putIntArray("Affinity"+i,progress);
            t.putInt("Seen"+i,seen);
        }
        t.putBoolean("FourPaths",true);
        if(legacy) return;
        t.putInt("Use2",t.getInt("Sense"));
        t.putInt("Use3",t.getInt("Veil"));
    }

    static int stage(CompoundTag t,int i) {
        if((i==2||i==3) && level(t)<10) return 0;
        return Math.min(3,1+t.getInt("Use"+i)/(i>=4?4:i>=2?120:30));
    }

    static int path(CompoundTag t,int i) { return t.getInt("Path"+i); }

    // Only actual technique use advances discovery. Context changes which branch surfaces first.
    static boolean train(CompoundTag t,int i,int habit) {
        if(path(t,i)!=0 || stage(t,i)==0) return false;
        int n=t.getInt("Use"+i)+1;
        t.putInt("Use"+i,n);
        if(stage(t,i)<3) return false;
        int[] tree=t.getIntArray("Tree"+i);
        int mask=t.getInt("Seen"+i);
        String key="Affinity"+i;
        int[] affinity=t.getIntArray(key);
        if(affinity.length!=tree.length) affinity=new int[tree.length];
        int best=-1;
        for(int j=0;j<tree.length;j++) {
            if((mask&(1<<j))!=0) continue;
            affinity[j]+=tree[j]==habit?4:1;
            if(best<0 || affinity[j]>affinity[best]) best=j;
        }
        t.putIntArray(key,affinity);
        if(best<0 || (Integer.bitCount(mask)>0 && affinity[best]<(i>=4?6:45))) return false;
        t.putInt("Seen"+i,mask|(1<<best));
        t.putIntArray(key,new int[tree.length]);
        return true;
    }

    static void practice(ServerPlayer p,CompoundTag t,int i,int habit) {
        if(train(t,i,habit)) say(p,TECH[i]+" discovery  •  Aura Mastery");
    }

    private static String gain(CompoundTag tag,String stat,double rate) {
        int n=tag.getInt(stat);
        double delta=AuraAttributes.effective(n+1)-AuraAttributes.effective(n);
        return java.math.BigDecimal.valueOf(delta*rate).setScale(4,java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString();
    }

    static CompoundTag visible(CompoundTag t) {
        var out=new CompoundTag();
        out.putInt("Points",points(t));
        out.putInt("Cost",cost(t));
        out.putInt("Count",count(t));
        out.putInt("Limit",read(LIMIT));
        out.putString("BaseCaps","Outside Flow   Damage +"+read(DAMAGE_CAP)+"%   Speed +"+read(SPEED_CAP)+"%");
        out.putString("Benefit0","Damage +"+gain(t,"Strength",read(DAMAGE))+"%   Mining +"+read(MINING)+"%");
        out.putString("Benefit1","Movement speed +"+gain(t,"Speed",read(SPEED))+"%");
        out.putString("Benefit2","HP +"+gain(t,"Endurance",read(HP))+"%   Toughness +"+gain(t,"Endurance",read(TOUGH))+"%");
        for(String s:STATS) out.putInt(s,t.getInt(s));
        for(int i=0;i<6;i++) {
            int[] slots=t.getIntArray("Tree"+i).clone();
            for(int j=0;j<slots.length;j++) if((t.getInt("Seen"+i)&(1<<j))==0) slots[j]=0;
            out.putIntArray("Tree"+i,slots);
            out.putInt("Stage"+i,stage(t,i));
            out.putInt("Path"+i,path(t,i));
        }
        return out;
    }

    static boolean choose(IAuraData d,int technique,int slot) {
        var t=stats(d);
        migrate(t);
        if(technique==-1) {
            if(slot<0 || slot>=STATS.length || points(t)<=0) return false;
            var e=d.getEnergyStorage();
            if(slot==4) {
                if(e.getCapacity()>Integer.MAX_VALUE-5) return false;
                e.setCapacity(e.getCapacity()+5);
            }
            t.putInt(STATS[slot],t.getInt(STATS[slot])+1);
            return true;
        }
        if(technique<0 || technique>=6 || stage(t,technique)!=3 || path(t,technique)!=0) return false;
        int[] tree=t.getIntArray("Tree"+technique);
        if(slot<0 || slot>=tree.length || (t.getInt("Seen"+technique)&(1<<slot))==0) return false;
        int price=cost(t);
        if(count(t)>=read(LIMIT) || points(t)<price) return false;
        t.putInt("PathSpent",t.getInt("PathSpent")+price);
        t.putInt("Path"+technique,tree[slot]);
        return true;
    }

    static void apply(ServerPlayer p,CompoundTag t,boolean auraMode,boolean full) {
        int flow=auraMode?path(t,0):0;
        var rates=new AuraAttributes.Rates(read(DAMAGE),read(SPEED),read(HP),read(TOUGH),
                read(DAMAGE_CAP),read(SPEED_CAP));
        var bonus=AuraAttributes.calculate(t.getInt("Strength"),t.getInt("Speed"),
                t.getInt("Endurance"),auraMode,rates);
        modifier(p,Attributes.ATTACK_DAMAGE,bonus.damage(),true);
        modifier(p,Attributes.MOVEMENT_SPEED,bonus.speed(),true);
        modifier(p,Attributes.MAX_HEALTH,bonus.health(),true);
        modifier(p,Attributes.ARMOR_TOUGHNESS,bonus.toughness(),true);
        modifier(p,Attributes.ATTACK_DAMAGE,flow==4?2:flow==7&&full?3:0,false);
        modifier(p,Attributes.MOVEMENT_SPEED,flow==2?.02:flow==6&&p.getHealth()<p.getMaxHealth()/2?.035:0,false);
        modifier(p,Attributes.ARMOR,flow==1?4:0,false);
        modifier(p,Attributes.KNOCKBACK_RESISTANCE,flow==5?.5:0,false);
    }
    private static void modifier(ServerPlayer p,Attribute attribute,double amount,boolean percent) {
        var instance=p.getAttribute(attribute);
        if(instance==null) return;
        var id=UUID.nameUUIDFromBytes(("aurafundamental/"+attribute.getDescriptionId()+"/"+percent)
            .getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var old=instance.getModifier(id);
        if(old!=null && old.getAmount()==amount) return;
        if(old!=null) instance.removeModifier(id);
        if(amount!=0) instance.addTransientModifier(new AttributeModifier(id,"Aura mastery",amount,percent?AttributeModifier.Operation.MULTIPLY_TOTAL:AttributeModifier.Operation.ADDITION));
    }
}
