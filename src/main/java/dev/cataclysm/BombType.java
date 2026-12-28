package dev.cataclysm;

import net.minecraft.ChatFormatting;

import java.util.Locale;

public enum BombType {
    ARTILLERY(6f, 0xB0B0B0, ChatFormatting.RED),
    CLUSTER(5f, 0xE0A020, ChatFormatting.GOLD),
    NUCLEAR(10f, 0xFFB040, ChatFormatting.YELLOW),
    HEAVY(12f, 0x802020, ChatFormatting.DARK_RED),
    PHOSPHORUS(3f, 0xF4F4D8, ChatFormatting.WHITE),
    DRONE(3f, 0x808878, ChatFormatting.GRAY);

    public final float power;
    public final int color;
    public final ChatFormatting format;

    BombType(float power, int color, ChatFormatting format) {
        this.power = power;
        this.color = color;
        this.format = format;
    }

    public String id() { return name().toLowerCase(Locale.ROOT); }

    public boolean enabled() {
        return switch (this) {
            case ARTILLERY -> CataclysmConfig.ENABLE_ARTILLERY.get();
            case CLUSTER -> CataclysmConfig.ENABLE_CLUSTER.get();
            case NUCLEAR -> CataclysmConfig.ENABLE_GAS.get();
            case HEAVY -> CataclysmConfig.ENABLE_HEAVY.get();
            case PHOSPHORUS -> CataclysmConfig.ENABLE_PHOSPHORUS.get();
            case DRONE -> CataclysmConfig.ENABLE_DRONE.get();
        };
    }

    public int weight() {
        return switch (this) {
            case ARTILLERY -> CataclysmConfig.WEIGHT_ARTILLERY.get();
            case CLUSTER -> CataclysmConfig.WEIGHT_CLUSTER.get();
            case NUCLEAR -> CataclysmConfig.WEIGHT_GAS.get();
            case HEAVY -> CataclysmConfig.WEIGHT_HEAVY.get();
            case PHOSPHORUS -> CataclysmConfig.WEIGHT_PHOSPHORUS.get();
            case DRONE -> CataclysmConfig.WEIGHT_DRONE.get();
        };
    }

    public static BombType byOrdinal(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
