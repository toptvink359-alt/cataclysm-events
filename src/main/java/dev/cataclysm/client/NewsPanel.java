package dev.cataclysm.client;

import dev.cataclysm.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** Панель «Вести» справа, чуть выше середины. */
public final class NewsPanel {
    private static final int WIDTH = 138;

    private static final class Entry {
        final Component text;
        final int life;
        int age;
        Entry(Component text, int life) {
            this.text = text;
            this.life = life;
        }
    }

    private static final List<Entry> entries = new ArrayList<>();
    private static int margin = 8, height = 32;
    private static boolean animate = true;

    public static void add(Network.NewsItem m) {
        margin = m.margin();
        height = m.height();
        animate = m.animate();
        entries.add(new Entry(m.text(), m.seconds() * 20));
        while (entries.size() > m.max()) entries.remove(0);
    }

    static void tick() {
        entries.removeIf(e -> ++e.age >= e.life);
    }

    static void clear() { entries.clear(); }

    static void draw(GuiGraphics g, float partial, int w, int h) {
        if (entries.isEmpty() || Minecraft.getInstance().options.renderDebug) return;
        Font font = Minecraft.getInstance().font;
        // координаты в уменьшенном масштабе
        float scale = 0.8f;
        int right = (int) ((w - margin) / scale), left = right - WIDTH, y = (int) (h * height / 100f / scale);
        int bottom = (int) ((h - 48) / scale);
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1);
        g.fill(left, y, right, y + 13, 0xC0101820);
        g.drawString(font, Component.translatable("cataclysm.news.title"), left + 5, y + 3, 0xFFFFC040);
        y += 14;
        for (Entry e : entries) {
            float fade = animate ? Math.min(1f, Math.min(e.age + partial, e.life - e.age - partial) / 15f) : 1f;
            int alpha = (int) (255 * Math.max(0, fade));
            List<FormattedCharSequence> lines = font.split(e.text, WIDTH - 10);
            int size = lines.size() * 10 + 5;
            if (y + size > bottom) break;
            if (alpha >= 8) {
                int slide = (int) ((1 - fade) * 20);
                g.fill(left + slide, y, right + slide, y + size, (alpha * 5 / 8) << 24 | 0x101820);
                for (int i = 0; i < lines.size(); i++) {
                    g.drawString(font, lines.get(i), left + 5 + slide, y + 3 + i * 10, alpha << 24 | 0xF0F0F0);
                }
            }
            y += size + 1;
        }
        g.pose().popPose();
    }

    private NewsPanel() {}
}
