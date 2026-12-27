package dev.cataclysm;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/** Все настройки. Хранятся в мир/serverconfig/cataclysm-server.toml. */
public final class CataclysmConfig {
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    /** Порядок записей задаёт порядок строк в меню. */
    public static final Map<String, Option> OPTIONS = new LinkedHashMap<>();

    public record Option(String key, int page, ForgeConfigSpec.ConfigValue<?> value, double min, double max) {
        public String get() { return String.valueOf(value.get()); }
        public boolean isBool() { return value.get() instanceof Boolean; }

        @SuppressWarnings("unchecked")
        public boolean set(String text) {
            try {
                Object old = value.get();
                if (old instanceof Boolean) {
                    ((ForgeConfigSpec.ConfigValue<Boolean>) value).set(Boolean.parseBoolean(text.trim()));
                } else if (old instanceof Integer) {
                    int v = Integer.parseInt(text.trim());
                    ((ForgeConfigSpec.ConfigValue<Integer>) value).set((int) Math.max(min, Math.min(max, v)));
                } else if (old instanceof Double) {
                    double v = Double.parseDouble(text.trim().replace(',', '.'));
                    if (!Double.isFinite(v)) return false;
                    ((ForgeConfigSpec.ConfigValue<Double>) value).set(Math.max(min, Math.min(max, v)));
                } else {
                    ((ForgeConfigSpec.ConfigValue<String>) value).set(text.trim());
                }
                return true;
            } catch (NumberFormatException e) {
                return false;
            }
        }
    }

    // Страница 0: бомбардировки
    public static final ForgeConfigSpec.BooleanValue AUTO = bool("auto", 0, true);
    public static final ForgeConfigSpec.IntValue MIN_INTERVAL = integer("minInterval", 0, 900, 30, 86400);
    public static final ForgeConfigSpec.IntValue MAX_INTERVAL = integer("maxInterval", 0, 2400, 30, 86400);
    public static final ForgeConfigSpec.IntValue WARNING_SECONDS = integer("warningSeconds", 0, 30, 10, 600);
    public static final ForgeConfigSpec.IntValue SHELLS = integer("shells", 0, 8, 1, 64);
    public static final ForgeConfigSpec.IntValue ZONE_RADIUS = integer("zoneRadius", 0, 40, 8, 128);
    public static final ForgeConfigSpec.IntValue TARGET_DISTANCE = integer("targetDistance", 0, 48, 0, 160);
    public static final ForgeConfigSpec.IntValue WEIGHT_NORMAL = integer("weightNormal", 0, 50, 0, 1000);
    public static final ForgeConfigSpec.IntValue WEIGHT_CLUSTER = integer("weightCluster", 0, 25, 0, 1000);
    public static final ForgeConfigSpec.IntValue WEIGHT_GAS = integer("weightGas", 0, 15, 0, 1000);
    public static final ForgeConfigSpec.IntValue WEIGHT_HEAVY = integer("weightHeavy", 0, 10, 0, 1000);

    // Страница 1: разрушения
    public static final ForgeConfigSpec.BooleanValue DESTROY = bool("destroyBlocks", 1, true);
    public static final ForgeConfigSpec.DoubleValue SCALE = decimal("destructionScale", 1, 1.0, 0.2, 3.0);
    public static final ForgeConfigSpec.IntValue MAX_RADIUS = integer("maxBlastRadius", 1, 14, 2, 24);
    public static final ForgeConfigSpec.BooleanValue CRATERS = bool("craters", 1, true);
    public static final ForgeConfigSpec.BooleanValue FIRE = bool("fire", 1, true);
    public static final ForgeConfigSpec.BooleanValue HURT = bool("affectPlayers", 1, true);
    public static final ForgeConfigSpec.BooleanValue KEEP_CONTAINERS = bool("protectContainers", 1, true);
    public static final ForgeConfigSpec.IntValue BLOCKS_PER_TICK = integer("blocksPerTick", 1, 600, 50, 5000);
    public static final ForgeConfigSpec.ConfigValue<String> EXCLUDED = text("excludedBlocks", 1,
            "minecraft:obsidian,minecraft:beacon,minecraft:spawner");

    // Страница 2: восстановление
    public static final ForgeConfigSpec.BooleanValue RESTORE = bool("restore", 2, true);
    public static final ForgeConfigSpec.IntValue RESTORE_INTERVAL = integer("restoreInterval", 2, 180, 20, 86400);
    public static final ForgeConfigSpec.IntValue RESTORE_DELAY = integer("restoreDelay", 2, 120, 0, 86400);
    public static final ForgeConfigSpec.IntValue RESTORE_RADIUS = integer("restoreRadius", 2, 6, 2, 16);
    public static final ForgeConfigSpec.IntValue RESTORE_LIMIT = integer("restoreLimit", 2, 120, 5, 1000);
    public static final ForgeConfigSpec.IntValue RESTORE_TICKS = integer("restoreTicksPerBlock", 2, 4, 1, 100);

    // Страница 3: прочее
    public static final ForgeConfigSpec.BooleanValue SIRENS = bool("sirens", 3, true);
    public static final ForgeConfigSpec.BooleanValue OVERLAY = bool("screenWarnings", 3, true);
    public static final ForgeConfigSpec.DoubleValue VOLUME = decimal("volume", 3, 1.0, 0.0, 2.0);
    public static final ForgeConfigSpec.BooleanValue ENABLE_NORMAL = bool("enableNormal", 3, true);
    public static final ForgeConfigSpec.BooleanValue ENABLE_CLUSTER = bool("enableCluster", 3, true);
    public static final ForgeConfigSpec.BooleanValue ENABLE_GAS = bool("enableGas", 3, true);
    public static final ForgeConfigSpec.BooleanValue ENABLE_HEAVY = bool("enableHeavy", 3, true);

    public static final ForgeConfigSpec SPEC = B.build();

    private static ModConfig loaded;

    public static void onConfig(ModConfigEvent event) {
        if (event.getConfig().getSpec() == SPEC) loaded = event.getConfig();
    }

    public static boolean reload() {
        if (loaded == null || !(loaded.getConfigData() instanceof CommentedFileConfig file)) return false;
        file.load();
        SPEC.afterReload();
        return true;
    }

    private static ForgeConfigSpec.BooleanValue bool(String k, int page, boolean def) {
        var v = B.define(k, def);
        OPTIONS.put(k, new Option(k, page, v, 0, 1));
        return v;
    }

    private static ForgeConfigSpec.IntValue integer(String k, int page, int def, int min, int max) {
        var v = B.defineInRange(k, def, min, max);
        OPTIONS.put(k, new Option(k, page, v, min, max));
        return v;
    }

    private static ForgeConfigSpec.DoubleValue decimal(String k, int page, double def, double min, double max) {
        var v = B.defineInRange(k, def, min, max);
        OPTIONS.put(k, new Option(k, page, v, min, max));
        return v;
    }

    private static ForgeConfigSpec.ConfigValue<String> text(String k, int page, String def) {
        ForgeConfigSpec.ConfigValue<String> v = B.define(k, def);
        OPTIONS.put(k, new Option(k, page, v, 0, 0));
        return v;
    }

    private CataclysmConfig() {}
}
