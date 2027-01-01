package com.yoroshi.fundamental;

import com.yoroshi.auracore.api.AuraDataAccess;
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

    public record Identity(Type primary,Optional<Type> secondary) {
        public Identity {
            Objects.requireNonNull(primary);
            if(primary==Type.SPECIAL && secondary.orElse(null)==Type.SPECIAL)
                throw new IllegalArgumentException("Duplicate Special");
        }
        public int affinity(Type type) {
            return (primary==type?1:0)+(secondary.orElse(null)==type?1:0);
        }
    }

    /** Server-side addon access. Empty until awakening. */
    public static Optional<Identity> awakened(ServerPlayer player) {
        return AuraDataAccess.get(player).resolve().map(Practice::stats).flatMap(AuraTypes::readIdentity);
    }

    public interface AbilityProvider {
        List<String> unlockedNames(ServerPlayer player,Identity identity);
    }
    private static final List<AbilityProvider> providers=new CopyOnWriteArrayList<>();
    public static void registerAbilities(AbilityProvider provider) { providers.add(Objects.requireNonNull(provider)); }

    static Identity roll(Random rng,int single,int dual,int special,int hybrid) {
        int draw=rng.nextInt(Math.max(1,single+dual+special+hybrid));
        Type normal=Type.values()[rng.nextInt(5)];
        if(draw<single || single+dual+special+hybrid==0) return new Identity(normal,Optional.empty());
        if(draw<single+dual) return new Identity(normal,Optional.of(Type.values()[rng.nextInt(5)]));
        if(draw<single+dual+special) return new Identity(Type.SPECIAL,Optional.empty());
        return rng.nextBoolean()?new Identity(normal,Optional.of(Type.SPECIAL)):new Identity(Type.SPECIAL,Optional.of(normal));
    }

    static void assign(CompoundTag tag,UUID id) {
        if(!tag.contains("Primary")) {
            var random=new Random(id.getMostSignificantBits()^Long.rotateLeft(id.getLeastSignificantBits(),29)^0x6147525EL);
            var identity=roll(random,read(SINGLE),read(DOUBLE),read(RARE),read(MIX));
            tag.putString("Primary",identity.primary.name());
            identity.secondary.ifPresent(type -> tag.putString("Secondary",type.name()));
        }
        if(!tag.getBoolean("Awake") && Practice.level(tag)>=read(LEVEL)) tag.putBoolean("Awake",true);
    }

    static Optional<Identity> readIdentity(CompoundTag t) {
        if(!t.getBoolean("Awake") || !t.contains("Primary")) return Optional.empty();
        return Optional.of(new Identity(Type.valueOf(t.getString("Primary")),
            t.contains("Secondary")?Optional.of(Type.valueOf(t.getString("Secondary"))):Optional.empty()));
    }

    static CompoundTag snapshot(ServerPlayer player,CompoundTag tag) {
        var out=Mastery.visible(tag);
        readIdentity(tag).ifPresent(identity -> {
            out.putString("Primary",identity.primary.label);
            out.putString("Secondary",identity.secondary.map(type -> type.label).orElse("None"));
            int n=0;
            for(var provider:providers) {
                for(String name:provider.unlockedNames(player,identity)) {
                    if(n>=128) return;
                    if(!name.isBlank()) out.putString("Ability"+n++,name.substring(0,Math.min(96,name.length())));
                }
            }
        });
        return out;
    }
}
