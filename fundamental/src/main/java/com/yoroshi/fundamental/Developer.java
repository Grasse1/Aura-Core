package com.yoroshi.fundamental;

import java.util.*;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=Fundamental.ID)
public final class Developer {
    private Developer() {}
    public static final class Settings {
        public final Set<String> added=new LinkedHashSet<>(), removed=new HashSet<>();
        public AuraTypes.Type type;
        public boolean unlimited;
        public float damage=1, range=1, cooldown=1;
    }

    public static Settings get(ServerPlayer player) {
        return Practice.session(player).developer;
    }

    public static boolean enabled(CommandSourceStack source) {
        return HostCommands.host(source) && get((ServerPlayer)source.getEntity())!=null;
    }

    // Forge emits CommandEvent before Brigadier executes the parsed input.
    // No developer literal is ever registered or sent to a client.
    @SubscribeEvent
    public static void toggle(CommandEvent event) {
        var parsed=event.getParseResults();
        String command=parsed.getReader().getString().strip();
        if(command.startsWith("/")) command=command.substring(1);
        boolean on=command.equals("aura developer on");
        if(!on && !command.equals("aura developer off")) return;
        var source=parsed.getContext().getSource();
        if(!HostCommands.host(source)) return;
        event.setCanceled(true);
        var p=(ServerPlayer)source.getEntity();
        if(!p.isAlive() || p.isSpectator()) return;
        var session=Practice.session(p);
        if(on!=(session.developer!=null)) {
            session.developer=on?new Settings():null;
            session.testAll(on);
            refresh(p);
        }
        p.sendSystemMessage(Component.literal(on?"Aura developer mode enabled":"Aura developer mode disabled"));
    }

    static void refresh(ServerPlayer p) {
        p.getServer().getCommands().sendCommands(p);
    }
}
