package com.yoroshi.fundamental;

import java.util.*;
import java.nio.file.*;
import java.io.IOException;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.EventPriority;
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
        public boolean unlimited=true;
        public boolean all=true;
        public double reserve=1_000_000;
        public long frozenUntil;
        public double absorb(double amount) {
            double used=Math.min(reserve,Math.max(amount,0));
            reserve-=used;
            return amount-used;
        }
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
        command=command.replaceFirst("^aura developer(?= |$)","aura develop");
        if(!Set.of("aura develop","aura develop bind","aura develop on","aura develop off").contains(command)) return;
        var source=parsed.getContext().getSource();
        if(!HostCommands.host(source)) return;
        event.setCanceled(true);
        var p=(ServerPlayer)source.getEntity();
        if(!p.isAlive() || p.isSpectator()) return;
        boolean on=command.equals("aura develop on") || (command.equals("aura develop") && get(p)==null);
        boolean bind=command.endsWith(" bind");
        if(on || bind) {
            try {
                Path file=Path.of("config","aura-creator.uuid");
                if(!authorized(file,p.getUUID(),bind)) {
                    p.sendSystemMessage(Component.literal(Files.exists(file)?"Creator locked to another profile":"Bind this profile with /aura develop bind"));
                    return;
                }
                if(bind) {
                    p.sendSystemMessage(Component.literal("Creator bound to this profile. Type /aura develop on"));
                    return;
                }
            } catch(IOException | SecurityException error) {
                p.sendSystemMessage(Component.literal("Cannot read or create the Creator lock. Access denied."));
                return;
            }
        }
        var session=Practice.session(p);
        if(on!=(session.developer!=null)) {
            session.developer=on?new Settings():null;
            session.testAll(on);
            if(on) session.startCreator();
            refresh(p);
        }
        p.sendSystemMessage(Component.literal(on?"Aura developer mode enabled":"Aura developer mode disabled"));
    }

    static boolean authorized(Path file,UUID id,boolean bind) throws IOException {
        if(bind) {
            Files.createDirectories(file.getParent());
            try { Files.writeString(file,id.toString(),StandardOpenOption.CREATE_NEW); }
            catch(FileAlreadyExistsException ignored) { /* Compare only. Never replace an owner. */ }
        }
        return Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)
            && id.toString().equalsIgnoreCase(Files.readString(file).strip());
    }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void shield(LivingDamageEvent event) {
        if(!(event.getEntity() instanceof ServerPlayer p) || !(event.getAmount()>0)) return;
        var dev=get(p);
        if(dev!=null) event.setAmount((float)dev.absorb(event.getAmount()));
    }

    static void refresh(ServerPlayer p) {
        p.getServer().getCommands().sendCommands(p);
    }
}
