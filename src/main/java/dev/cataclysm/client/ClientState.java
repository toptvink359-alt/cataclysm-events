package dev.cataclysm.client;

import dev.cataclysm.BombType;
import dev.cataclysm.CataclysmMod;
import dev.cataclysm.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;

public final class ClientState {
    static final int IDLE = 0, WARNING = 1, ACTIVE = 2;
    static int phase, seconds, x, z;
    static BombType type = BombType.NORMAL;
    static boolean overlay = true;
    static float shake;
    static int flashTicks, clearTicks;

    public static void warning(Network.Warning m) {
        int previous = phase;
        phase = m.phase();
        type = BombType.byOrdinal(m.type());
        seconds = m.seconds();
        x = m.x();
        z = m.z();
        overlay = m.overlay();
        if (phase == IDLE && previous != IDLE) {
            clearTicks = 100;
            if (m.siren()) play(CataclysmMod.ALL_CLEAR.get(), 1f, m.volume());
        } else if (phase == WARNING && m.siren()) {
            play(CataclysmMod.SIREN.get(), type == BombType.HEAVY ? 0.8f : 1f, m.volume());
        }
    }

    public static void shake(Network.Shake m) {
        shake = Math.max(shake, m.strength());
        if (m.flash()) flashTicks = 12;
    }

    public static void openSettings(Network.OpenSettings m) {
        Minecraft.getInstance().setScreen(new SettingsScreen(m.values()));
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        if (volume <= 0) return;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, Math.min(1f, volume * 0.6f)));
    }

    static void tick() {
        shake *= 0.9f;
        if (shake < 0.01f) shake = 0;
        if (flashTicks > 0) flashTicks--;
        if (clearTicks > 0) clearTicks--;
    }

    static void reset() {
        phase = IDLE;
        shake = 0;
        flashTicks = clearTicks = 0;
    }

    private ClientState() {}
}
