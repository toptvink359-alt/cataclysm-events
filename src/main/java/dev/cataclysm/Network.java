package dev.cataclysm;

import dev.cataclysm.client.NewsPanel;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.List;
import dev.cataclysm.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class Network {
    private static final String VERSION = "4";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(CataclysmMod.ID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public record Warning(int phase, int type, int seconds, boolean announce, boolean sirens, boolean overlay, float volume) {}
    public record Status(float thirst, int radiation) {}
    public record Shake(float strength, boolean flash) {}
    public record OpenSettings(Map<String, String> values) {}
    public record SaveSettings(Map<String, String> values) {}
    public record NewsItem(Component text, int seconds, int max, int margin, int height, boolean animate) {}
    public record OpenTrade(int trader, long epoch, boolean marauder, int balance, List<Trading.Offer> offers) {}
    public record Buy(int trader, long epoch, int index) {}

    public static void register() {
        registerNewMessages();
        CHANNEL.registerMessage(0, Warning.class, (m, b) -> {
            b.writeVarInt(m.phase); b.writeVarInt(m.type); b.writeVarInt(m.seconds);
            b.writeBoolean(m.announce); b.writeBoolean(m.sirens); b.writeBoolean(m.overlay); b.writeFloat(m.volume);
        }, b -> new Warning(b.readVarInt(), b.readVarInt(), b.readVarInt(), 
                b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readFloat()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.warning(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(1, Shake.class, (m, b) -> {
            b.writeFloat(m.strength); b.writeBoolean(m.flash);
        }, b -> new Shake(b.readFloat(), b.readBoolean()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.shake(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(2, OpenSettings.class, (m, b) -> write(b, m.values), b -> new OpenSettings(read(b)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.openSettings(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(3, SaveSettings.class, (m, b) -> write(b, m.values), b -> new SaveSettings(read(b)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sender = ctx.get().getSender();
                // права проверяются на сервере: клиенту не доверяем
                if (sender == null || !sender.hasPermissions(2)) return;
                m.values.forEach((k, v) -> {
                    var option = CataclysmConfig.OPTIONS.get(k);
                    if (option != null) option.set(v);
                });
                CataclysmConfig.SPEC.save();
                sender.sendSystemMessage(net.minecraft.network.chat.Component.translatable("cataclysm.cmd.saved"));
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(4, Status.class, (m, b) -> {
            b.writeFloat(m.thirst); b.writeVarInt(m.radiation);
        }, b -> new Status(b.readFloat(), b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.status(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    private static void registerNewMessages() {
        CHANNEL.registerMessage(5, NewsItem.class, (m, b) -> {
            b.writeComponent(m.text); b.writeVarInt(m.seconds); b.writeVarInt(m.max);
            b.writeVarInt(m.margin); b.writeVarInt(m.height); b.writeBoolean(m.animate);
        }, b -> new NewsItem(b.readComponent(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
                b.readBoolean()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> NewsPanel.add(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(6, OpenTrade.class, (m, b) -> {
            b.writeVarInt(m.trader); b.writeLong(m.epoch); b.writeBoolean(m.marauder); b.writeVarInt(m.balance);
            b.writeVarInt(m.offers.size());
            for (Trading.Offer o : m.offers) {
                b.writeItem(o.stack()); b.writeVarInt(o.price());
            }
        }, b -> {
            int trader = b.readVarInt();
            long epoch = b.readLong();
            boolean marauder = b.readBoolean();
            int balance = b.readVarInt(), n = Math.min(b.readVarInt(), 64);
            List<Trading.Offer> offers = new ArrayList<>();
            for (int i = 0; i < n; i++) offers.add(new Trading.Offer(b.readItem(), b.readVarInt()));
            return new OpenTrade(trader, epoch, marauder, balance, offers);
        }, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.openTrade(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(7, Buy.class, (m, b) -> {
            b.writeVarInt(m.trader); b.writeLong(m.epoch); b.writeVarInt(m.index);
        }, b -> new Buy(b.readVarInt(), b.readLong(), b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sender = ctx.get().getSender();
                if (sender != null) Trading.buy(sender, m.trader, m.epoch, m.index);
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    static void news(ServerPlayer player, Component text) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new NewsItem(text, CataclysmConfig.NEWS_SECONDS.get(),
                CataclysmConfig.NEWS_MAX.get(), CataclysmConfig.NEWS_MARGIN.get(), CataclysmConfig.NEWS_HEIGHT.get(),
                CataclysmConfig.NEWS_ANIMATION.get()));
    }

    static void trade(ServerPlayer player, OpenTrade offer) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), offer);
    }

    public static void buy(int trader, long epoch, int index) {
        CHANNEL.sendToServer(new Buy(trader, epoch, index));
    }

    static void status(ServerPlayer player, float thirst, int radiation) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Status(thirst, radiation));
    }

    private static void write(FriendlyByteBuf buf, Map<String, String> map) {
        buf.writeVarInt(map.size());
        map.forEach((k, v) -> { buf.writeUtf(k, 64); buf.writeUtf(v, 2048); });
    }

    private static Map<String, String> read(FriendlyByteBuf buf) {
        int n = Math.min(buf.readVarInt(), 256);
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < n; i++) map.put(buf.readUtf(64), buf.readUtf(2048));
        return map;
    }

    private static Warning packet(CataclysmData d, boolean sound) {
        return new Warning(d.phase.ordinal(), d.type.ordinal(), d.timer / 20,
                sound, CataclysmConfig.SIRENS.get(), CataclysmConfig.OVERLAY.get(),
                CataclysmConfig.VOLUME.get().floatValue());
    }

    static void warning(ServerLevel level, CataclysmData d, boolean sound) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), packet(d, sound));
    }

    static void warningTo(ServerPlayer player) {
        CataclysmData d = CataclysmData.get(player.serverLevel());
        if (d.phase != CataclysmData.Phase.IDLE) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet(d, false));
        }
    }

    static void shake(ServerPlayer player, float strength, boolean flash) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new Shake(strength, flash));
    }

    static void openSettings(ServerPlayer player) {
        Map<String, String> values = new LinkedHashMap<>();
        CataclysmConfig.OPTIONS.forEach((k, o) -> values.put(k, o.get()));
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenSettings(values));
    }

    public static void saveSettings(Map<String, String> values) {
        CHANNEL.sendToServer(new SaveSettings(values));
    }

    private Network() {}
}
