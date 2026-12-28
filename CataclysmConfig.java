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

    public static final ForgeConfigSpec.BooleanValue AUTO = bool("auto", 0, true);
    public static final ForgeConfigSpec.IntValue MIN_INTERVAL = integer("minInterval", 0, 900, 30, 86400);
    public static final ForgeConfigSpec.IntValue MAX_INTERVAL = integer("maxInterval", 0, 2400, 30, 86400);
    public static final ForgeConfigSpec.IntValue SHELLS = integer("shells", 0, 8, 1, 64);
    public static final ForgeConfigSpec.IntValue ZONE_RADIUS = integer("zoneRadius", 0, 40, 8, 128);
    public static final ForgeConfigSpec.IntValue WEIGHT_CLUSTER = integer("weightCluster", 0, 25, 0, 100);
    public static final ForgeConfigSpec.IntValue WEIGHT_GAS = integer("weightGas", 0, 15, 0, 100);
    public static final ForgeConfigSpec.IntValue WEIGHT_HEAVY = integer("weightHeavy", 0, 10, 0, 100);
    public static final ForgeConfigSpec.BooleanValue ENABLE_CLUSTER = bool("enableCluster", 0, true);
    public static final ForgeConfigSpec.BooleanValue ENABLE_GAS = bool("enableGas", 0, true);
    public static final ForgeConfigSpec.BooleanValue ENABLE_HEAVY = bool("enableHeavy", 0, true);
    public static final ForgeConfigSpec.IntValue WEIGHT_PHOSPHORUS = integer("weightPhosphorus", 0, 15, 0, 100);
    public static final ForgeConfigSpec.BooleanValue ENABLE_PHOSPHORUS = bool("enablePhosphorus", 0, true);
    public static final ForgeConfigSpec.IntValue BLIND_SECONDS = integer("blindSeconds", 0, 8, 1, 60);
    public static final ForgeConfigSpec.IntValue BLIND_RADIUS = integer("blindRadius", 0, 20, 4, 64);
    public static final ForgeConfigSpec.DoubleValue SPEED_PHOSPHORUS = decimal("speedPhosphorus", 3, 2.4, 0.5, 3.8);
    public static final ForgeConfigSpec.IntValue TARGET_DISTANCE = integer("targetDistance", 1, 48, 0, 160);
    public static final ForgeConfigSpec.IntValue PLAYER_EVENT = integer("playerTargetChance", 1, 40, 0, 100);
    public static final ForgeConfigSpec.IntValue DIRECT_CHANCE = integer("directHitChance", 1, 20, 0, 100);
    public static final ForgeConfigSpec.IntValue NEAR_CHANCE = integer("nearHitChance", 1, 35, 0, 100);
    public static final ForgeConfigSpec.IntValue REPEAT_CHANCE = integer("repeatChance", 1, 25, 0, 100);
    public static final ForgeConfigSpec.IntValue REPEAT_COUNT = integer("repeatCount", 1, 1, 0, 5);
    public static final ForgeConfigSpec.IntValue REPEAT_PAUSE = integer("repeatPause", 1, 8, 1, 120);
    public static final ForgeConfigSpec.BooleanValue QUEUE = bool("districtQueue", 2, true);
    public static final ForgeConfigSpec.IntValue DISTRICT_SIZE = integer("districtSize", 2, 64, 16, 256);
    public static final ForgeConfigSpec.IntValue DISTRICT_COOLDOWN = integer("districtCooldown", 2, 1800, 0, 86400);
    public static final ForgeConfigSpec.IntValue DISTRICT_PRIORITY = integer("districtPriority", 2, 10, 0, 100);
    public static final ForgeConfigSpec.DoubleValue SPEED_CLUSTER = decimal("speedCluster", 3, 2.6, 0.5, 3.8);
    public static final ForgeConfigSpec.DoubleValue SPEED_GAS = decimal("speedGas", 3, 2.2, 0.5, 3.8);
    public static final ForgeConfigSpec.DoubleValue SPEED_HEAVY = decimal("speedHeavy", 3, 1.8, 0.5, 3.8);
    public static final ForgeConfigSpec.BooleanValue DESTROY = bool("destroyBlocks", 4, true);
    public static final ForgeConfigSpec.DoubleValue SCALE = decimal("destructionScale", 4, 1.0, 0.2, 3.0);
    public static final ForgeConfigSpec.IntValue MAX_RADIUS = integer("maxBlastRadius", 4, 14, 2, 24);
    public static final ForgeConfigSpec.BooleanValue CRATERS = bool("craters", 4, true);
    public static final ForgeConfigSpec.BooleanValue FIRE = bool("fire", 4, true);
    public static final ForgeConfigSpec.BooleanValue KEEP_CONTAINERS = bool("protectContainers", 4, true);
    public static final ForgeConfigSpec.BooleanValue HURT = bool("affectPlayers", 4, true);
    public static final ForgeConfigSpec.DoubleValue DIRECT_DAMAGE = decimal("directDamage", 4, 1000.0, 0.0, 5000.0);
    public static final ForgeConfigSpec.DoubleValue NEAR_DAMAGE = decimal("nearDamage", 4, 60.0, 0.0, 500.0);
    public static final ForgeConfigSpec.DoubleValue EDGE_DAMAGE = decimal("edgeDamage", 4, 18.0, 0.0, 100.0);
    public static final ForgeConfigSpec.IntValue DAMAGE_FALLOFF = integer("damageFalloff", 4, 20, 1, 64);
    public static final ForgeConfigSpec.IntValue FLOATING = integer("floatingMode", 5, 2, 0, 2);
    public static final ForgeConfigSpec.IntValue FLOATING_LIMIT = integer("floatingMaxCluster", 5, 300, 8, 2000);
    public static final ForgeConfigSpec.IntValue WARNING_SECONDS = integer("warningSeconds", 6, 30, 12, 600);
    public static final ForgeConfigSpec.BooleanValue SIRENS = bool("sirens", 6, true);
    public static final ForgeConfigSpec.BooleanValue OVERLAY = bool("screenWarnings", 6, true);
    public static final ForgeConfigSpec.DoubleValue VOLUME = decimal("volume", 6, 1.0, 0.0, 2.0);
    public static final ForgeConfigSpec.BooleanValue RADIATION = bool("radiation", 7, true);
    public static final ForgeConfigSpec.DoubleValue RAD_RATE = decimal("radRate", 7, 2.0, 0.1, 20.0);
    public static final ForgeConfigSpec.IntValue RAD_SICK = integer("radSickSeconds", 7, 120, 0, 3600);
    public static final ForgeConfigSpec.DoubleValue RAD_STRENGTH = decimal("radStrength", 7, 1.0, 0.0, 3.0);
    public static final ForgeConfigSpec.IntValue IODINE = integer("iodinePower", 7, 80, 10, 300);
    public static final ForgeConfigSpec.DoubleValue RAD_RECOVERY = decimal("radRecovery", 7, 0.25, 0.0, 5.0);
    public static final ForgeConfigSpec.BooleanValue THIRST = bool("thirst", 8, true);
    public static final ForgeConfigSpec.DoubleValue THIRST_MINUTES = decimal("thirstMinutes", 8, 20.0, 2.0, 120.0);
    public static final ForgeConfigSpec.IntValue WATER_RESTORE = integer("waterRestore", 8, 8, 1, 20);
    public static final ForgeConfigSpec.BooleanValue AID = bool("aidWorkers", 9, true);
    public static final ForgeConfigSpec.IntValue AID_MAX = integer("aidMax", 9, 6, 0, 30);
    public static final ForgeConfigSpec.IntValue AID_COOLDOWN = integer("aidCooldownMinutes", 9, 20, 1, 180);
    public static final ForgeConfigSpec.BooleanValue MARAUDERS = bool("marauders", 10, true);
    public static final ForgeConfigSpec.IntValue MARAUDER_MAX = integer("marauderMax", 10, 8, 0, 40);
    public static final ForgeConfigSpec.IntValue MARAUDER_INTERVAL = integer("marauderInterval", 10, 300, 30, 3600);
    public static final ForgeConfigSpec.DoubleValue MARAUDER_HEALTH = decimal("marauderHealth", 10, 24.0, 4.0, 100.0);
    public static final ForgeConfigSpec.DoubleValue MARAUDER_DAMAGE = decimal("marauderDamage", 10, 3.0, 0.0, 20.0);
    public static final ForgeConfigSpec.DoubleValue MARAUDER_SPEED = decimal("marauderSpeed", 10, 0.3, 0.15, 0.45);
    public static final ForgeConfigSpec.IntValue MARAUDER_DETECT = integer("marauderDetect", 10, 20, 4, 64);
    public static final ForgeConfigSpec.IntValue MARAUDER_CHASE = integer("marauderChase", 10, 40, 8, 96);
    public static final ForgeConfigSpec.IntValue BLOCKS_PER_TICK = integer("blocksPerTick", 11, 600, 50, 5000);
    public static final ForgeConfigSpec.DoubleValue PARTICLES = decimal("particleAmount", 11, 1.0, 0.1, 1.0);
    public static final ForgeConfigSpec.BooleanValue RESTORE = bool("restore", 11, true);
    public static final ForgeConfigSpec.IntValue RESTORE_INTERVAL = integer("restoreInterval", 11, 180, 20, 86400);
    public static final ForgeConfigSpec.IntValue RESTORE_DELAY = integer("restoreDelay", 11, 120, 0, 86400);
    public static final ForgeConfigSpec.IntValue RESTORE_RADIUS = integer("restoreRadius", 11, 6, 2, 16);
    public static final ForgeConfigSpec.IntValue RESTORE_LIMIT = integer("restoreLimit", 11, 120, 5, 1000);
    public static final ForgeConfigSpec.IntValue RESTORE_TICKS = integer("restoreTicksPerBlock", 11, 4, 1, 100);
    public static final ForgeConfigSpec.ConfigValue<String> EXCLUDED = text("excludedBlocks", 4,
            "minecraft:obsidian,minecraft:beacon,minecraft:spawner");


    static { section("NuclearStrike"); }
    public static final ForgeConfigSpec.BooleanValue CLOUDS = bool("cloudEnabled", 17, true, "Оставлять зелёные облака");
    public static final ForgeConfigSpec.IntValue CLOUD_SECONDS = integer("cloudSeconds", 17, 90, 5, 1800, "Сколько секунд живёт облако");
    public static final ForgeConfigSpec.IntValue CLOUD_FADE = integer("cloudFadeSeconds", 17, 45, 1, 600, "За сколько секунд в конце облако исчезает");
    public static final ForgeConfigSpec.IntValue NUCLEAR_SHELLS = integer("nuclearShells", 17, 2, 1, 16, "Боеголовок за событие");

    static { next("ArtilleryStrike"); }
    public static final ForgeConfigSpec.BooleanValue ENABLE_ARTILLERY = bool("artilleryEnabled", 12, true, "Артиллерийские удары");
    public static final ForgeConfigSpec.IntValue WEIGHT_ARTILLERY = integer("artilleryWeight", 12, 40, 0, 100, "Относительная вероятность");
    public static final ForgeConfigSpec.IntValue ARTILLERY_FLIGHT = integer("artilleryFlightTicks", 12, 45, 25, 120, "Время полёта снаряда в тиках");
    public static final ForgeConfigSpec.IntValue STUN_RADIUS = integer("stunRadius", 12, 10, 0, 48, "Радиус оглушения");
    public static final ForgeConfigSpec.IntValue STUN_SECONDS = integer("stunSeconds", 12, 5, 1, 60, "Длительность оглушения");

    static { next("DroneAttack"); }
    public static final ForgeConfigSpec.BooleanValue ENABLE_DRONE = bool("droneEnabled", 13, true, "Атаки дронов");
    public static final ForgeConfigSpec.IntValue WEIGHT_DRONE = integer("droneWeight", 13, 20, 0, 100, "Относительная вероятность");
    public static final ForgeConfigSpec.IntValue DRONE_COUNT = integer("droneCount", 13, 3, 1, 16, "Дронов за атаку");
    public static final ForgeConfigSpec.DoubleValue DRONE_SPEED = decimal("droneSpeed", 13, 0.7, 0.2, 2.0, "Блоков за тик");

    static { next("AirDefense"); }
    public static final ForgeConfigSpec.BooleanValue AIR_DEFENSE = bool("airDefenseEnabled", 14, true, "Работа батарей ПВО");
    public static final ForgeConfigSpec.IntValue AIR_RADIUS = integer("airDefenseRadius", 14, 48, 8, 256, "Радиус защиты по горизонтали");

    static { next("Shrapnel"); }
    public static final ForgeConfigSpec.BooleanValue SHRAPNEL = bool("shrapnelEnabled", 15, true, "Осколки");
    public static final ForgeConfigSpec.IntValue SHRAPNEL_COUNT = integer("shrapnelCount", 15, 16, 0, 100, "Осколков на взрыв");
    public static final ForgeConfigSpec.IntValue SHRAPNEL_RANGE = integer("shrapnelRange", 15, 14, 2, 48, "Дальность разлёта");
    public static final ForgeConfigSpec.IntValue SHRAPNEL_STAY = integer("shrapnelStayChance", 15, 30, 0, 100, "Шанс остаться в земле, %");
    public static final ForgeConfigSpec.BooleanValue SHRAPNEL_DROP = bool("shrapnelPickup", 15, true, "Оставлять подбираемые осколки");
    public static final ForgeConfigSpec.DoubleValue SHRAPNEL_DAMAGE = decimal("shrapnelDamage", 15, 3.0, 0.0, 20.0, "Урон осколка");

    static { next("HumanitarianNPC"); }
    public static final ForgeConfigSpec.BooleanValue NPC_SHELTER = bool("aidSeekShelter", 9, true, "Прятаться во время тревоги");
    public static final ForgeConfigSpec.BooleanValue NPC_HUNTED = bool("maraudersAttackAid", 10, true, "Мародёры нападают на работников");

    static { next("WorldCleanup"); }
    public static final ForgeConfigSpec.BooleanValue CLEANUP = bool("cleanupEnabled", 16, true, "Автоматическая очистка");
    public static final ForgeConfigSpec.IntValue CLEANUP_INTERVAL = integer("cleanupInterval", 16, 30, 5, 600, "Интервал в секундах");
    public static final ForgeConfigSpec.IntValue SHARD_LIFETIME = integer("shardLifetime", 16, 180, 10, 3600, "Срок жизни осколка, с");
    public static final ForgeConfigSpec.IntValue MAX_SHARDS = integer("maxShards", 16, 200, 0, 2000, "Предел осколков в мире");
    public static final ForgeConfigSpec.IntValue MAX_TEMPORARY = integer("maxTemporary", 16, 100, 10, 500, "Предел временных объектов");
    static { B.pop(); }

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

    private static void section(String name) { B.push(name); }

    private static void next(String name) { B.pop().push(name); }

    private static ForgeConfigSpec.BooleanValue bool(String k, int page, boolean def, String comment) {
        B.comment(comment);
        return bool(k, page, def);
    }

    private static ForgeConfigSpec.IntValue integer(String k, int page, int def, int min, int max, String comment) {
        B.comment(comment);
        return integer(k, page, def, min, max);
    }

    private static ForgeConfigSpec.DoubleValue decimal(String k, int page, double def, double min, double max, String comment) {
        B.comment(comment);
        return decimal(k, page, def, min, max);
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
