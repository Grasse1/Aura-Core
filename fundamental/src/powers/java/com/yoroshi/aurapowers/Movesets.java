package com.yoroshi.aurapowers;

import com.yoroshi.auracore.client.AuraPanel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import static com.yoroshi.aurapowers.Combat.Move;

final class Movesets extends Screen {
    private final Screen parent;
    private int x,y,slot;
    private int[] layout,allowed;
    private int page,waiting;
    @Override public void tick() {
        if(layout==null && ++waiting==60) rebuildWidgets();
    }
    Movesets(Screen parent) { super(Component.literal("Movesets")); this.parent=parent; }
    static void open() {
        var mc=Minecraft.getInstance();
        mc.setScreen(new Movesets(mc.screen));
        Combat.edit(-1,0);
    }
    static void receive(int[] slots,int[] allowed) {
        if(!(Minecraft.getInstance().screen instanceof Movesets s) || slots.length!=6) return;
        for(int id:slots) if(id<0 || id>=Move.values().length) return;
        for(int id:allowed) if(id<0 || id>=Move.values().length) return;
        // Show owned powers first, with Clear last.
        s.allowed=java.util.Arrays.stream(allowed).filter(id->id!=Move.EMPTY.ordinal()).toArray();
        s.allowed=java.util.Arrays.copyOf(s.allowed,s.allowed.length+1);
        s.allowed[s.allowed.length-1]=Move.EMPTY.ordinal();
        s.page=Math.min(s.page,Math.max(0,(s.allowed.length-1)/5));
        s.layout=slots;
        s.rebuildWidgets();
    }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override protected void init() {
        x=(width-310)/2; y=(height-224)/2;
        addRenderableWidget(AuraPanel.button(font,x+237,y+24,65,"Done",true,this::onClose));
        if(layout==null) {
            if(waiting>=60) addRenderableWidget(AuraPanel.button(font,x+110,y+118,90,"Retry",true,()->{
                waiting=0; rebuildWidgets(); Combat.edit(-1,0);
            }));
            return;
        }
        for(int i=0;i<6;i++) {
            int j=i;
            String key=(i>=3?"Ctrl+":"")+CombatKeys.name(i%3);
            String name=key+"  "+Move.values()[layout[i]].label;
            addRenderableWidget(AuraPanel.button(font,x+9,y+55+i*23,132,
                (slot==i?"§b":"")+font.plainSubstrByWidth(name,122),true,()->{slot=j; rebuildWidgets();}));
        }
        for(int row=0;row<5 && page*5+row<allowed.length;row++) {
            int i=allowed[page*5+row];
            Move move=Move.values()[i];
            var button=AuraPanel.button(font,x+150,y+55+row*23,151,
                move==Move.EMPTY?"Clear slot":move.label,layout[slot]!=i,()->Combat.edit(slot,i));
            if(move!=Move.EMPTY) button.setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                Component.literal(description(move)+"\n"+move.cost+" aura  /  "+move.cooldown/20f+" s"
                +(move.damage==0?"  /  Self":"  /  "+move.reach+" blocks"))));
            addRenderableWidget(button);
        }
        if(allowed.length>5) {
            addRenderableWidget(AuraPanel.button(font,x+150,y+170,66,"<",page>0,()->{page--;rebuildWidgets();}));
            addRenderableWidget(AuraPanel.button(font,x+235,y+170,66,">",page*5+5<allowed.length,()->{page++;rebuildWidgets();}));
        }
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt) {
        renderBackground(g);
        AuraPanel.draw(g,x,y,minecraft.player==null?0:minecraft.player.tickCount+dt);
        g.drawString(font,"AURA POWERS  /  MOVESETS",x+28,y+10,0xFF83F4D7);
        g.drawString(font,"Slot",x+12,y+31,0xFFFFDC98);
        g.drawString(font,"My powers",x+151,y+31,0xFFFFDC98);
        if(layout==null) {
            g.drawCenteredString(font,waiting<60?"Loading powers...":"Waiting for server",x+155,y+91,0xFFFFDC98);
        } else {
            if(allowed.length==1) {
                g.drawCenteredString(font,"No powers available",x+225,y+89,0xFFFFDC98);
                g.drawCenteredString(font,"Awakening at level 11",x+225,y+105,0xFFD0DFEA);
            }
            Move move=Move.values()[layout[slot]];
            g.drawString(font,move.label+"   /   "+move.cost+" aura   /   "+move.cooldown/20f+" s",x+10,y+205,0xFF83F4D7);
            if(allowed.length<=5) g.drawString(font,"M2   Guard",x+153,y+177,0xFFFFDC98);
        }
        super.render(g,mx,my,dt);
    }

    static String description(Move move) {
        return switch(move) {
            case EMPTY -> "Clear this slot";
            case FIST -> "Heavy knockback strike";
            case SKIN -> "Harden skin against damage";
            case PULSE -> "Push a distant target back";
            case BOLT -> "Gain absorption and speed";
            case EDGE -> "Strike and gain haste";
            case AEGIS -> "Weave temporary absorption hearts";
            case SHIFT -> "Gain night vision and speed";
            case FLAME -> "Ignite your target";
            case GRIP -> "Hold a target in place";
            case REPEL -> "Force a nearby enemy away";
            case ECHO -> "Heal and gain strength";
            case VOID -> "Vanish with damage resistance";
            case GRAVITY -> "Pull and levitate a target";
            case RUSH -> "Surge forward with increased speed";
            case DIAMOND -> "Trade speed for resistance";
            case TITAN -> "Launch your target upward";
            case FADE -> "Become invisible briefly";
            case SPRING -> "Jump higher and fall slowly";
            case LANCE -> "Strike a distant target for 8 damage";
            case BEACON -> "Mark your target with a glow";
            case GALE -> "Blast a target up and away";
            case PIN -> "Pin a distant target in place";
            case SNIPER -> "Long-range strike for 10 damage";
            case THORNS -> "Poison the target";
            case SHELL -> "Gain absorption and fire resistance";
            case FANG -> "Strike with a short poison effect";
            case NET -> "Slow movement and mining";
            case HAMMER -> "Crush and knock a target back";
            case INFERNO -> "Ignite an enemy and resist fire";
            case TIDE -> "Breathe and swim faster underwater";
            case FROST -> "Chill and slow your target";
            case HONEY -> "Slow a target and gain speed";
            case MEND -> "Heal and regenerate health";
            case DRAIN -> "Restore health on hit";
            case DRAG -> "Pull a target toward you";
            case CHILL -> "Build up freezing on contact";
            case WEAKEN -> "Reduce enemy melee strength";
            case BLIND -> "Blind your target briefly";
            case FATE -> "Gain strong, brief resistance";
            case REVERSAL -> "Knock back and gain resistance";
            case ECLIPSE -> "Inflict darkness";
            case RIFT -> "Lift a target into the air";
            case OMEN -> "Inflict wither damage";
        };
    }
}
