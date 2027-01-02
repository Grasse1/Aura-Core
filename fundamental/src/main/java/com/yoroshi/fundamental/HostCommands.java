package com.yoroshi.fundamental;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.yoroshi.auracore.api.AuraDataAccess;
import com.yoroshi.auracore.api.IAuraData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=Fundamental.ID)
public final class HostCommands {
    enum Operation { XP, LEVEL, REFILL, POINTS, STATUS, UNLOCK, RESTORE }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        install(event.getDispatcher());
    }

    static void install(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("aurareroll").requires(HostCommands::canReroll)
            .executes(c -> reroll(c.getSource(),false))
            .then(Commands.literal("power").executes(c -> reroll(c.getSource(),true)))
            .then(Commands.literal("confirm").executes(c -> reroll(c.getSource(),false))));
        dispatcher.register(Commands.literal("aura").requires(HostCommands::host)
            .then(Commands.literal("unlockall").executes(c -> run(c.getSource(),Operation.UNLOCK,0)))
            .then(Commands.literal("restore").executes(c -> run(c.getSource(),Operation.RESTORE,0)))
            .then(Commands.literal("status").executes(c -> run(c.getSource(),Operation.STATUS,0)))
            .then(Commands.literal("points")
                .executes(c -> run(c.getSource(),Operation.STATUS,0))
                .then(Commands.argument("amount",IntegerArgumentType.integer(1,100000))
                    .executes(c -> run(c.getSource(),Operation.POINTS,IntegerArgumentType.getInteger(c,"amount")))))
            .then(Commands.literal("xp")
                .then(Commands.argument("amount",IntegerArgumentType.integer(1,100000))
                    .executes(c -> run(c.getSource(),Operation.XP,IntegerArgumentType.getInteger(c,"amount")))))
            .then(Commands.literal("level")
                .then(Commands.argument("target",IntegerArgumentType.integer(1,Practice.MAX_LEVEL))
                    .executes(c -> run(c.getSource(),Operation.LEVEL,IntegerArgumentType.getInteger(c,"target")))))
            .then(Commands.literal("refill").executes(c -> run(c.getSource(),Operation.REFILL,0))));
    }

    static boolean canReroll(CommandSourceStack source) {
        if(!(source.getEntity() instanceof ServerPlayer p) || source.withSource(p)!=source
                || source.getServer()==null) return false;
        if(source.getServer().isDedicatedServer())
            return source.hasPermission(2) || Rules.read(Rules.OPEN_REROLLS);
        return host(source) && source.hasPermission(2);
    }

    private static int reroll(CommandSourceStack source,boolean onlyPower) {
        if(!canReroll(source)) return 0;
        var player=(ServerPlayer)source.getEntity();
        var data=AuraDataAccess.get(player).resolve().orElse(null);
        if(data==null || !player.isAlive()) return 0;
        var tag=Practice.stats(data);
        if(Practice.level(tag)<11 || AuraTypes.readIdentity(tag).isEmpty()) {
            source.sendFailure(Component.literal("Awaken your aura first."));
            return 0;
        }
        if(onlyPower) {
            AuraTypes.rollPowers(tag,tag.copy());
            player.sendSystemMessage(Component.literal("Powers rerolled • Aura types preserved"));
            return 1;
        }
        AuraTypes.reroll(tag);
        AuraTypes.bindProfile(data,tag);
        var result=AuraTypes.readIdentity(tag).orElseThrow();
        player.sendSystemMessage(Component.literal("Aura rerolled • "+result.primary().label
            +result.secondary().map(type -> " + "+type.label).orElse("")));
        return 1;
    }

    public static boolean host(CommandSourceStack source) {
        var server=source.getServer();
        if(server==null || server.isDedicatedServer() || !(source.getEntity() instanceof ServerPlayer p)
                || p.connection==null) return false;
        // In 1.20.1 withSource returns this only for the original sender.
        // /execute as replaces the entity but retains the original sender.
        if(source.withSource(p)!=source || server.getConnection()==null) return false;
        var connections=server.getConnection().getConnections();
        synchronized(connections) {
            for(var connection:connections) {
                if(connection.isMemoryConnection() && connection.getPacketListener()==p.connection) return true;
            }
        }
        return false;
    }

    private static int run(CommandSourceStack source,Operation op,int value) {
        if(!host(source)) return 0;
        var player=(ServerPlayer)source.getEntity();
        var data=AuraDataAccess.get(player).resolve().orElse(null);
        if(data==null || !player.isAlive()) return 0;
        if(op==Operation.UNLOCK || op==Operation.RESTORE) {
            if(Developer.get(player)!=null) { player.sendSystemMessage(Component.literal("Disable developer mode first.")); return 0; }
            if(player.isSpectator()) return 0;
            boolean enabled=op==Operation.UNLOCK;
            Practice.session(player).testAll(enabled);
            player.sendSystemMessage(Component.literal(enabled
                ? "Testing all Rank III techniques and paths. Use /aura restore to finish."
                : "Normal techniques and paths restored."));
            return 1;
        }
        if(!change(data,op,value)) {
            source.sendFailure(Component.literal(op==Operation.POINTS ? "Bonus point limit reached." : "Choose a higher Mastery level or a smaller XP amount."));
            return 0;
        }
        var tag=Practice.stats(data);
        var energy=data.getEnergyStorage();
        player.sendSystemMessage(Component.literal(op==Operation.REFILL
            ? "Aura "+energy.getEnergy()+" / "+energy.getCapacity()
            : "Mastery "+Practice.level(tag)+"  •  "+(Practice.level(tag)==Practice.MAX_LEVEL?"MAX":tag.getInt("Practice")%100+" / 100 XP")
                +"  •  "+Mastery.points(tag)+" available points  •  Aura "+energy.getEnergy()+"/"+energy.getCapacity()));
        return 1;
    }

    static boolean change(IAuraData data,Operation op,int value) {
        if(op==Operation.UNLOCK || op==Operation.RESTORE) return false;
        if(op==Operation.REFILL) {
            Practice.initialize(data);
            var e=data.getEnergyStorage();
            e.receive(e.getCapacity()-e.getEnergy(),false);
            return true;
        }
        var tag=Practice.stats(data);
        if(op==Operation.STATUS) return true;
        if(op==Operation.POINTS) {
            int bonus=tag.getInt("BonusPoints");
            if(value<1 || value>100000 || bonus>1000000-value) return false;
            tag.putInt("BonusPoints",bonus+value);
            return true;
        }
        int current=tag.getInt("Practice");
        if(value<1) return false;
        if(op==Operation.LEVEL) {
            if(value>Practice.MAX_LEVEL || value<=Practice.level(tag)) return false;
            Practice.setXP(tag,(value-1)*100+current%100);
        } else {
            if(value>100000 || current>=Practice.MAX_XP) return false;
            Practice.setXP(tag,current+value);
        }
        return true;
    }
}
