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
    static final String[] TECH={"Flow","Meditation","Sensing","Concealment","Burst","Transfer","Flight","Air Step"};
    // Stable one-based IDs. Saved slots are never sorted by strength.
    static final String[][] PATHS={
        {"Reinforcement","Acceleration","Efficiency","Heavy Hand","Anchor","Second Wind","Surge","Adaptive Flow"},
        {"Recovery","Focus","Awareness","Mending","Deep Rest","Still Heart","Patience","Mobile Meditation"},
        {"Perception","Detection","Instinct","Clarity","Farsight","Vigil","Insight","Threat Mapping"},
        {"Stillness","Quiet Step","Shadow","Low Profile","Nightfall","Mask","Fade","Veiled Flow"},
        {"Shockwave","Impulse","Repulsion","Impact","Rebound","Economy","Tempo","Aftershock"},
        {"Channeling","Resonance","Lifeline","Reach","Touch","Last Gift","Overflow","Long Tether"},
        {"Tailwind","Updraft","Glide","Slipstream","Thermal","Crosswind","Air Brake","Reserve"},
        {"Stride","Quickstep","Economy","Vault","Feather","Momentum","Skybound","Escape"}
    };
    static final String[][] EFFECT={
        {"More armor","Move faster","Lower drain","Harder strikes","Resist knockback","Speed at low health","Power at high aura","Reduce combined-technique drain"},
        {"Faster recovery","Tolerate small movements","Sense nearby life","Heal slowly","Rapid refill below half","Recover after bursting","Gain more after 5 seconds","Meditate while walking slowly"},
        {"Recognize at longer range","Wider, denser scan","Earlier projectile alerts","Pierce one veil rank","Better scan while still","Lower drain","Read nearby distances","Map threats at greater range"},
        {"Stronger while still","Stronger while walking","Stronger in darkness","Lower drain","Stronger at night","Stronger while sneaking","Stronger at low health","Maintain Flow while concealed"},
        {"Wider blast","Dash forward","Reflect incoming shots","Greater force","Faster cooldown on hit","Lower cost","Shorter cooldown","Larger aftershock"},
        {"Larger transfers","Restore a little health","Give more to injured","Longer reach","Share more up close","Boost depleted allies","Give more at high aura","Extend the aura tether"},
        {"Fly faster","Fly faster while aiming up","Reduce flight drain","Fly faster with Flow","Lower launch cost","Fly faster with Sense","Greater precision while sneaking","Lower drain below half aura"},
        {"Dash farther","Shorter cooldown","Spend less aura","Launch higher","Reset fall distance","Dash farther with Flow","Faster repeated steps","Cheaper at low health"}
    };

    static void migrate(CompoundTag t) {
        if(t.contains("Durability") || t.contains("Vitality")) {
            t.putInt("Endurance",t.getInt("Endurance")+t.getInt("Durability")+t.getInt("Vitality"));
            t.remove("Durability");
            t.remove("Vitality");
        }
    }
    static int limit(int size) { return Math.min(4,size/2+size%2); }
    static int count(CompoundTag t,int i) { return Integer.bitCount(t.getInt("Owned"+i)); }
    static boolean has(CompoundTag t,int i,int id) { return (t.getInt("Owned"+i)&(1<<id))!=0; }
    static int cost(CompoundTag t,int i) { return read(FIRST)+count(t,i)*read(STEP); }
    static int price(CompoundTag t,int i,int slot) {
        if(i==-1) return 1;
        if(slot==-4 && (i==6 || i==7)) return 0;
        if(i<0 || i>=TECH.length) return -1;
        return slot<0?5*(stage(t,i)+1):cost(t,i);
    }
    static int reserve(CompoundTag t) { return t.getBoolean("Starter") && stage(t,0)==0?5:0; }
    static int points(CompoundTag t) {
        int lv=level(t), total=10*(lv-1)+20*(lv/5)+t.getInt("BonusPoints")+t.getInt("LegacyPoints");
        for(String stat:STATS) total-=t.getInt(stat);
        return total+reserve(t)-t.getInt("RankSpent")-t.getInt("PathSpent")-t.getInt("Durability")-t.getInt("Vitality");
    }

    static void seed(CompoundTag t,UUID identity) {
        if(t.getInt("Practice")>MAX_XP) {
            int oldLevel=1+t.getInt("Practice")/100;
            t.putInt("LegacyPoints",10*(oldLevel-MAX_LEVEL)+20*(oldLevel/5-MAX_LEVEL/5));
            t.putInt("Practice",MAX_XP);
        }
        migrate(t);
        AuraTypes.assign(t);
        if(t.getBoolean("PaidRanks")) {
            ensurePrinciples(t);
            seedAir(t,identity);
            return;
        }
        boolean legacy=t.contains("Tree0");
        t.putBoolean("Starter",!legacy);
        Random rng=new Random(identity.getMostSignificantBits() ^ Long.rotateLeft(identity.getLeastSignificantBits(),17));
        for(int i=0;i<6;i++) {
            var pool=new ArrayList<>(List.of(1,2,3,4,5,6,7,8));
            Collections.shuffle(pool,rng);
            int size=3+rng.nextInt(5);
            int[] old=t.getIntArray("Tree"+i);
            int chosen=t.getInt("Path"+i);
            var order=new LinkedHashSet<Integer>();
            if(chosen>0) order.add(chosen);
            int seen=t.getInt("Seen"+i);
            for(int j=0;j<old.length;j++) if((seen&(1<<j))!=0) order.add(old[j]);
            if(legacy && !t.getBoolean("FourPaths")) size=Math.max(size,old.length);
            size=Math.max(size,order.size());
            for(int id:old) order.add(id);
            order.addAll(pool);
            int[] tree=order.stream().limit(size).mapToInt(Integer::intValue).toArray();
            int[] progress=t.getIntArray("Affinity"+i), moved=new int[tree.length];
            int mask=0;
            for(int j=0;j<tree.length;j++) {
                if(tree[j]==chosen) mask|=1<<j;
                for(int k=0;k<old.length;k++) if(tree[j]==old[k]) {
                    if((seen&(1<<k))!=0) mask|=1<<j;
                    if(k<progress.length) moved[j]=progress[k];
                }
            }
            t.putIntArray("Tree"+i,tree);
            t.putIntArray("Affinity"+i,moved);
            t.putInt("Seen"+i,mask);
            if(chosen>0) t.putInt("Owned"+i,1<<chosen);
            if(legacy && (i<2 || i>=4 || level(t)>=10)) {
                int use=Math.max(t.getInt("Use"+i),i==2?t.getInt("Sense"):i==3?t.getInt("Veil"):0);
                t.putInt("Rank"+i,chosen>0?3:Math.min(3,1+use/(i>=4?4:i>=2?120:30)));
            }
        }
        t.putBoolean("PaidRanks",true);
        ensurePrinciples(t);
        seedAir(t,identity);
    }

    // Separate random streams keep the original six trees stable on upgrades.
    private static void seedAir(CompoundTag t,UUID identity) {
        for(int i=6;i<TECH.length;i++) {
            if(t.contains("Tree"+i)) continue;
            Random rng=new Random(identity.getMostSignificantBits() ^ identity.getLeastSignificantBits() ^ (0x9E3779B97F4A7C15L*i));
            List<Integer> pool=new ArrayList<>();
            for(int id=1;id<=PATHS[i].length;id++) pool.add(id);
            Collections.shuffle(pool,rng);
            int size=3+rng.nextInt(5);
            t.putIntArray("Tree"+i,pool.stream().limit(size).mapToInt(Integer::intValue).toArray());
            t.putIntArray("Affinity"+i,new int[size]);
        }
    }

    // Add the new eighth Principle without replacing previously discovered or purchased paths.
    private static void ensurePrinciples(CompoundTag t) {
        if(t.getBoolean("PrinciplesV2")) return;
        for(int i=0;i<6;i++) {
            int[] old=t.getIntArray("Tree"+i);
            boolean present=Arrays.stream(old).anyMatch(id -> id==8);
            if(present) continue;
            int[] expanded=Arrays.copyOf(old,old.length+1);
            expanded[old.length]=8;
            t.putIntArray("Tree"+i,expanded);
            int[] progress=t.getIntArray("Affinity"+i);
            t.putIntArray("Affinity"+i,Arrays.copyOf(progress,expanded.length));
        }
        t.putBoolean("PrinciplesV2",true);
    }

    static int stage(CompoundTag t,int i) { return t.getInt("Rank"+i); }

    // Only actual technique use advances discovery. Context changes which branch surfaces first.
    static boolean train(CompoundTag t,int i,int habit) {
        if(stage(t,i)==0 || count(t,i)>=limit(t.getIntArray("Tree"+i).length)) return false;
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
        if(best<0 || (Integer.bitCount(mask)>0 && affinity[best]<(i>=4 && i!=6?6:45))) return false;
        t.putInt("Seen"+i,mask|(1<<best));
        t.putIntArray(key,new int[tree.length]);
        return true;
    }

    static void practice(ServerPlayer p,CompoundTag t,int i,int habit) {
        if(train(t,i,habit)) say(p,TECH[i]+" discovery  •  Technique Paths");
    }

    private static String gain(CompoundTag tag,String stat,double rate) {
        int n=tag.getInt(stat);
        double delta=AuraAttributes.effective(n+1)-AuraAttributes.effective(n);
        return java.math.BigDecimal.valueOf(delta*rate).setScale(4,java.math.RoundingMode.HALF_UP)
                .stripTrailingZeros().toPlainString();
    }

    // Older characters may own both. Keep their investment and require a one-time decision.
    static int airChoice(CompoundTag t) {
        boolean flight=stage(t,6)>0, step=stage(t,7)>0;
        if(flight && step) {
            int selected=t.getInt("AirChoice");
            return selected==6 || selected==7 ? selected : -1;
        }
        return flight?6:step?7:0;
    }

    static CompoundTag visible(CompoundTag t) {
        var out=new CompoundTag();
        out.putInt("AirChoice",airChoice(t));
        for(int tech=6;tech<=7;tech++)
            out.putInt("SkyProgress"+tech,AirMastery.progress(t,tech));
        out.putInt("Points",points(t));
        out.putInt("Reserve",reserve(t));
        out.putString("BaseCaps","Outside Flow   Damage +"+read(DAMAGE_CAP)+"%   Speed +"+read(SPEED_CAP)+"%");
        out.putString("Benefit0","Damage +"+gain(t,"Strength",read(DAMAGE))+"%   Mining +"+read(MINING)+"%");
        out.putString("Benefit1","Movement speed +"+gain(t,"Speed",read(SPEED))+"%");
        out.putString("Benefit2","HP +"+gain(t,"Endurance",read(HP))+"%   Toughness +"+gain(t,"Endurance",read(TOUGH))+"%");
        for(String s:STATS) out.putInt(s,t.getInt(s));
        for(int i=0;i<TECH.length;i++) {
            int[] slots=t.getIntArray("Tree"+i).clone();
            for(int j=0;j<slots.length;j++) if((t.getInt("Seen"+i)&(1<<j))==0) slots[j]=0;
            out.putIntArray("Tree"+i,slots);
            out.putInt("Stage"+i,stage(t,i));
            out.putInt("Owned"+i,t.getInt("Owned"+i));
            out.putInt("Cost"+i,cost(t,i));
        }
        return out;
    }

    static boolean choose(IAuraData d,int technique,int slot) {
        var t=stats(d);
        migrate(t);
        if(technique==-1) {
            if(slot<0 || slot>=STATS.length || points(t)<=reserve(t)) return false;
            var e=d.getEnergyStorage();
            if(slot==4) {
                if(e.getCapacity()>Integer.MAX_VALUE-5) return false;
                e.setCapacity(e.getCapacity()+5);
            }
            t.putInt(STATS[slot],t.getInt(STATS[slot])+1);
            return true;
        }
        if(!t.getBoolean("PaidRanks") || technique<0 || technique>=TECH.length) return false;
        if((technique==2 || technique==3) && level(t)<10) return false;
        if(technique==6 || technique==7) {
            int selected=airChoice(t);
            if(selected==-1 && slot==-4) {
                t.putInt("AirChoice",technique);
                return true;
            }
            if(selected!=0 && selected!=technique) return false;
        }
        int rank=stage(t,technique);
        if(slot<0) {
            if(rank>=3 || slot!=-(rank+1)) return false;
            int fee=price(t,technique,slot);
            int grant=technique==0?reserve(t):0;
            if(points(t)-reserve(t)+grant<fee) return false;
            t.putInt("RankSpent",t.getInt("RankSpent")+fee-grant);
            t.putInt("Rank"+technique,rank+1);
            if(technique==6 || technique==7) t.putInt("AirChoice",technique);
            return true;
        }
        int[] tree=t.getIntArray("Tree"+technique);
        if(rank!=3 || slot>=tree.length || (t.getInt("Seen"+technique)&(1<<slot))==0) return false;
        int id=tree[slot], price=cost(t,technique);
        if(has(t,technique,id) || count(t,technique)>=limit(tree.length) || points(t)-reserve(t)<price) return false;
        t.putInt("PathSpent",t.getInt("PathSpent")+price);
        t.putInt("Owned"+technique,t.getInt("Owned"+technique)|(1<<id));
        return true;
    }

    static void apply(ServerPlayer p,CompoundTag t,boolean auraMode,boolean full) {
        var rates=new AuraAttributes.Rates(read(DAMAGE),read(SPEED),read(HP),read(TOUGH),
                read(DAMAGE_CAP),read(SPEED_CAP));
        var bonus=AuraAttributes.calculate(t.getInt("Strength"),t.getInt("Speed"),
                t.getInt("Endurance"),auraMode,rates);
        // Flow ranks grant a modest baseline reinforcement while Flow is active.
        double flowDamage=auraMode?0.02*stage(t,0):0;
        double flowSpeed=auraMode?0.01*stage(t,0):0;
        modifier(p,Attributes.ATTACK_DAMAGE,bonus.damage()+flowDamage,true);
        modifier(p,Attributes.MOVEMENT_SPEED,bonus.speed()+flowSpeed,true);
        modifier(p,Attributes.MAX_HEALTH,bonus.health(),true);
        modifier(p,Attributes.ARMOR_TOUGHNESS,bonus.toughness(),true);
        modifier(p,Attributes.ATTACK_DAMAGE,((auraMode && has(t,0,4))?2:0)+((auraMode && has(t,0,7))&&full?3:0),false);
        modifier(p,Attributes.MOVEMENT_SPEED,((auraMode && has(t,0,2))?.02:0)+((auraMode && has(t,0,6))&&p.getHealth()<p.getMaxHealth()/2?.035:0),false);
        modifier(p,Attributes.ARMOR,(auraMode && has(t,0,1))?4:0,false);
        modifier(p,Attributes.KNOCKBACK_RESISTANCE,(auraMode && has(t,0,5))?.5:0,false);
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
