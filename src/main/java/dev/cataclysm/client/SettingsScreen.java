package dev.cataclysm.client;

import dev.cataclysm.CataclysmConfig;
import dev.cataclysm.Network;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Меню настроек. Значения приходят с сервера и отправляются обратно на сервер. */
public class SettingsScreen extends Screen {
    private final Map<String, String> values;
    private static final int PAGES = 28;
    private int page, part, firstTab;
    private final List<Label> labels = new ArrayList<>();

    private record Label(Component text, int x, int y) {}

    SettingsScreen(Map<String, String> values) {
        super(Component.translatable("cataclysm.gui.title"));
        this.values = new LinkedHashMap<>(values);
    }

    @Override
    protected void init() {
        labels.clear();
        // вкладки не помещаются на одном экране: показываются порциями со стрелками
        int step = 15, visible = Math.max(1, (height - 52) / step);
        firstTab = Math.max(0, Math.min(firstTab, PAGES - visible));
        addRenderableWidget(Button.builder(Component.literal("▲"), b -> {
            firstTab -= visible;
            rebuildWidgets();
        }).bounds(6, height - 24, 54, 20).build()).active = firstTab > 0;
        addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
            firstTab += visible;
            rebuildWidgets();
        }).bounds(64, height - 24, 54, 20).build()).active = firstTab + visible < PAGES;
        for (int i = firstTab; i < Math.min(PAGES, firstTab + visible); i++) {
            int target = i;
            Button tab = addRenderableWidget(Button.builder(Component.translatable("cataclysm.gui.page" + i), b -> {
                page = target;
                part = 0;
                rebuildWidgets();
            }).bounds(6, 22 + (i - firstTab) * step, 112, step - 1).build());
            tab.active = i != page;
        }

        List<CataclysmConfig.Option> options = CataclysmConfig.OPTIONS.values().stream()
                .filter(o -> o.page() == page && values.containsKey(o.key())).toList();
        int rows = Math.max(1, (height - 56) / 20);
        int parts = Math.max(1, (options.size() + rows - 1) / rows);
        part = Math.min(part, parts - 1);

        for (int i = part * rows, row = 0; i < Math.min(options.size(), (part + 1) * rows); i++, row++) {
            CataclysmConfig.Option o = options.get(i);
            int y = 22 + row * 20;
            int x = width - 108;
            Component name = Component.translatable("cataclysm.opt." + o.key());
            labels.add(new Label(name, 124, y + 5));
            if (o.isBool()) {
                addRenderableWidget(Button.builder(toggleText(o.key()), b -> {
                    values.put(o.key(), String.valueOf(!Boolean.parseBoolean(values.get(o.key()))));
                    b.setMessage(toggleText(o.key()));
                }).bounds(x, y, 102, 18).build());
            } else if (o.key().equals("floatingMode")) {
                addRenderableWidget(Button.builder(floatingText(o.key()), b -> {
                    int next = (Integer.parseInt(values.get(o.key())) + 1) % 3;
                    values.put(o.key(), String.valueOf(next));
                    b.setMessage(floatingText(o.key()));
                }).bounds(x, y, 102, 18).build());
            } else if (o.max() > o.min() && o.max() - o.min() <= 500) {
                addRenderableWidget(new Slider(x, y, o));
            } else {
                EditBox box = new EditBox(font, x + 1, y + 1, 100, 16, name);
                box.setMaxLength(2000);
                box.setValue(values.get(o.key()));
                box.setResponder(text -> values.put(o.key(), text));
                addRenderableWidget(box);
            }
        }

        if (parts > 1) {
            addRenderableWidget(Button.builder(Component.literal((part + 1) + "/" + parts + " >"), b -> {
                part = (part + 1) % parts;
                rebuildWidgets();
            }).bounds(124, height - 24, 50, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("cataclysm.gui.save"), b -> {
            Network.saveSettings(values);
            onClose();
        }).bounds(width - 196, height - 24, 92, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(width - 100, height - 24, 92, 20).build());
    }

    private Component floatingText(String key) {
        return Component.translatable("cataclysm.gui.floating" + values.get(key));
    }

    private final class Slider extends AbstractSliderButton {
        private final CataclysmConfig.Option option;
        private final boolean whole;

        Slider(int x, int y, CataclysmConfig.Option option) {
            super(x, y, 102, 18, Component.literal(values.get(option.key())),
                    (Double.parseDouble(values.get(option.key())) - option.min()) / (option.max() - option.min()));
            this.option = option;
            this.whole = !values.get(option.key()).contains(".");
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(values.get(option.key())));
        }

        @Override
        protected void applyValue() {
            double v = option.min() + value * (option.max() - option.min());
            values.put(option.key(), whole ? String.valueOf(Math.round(v)) : String.valueOf(Math.round(v * 100) / 100.0));
        }
    }

    private Component toggleText(String key) {
        return Component.translatable(Boolean.parseBoolean(values.get(key)) ? "options.on" : "options.off");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 7, 0xFFFFFF);
        for (Label l : labels) g.drawString(font, l.text(), l.x(), l.y(), 0xE0E0E0);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
