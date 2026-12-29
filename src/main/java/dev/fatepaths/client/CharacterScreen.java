package dev.fatepaths.client;

import dev.fatepaths.core.Faction;
import dev.fatepaths.core.RpgClass;
import dev.fatepaths.core.RpgData;
import dev.fatepaths.core.Stat;
import dev.fatepaths.net.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class CharacterScreen extends Screen {
    private static final int W = 300, H = 210;
    private int tab = 0;
    private String snapshot = "";
    private int left, top;

    public CharacterScreen() {
        super(Component.translatable("screen.fatepaths.title"));
    }

    private static RpgData data() { return Network.CLIENT; }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        String[] tabs = {"stats", "classes", "factions"};
        for (int i = 0; i < tabs.length; i++) {
            int n = i;
            Button b = addRenderableWidget(Button.builder(Component.translatable("screen.fatepaths." + tabs[i]),
                    btn -> { tab = n; rebuildWidgets(); }).bounds(left + 6 + i * 97, top + 6, 94, 20).build());
            b.active = tab != i;
        }
        RpgData d = data();
        if (tab == 0) {
            for (Stat s : Stat.values()) {
                Button b = addRenderableWidget(Button.builder(Component.literal("+"),
                        btn -> Network.send(Network.SPEND, s.ordinal()))
                        .bounds(left + W - 30, top + 52 + s.ordinal() * 22, 20, 18)
                        .tooltip(Tooltip.create(Component.translatable("stat.fatepaths." + s.key + ".desc"))).build());
                b.active = d.points > 0 && d.stat(s) < Stat.MAX;
            }
        } else if (tab == 1) {
            for (RpgClass c : RpgClass.values()) {
                if (c == RpgClass.NONE) continue;
                Button b = addRenderableWidget(Button.builder(Component.translatable("class.fatepaths." + c.key),
                        btn -> Network.send(Network.CLASS, c.ordinal()))
                        .bounds(left + 10, top + 34 + (c.ordinal() - 1) * 34, W - 20, 20)
                        .tooltip(Tooltip.create(Component.translatable("class.fatepaths." + c.key + ".desc"))).build());
                b.active = d.rpgClass == RpgClass.NONE;
            }
        } else {
            if (d.faction == Faction.NONE) {
                for (Faction f : Faction.values()) {
                    if (f == Faction.NONE) continue;
                    Button b = addRenderableWidget(Button.builder(Component.translatable("faction.fatepaths." + f.key),
                            btn -> Network.send(Network.FACTION, f.ordinal()))
                            .bounds(left + 10, top + 44 + (f.ordinal() - 1) * 40, W - 20, 20)
                            .tooltip(Tooltip.create(Component.translatable("faction.fatepaths." + f.key + ".desc"))).build());
                    b.active = d.level >= Faction.JOIN_LEVEL;
                }
            } else {
                addRenderableWidget(Button.builder(Component.translatable("screen.fatepaths.leave"),
                        btn -> Network.send(Network.FACTION, 0)).bounds(left + 10, top + H - 30, W - 20, 20).build());
            }
        }
        snapshot = snapshot();
    }

    private String snapshot() {
        RpgData d = data();
        return d.level + ":" + d.points + ":" + d.rpgClass + ":" + d.faction + ":" + java.util.Arrays.toString(d.stats);
    }

    @Override
    public void tick() {
        if (!snapshot().equals(snapshot)) rebuildWidgets();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        g.fill(left, top, left + W, top + H, 0xE0181420);
        g.renderOutline(left, top, W, H, 0xFF8C6FD1);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        RpgData d = data();
        if (tab == 0) {
            g.drawString(font, Component.translatable("screen.fatepaths.summary", d.level, d.xp, d.xpToNext(), d.points),
                    left + 10, top + 34, 0xFFE9A0);
            for (Stat s : Stat.values()) {
                int y = top + 57 + s.ordinal() * 22;
                g.drawString(font, Component.translatable("stat.fatepaths." + s.key), left + 10, y, 0xFFFFFF);
                g.drawString(font, String.valueOf(d.stat(s)), left + 180, y, 0x9BDB4D);
            }
        } else if (tab == 2) {
            if (d.faction == Faction.NONE) {
                g.drawString(font, Component.translatable("screen.fatepaths.join_at", Faction.JOIN_LEVEL),
                        left + 10, top + 32, 0xAAAAAA);
            } else {
                g.drawString(font, Component.translatable("faction.fatepaths." + d.faction.key), left + 10, top + 36, d.faction.color);
                int next = Faction.nextRankAt(d.reputation);
                g.drawString(font, Component.translatable("screen.fatepaths.reputation",
                        Component.translatable("rank.fatepaths." + d.factionRank()),
                        d.reputation, next < 0 ? "MAX" : String.valueOf(next)), left + 10, top + 50, 0xFFFFFF);
                g.drawWordWrap(font, Component.translatable("faction.fatepaths." + d.faction.key + ".desc"),
                        left + 10, top + 68, W - 20, 0xCCCCCC);
            }
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
