package dev.cataclysm;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public final class CataclysmCommands {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> start = admin("start")
                .executes(c -> start(c.getSource(), null));
        for (BombType t : BombType.values()) {
            start.then(literal(t.id()).executes(c -> start(c.getSource(), t)));
        }

        dispatcher.register(literal("cataclysm")
                .executes(c -> say(c.getSource(), Component.translatable("cataclysm.info")))
                .then(literal("status").executes(c -> status(c.getSource())))
                .then(start)
                .then(admin("truck").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    boolean ok = SupplyTruckManager.spawn(level, CataclysmData.get(level));
                    return say(c.getSource(), Component.translatable(ok ? "cataclysm.cmd.truck" : "cataclysm.cmd.truck_failed"));
                }))
                .then(admin("stop").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    CataclysmData d = CataclysmData.get(level);
                    d.paused = true;
                    if (d.phase != CataclysmData.Phase.IDLE) BombardmentManager.finish(level, d);
                    d.setDirty();
                    return say(c.getSource(), Component.translatable("cataclysm.cmd.stopped"));
                }))
                .then(admin("resume").executes(c -> {
                    CataclysmData d = CataclysmData.get(c.getSource().getServer().overworld());
                    d.paused = false;
                    d.setDirty();
                    return say(c.getSource(), Component.translatable("cataclysm.cmd.resumed"));
                }))
                .then(admin("settings").executes(c -> {
                    Network.openSettings(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(admin("reload").executes(c -> say(c.getSource(), Component.translatable(
                        CataclysmConfig.reload() ? "cataclysm.cmd.reloaded" : "cataclysm.cmd.reload_failed"))))
                .then(admin("restore").executes(c -> {
                    ServerLevel level = c.getSource().getServer().overworld();
                    int n = RestorationManager.start(level, CataclysmData.get(level), 0);
                    return say(c.getSource(), Component.translatable("cataclysm.cmd.restore", n));
                }))
                .then(admin("protect")
                        .then(literal("add").then(argument("name", StringArgumentType.word())
                                .then(argument("radius", IntegerArgumentType.integer(1, 2000))
                                        .executes(c -> protect(c.getSource(), StringArgumentType.getString(c, "name"),
                                                IntegerArgumentType.getInteger(c, "radius"))))))
                        .then(literal("remove").then(argument("name", StringArgumentType.word()).executes(c -> {
                            CataclysmData d = CataclysmData.get(c.getSource().getServer().overworld());
                            boolean ok = d.zones.remove(StringArgumentType.getString(c, "name")) != null;
                            d.setDirty();
                            return say(c.getSource(), Component.translatable(ok ? "cataclysm.cmd.removed" : "cataclysm.cmd.not_found"));
                        })))
                        .then(literal("list").executes(c -> {
                            CataclysmData d = CataclysmData.get(c.getSource().getServer().overworld());
                            d.zones.forEach((n, z) -> say(c.getSource(),
                                    Component.literal(n + ": " + z.center().toShortString() + " r=" + z.radius())));
                            return say(c.getSource(), Component.translatable("cataclysm.cmd.zones", d.zones.size()));
                        }))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> admin(String name) {
        return literal(name).requires(s -> s.hasPermission(2));
    }

    private static int start(CommandSourceStack source, BombType type) throws CommandSyntaxException {
        ServerLevel level = source.getServer().overworld();
        boolean ok = BombardmentManager.start(level, CataclysmData.get(level), type);
        return say(source, Component.translatable(ok ? "cataclysm.cmd.started" : "cataclysm.cmd.start_failed"));
    }

    private static int protect(CommandSourceStack source, String name, int radius) {
        CataclysmData d = CataclysmData.get(source.getServer().overworld());
        d.zones.put(name, new CataclysmData.Zone(BlockPos.containing(source.getPosition()), radius));
        d.setDirty();
        return say(source, Component.translatable("cataclysm.cmd.protected", name, radius));
    }

    private static int status(CommandSourceStack source) {
        CataclysmData d = CataclysmData.get(source.getServer().overworld());
        say(source, Component.translatable("cataclysm.status.phase", Component.translatable("cataclysm.phase." + d.phase.name())));
        if (d.phase != CataclysmData.Phase.IDLE) {
            say(source, Component.translatable("cataclysm.status.event",
                    Component.translatable("cataclysm.type." + d.type.id())));
        } else if (d.paused || !CataclysmConfig.AUTO.get()) {
            say(source, Component.translatable("cataclysm.status.off"));
        } else {
            say(source, Component.translatable("cataclysm.status.next", Math.max(0, d.nextEvent / 20)));
        }
        return say(source, Component.translatable("cataclysm.status.damage", d.damage.size(), d.zones.size()));
    }

    private static int say(CommandSourceStack source, Component message) {
        source.sendSuccess(() -> message, false);
        return 1;
    }

    private CataclysmCommands() {}
}
