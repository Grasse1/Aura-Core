package com.yoroshi.fundamental;

import java.util.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod(Fundamental.ID)
public final class Fundamental {
    static final String ID = "aurafundamental";
    static final SimpleChannel NET = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(ID,"practice"), () -> "12", "12"::equals, "12"::equals);

    enum Action { FLOW, SENSE, VEIL, REST, BURST, GIVE, FLIGHT, STEP }
    record Trace(int id, int pressure, boolean burst, int rgb, int light, boolean familiar, boolean faint) {
        Trace(int id,int pressure,boolean burst,int rgb,int light,boolean familiar) {
            this(id,pressure,burst,rgb,light,familiar,false);
        }
    }
    record View(int level, int xp, int flags, int senseRank, int veilRank, int cooldown, List<Trace> traces, List<UUID> seated, net.minecraft.nbt.CompoundTag mastery) {
        void write(FriendlyByteBuf b) {
            b.writeVarInt(level).writeVarInt(xp).writeByte(flags).writeByte(senseRank)
                .writeByte(veilRank);
            b.writeVarInt(cooldown);
            b.writeCollection(traces, (buf,t) ->
                buf.writeVarInt(t.id).writeByte(t.pressure).writeBoolean(t.burst).writeInt(t.rgb).writeByte(t.light).writeBoolean(t.familiar).writeBoolean(t.faint));
            b.writeCollection(seated, FriendlyByteBuf::writeUUID);
            b.writeNbt(mastery);
        }
        static View read(FriendlyByteBuf b) {
            return new View(b.readVarInt(), b.readVarInt(), b.readUnsignedByte(), b.readUnsignedByte(),
                b.readUnsignedByte(), b.readVarInt(),
                b.readList(buf -> new Trace(buf.readVarInt(), buf.readByte(), buf.readBoolean(),buf.readInt(),buf.readUnsignedByte(),buf.readBoolean(),buf.readBoolean())), b.readList(FriendlyByteBuf::readUUID), b.readNbt());
        }
    }

    record Choice(int technique,int slot,int price) {}

    public Fundamental() {
        net.minecraftforge.fml.ModLoadingContext.get().registerConfig(net.minecraftforge.fml.config.ModConfig.Type.SERVER,Rules.SPEC);
        NET.messageBuilder(Choice.class,2,NetworkDirection.PLAY_TO_SERVER)
            .encoder((v,b) -> b.writeInt(v.technique).writeInt(v.slot).writeInt(v.price))
            .decoder(b -> new Choice(b.readInt(),b.readInt(),b.readInt()))
            .consumerMainThread((v,c) -> {
                var player=c.get().getSender();
                if(player!=null && player.isAlive() && !player.isSpectator())
                    com.yoroshi.auracore.api.AuraDataAccess.withData(player,d -> {
                        if(v.slot==-4 && Practice.session(player).selectTestAir(v.technique)) return;
                        if(v.price==Mastery.price(Practice.stats(d),v.technique,v.slot) && Mastery.choose(d,v.technique,v.slot)) Practice.say(player,"Mastery committed");
                    });
            }).add();
        NET.messageBuilder(Action.class,0,NetworkDirection.PLAY_TO_SERVER)
            .encoder((a,b) -> b.writeEnum(a)).decoder(b -> b.readEnum(Action.class))
            .consumerMainThread((a,c) -> Practice.act(c.get().getSender(),a)).add();
        NET.messageBuilder(View.class,1,NetworkDirection.PLAY_TO_CLIENT)
            .encoder(View::write).decoder(View::read)
            .consumerMainThread((v,c) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> Display.receive(v))).add();
    }
}
