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
    public static final ForgeConfigSpec.BooleanValue CLOUDS = bool("cloudEnabled", 17, true, "Радиация после ядерного удара");
    public static final ForgeConfigSpec.IntValue CLOUD_SECONDS = integer("cloudSeconds", 17, 90, 5, 1800, "Сколько секунд держится радиация");
    public static final ForgeConfigSpec.IntValue CLOUD_FADE = integer("cloudFadeSeconds", 17, 45, 1, 600, "За сколько секунд в конце радиация спадает");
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

    static { next("Factions"); }
    public static final ForgeConfigSpec.BooleanValue FACTIONS = bool("factionsEnabled", 18, true, "Фракции");
    public static final ForgeConfigSpec.BooleanValue FACTION_SWITCH = bool("factionSwitchAllowed", 18, true, "Разрешить менять фракцию");
    public static final ForgeConfigSpec.IntValue FACTION_COOLDOWN = integer("factionCooldownMinutes", 18, 10, 0, 10080, "Пауза перед сменой, минут");

    static { next("MarauderTrade"); }
    public static final ForgeConfigSpec.IntValue TRADE_REFRESH = integer("tradeRefreshMinutes", 19, 20, 1, 1440, "Обновление ассортимента, минут");
    public static final ForgeConfigSpec.IntValue TRADE_FOOD_COUNT = integer("tradeFoodCount", 19, 4, 1, 64, "Еды за одну покупку");
    public static final ForgeConfigSpec.IntValue RARE_CHANCE = integer("tradeChainChance", 19, 50, 0, 100, "Шанс каждой части кольчуги, %");
    public static final ForgeConfigSpec.IntValue DIAMOND_CHANCE = integer("tradeDiamondChance", 19, 10, 0, 100, "Шанс алмазной брони, %");
    public static final ForgeConfigSpec.IntValue PRICE_BREAD = integer("priceBread", 19, 2, 1, 2000, "Цена: Хлеб");
    public static final ForgeConfigSpec.IntValue PRICE_MEAT = integer("priceMeat", 19, 4, 1, 2000, "Цена: Стейк");
    public static final ForgeConfigSpec.IntValue PRICE_CARROT = integer("priceCarrot", 19, 6, 1, 2000, "Цена: Золотая морковь");
    public static final ForgeConfigSpec.IntValue PRICE_WATER = integer("priceWater", 19, 3, 1, 2000, "Цена: Чистая вода");
    public static final ForgeConfigSpec.IntValue PRICE_DIRTY_WATER = integer("priceDirtyWater", 19, 1, 1, 2000, "Цена: Сырая вода");
    public static final ForgeConfigSpec.IntValue PRICE_STONE_SWORD = integer("priceStoneSword", 19, 5, 1, 2000, "Цена: Каменный меч");
    public static final ForgeConfigSpec.IntValue PRICE_IRON_SWORD = integer("priceIronSword", 19, 16, 1, 2000, "Цена: Железный меч");
    public static final ForgeConfigSpec.IntValue PRICE_CHAIN = integer("priceChainArmor", 19, 20, 1, 2000, "Цена: Часть кольчуги");
    public static final ForgeConfigSpec.IntValue PRICE_DIAMOND = integer("priceDiamondArmor", 19, 96, 1, 2000, "Цена: Часть алмазной брони");
    public static final ForgeConfigSpec.ConfigValue<String> MARAUDER_EXTRA = text("marauderExtraGoods", 19, "");

    static { next("VolunteerTruck"); }
    public static final ForgeConfigSpec.BooleanValue TRUCK = bool("truckEnabled", 20, true, "Волонтёрский фургон");
    public static final ForgeConfigSpec.IntValue TRUCK_INTERVAL = integer("truckIntervalMinutes", 20, 30, 1, 1440, "Интервал, минут");
    public static final ForgeConfigSpec.IntValue TRUCK_CHANCE = integer("truckChance", 20, 70, 0, 100, "Вероятность появления, %");
    public static final ForgeConfigSpec.IntValue TRUCK_MINUTES = integer("truckLifetimeMinutes", 20, 10, 1, 120, "Время доступности, минут");
    public static final ForgeConfigSpec.IntValue TRUCK_ERROR = integer("truckCoordError", 20, 80, 15, 500, "Погрешность координат, блоков");
    public static final ForgeConfigSpec.IntValue TRUCK_FOOD = integer("truckFood", 20, 24, 0, 256, "Хлеба");
    public static final ForgeConfigSpec.IntValue TRUCK_WATER = integer("truckWater", 20, 16, 0, 128, "Бутылок воды");
    public static final ForgeConfigSpec.IntValue TRUCK_BOWS = integer("truckBows", 20, 2, 0, 8, "Луков");
    public static final ForgeConfigSpec.IntValue TRUCK_ARROWS = integer("truckArrows", 20, 48, 0, 320, "Стрел");

    static { next("ConstructionWorkers"); }
    public static final ForgeConfigSpec.BooleanValue BUILDERS = bool("buildersEnabled", 21, true, "Строители при восстановлении");
    public static final ForgeConfigSpec.IntValue BUILDER_COUNT = integer("builderCount", 21, 4, 1, 12, "Строителей в бригаде");
    public static final ForgeConfigSpec.IntValue BUILDER_RADIUS = integer("builderRadius", 21, 8, 2, 24, "Радиус появления");
    public static final ForgeConfigSpec.IntValue BUILDER_MAX_WORK = integer("builderMaxWorkMinutes", 21, 30, 1, 240, "Предел времени работ, минут");
    public static final ForgeConfigSpec.IntValue BUILDER_LINGER = integer("builderLingerSeconds", 21, 300, 0, 3600, "Сколько остаются после работ, секунд");

    static { next("ConstructionTrade"); }
    public static final ForgeConfigSpec.IntValue PRICE_OBSIDIAN = integer("priceObsidian", 22, 48, 1, 2000, "Цена: Обсидиан");
    public static final ForgeConfigSpec.IntValue PRICE_BRICKS = integer("priceBricks", 22, 8, 1, 2000, "Цена: Кирпичи x16");
    public static final ForgeConfigSpec.IntValue PRICE_STONE = integer("priceStoneBlocks", 22, 8, 1, 2000, "Цена: Камень x32");
    public static final ForgeConfigSpec.IntValue PRICE_OTHER_BLOCKS = integer("priceOtherBlocks", 22, 6, 1, 2000, "Цена: Прочие блоки");
    public static final ForgeConfigSpec.ConfigValue<String> BUILDER_EXTRA = text("builderExtraGoods", 22, "");

    static { next("WaterSystem"); }
    public static final ForgeConfigSpec.BooleanValue BOILING = bool("boilingEnabled", 23, true, "Сырая вода и кипячение");
    public static final ForgeConfigSpec.IntValue BOIL_SECONDS = integer("boilSeconds", 23, 30, 1, 600, "Время кипячения, секунд");
    public static final ForgeConfigSpec.BooleanValue BOIL_SOUL = bool("boilOnSoulCampfire", 23, true, "Кипятить на костре душ");
    public static final ForgeConfigSpec.IntValue DIRTY_SICK_CHANCE = integer("dirtyWaterSickChance", 23, 40, 0, 100, "Шанс отравиться сырой водой, %");

    static { next("NewsSystem"); }
    public static final ForgeConfigSpec.BooleanValue NEWS = bool("newsEnabled", 24, true, "Панель Вести");
    public static final ForgeConfigSpec.IntValue NEWS_SECONDS = integer("newsSeconds", 24, 12, 3, 120, "Время показа, секунд");
    public static final ForgeConfigSpec.IntValue NEWS_MAX = integer("newsMax", 24, 4, 1, 8, "Сообщений одновременно");
    public static final ForgeConfigSpec.IntValue NEWS_MARGIN = integer("newsMargin", 24, 8, 0, 200, "Отступ от правого края");
    public static final ForgeConfigSpec.IntValue NEWS_HEIGHT = integer("newsHeightPercent", 24, 32, 5, 75, "Верх панели, % высоты экрана");
    public static final ForgeConfigSpec.BooleanValue NEWS_ANIMATION = bool("newsAnimation", 24, true, "Плавное появление");
    public static final ForgeConfigSpec.BooleanValue NEWS_STATS = bool("newsStatistics", 24, true, "Сообщать о пострадавших");

    static { next("DroneEffects"); }
    public static final ForgeConfigSpec.IntValue DRONE_MISS = integer("droneMissChance", 13, 35, 0, 100, "Шанс промаха, %");
    public static final ForgeConfigSpec.IntValue DRONE_SHARDS = integer("droneShrapnelCount", 13, 10, 0, 100, "Осколков от дрона");
    public static final ForgeConfigSpec.BooleanValue BLEED_ON = bool("droneBleedEnabled", 25, true, "Кровотечение");
    public static final ForgeConfigSpec.IntValue BLEED_RADIUS = integer("droneBleedRadius", 25, 4, 1, 32, "Кровотечение: радиус");
    public static final ForgeConfigSpec.IntValue BLEED_CHANCE = integer("droneBleedChance", 25, 50, 0, 100, "Кровотечение: вероятность, %");
    public static final ForgeConfigSpec.IntValue BLEED_SECONDS = integer("droneBleedSeconds", 25, 8, 1, 60, "Кровотечение: секунд");
    public static final ForgeConfigSpec.BooleanValue SLOW_ON = bool("droneSlowEnabled", 25, true, "Замедление");
    public static final ForgeConfigSpec.IntValue SLOW_RADIUS = integer("droneSlowRadius", 25, 6, 1, 32, "Замедление: радиус");
    public static final ForgeConfigSpec.IntValue SLOW_CHANCE = integer("droneSlowChance", 25, 70, 0, 100, "Замедление: вероятность, %");
    public static final ForgeConfigSpec.IntValue SLOW_SECONDS = integer("droneSlowSeconds", 25, 6, 1, 60, "Замедление: секунд");
    public static final ForgeConfigSpec.BooleanValue DSTUN_ON = bool("droneStunEnabled", 25, true, "Оглушение");
    public static final ForgeConfigSpec.IntValue DSTUN_RADIUS = integer("droneStunRadius", 25, 5, 1, 32, "Оглушение: радиус");
    public static final ForgeConfigSpec.IntValue DSTUN_CHANCE = integer("droneStunChance", 25, 30, 0, 100, "Оглушение: вероятность, %");
    public static final ForgeConfigSpec.IntValue DSTUN_SECONDS = integer("droneStunSeconds", 25, 3, 1, 60, "Оглушение: секунд");

    static { next("GeneralAttackSettings"); }

    /** [0] общие коэффициенты, [1] ядерный удар, [2] артиллерия, [3] бомбардировки. */
    static final ForgeConfigSpec.DoubleValue[][] TUNING = new ForgeConfigSpec.DoubleValue[4][5];
    static {
        String[] groups = {"common", "nuclear", "artillery", "bombing"};
        String[] names = {"Intensity", "Shrapnel", "Effects", "Sound", "Destruction"};
        for (int g = 0; g < 4; g++) {
            for (int i = 0; i < 5; i++) {
                B.comment("Коэффициент: " + groups[g] + " " + names[i]);
                TUNING[g][i] = decimal(groups[g] + names[i], g == 0 ? 26 : 27, 1.0, 0.1, 3.0);
            }
        }
    }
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
