package com.yoroshi.auracore;

import com.yoroshi.auracore.api.AuraDataAccess;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;

@Mod.EventBusSubscriber(modid = AuraCore.MOD_ID)
public final class AuraSync {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(AuraCore.MOD_ID, "energy"), () -> "1", "1"::equals, "1"::equals);
    private static final Map<ServerPlayer, Snapshot> LAST = new WeakHashMap<>();

    static void register() {
        CHANNEL.messageBuilder(Snapshot.class, 0, NetworkDirection.PLAY_TO_CLIENT)
            .encoder(Snapshot::write).decoder(Snapshot::read)
            .consumerMainThread((packet, context) ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Client.apply(packet)))
            .add();
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player instanceof FakePlayer) return;
        AuraDataAccess.withData(player, data -> {
            var storage = data.getEnergyStorage();
            var last = LAST.get(player);
            if (last != null && last.capacity == storage.getCapacity()
                    && last.energy == storage.getEnergy()) return;
            var next = new Snapshot(player.getId(), storage.getCapacity(), storage.getEnergy());
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), next);
            LAST.put(player, next);
        });
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        LAST.remove(event.getEntity());
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST.remove(event.getEntity());
    }

    record Snapshot(int id, int capacity, int energy) {
        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(id).writeVarInt(capacity).writeVarInt(energy);
        }

        static Snapshot read(FriendlyByteBuf buffer) {
            return new Snapshot(buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
        }
    }

    private static class Client {
        static void apply(Snapshot packet) {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player == null || player.getId() != packet.id) return;
            AuraDataAccess.withData(player, data -> {
                var storage = data.getEnergyStorage();
                storage.setCapacity(packet.capacity);
                storage.extract(storage.getEnergy(), false);
                storage.receive(packet.energy, false);
            });
        }
    }
}
