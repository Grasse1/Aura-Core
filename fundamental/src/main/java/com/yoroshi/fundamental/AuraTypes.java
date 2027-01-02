package com.yoroshi.fundamental;

import com.yoroshi.auracore.api.AuraDataAccess;
import com.yoroshi.auracore.api.AuraProfile;
import com.yoroshi.auracore.api.IAuraData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import static com.yoroshi.fundamental.Rules.*;

public final class AuraTypes {
    private AuraTypes() {}
    public enum Type {
        BODY_ENHANCER("Body Enhancer"), EMITTER("Emitter"), CREATOR("Creator"),
        TRANSFORMER("Transformer"), MANIPULATOR("Manipulator"), SPECIAL("Special");
        public final String label;
        Type(String label) {this.label=label;}
    }

    public static final class Identity {
        private final Type primary;
        private final Optional<Type> secondary;
        public Type primary() { return primary; }
        public Optional<Type> secondary() { return secondary; }
        public Identity(Type primary,Optional<Type> secondary) { this(primary,secondary,false); }
        @Override public boolean equals(Object o) {
            return o instanceof Identity i && primary==i.primary && secondary.equals(i.secondary);
        }
        @Override public int hashCode() { return Objects.hash(primary,secondary); }
        @Override public String toString() { return "Identity[primary="+primary+", secondary="+secondary+"]"; }
        private Identity(Type primary,Optional<Type> secondary,boolean creator) {
            this.primary=Objects.requireNonNull(primary);
            this.secondary=Objects.requireNonNull(secondary);
            if(!creator && primary==Type.SPECIAL && secondary.orElse(null)==Type.SPECIAL)
                throw new IllegalArgumentException("Duplicate Special");
        }
        public int affinity(Type type) {
            return (primary==type?1:0)+(secondary.orElse(null)==type?1:0);
        }
    }

    private static final Identity CREATOR_MODE=new Identity(Type.SPECIAL,Optional.of(Type.SPECIAL),true);

    /** Server-side addon access. Empty until awakening. */
    public static Optional<Identity> awakened(ServerPlayer player) {
        var dev=Developer.get(player);
        if(dev!=null && dev.all) return Optional.of(CREATOR_MODE);
        return AuraDataAccess.get(player).resolve().map(Practice::stats).flatMap(AuraTypes::readIdentity);
    }

    public interface AbilityProvider {
        List<String> unlockedNames(ServerPlayer player,Identity identity);
    }
    private static final CopyOnWriteArrayList<AbilityProvider> providers=new CopyOnWriteArrayList<>();
    public static void registerAbilities(AbilityProvider provider) { providers.addIfAbsent(Objects.requireNonNull(provider)); }

    public static boolean unregisterAbilities(AbilityProvider provider) {
        return providers.remove(provider);
    }

    static Identity roll(Random rng,int single,int dual,int special,int hybrid) {
        int draw=rng.nextInt(Math.max(1,single+dual+special+hybrid));
        Type normal=Type.values()[rng.nextInt(5)];
        if(draw<single || single+dual+special+hybrid==0) return new Identity(normal,Optional.empty());
        if(draw<single+dual) return new Identity(normal,Optional.of(Type.values()[rng.nextInt(5)]));
        if(draw<single+dual+special) return new Identity(Type.SPECIAL,Optional.empty());
        return rng.nextBoolean()?new Identity(normal,Optional.of(Type.SPECIAL)):new Identity(Type.SPECIAL,Optional.of(normal));
    }

    static void reroll(CompoundTag tag) {
        var old=tag.copy();
        var identity=roll(java.util.concurrent.ThreadLocalRandom.current(),
                read(SINGLE),read(DOUBLE),read(RARE),read(MIX));
        tag.putString("Primary",identity.primary.name());
        tag.remove("Secondary");
        tag.remove("PowerSeed");
        tag.remove("ProfileBound");
        identity.secondary.ifPresent(type -> tag.putString("Secondary",type.name()));
        if(Practice.level(tag)>=11) rollPowers(tag,old);
    }

    static void bindProfile(IAuraData data,CompoundTag tag) {
        if(tag.getBoolean("ProfileBound")) return;
        AuraProfile.initialize(data,true,0);
        AuraProfile.bind(data,AuraProfile.Affinity.valueOf(tag.getString("Primary")),
            tag.contains("Secondary")?Optional.of(AuraProfile.Affinity.valueOf(tag.getString("Secondary"))):Optional.empty());
        tag.putBoolean("ProfileBound",true);
    }

