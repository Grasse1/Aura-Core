package com.yoroshi.fundamental;

import com.yoroshi.auracore.api.*;
import java.util.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.gametest.*;
import static com.yoroshi.fundamental.Mastery.*;
import static com.yoroshi.fundamental.Practice.*;

@GameTestHolder("aurafundamental")
@PrefixGameTestTemplate(false)
public class MasteryTests {
    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void milestones(GameTestHelper h) {
        var d=new AuraEntityData();
        initialize(d);
        var t=stats(d);
        h.assertTrue(!choose(d,-1,0),"Free point");
        t.putInt("Practice",300);
        h.assertTrue(points(t)==30,"Level four");
        t.putInt("Practice",400);
        h.assertTrue(points(t)==60,"Level five");
        t.putInt("Practice",900);
        h.assertTrue(points(t)==130,"Level ten");
        h.assertTrue(choose(d,-1,4) && d.getEnergyStorage().getCapacity()==105,"Capacity");
        for(int i=0;i<129;i++) h.assertTrue(choose(d,-1,i%7),"Rejected point");
        h.assertTrue(points(t)==0 && !choose(d,-1,4) && !choose(d,-1,8),"Overspend");
        var p=PrincipleTests.player(h);
        double old=p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        apply(p,t,false,false);
        apply(p,t,false,false);
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE)-old*1.095)<.001,"Stacked modifiers");
        h.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void hiddenTrees(GameTestHelper h) {
        Set<Integer> sizes=new HashSet<>();
        for(int n=1;n<=60;n++) {
            var d=new AuraEntityData();
            var t=stats(d);
            seed(t,UUID.nameUUIDFromBytes(("tree"+n).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
            var client=visible(t);
            for(int i=0;i<6;i++) {
                int[] ids=t.getIntArray("Tree"+i);
                sizes.add(ids.length);
                h.assertTrue(Arrays.stream(ids).distinct().count()==ids.length,"Duplicate path");
                h.assertTrue(Arrays.stream(client.getIntArray("Tree"+i)).sum()==0,"Leaked hidden names");
                h.assertTrue(!choose(d,i,0),"Selected before training");
            }
            h.assertTrue(!train(t,2,1) && stage(t,2)==0,"Early sensing");
        }
        h.assertTrue(sizes.equals(Set.of(3,4,5,6,7,8)),"Unexpected sizes");
        h.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void identityAndPractice(GameTestHelper h) {
        var d=new AuraEntityData();
        initialize(d);
        var t=stats(d);
        seed(t,new UUID(1,2));
        t.putInt("Practice",10000);
        for(int i=0;i<6;i++) {
            int[] ids=t.getIntArray("Tree"+i);
            for(int r=1;r<=3;r++) h.assertTrue(choose(d,i,-r),"Rank purchase");
            int count=1;
            for(int j=0;j<count;j++) train(t,i,ids[1]);
            h.assertTrue(t.getInt("Seen"+i)==2 && !choose(d,i,0),"Habit or hidden slot check");
            for(int j=0;j<45;j++) train(t,i,ids[0]);
            h.assertTrue(!choose(d,i,-1) && !choose(d,i,8),"Invalid slot");
            h.assertTrue(choose(d,i,1) && choose(d,i,0) && !choose(d,i,1),"Permanent choice bypass");
        }
        h.assertTrue(t.getInt("PathSpent")==390,"Path prices");
        choose(d,-1,4);
        var restored=new AuraEntityData();
        restored.deserializeNBT(d.serializeNBT().copy());
        seed(stats(restored),UUID.randomUUID());
        h.assertTrue(d.serializeNBT().equals(restored.serializeNBT()),"Reload changed data");
        for(int i=0;i<6;i++) h.assertTrue(!choose(restored,i,0),"Reload unlocked sibling");
        h.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void trainedFlow(GameTestHelper h) {
        var p=PrincipleTests.player(h);
        var d=AuraDataAccess.get(p).orElseThrow(AssertionError::new);
        var t=stats(d);
        var state=session(p);
        t.putInt("Practice",900);
        seed(t,p.getUUID());
        for(int r=1;r<=3;r++) h.assertTrue(choose(d,0,-r),"Flow rank");
        act(p,Fundamental.Action.FLOW);
        t.putIntArray("Tree0",new int[]{1,2,3});
        for(int i=0;i<=60;i++) {
            p.tickCount=i*20;
            p.setPos(p.getX()+2,p.getY(),p.getZ());
            state.update(p,d);
        }
        h.assertTrue(stage(t,0)==3 && choose(d,0,0),"Flow training did not unlock");
        double armor=p.getAttributeValue(Attributes.ARMOR);
        p.tickCount+=5;
        state.update(p,d);
        h.assertTrue(p.getAttributeValue(Attributes.ARMOR)==armor+4,"No reinforcement");
        act(p,Fundamental.Action.FLOW);
        p.tickCount+=5;
        state.update(p,d);
        h.assertTrue(p.getAttributeValue(Attributes.ARMOR)==armor,"Armor persisted after flow");
        h.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void hostTools(GameTestHelper h) {
        var d=new AuraEntityData();
        var t=stats(d);
        h.assertTrue(!HostCommands.host(h.getLevel().getServer().createCommandSourceStack()),"Console allowed");
        HostCommands.change(d,HostCommands.Operation.XP,125);
        HostCommands.change(d,HostCommands.Operation.LEVEL,10);
        h.assertTrue(t.getInt("Practice")==925 && points(t)==130,"Level progress or milestone");
        h.assertTrue(!HostCommands.change(d,HostCommands.Operation.LEVEL,9),"Demotion");
        h.assertTrue(!HostCommands.change(d,HostCommands.Operation.XP,-100),"Negative XP");
        initialize(d);
        choose(d,-1,4);
        HostCommands.change(d,HostCommands.Operation.REFILL,0);
        h.assertTrue(d.getEnergyStorage().getEnergy()==105 && points(t)==129,"Reserve or spending");
        h.assertTrue(HostCommands.change(d,HostCommands.Operation.POINTS,50) && points(t)==179,"Point grant");
        h.assertTrue(!HostCommands.change(d,HostCommands.Operation.POINTS,-1),"Negative grant");
        var restored=new AuraEntityData();
        restored.deserializeNBT(d.serializeNBT().copy());
        h.assertTrue(points(stats(restored))==179 && level(stats(restored))==10,"Grant changed on reload");
        h.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void awakening(GameTestHelper h) {
        var t=stats(new AuraEntityData());
        t.putInt("Durability",4);
        t.putInt("Vitality",6);
        t.putInt("Practice",900);
        seed(t,new UUID(8,4));
        h.assertTrue(AuraTypes.readIdentity(t).isEmpty() && points(t)==125,"Early reveal or lost points");
        t.putInt("Practice",1000);
        seed(t,new UUID(8,4));
        h.assertTrue(t.getInt("Endurance")==10 && AuraTypes.readIdentity(t).isPresent(),"Awakening");
        h.assertTrue(t.contains("PowerSeed"),"Missing power seed");
        long power=t.getLong("PowerSeed");
        setXP(t,100000);
        h.assertTrue(level(t)==300 && t.getInt("Practice")==29900,"XP overflow");
        h.assertTrue(t.getLong("PowerSeed")==power,"Level changed power");
        var saved=t.copy();
        AuraTypes.assign(t);
        h.assertTrue(t.equals(saved),"Existing identity changed");
        for(var type:AuraTypes.Type.values()) {
            if(type==AuraTypes.Type.SPECIAL) continue;
            var pair=new AuraTypes.Identity(type,java.util.Optional.of(type));
            h.assertTrue(pair.affinity(type)==2,"Duplicate ordinary type rejected");
        }
        var r=new Random(42);
        for(int i=0;i<1000;i++) {
            var id=AuraTypes.roll(r,0,1,0,1);
            h.assertTrue(id.secondary().isPresent() && id.affinity(AuraTypes.Type.SPECIAL)<2,"Invalid hybrid");
        }
        h.succeed();
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top")
    public static void flowCaps(GameTestHelper h) {
        var p=PrincipleTests.player(h);
        var d=AuraDataAccess.get(p).orElseThrow(AssertionError::new);
        var t=stats(d);
        seed(t,p.getUUID());
        choose(d,0,-1);
        for(String key:List.of("Strength","Speed","Endurance")) t.putInt(key,100);
        double damage=p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double speed=p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double hp=p.getMaxHealth();
        act(p,Fundamental.Action.FLOW);
        p.tickCount=1;
        session(p).update(p,d);
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE)-damage*1.52)<.001,"Flow damage");
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-speed*1.16)<.001,"Flow speed");
        d.getEnergyStorage().extract(100,false);
        p.tickCount=2;
        session(p).update(p,d);
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.ATTACK_DAMAGE)-damage*1.3)<.001,"Base damage");
        h.assertTrue(Math.abs(p.getAttributeValue(Attributes.MOVEMENT_SPEED)-speed*1.1)<.001,"Base speed");
        h.assertTrue(Math.abs(p.getMaxHealth()-hp*1.5)<.001,"Endurance");
        h.succeed();
    }
}
