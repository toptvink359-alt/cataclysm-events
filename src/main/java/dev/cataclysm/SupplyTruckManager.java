package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.UUID;

/** Событие «приехал фургон»: расписание, лут, приблизительные координаты, окончание. */
public final class SupplyTruckManager extends SavedData {
    private UUID active;
    private long expires, next = -1;
    private int approxX, approxZ;

    private static SupplyTruckManager get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(SupplyTruckManager::load, SupplyTruckManager::new, "cataclysm_truck");
    }

    static boolean isActive(ServerLevel level, UUID id) {
        SupplyTruckManager m = get(level);
        return CataclysmConfig.TRUCK.get() && id.equals(m.active) && level.getGameTime() < m.expires;
    }

    public static void tick(ServerLevel level, CataclysmData d) {
        if (level.getGameTime() % 20 != 0) return;
        SupplyTruckManager m = get(level);
        long now = level.getGameTime(), interval = CataclysmConfig.TRUCK_INTERVAL.get() * 1200L;
        if (m.active != null) {
            if (now >= m.expires || !CataclysmConfig.TRUCK.get()) {
                var entity = level.getEntity(m.active);
                if (entity != null) entity.discard();
                m.active = null;
                m.setDirty();
                News.all(level, Component.translatable("cataclysm.news.truck_gone"));
            }
            return;
        }
        if (!CataclysmConfig.TRUCK.get() || level.players().isEmpty()) return;
        if (m.next < 0 || m.next - now > interval) {
            m.next = now + interval;
            m.setDirty();
        }
        if (now < m.next) return;
        m.next = now + interval;
        m.setDirty();
        if (level.random.nextInt(100) < CataclysmConfig.TRUCK_CHANCE.get()) spawn(level, d);
    }

    /** @return false, если фургон уже есть или не нашлось места */
    static boolean spawn(ServerLevel level, CataclysmData d) {
        SupplyTruckManager m = get(level);
        if (!CataclysmConfig.TRUCK.get() || m.active != null || level.players().isEmpty()) return false;
        RandomSource r = level.random;
        var type = CataclysmMod.SUPPLY_TRUCK.get();
        for (int attempt = 0; attempt < 40; attempt++) {
            ServerPlayer p = level.players().get(r.nextInt(level.players().size()));
            double angle = r.nextDouble() * Math.PI * 2, far = 40 + r.nextInt(72);
            int x = (int) Math.floor(p.getX() + Math.cos(angle) * far);
            int z = (int) Math.floor(p.getZ() + Math.sin(angle) * far);
            if (!level.isPositionEntityTicking(new BlockPos(x, p.getBlockY(), z))) continue;
            BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (d.isZone(pos) || !level.getFluidState(pos.below()).isEmpty()
                    || !level.noCollision(type.getAABB(x + 0.5, pos.getY(), z + 0.5))) continue;
            SupplyTruck truck = type.create(level);
            if (truck == null) return false;
            truck.moveTo(x + 0.5, pos.getY(), z + 0.5, r.nextFloat() * 360, 0);
            fill(truck, r);
            m.active = truck.getUUID();
            m.expires = level.getGameTime() + CataclysmConfig.TRUCK_MINUTES.get() * 1200L;
            // смещение считается один раз и всегда не меньше трети радиуса
            int error = CataclysmConfig.TRUCK_ERROR.get();
            double shift = r.nextDouble() * Math.PI * 2, len = error / 3.0 + r.nextDouble() * error * 2 / 3.0;
            m.approxX = (int) Math.round(x + Math.cos(shift) * len);
            m.approxZ = (int) Math.round(z + Math.sin(shift) * len);
            m.setDirty();
            level.addFreshEntity(truck);
            News.all(level, Component.translatable("cataclysm.news.truck"));
            level.getServer().getPlayerList().getPlayers().forEach(SupplyTruckManager::tell);
            return true;
        }
        return false;
    }

    /** Приблизительные координаты получают только волонтёры: остальным они не отправляются вообще. */
    static void tell(ServerPlayer p) {
        SupplyTruckManager m = get(p.serverLevel());
        if (m.active == null || Factions.of(p) != Factions.Side.VOLUNTEERS) return;
        News.to(p, Component.translatable("cataclysm.news.truck_coords", m.approxX, m.approxZ,
                CataclysmConfig.TRUCK_ERROR.get()));
    }

    private static void fill(SupplyTruck truck, RandomSource r) {
        put(truck, new ItemStack(Items.BREAD), CataclysmConfig.TRUCK_FOOD.get());
        put(truck, new ItemStack(CataclysmMod.WATER.get()), CataclysmConfig.TRUCK_WATER.get());
        for (int i = 0; i < CataclysmConfig.TRUCK_BOWS.get(); i++) put(truck, new ItemStack(Items.BOW), 1);
        int arrows = CataclysmConfig.TRUCK_ARROWS.get();
        // стрелы в игре не зачаровываются, поэтому часть из них с умеренными эффектами
        int tipped = arrows / 4;
        put(truck, new ItemStack(Items.ARROW), arrows - tipped);
        Potion[] effects = {Potions.SLOWNESS, Potions.WEAKNESS, Potions.POISON};
        if (tipped > 0) {
            put(truck, PotionUtils.setPotion(new ItemStack(Items.TIPPED_ARROW), effects[r.nextInt(effects.length)]), tipped);
        }
    }

    private static void put(SupplyTruck truck, ItemStack sample, int count) {
        for (int i = 0; i < truck.loot().getContainerSize() && count > 0; i++) {
            if (!truck.loot().getItem(i).isEmpty()) continue;
            ItemStack s = sample.copy();
            s.setCount(Math.min(count, s.getMaxStackSize()));
            count -= s.getCount();
            truck.loot().setItem(i, s);
        }
    }

    private static SupplyTruckManager load(CompoundTag tag) {
        SupplyTruckManager m = new SupplyTruckManager();
        if (tag.hasUUID("active")) m.active = tag.getUUID("active");
        m.expires = tag.getLong("expires");
        m.next = tag.getLong("next");
        m.approxX = tag.getInt("x");
        m.approxZ = tag.getInt("z");
        return m;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        if (active != null) tag.putUUID("active", active);
        tag.putLong("expires", expires);
        tag.putLong("next", next);
        tag.putInt("x", approxX);
        tag.putInt("z", approxZ);
        return tag;
    }
}
