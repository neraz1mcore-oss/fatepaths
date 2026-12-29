package dev.fatepaths.client;

import dev.fatepaths.core.RpgClass;
import dev.fatepaths.core.RpgData;
import dev.fatepaths.net.Network;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class Hud {
    private Hud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        RpgData d = Network.CLIENT;
        int x = 6, y = 6;
        g.fill(x - 3, y - 3, x + 113, y + 33, 0x90000000);
        g.drawString(mc.font, Component.translatable("hud.fatepaths.level", d.level,
                Component.translatable("class.fatepaths." + d.rpgClass.key)), x, y, 0xFFFFFF, true);
        bar(g, x, y + 12, d.mana / d.maxMana(), 0xFF3D7BFF);
        g.drawString(mc.font, (int) d.mana + "/" + (int) d.maxMana(), x + 2, y + 12, 0xFFFFFF, false);
        bar(g, x, y + 23, (double) d.xp / d.xpToNext(), 0xFF9BDB4D);

        if (d.rpgClass == RpgClass.NONE) return;
        for (int slot = 0; slot < 2; slot++) {
            int by = y + 40 + slot * 14;
            boolean locked = slot == 1 && d.level < RpgClass.SECOND_ABILITY_LEVEL;
            long left = Math.max(0, d.readyAt[slot] - mc.level.getGameTime());
            Component key = (slot == 0 ? ClientSetup.ABILITY_1 : ClientSetup.ABILITY_2).getTranslatedKeyMessage();
            Component name = Component.translatable("ability.fatepaths." + d.rpgClass.key + "." + slot);
            String state = locked ? " 🔒" : left > 0 ? " " + (left / 20 + 1) : "";
            int color = locked || left > 0 || d.mana < d.rpgClass.manaCost(slot) ? 0x888888 : 0xFFE9A0;
            g.drawString(mc.font, Component.literal("[").append(key).append("] ").append(name).append(state), x, by, color, true);
        }
    }

    private static void bar(GuiGraphics g, int x, int y, double part, int color) {
        g.fill(x, y, x + 110, y + 8, 0xFF202020);
        g.fill(x, y, x + (int) (110 * Math.max(0, Math.min(1, part))), y + 8, color);
    }
}
