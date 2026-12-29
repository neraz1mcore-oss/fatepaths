package dev.fatepaths.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.fatepaths.FatePaths;
import dev.fatepaths.net.Network;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public final class ClientSetup {
    private ClientSetup() {}

    public static final KeyMapping MENU = key("menu", GLFW.GLFW_KEY_K);
    public static final KeyMapping ABILITY_1 = key("ability1", GLFW.GLFW_KEY_R);
    public static final KeyMapping ABILITY_2 = key("ability2", GLFW.GLFW_KEY_V);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.fatepaths." + name, InputConstants.Type.KEYSYM, code, "key.categories.fatepaths");
    }

    @EventBusSubscriber(modid = FatePaths.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModBus {
        @SubscribeEvent
        public static void keys(RegisterKeyMappingsEvent e) {
            e.register(MENU);
            e.register(ABILITY_1);
            e.register(ABILITY_2);
        }

        @SubscribeEvent
        public static void layers(RegisterGuiLayersEvent e) {
            e.registerAboveAll(FatePaths.id("hud"), Hud::render);
        }
    }

    @EventBusSubscriber(modid = FatePaths.ID, value = Dist.CLIENT)
    public static final class GameBus {
        @SubscribeEvent
        public static void tick(ClientTickEvent.Post e) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            while (MENU.consumeClick()) mc.setScreen(new CharacterScreen());
            while (ABILITY_1.consumeClick()) Network.send(Network.ABILITY, 0);
            while (ABILITY_2.consumeClick()) Network.send(Network.ABILITY, 1);
        }
    }
}
