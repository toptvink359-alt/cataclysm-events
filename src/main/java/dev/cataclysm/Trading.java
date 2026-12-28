package dev.cataclysm;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.List;

/**
 * Общая торговля за осколки для мародёров и строителей.
 * Ассортимент вычисляется из зерна мира и номера периода, поэтому одинаков для всех,
 * переживает перезапуск и не требует сохранения. Клиент присылает только номер строки.
 */
public final class Trading {
    public record Offer(ItemStack stack, int price) {}

    private static long epoch(ServerPlayer p) {
        return p.server.overworld().getGameTime() / (CataclysmConfig.TRADE_REFRESH.get() * 1200L);
    }

    private static boolean allowed(ServerPlayer p, Entity trader) {
        if (p.isSpectator() || !p.isAlive() || trader == null || !trader.isAlive()
                || trader.level() != p.level() || p.distanceToSqr(trader) > 64) return false;
        if (trader instanceof Marauder) return Factions.of(p) == Factions.Side.MARAUDERS;
        return trader instanceof Builder b && b.onDuty();
    }

    private static List<Offer> stock(ServerPlayer p, Entity trader, long epoch) {
        boolean marauder = trader instanceof Marauder;
        RandomSource r = RandomSource.create(p.server.overworld().getSeed() ^ (epoch * 341873128712L) ^ (marauder ? 7919 : 104729));
        List<Offer> list = new ArrayList<>();
        if (marauder) marauderStock(list, r);
        else builderStock(list);
        extra(list, marauder ? CataclysmConfig.MARAUDER_EXTRA.get() : CataclysmConfig.BUILDER_EXTRA.get());
        return list;
    }

    private static void marauderStock(List<Offer> list, RandomSource r) {
        int food = CataclysmConfig.TRADE_FOOD_COUNT.get();
        add(list, Items.BREAD, food, CataclysmConfig.PRICE_BREAD.get());
        add(list, Items.COOKED_BEEF, food, CataclysmConfig.PRICE_MEAT.get());
        add(list, Items.GOLDEN_CARROT, food, CataclysmConfig.PRICE_CARROT.get());
        add(list, CataclysmMod.WATER.get(), 1, CataclysmConfig.PRICE_WATER.get());
        add(list, CataclysmMod.DIRTY_WATER.get(), 1, CataclysmConfig.PRICE_DIRTY_WATER.get());
        add(list, Items.STONE_SWORD, 1, CataclysmConfig.PRICE_STONE_SWORD.get());
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        if (r.nextBoolean()) sword.enchant(Enchantments.SHARPNESS, 1 + r.nextInt(2));
        if (r.nextInt(3) == 0) sword.enchant(Enchantments.UNBREAKING, 1 + r.nextInt(2));
        list.add(new Offer(sword, CataclysmConfig.PRICE_IRON_SWORD.get()));

        Item[] chain = {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS};
        for (Item item : chain) {
            if (r.nextInt(100) >= CataclysmConfig.RARE_CHANCE.get()) continue;
            list.add(new Offer(armor(item, r), CataclysmConfig.PRICE_CHAIN.get()));
        }
        if (r.nextInt(100) < CataclysmConfig.DIAMOND_CHANCE.get()) {
            Item[] diamond = {Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS};
            list.add(new Offer(armor(diamond[r.nextInt(4)], r), CataclysmConfig.PRICE_DIAMOND.get()));
        }
    }

    private static ItemStack armor(Item item, RandomSource r) {
        ItemStack stack = new ItemStack(item);
        if (r.nextInt(3) == 0) stack.enchant(r.nextBoolean() ? Enchantments.ALL_DAMAGE_PROTECTION
                : Enchantments.BLAST_PROTECTION, 1 + r.nextInt(2));
        return stack;
    }

    private static void builderStock(List<Offer> list) {
        add(list, Items.OBSIDIAN, 1, CataclysmConfig.PRICE_OBSIDIAN.get());
        add(list, Items.BRICKS, 16, CataclysmConfig.PRICE_BRICKS.get());
        add(list, Items.STONE, 32, CataclysmConfig.PRICE_STONE.get());
        add(list, Items.STONE_BRICKS, 32, CataclysmConfig.PRICE_STONE.get());
        int other = CataclysmConfig.PRICE_OTHER_BLOCKS.get();
        add(list, Items.OAK_PLANKS, 32, other);
        add(list, Items.GLASS, 16, other);
        add(list, Items.COBBLESTONE, 64, other);
    }

    private static void add(List<Offer> list, Item item, int count, int price) {
        ItemStack stack = new ItemStack(item);
        stack.setCount(Math.max(1, Math.min(count, stack.getMaxStackSize())));
        list.add(new Offer(stack, price));
    }

    /** Свои товары из конфига: "minecraft:oak_log*16=5;minecraft:ladder*8=2". */
    private static void extra(List<Offer> list, String text) {
        for (String entry : text.split(";")) {
            String[] priced = entry.trim().split("=");
            if (priced.length != 2) continue;
            String[] counted = priced[0].split("\\*");
            ResourceLocation id = ResourceLocation.tryParse(counted[0].trim());
            if (id == null) continue;
            try {
                int count = counted.length > 1 ? Integer.parseInt(counted[1].trim()) : 1;
                int price = Integer.parseInt(priced[1].trim());
                if (price < 1) continue;
                BuiltInRegistries.ITEM.getOptional(id).ifPresent(item -> {
                    if (item != Items.AIR && list.size() < 48) add(list, item, count, price);
                });
            } catch (NumberFormatException ignored) {
                // ошибочная строка пропускается
            }
        }
    }

    private static int balance(ServerPlayer p) {
        return p.getInventory().countItem(CataclysmMod.SHRAPNEL.get());
    }

    static void open(ServerPlayer p, Entity trader) {
        if (!allowed(p, trader)) return;
        long epoch = epoch(p);
        Network.trade(p, new Network.OpenTrade(trader.getId(), epoch, trader instanceof Marauder, balance(p),
                stock(p, trader, epoch)));
    }

    /** Все проверки на сервере: торговец, расстояние, фракция, период, оплата. */
    static void buy(ServerPlayer p, int traderId, long epoch, int index) {
        Entity trader = p.serverLevel().getEntity(traderId);
        if (!allowed(p, trader)) return;
        List<Offer> offers = stock(p, trader, epoch(p));
        if (epoch != epoch(p) || index < 0 || index >= offers.size()) {
            open(p, trader);
            return;
        }
        Offer offer = offers.get(index);
        if (balance(p) < offer.price()) {
            p.displayClientMessage(Component.translatable("cataclysm.trade.poor"), true);
            return;
        }
        int left = offer.price();
        var inventory = p.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && left > 0; i++) {
            ItemStack s = inventory.getItem(i);
            if (!s.is(CataclysmMod.SHRAPNEL.get())) continue;
            int take = Math.min(left, s.getCount());
            s.shrink(take);
            left -= take;
        }
        ItemStack goods = offer.stack().copy();
        if (!inventory.add(goods)) p.drop(goods, false);
        p.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1f);
        p.containerMenu.broadcastChanges();
        open(p, trader);
    }

    private Trading() {}
}
