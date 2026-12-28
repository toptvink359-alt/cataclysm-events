package dev.cataclysm;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** Лента «Вести». Если панель выключена, новости приходят обычным сообщением в чат. */
public final class News {
    static void all(ServerLevel level, Component message) {
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) to(p, message);
    }

    static void to(ServerPlayer player, Component message) {
        if (CataclysmConfig.NEWS.get()) Network.news(player, message);
        else player.sendSystemMessage(message);
    }

    private News() {}
}
