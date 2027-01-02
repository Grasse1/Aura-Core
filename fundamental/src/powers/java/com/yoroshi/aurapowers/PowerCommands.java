package com.yoroshi.aurapowers;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.yoroshi.fundamental.*;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static net.minecraft.commands.Commands.*;

@Mod.EventBusSubscriber(modid="aurapowers")
public final class PowerCommands {
    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) { install(event.getDispatcher()); }

    public static void install(CommandDispatcher<CommandSourceStack> dispatcher) {
        var power=literal("power").requires(Developer::enabled);
        for(boolean add:new boolean[]{true,false}) {
            var branch=literal(add?"add":"remove");
            for(var entry:Awakening.Power.values()) {
                String key=entry==Awakening.Power.FLAME?"fire":entry.name().toLowerCase(Locale.ROOT);
                branch.then(literal(key).executes(c -> edit(c.getSource(),s -> {
                    (add?s.removed:s.added).remove(entry.name());
                    (add?s.added:s.removed).add(entry.name());
                })));
            }
            power.then(branch);
        }
        var types=literal("type");
        for(var type:AuraTypes.Type.values())
            types.then(literal(type.name().toLowerCase(Locale.ROOT)).executes(c ->
                edit(c.getSource(),s -> { s.all=false; s.type=type; s.removed.clear(); })));
        power.then(types);
        power.then(literal("all").executes(c -> edit(c.getSource(),s -> {
            s.all=true; s.type=null; s.removed.clear();
        })));
        power.then(literal("restorehp").executes(c -> edit(c.getSource(),s -> s.reserve=1_000_000)));
        for(String verb:new String[]{"freeze","gravity","blink"})
            power.then(literal(verb).executes(c -> Reality.cast(c.getSource(),verb)));
        power.then(literal("unlimited").executes(c -> edit(c.getSource(),s -> s.unlimited=!s.unlimited)));
        for(String key:new String[]{"damage","range","cooldown"}) {
            power.then(literal(key).then(argument("multiplier",FloatArgumentType.floatArg(
                key.equals("range")?.25f:0f,key.equals("damage")?10f:3f)).executes(c -> {
                    float n=FloatArgumentType.getFloat(c,"multiplier");
                    return edit(c.getSource(),s -> {
                        switch(key) {
                            case "damage" -> s.damage=n;
                            case "range" -> s.range=n;
                            case "cooldown" -> s.cooldown=n;
                        }
                    });
                })));
        }
        dispatcher.register(literal("aura").requires(HostCommands::host).then(power));
    }

    private static int edit(CommandSourceStack source,Consumer<Developer.Settings> change) {
        if(!Developer.enabled(source)) return 0;
        var p=(ServerPlayer)source.getEntity();
        var s=Developer.get(p);
        change.accept(s);
        p.sendSystemMessage(Component.literal("Flow • "+(s.all?"Special + Special":s.type==null?"Natural":s.type)
            +" +"+s.added+" −"+s.removed+" • Unlimited "+s.unlimited
            +" • Damage "+s.damage+" Range "+s.range+" Cooldown "+s.cooldown));
        return 1;
    }
}
