package dev.cataclysm.client;

import dev.cataclysm.BombType;
import dev.cataclysm.CataclysmMod;
import dev.cataclysm.Network;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public final class ClientState {
    static final int IDLE = 0, WARNING = 1, ACTIVE = 2;
    static int phase, seconds, radiation, alarmAge;
    static BombType type = BombType.ARTILLERY;
    static boolean overlay = true;
    static float shake, thirst = -1;
    static int flashTicks, clearTicks;
    private static boolean sirens;
    private static float volume;
    private static int retry;
    private static Siren voice, loop;

    /** Звук без привязки к месту: слышен одинаково везде. */
    private static final class Siren extends AbstractTickableSoundInstance {
        Siren(SoundEvent event, boolean repeat, float volume) {
            super(event, SoundSource.WEATHER, RandomSource.create());
            this.looping = repeat;
            this.delay = 0;
            this.volume = Math.min(1f, volume * 0.6f);
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
        }

        @Override
        public void tick() {}

        void end() { stop(); }
    }

    public static void warning(Network.Warning m) {
        int previous = phase;
        phase = m.phase();
        type = BombType.byOrdinal(m.type());
        seconds = m.seconds();
        if (previous == IDLE && phase != IDLE) alarmAge = 0;
        overlay = m.overlay();
        sirens = m.sirens();
        volume = m.volume();
        if (phase == IDLE && previous != IDLE) {
            clearTicks = 100;
            stopSounds();
            if (sirens) voice = play(CataclysmMod.ALL_CLEAR.get(), false);
        } else if (phase == WARNING && m.announce() && sirens) {
            stopSounds();
            voice = play(CataclysmMod.ALARM_START.get(), false);
        }
    }

    private static Siren play(SoundEvent event, boolean repeat) {
        if (volume <= 0) return null;
        Siren sound = new Siren(event, repeat, volume);
        Minecraft.getInstance().getSoundManager().play(sound);
        return sound;
    }

    private static void stopSounds() {
        if (voice != null) voice.end();
        if (loop != null) loop.end();
        voice = loop = null;
    }

    public static void status(Network.Status m) {
        thirst = m.thirst();
        radiation = m.radiation();
    }

    public static void shake(Network.Shake m) {
        shake = Math.max(shake, m.strength());
        if (m.flash()) flashTicks = 12;
    }

    public static void openSettings(Network.OpenSettings m) {
        Minecraft.getInstance().setScreen(new SettingsScreen(m.values()));
    }

    public static void openTrade(Network.OpenTrade m) {
        Minecraft mc = Minecraft.getInstance();
        int page = mc.screen instanceof TradeScreen t ? t.page() : 0;
        mc.setScreen(new TradeScreen(m, page));
    }

    static void tick() {
        shake *= 0.9f;
        if (shake < 0.01f) shake = 0;
        if (flashTicks > 0) flashTicks--;
        if (clearTicks > 0) clearTicks--;
        alarmAge++;
        NewsPanel.tick();
        if (retry > 0) retry--;
        // ровно одна зацикленная сирена, пока идёт активная фаза
        if (phase == ACTIVE && sirens && volume > 0) {
            var manager = Minecraft.getInstance().getSoundManager();
            if (retry == 0 && (loop == null || !manager.isActive(loop))) {
                if (voice != null) voice.end();
                loop = play(CataclysmMod.SIREN_LOOP.get(), true);
                retry = 40;
            }
        } else if (loop != null) {
            loop.end();
            loop = null;
        }
    }

    static void reset() {
        stopSounds();
        NewsPanel.clear();
        phase = IDLE;
        shake = 0;
        thirst = -1;
        radiation = retry = flashTicks = clearTicks = 0;
    }

    private ClientState() {}
}
