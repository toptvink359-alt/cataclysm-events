package dev.cataclysm.client;

import dev.cataclysm.Network;
import dev.cataclysm.Trading;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Окно торговли. Только показывает: оплату проверяет сервер. */
public class TradeScreen extends Screen {
    private final Network.OpenTrade data;
    private int page, rows, left;

    TradeScreen(Network.OpenTrade data, int page) {
        super(Component.translatable(data.marauder() ? "cataclysm.trade.marauder" : "cataclysm.trade.builder"));
        this.data = data;
        this.page = page;
    }

    int page() { return page; }

    @Override
    protected void init() {
        left = width / 2 - 130;
        rows = Math.max(1, (height - 76) / 22);
        int pages = Math.max(1, (data.offers().size() + rows - 1) / rows);
        page = Math.min(page, pages - 1);
        for (int i = page * rows, row = 0; i < Math.min(data.offers().size(), (page + 1) * rows); i++, row++) {
            int index = i;
            Trading.Offer offer = data.offers().get(i);
            addRenderableWidget(Button.builder(Component.translatable("cataclysm.trade.buy"),
                            b -> Network.buy(data.trader(), data.epoch(), index))
                    .bounds(left + 208, 40 + row * 22, 52, 20).build()).active = data.balance() >= offer.price();
        }
        if (pages > 1) {
            addRenderableWidget(Button.builder(Component.literal((page + 1) + "/" + pages + " >"), b -> {
                page = (page + 1) % pages;
                rebuildWidgets();
            }).bounds(left, height - 28, 60, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(left + 180, height - 28, 80, 20).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 10, 0xFFFFFF);
        g.drawCenteredString(font, Component.translatable("cataclysm.trade.balance", data.balance()), width / 2, 24, 0xFFC040);
        ItemStack hovered = ItemStack.EMPTY;
        for (int i = page * rows, row = 0; i < Math.min(data.offers().size(), (page + 1) * rows); i++, row++) {
            Trading.Offer offer = data.offers().get(i);
            int y = 40 + row * 22;
            g.renderItem(offer.stack(), left, y + 2);
            g.renderItemDecorations(font, offer.stack(), left, y + 2);
            g.drawString(font, font.plainSubstrByWidth(offer.stack().getHoverName().getString(), 140), left + 22, y + 6, 0xE0E0E0);
            g.drawString(font, String.valueOf(offer.price()), left + 176, y + 6,
                    data.balance() >= offer.price() ? 0x80FF80 : 0xFF6060);
            if (mouseX >= left && mouseX < left + 170 && mouseY >= y && mouseY < y + 20) hovered = offer.stack();
        }
        super.render(g, mouseX, mouseY, partial);
        if (!hovered.isEmpty()) g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
