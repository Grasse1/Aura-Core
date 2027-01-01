package com.yoroshi.auracore;

import com.mojang.authlib.GameProfile;
import com.yoroshi.auracore.api.*;
import io.netty.buffer.Unpooled;
import java.util.UUID;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.*;

@GameTestHolder("auracore")
@PrefixGameTestTemplate(false)
public class CoreTests {
    @GameTest(templateNamespace="minecraft", template="igloo/top")
    public static void energy(GameTestHelper h) {
        var s = new AuraEnergyStorage(100);
        h.assertTrue(s.receive(-1, false) == 0 && s.receive(120, true) == 100
            && s.getEnergy() == 0, "Invalid or simulated input changed energy");
        s.receive(Integer.MAX_VALUE, false);
        s.setCapacity(60);
        h.assertTrue(s.extract(80, true) == 60 && s.extract(80, false) == 60
            && s.getEnergy() == 0, "Energy escaped bounds");
        var tag = s.serializeNBT();
        tag.putInt("Energy", 123);
        s.deserializeNBT(tag);
        h.assertTrue(s.getEnergy() == 60, "Invalid saved energy");
        h.succeed();
    }

    @GameTest(templateNamespace="minecraft", template="igloo/top")
    public static void addons(GameTestHelper h) {
        var cow = EntityType.COW.create(h.getLevel());
        var data = AuraDataAccess.get(cow).orElseThrow(AssertionError::new);
        data.getExtensionData("first").putInt("rank", 4);
        data.getExtensionData("second").putInt("rank", 8);
        var saved = cow.serializeNBT();
        data.getExtensionData("second").putInt("rank", 0);
        var restored = EntityType.COW.create(h.getLevel());
        restored.deserializeNBT(saved);
        var copy = AuraDataAccess.get(restored).orElseThrow(AssertionError::new);
        h.assertTrue(copy.getExtensionData("first").getInt("rank") == 4
            && copy.getExtensionData("second").getInt("rank") == 8, "Addon save mismatch");
        h.succeed();
    }

    @GameTest(templateNamespace="minecraft", template="igloo/top")
    public static void respawn(GameTestHelper h) {
        var profile = new GameProfile(UUID.randomUUID(), "CoreTester");
        var old = new FakePlayer(h.getLevel(), profile);
        var next = new FakePlayer(h.getLevel(), profile);
        var handle = AuraDataAccess.get(old);
        var data = handle.orElseThrow(AssertionError::new);
        data.getEnergyStorage().setCapacity(90);
        data.getEnergyStorage().receive(31, false);
        data.getExtensionData("first").putInt("rank", 3);
        old.invalidateCaps();
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(next, old, true));
        var copy = AuraDataAccess.get(next).orElseThrow(AssertionError::new);
        h.assertTrue(!handle.isPresent() && !AuraDataAccess.get(old).isPresent()
            && copy.serializeNBT().equals(data.serializeNBT()), "Death lost player data");
        h.succeed();
    }

    @GameTest(templateNamespace="minecraft", template="igloo/top")
    public static void packet(GameTestHelper h) {
        var packet = new AuraSync.Snapshot(13, 5000, 220);
        var buf = new FriendlyByteBuf(Unpooled.buffer());
        try {
            packet.write(buf);
            h.assertTrue(packet.equals(AuraSync.Snapshot.read(buf)) && !buf.isReadable(),
                "Packet mismatch");
        } finally {
            buf.release();
        }
        h.succeed();
    }
}
