package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.PathfinderMob;

/** Общее сохранение дома и варианта внешности. */
public final class NpcBase {
    static void save(PathfinderMob mob, int variant, CompoundTag tag) {
        tag.putInt("Variant", variant);
        if (mob.hasRestriction()) tag.putLong("Home", mob.getRestrictCenter().asLong());
    }

    static void loadHome(PathfinderMob mob, CompoundTag tag) {
        if (tag.contains("Home")) mob.restrictTo(BlockPos.of(tag.getLong("Home")), 32);
    }

    private NpcBase() {}
}