    static void assign(CompoundTag tag) {
        if(!tag.contains("Primary")) reroll(tag);
        if(!tag.getBoolean("Awake") || !tag.contains("PowerSeed")) awaken(tag);
    }

    private static void awaken(CompoundTag tag) {
        if(Practice.level(tag)<11) return;
        if(!tag.contains("PowerSeed")) rollPowers(tag,new CompoundTag());
        tag.putBoolean("Awake",true);
    }

    public static final int POOL_SIZE=7;
    public static boolean expanded(ServerPlayer player) {
        return AuraDataAccess.get(player).resolve().map(Practice::stats)
            .map(tag -> tag.getBoolean("ExpandedPool")).orElse(false);
    }

    // Old saves used two low bits. New saves reserve one nibble per slot.
    public static int slot(Identity id,long seed,boolean expanded,int index) {
        if(expanded) return (int)((seed >>> (4*index))&15)%POOL_SIZE;
        if(index==1 && id.secondary().orElse(null)==id.primary()) return 1-(int)(seed&1);
        return (int)((seed>>>index)&1);
    }

    static void rollPowers(CompoundTag tag,CompoundTag old) {
        var rng=java.util.concurrent.ThreadLocalRandom.current();
        var previous=readIdentity(old);
        long seed=rng.nextLong() & ~255L;
        String[] keys={"Primary","Secondary"};
        for(int i=0;i<2 && tag.contains(keys[i]);i++) {
            String type=tag.getString(keys[i]);
            List<Integer> choices=new ArrayList<>();
            for(int n=0;n<POOL_SIZE;n++) choices.add(n);
            if(previous.isPresent() && old.contains("PowerSeed")) {
                for(int j=0;j<2;j++) if(type.equals(old.getString(keys[j])))
                    choices.remove(Integer.valueOf(slot(previous.get(),old.getLong("PowerSeed"),old.getBoolean("ExpandedPool"),j)));
            }
            if(i==1 && type.equals(tag.getString("Primary"))) choices.remove(Integer.valueOf((int)(seed&15)));
            seed|=(long)choices.get(rng.nextInt(choices.size()))<<(4*i);
        }
        tag.putLong("PowerSeed",seed);
        tag.putBoolean("ExpandedPool",true);
        tag.putBoolean("Awake",true);
    }

    public static Optional<Long> powerSeed(ServerPlayer player) {
        return AuraDataAccess.get(player).resolve().map(Practice::stats)
            .filter(t -> levelReady(t)).map(t -> t.getLong("PowerSeed"));
    }

    private static boolean levelReady(CompoundTag t) {
        return Practice.level(t)>=11 && t.getBoolean("Awake") && t.contains("PowerSeed");
    }

    static Optional<Identity> readIdentity(CompoundTag t) {
        if(!t.getBoolean("Awake") || !t.contains("Primary")) return Optional.empty();
        return Optional.of(new Identity(Type.valueOf(t.getString("Primary")),
            t.contains("Secondary")?Optional.of(Type.valueOf(t.getString("Secondary"))):Optional.empty()));
    }

    static CompoundTag snapshot(ServerPlayer player,CompoundTag tag) {
        var out=Mastery.visible(tag);
        var dev=Developer.get(player);
        var current=readIdentity(tag);
        if(dev!=null) {
            out.putInt("CreatorHP",(int)Math.ceil(dev.reserve));
            if(dev.all) current=Optional.of(CREATOR_MODE);
            else if(dev.type!=null) current=Optional.of(new Identity(dev.type,Optional.empty()));
            out.putString("Primary","Developer");
        }
        current.ifPresent(identity -> {
            out.putString("Primary",identity.primary.label);
            out.putString("Secondary",identity.secondary.map(type -> type.label).orElse("None"));
            int n=0;
            for(var provider:providers) {
                try {
                    var names=provider.unlockedNames(player,identity);
                    if(names==null) continue;
                    for(String name:names) {
                        if(n>=128) return;
                        if(name!=null && !name.isBlank())
                            out.putString("Ability"+n++,name.substring(0,Math.min(96,name.length())));
                    }
                } catch(RuntimeException | LinkageError failure) {
                    // Avoid retrying a broken callback on every player update.
                    if(unregisterAbilities(provider))
                        System.getLogger(AuraTypes.class.getName()).log(System.Logger.Level.WARNING,
                            "Disabled ability provider "+provider.getClass().getName(),failure);
                }
            }
        });
        if(dev!=null && current.isEmpty()) {
            int index=0;
            for(String power:dev.added) out.putString("Ability"+index++,power);
        }
        return out;
    }
}
