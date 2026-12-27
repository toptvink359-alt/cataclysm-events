package dev.cataclysm.client;

import dev.cataclysm.CataclysmConfig;
import dev.cataclysm.Network;
import net.minecraft.client.gui.GuiGraphics;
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
    private int page, part;
    private final List<Label> labels = new ArrayList<>();

    private record Label(Component text, int x, int y) {}

    SettingsScreen(Map<String, String> values) {
        super(Component.translatable("cataclysm.gui.title"));
        this.values = new LinkedHashMap<>(values);
    }

    @Override
    protected void init() {
        labels.clear();
        for (int i = 0; i < 4; i++) {
            int target = i;
            Button tab = addRenderableWidget(Button.builder(Component.translatable("cataclysm.gui.page" + i), b -> {
                page = target;
                part = 0;
                rebuildWidgets();
            }).bounds(width / 2 - 200 + i * 101, 24, 99, 20).build());
            tab.active = i != page;
        }

        List<CataclysmConfig.Option> options = CataclysmConfig.OPTIONS.values().stream()
                .filter(o -> o.page() == page && values.containsKey(o.key())).toList();
        int rows = Math.max(1, (height - 90) / 22);
        int parts = Math.max(1, (options.size() + rows - 1) / rows);
        part = Math.min(part, parts - 1);

        for (int i = part * rows, row = 0; i < Math.min(options.size(), (part + 1) * rows); i++, row++) {
            CataclysmConfig.Option o = options.get(i);
            int y = 52 + row * 22;
            labels.add(new Label(Component.translatable("cataclysm.opt." + o.key()), width / 2 - 200, y + 6));
            if (o.isBool()) {
                addRenderableWidget(Button.builder(toggleText(o.key()), b -> {
                    values.put(o.key(), String.valueOf(!Boolean.parseBoolean(values.get(o.key()))));
                    b.setMessage(toggleText(o.key()));
                }).bounds(width / 2 + 80, y, 120, 20).build());
            } else {
                EditBox box = new EditBox(font, width / 2 + 81, y + 1, 118, 18, Component.translatable("cataclysm.opt." + o.key()));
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
            }).bounds(width / 2 - 200, height - 28, 60, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("cataclysm.gui.save"), b -> {
            Network.saveSettings(values);
            onClose();
        }).bounds(width / 2 - 105, height - 28, 100, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                .bounds(width / 2 + 5, height - 28, 100, 20).build());
    }

    private Component toggleText(String key) {
        return Component.translatable(Boolean.parseBoolean(values.get(key)) ? "options.on" : "options.off");
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        g.drawCenteredString(font, title, width / 2, 9, 0xFFFFFF);
        for (Label l : labels) g.drawString(font, l.text(), l.x(), l.y(), 0xE0E0E0);
        super.render(g, mouseX, mouseY, partial);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
