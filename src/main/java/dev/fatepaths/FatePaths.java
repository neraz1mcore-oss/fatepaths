package dev.fatepaths;

import dev.fatepaths.content.ModContent;
import dev.fatepaths.core.MobScaling;
import dev.fatepaths.core.RpgCommands;
import dev.fatepaths.core.RpgEvents;
import dev.fatepaths.net.Network;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(FatePaths.ID)
public class FatePaths {
    public static final String ID = "fatepaths";

    public FatePaths(IEventBus modBus, ModContainer container) {
        ModContent.register(modBus);
        modBus.addListener(Network::register);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        NeoForge.EVENT_BUS.register(RpgEvents.class);
        NeoForge.EVENT_BUS.register(MobScaling.class);
        NeoForge.EVENT_BUS.register(RpgCommands.class);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
