package dev.fatepaths.core;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /rpg xp N, /rpg rep N, /rpg reset — только с читами. */
public final class RpgCommands {
    private RpgCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("rpg")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("xp").then(Commands.argument("amount", IntegerArgumentType.integer(1, 1000000))
                        .executes(c -> {
                            Progression.addXp(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "amount"));
                            return 1;
                        })))
                .then(Commands.literal("rep").then(Commands.argument("amount", IntegerArgumentType.integer(-10000, 10000))
                        .executes(c -> {
                            var p = c.getSource().getPlayerOrException();
                            Progression.addReputation(p, Progression.get(p).faction, IntegerArgumentType.getInteger(c, "amount"));
                            return 1;
                        })))
                .then(Commands.literal("reset").executes(c -> {
                    Progression.reset(c.getSource().getPlayerOrException());
                    return 1;
                })));
    }
}
