package dev.cataclysm.client;

import dev.cataclysm.CataclysmMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = CataclysmMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private static final ResourceLocation WATER_ICONS = new ResourceLocation(CataclysmMod.ID, "textures/gui/thirst.png");

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CataclysmMod.BOMB.get(), BombRenderer::new);
        event.registerEntityRenderer(CataclysmMod.DRONE.get(), DroneRenderer::new);
        event.registerEntityRenderer(CataclysmMod.AID_WORKER.get(),
                c -> new NpcRenderer<>(c, "aid", dev.cataclysm.AidWorker::variant));
        event.registerEntityRenderer(CataclysmMod.MARAUDER.get(),
                c -> new NpcRenderer<>(c, "marauder", dev.cataclysm.Marauder::variant));
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(CataclysmMod.SMOKE.get(), s -> CloudParticle.provider(s, CloudParticle.Kind.SMOKE));
        event.registerSpriteSet(CataclysmMod.FLASH.get(), s -> CloudParticle.provider(s, CloudParticle.Kind.FLASH));
        event.registerSpriteSet(CataclysmMod.GAS.get(), s -> CloudParticle.provider(s, CloudParticle.Kind.GAS));
        event.registerSpriteSet(CataclysmMod.REPAIR.get(), s -> CloudParticle.provider(s, CloudParticle.Kind.REPAIR));
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(), "thirst", (gui, g, partial, w, h) -> {
            if (ClientState.thirst < 0 || !gui.shouldDrawSurvivalElements() || Minecraft.getInstance().options.hideGui) return;
            int y = h - gui.rightHeight;
            for (int i = 0; i < 10; i++) {
                float left = ClientState.thirst - i * 2;
                int u = left >= 1.5f ? 18 : left >= 0.5f ? 9 : 0;
                g.blit(WATER_ICONS, w / 2 + 91 - i * 8 - 9, y, u, 0, 9, 9, 27, 9);
            }
            gui.rightHeight += 10;
        });
        event.registerAboveAll("air_raid", (gui, g, partial, w, h) -> draw(g, w, h));
    }

    private static void draw(GuiGraphics g, int w, int h) {
        if (ClientState.flashTicks > 0) {
            g.fill(0, 0, w, h, (ClientState.flashTicks * 16) << 24 | 0xFFF0D0);
        }
        Font font = Minecraft.getInstance().font;
        if (ClientState.radiation > 0) {
            g.drawString(font, Component.translatable("cataclysm.radiation.hud", ClientState.radiation), 6, h / 2, 0x80FF40);
        }
        if (!ClientState.overlay) return;
        if (ClientState.phase == ClientState.IDLE) {
            if (ClientState.clearTicks > 0) {
                g.drawCenteredString(font, Component.translatable("cataclysm.all_clear"), w / 2, 24, 0x55FFFF);
            }
            return;
        }
        boolean blink = System.currentTimeMillis() / 500 % 2 == 0;
        int edge = blink ? 0x70FF0000 : 0x30FF0000;
        if (ClientState.phase == ClientState.WARNING) {
            g.fill(0, 0, w, 4, edge);
            g.fill(0, h - 4, w, h, edge);
            g.fill(0, 4, 4, h - 4, edge);
            g.fill(w - 4, 4, w, h - 4, edge);
        }
        g.fill(0, 18, w, 72, 0x90200000);
        g.pose().pushPose();
        g.pose().translate(w / 2f, 24, 0);
        g.pose().scale(2, 2, 1);
        g.drawCenteredString(font, Component.translatable("cataclysm.screen.title"), 0, 0, blink ? 0xFF3030 : 0xFFFFFF);
        g.pose().popPose();
        g.drawCenteredString(font, Component.translatable("cataclysm.screen." + ClientState.type.id()), w / 2, 46,
                ClientState.type.color);
        Component line = ClientState.phase == ClientState.WARNING
                ? Component.translatable("cataclysm.screen.countdown", ClientState.seconds, ClientState.x, ClientState.z)
                : Component.translatable("cataclysm.screen.active", ClientState.x, ClientState.z);
        g.drawCenteredString(font, line, w / 2, 58, 0xFFFFFF);
    }

    @Mod.EventBusSubscriber(modid = CataclysmMod.ID, value = Dist.CLIENT)
    public static final class Game {
        @SubscribeEvent
        public static void tick(TickEvent.ClientTickEvent event) {
            if (event.phase == TickEvent.Phase.END && !Minecraft.getInstance().isPaused()) ClientState.tick();
        }

        @SubscribeEvent
        public static void camera(ViewportEvent.ComputeCameraAngles event) {
            float s = ClientState.shake;
            if (s <= 0 || Minecraft.getInstance().isPaused()) return;
            double t = System.currentTimeMillis() / 25.0;
            event.setPitch(event.getPitch() + (float) Math.sin(t * 1.3) * s * 3);
            event.setRoll(event.getRoll() + (float) Math.sin(t) * s * 4);
        }

        @SubscribeEvent
        public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
            ClientState.reset();
        }
    }
}
