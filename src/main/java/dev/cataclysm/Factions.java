package dev.cataclysm;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Принадлежность игроков к фракциям. Хранится в данных мира, проверяется только на сервере. */
public final class Factions extends SavedData {
    public enum Side { NONE, MARAUDERS, VOLUNTEERS;
        public String id() { return name().toLowerCase(Locale.ROOT); }
    }

    private record Member(Side side, long changed) {}

    private final Map<UUID, Member> members = new HashMap<>();

    private static Factions get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Factions::load, Factions::new, "cataclysm_factions");
    }

    public static Side of(Player player) {
        if (!CataclysmConfig.FACTIONS.get() || !(player instanceof ServerPlayer p)) return Side.NONE;
        Member m = get(p.server).members.get(p.getUUID());
        return m == null ? Side.NONE : m.side();
    }

    private static Factions load(CompoundTag tag) {
        Factions f = new Factions();
        for (Tag t : tag.getList("members", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            Side side = Side.values()[Math.floorMod(c.getInt("side"), Side.values().length)];
            f.members.put(c.getUUID("id"), new Member(side, c.getLong("changed")));
        }
        return f;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        members.forEach((id, m) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("id", id);
            c.putInt("side", m.side().ordinal());
            c.putLong("changed", m.changed());
            list.add(c);
        });
        tag.put("members", list);
        return tag;
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("faction")
                .executes(c -> info(c.getSource().getPlayerOrException()))
                .then(Commands.literal("info").executes(c -> info(c.getSource().getPlayerOrException())))
                .then(Commands.literal("marauders").executes(c -> join(c.getSource().getPlayerOrException(), Side.MARAUDERS)))
                .then(Commands.literal("volunteers").executes(c -> join(c.getSource().getPlayerOrException(), Side.VOLUNTEERS)))
                .then(Commands.literal("leave").executes(c -> join(c.getSource().getPlayerOrException(), Side.NONE)))
                // оператор может снять игроку ограничение на смену
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                            ServerPlayer p = EntityArgument.getPlayer(c, "player");
                            Factions f = get(p.server);
                            f.members.remove(p.getUUID());
                            f.setDirty();
                            c.getSource().sendSuccess(() -> Component.translatable("cataclysm.faction.reset", p.getDisplayName()), true);
                            return 1;
                        }))));
    }

    private static int info(ServerPlayer p) {
        p.sendSystemMessage(Component.translatable("cataclysm.faction.info",
                Component.translatable("cataclysm.faction." + of(p).id())));
        return 1;
    }

    private static int join(ServerPlayer p, Side side) {
        if (!CataclysmConfig.FACTIONS.get()) {
            p.sendSystemMessage(Component.translatable("cataclysm.faction.disabled"));
            return 0;
        }
        Factions f = get(p.server);
        Member old = f.members.get(p.getUUID());
        Side current = old == null ? Side.NONE : old.side();
        if (current == side) {
            p.sendSystemMessage(Component.translatable("cataclysm.faction.same"));
            return 0;
        }
        long now = p.server.overworld().getGameTime();
        if (old != null) {
            if (!CataclysmConfig.FACTION_SWITCH.get()) {
                p.sendSystemMessage(Component.translatable("cataclysm.faction.locked"));
                return 0;
            }
            long wait = old.changed() + CataclysmConfig.FACTION_COOLDOWN.get() * 1200L - now;
            if (wait > 0) {
                p.sendSystemMessage(Component.translatable("cataclysm.faction.wait", wait / 1200 + 1));
                return 0;
            }
        }
        f.members.put(p.getUUID(), new Member(side, now));
        f.setDirty();
        p.sendSystemMessage(Component.translatable("cataclysm.faction.joined",
                Component.translatable("cataclysm.faction." + side.id())));
        if (side == Side.VOLUNTEERS) SupplyTruckManager.tell(p);
        return 1;
    }
}
