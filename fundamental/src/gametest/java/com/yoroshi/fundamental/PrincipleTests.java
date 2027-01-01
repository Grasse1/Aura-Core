package com.yoroshi.fundamental;

import com.mojang.authlib.GameProfile;
import com.yoroshi.auracore.api.*;
import io.netty.buffer.Unpooled;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.*;
import static com.yoroshi.fundamental.Fundamental.*;
import static com.yoroshi.fundamental.Practice.*;

@GameTestHolder("aurafundamental")
@PrefixGameTestTemplate(false)
public class PrincipleTests {
    static FakePlayer player(GameTestHelper h) {
        return new FakePlayer(h.getLevel(),new GameProfile(UUID.randomUUID(),"Student"));
    }
    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void dodge(GameTestHelper h) {
        var offset=new net.minecraft.world.phys.Vec3(0,0,8);
        var shot=offset.scale(-0.125);
        h.assertTrue(incoming(offset,shot),"Missed incoming attack");
        h.assertTrue(!incoming(offset,shot.reverse()) && !incoming(offset.add(3,0,0),shot)
            && !incoming(offset,shot.scale(0.25)),"False alarm");
        h.succeed();
    }
    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void sharing(GameTestHelper h) {
        var a=new AuraEnergyStorage(100);
        var b=new AuraEnergyStorage(100);
        a.receive(20,false);
        b.receive(97,false);
        h.assertTrue(transfer(a,b)==3 && a.getEnergy()==17 && b.getEnergy()==100,"Overfilled");
        h.assertTrue(transfer(a,b)==0 && transfer(a,a)==0,"Duplicated");
        b.extract(100,false);
        h.assertTrue(transfer(a,b)==15 && transfer(a,b)==2,"Transfer cap");
        h.succeed();
    }
    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void flowTraining(GameTestHelper h) {
        var p=player(h);
        var data=AuraDataAccess.get(p).orElseThrow(AssertionError::new);
        var s=session(p);
        stats(data).putInt("Rank0",1);
        act(p,Action.FLOW);
        p.tickCount=20;
        s.update(p,data);
        h.assertTrue(data.getEnergyStorage().getEnergy()==99 && stats(data).getInt("Practice")==0,"Idle XP");
        p.setPos(p.getX()+2,p.getY(),p.getZ());
        p.tickCount=40;
        s.update(p,data);
        h.assertTrue(stats(data).getInt("Practice")==5,"No active XP");
        h.succeed();
    }
    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void veil(GameTestHelper h) {
        var p=player(h);
        var d=AuraDataAccess.get(p).orElseThrow(AssertionError::new);
        stats(d).putInt("Practice",900);
        stats(d).putInt("Rank3",1);
        act(p,Action.VEIL);
        session(p).update(p,d);
        h.assertTrue(level(stats(d))==10 && d.getEnergyStorage().getEnergy()==99,"Veil unlock");
        h.assertTrue(hidden(1,1) && !hidden(2,1) && range(5)==125,"Detection threshold");
        h.succeed();
    }
    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void burst(GameTestHelper h) {
        var p=player(h);
        var data=AuraDataAccess.get(p).orElseThrow(AssertionError::new);
        stats(data).putInt("Rank4",1);
        act(p,Action.BURST);
        for(int i=1;i<=5;i++) {
            p.tickCount=i;
            session(p).update(p,data);
        }
        act(p,Action.BURST);
        h.assertTrue(data.getEnergyStorage().getEnergy()==75 && stats(data).getInt("Recovery")==95,"Cooldown bypass");
        h.succeed();
    }
    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void meditation(GameTestHelper h) {
        var p=player(h);
        var d=AuraDataAccess.get(p).orElseThrow(AssertionError::new);
        initialize(d);
        d.getEnergyStorage().extract(80,false);
        stats(d).putInt("Rank1",1);
        act(p,Action.REST);
        session(p).update(p,d);
        p.setPos(p.getX()+1,p.getY(),p.getZ());
        session(p).update(p,d);
        h.assertTrue(d.getEnergyStorage().getEnergy()==32,"Meditation interruption");
        h.succeed();
    }
    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void techniqueSynergy(GameTestHelper h) {
        int flow=Practice.toggleFlow(0,false);
        h.assertTrue((flow&Practice.FLOW)!=0 && (flow&Practice.VEIL)==0,"Basic Flow toggle");
        int basicVeil=Practice.toggleVeil(flow,false);
        h.assertTrue((basicVeil&Practice.VEIL)!=0 && (basicVeil&Practice.FLOW)==0,
            "Basic Concealment must suppress Flow");
        int advanced=Practice.toggleFlow(0,true);
        advanced=Practice.toggleVeil(advanced,true);
        h.assertTrue((advanced&Practice.FLOW)!=0 && (advanced&Practice.VEIL)!=0,
            "Veiled Flow Principle must allow both techniques");
        advanced=Practice.toggleFlow(advanced,true);
        h.assertTrue((advanced&Practice.FLOW)==0 && (advanced&Practice.VEIL)!=0,
            "Turning Flow off must preserve Concealment");
        advanced=Practice.toggleFlow(advanced,true);
        h.assertTrue((advanced&Practice.FLOW)!=0 && (advanced&Practice.VEIL)!=0,
            "Flow must resume without dropping the veil");
        h.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void poseTiming(GameTestHelper h) {
        int tick=0;
        for(int i=0;i<12;i++) tick=Meditation.step(tick,true);
        h.assertTrue(Meditation.weight(tick)==1 && Meditation.step(tick,true)==tick,"Pose drift");
        h.assertTrue(Meditation.breath(20)==1 && Meditation.breath(60)==-1,"Breath cycle");
        for(int i=0;i<15;i++) tick=Meditation.step(tick,false);
        h.assertTrue(Meditation.weight(tick)==0,"Stuck seated");
        h.succeed();
    }
    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void sync(GameTestHelper h) {
        var buf=new FriendlyByteBuf(Unpooled.buffer());
        try {
            var v=new View(13,90,3,4,1,5,List.of(new Trace(404,-1,false,0x55CCFF,36,false),new Trace(10,2,true,0xABBCCD,245,true),new Trace(8,0,false,Concealment.TRACE_COLOR,20,false,true)),List.of(UUID.randomUUID()),Mastery.visible(new net.minecraft.nbt.CompoundTag()));
            v.write(buf);
            h.assertTrue(v.equals(View.read(buf)) && !buf.isReadable(),"Packet mismatch");
        } finally { buf.release(); }
        h.succeed();
    }
}
