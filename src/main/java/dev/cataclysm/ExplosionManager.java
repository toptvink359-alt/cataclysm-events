package dev.cataclysm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Взрывы с разрушением порциями: не больше заданного числа блоков за тик. */
public final class ExplosionManager {
    /** Датапак может добавить сюда любые блоки: data/cataclysm/tags/blocks/blast_proof.json */
    private static final TagKey<Block> BLAST_PROOF =
            TagKey.create(Registries.BLOCK, new ResourceLocation(CataclysmMod.ID, "blast_proof"));
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE; // без выпадения предметов

    static final class Job {
        final BlockPos center;
        final int radius;
        final float power;
        final boolean fire;
        final ArrayDeque<BlockPos> queue;
        final List<BlockPos> destroyed = new ArrayList<>();

        Job(BlockPos center, int radius, float power, boolean fire) {
            this.center = center;
            this.radius = radius;
            this.power = power;
            this.fire = fire;
            int reach = (int) Math.ceil(radius * 1.5);
            List<BlockPos> list = new ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-reach, -radius, -reach), center.offset(reach, reach, reach))) {
                if (p.distSqr(center) <= (double) reach * reach) list.add(p.immutable());
            }
            list.sort(Comparator.comparingDouble(p -> p.distSqr(center)));
            queue = new ArrayDeque<>(list);
        }
    }

    public static void explode(ServerLevel level, Vec3 at, BombType type, boolean sub) {
        CataclysmData d = CataclysmData.get(level);
        BlockPos center = BlockPos.containing(at);
        float power = sub ? 3f : type.power;
        int radius = (int) Math.round(Math.min(CataclysmConfig.MAX_RADIUS.get(),
                power * CataclysmConfig.SCALE.get() * AttackTuning.of(type, AttackTuning.Tune.DESTRUCTION)));
        radius = Math.max(2, radius);
        effects(level, at, type, sub, radius);
        int shards = type == BombType.DRONE ? CataclysmConfig.DRONE_SHARDS.get()
                : (int) Math.round(CataclysmConfig.SHRAPNEL_COUNT.get() * AttackTuning.of(type, AttackTuning.Tune.SHARDS));
        ShrapnelManager.burst(level, d, at, sub ? shards / 4 : shards, false);
        if (type == BombType.DRONE && CataclysmConfig.HURT.get()) droneEffects(level, d, at);
        if (type == BombType.ARTILLERY) artillery(level, d, at);
        if (CataclysmConfig.HURT.get()) hurt(level, d, at, type, sub);
        boolean fire = CataclysmConfig.FIRE.get() && (sub || type == BombType.HEAVY || type == BombType.PHOSPHORUS);
        if (CataclysmConfig.DESTROY.get()) d.blasts.add(new Job(center, radius, power, fire));
        if (type == BombType.PHOSPHORUS) phosphorus(level, d, at);
        if (type == BombType.NUCLEAR && CataclysmConfig.CLOUDS.get()) EnvironmentalEffectsManager.addFallout(level, d, center);
        if (fire && level.random.nextInt(3) != 0) EnvironmentalEffectsManager.ignite(level, d, center.above(), 3);
    }

    public static void tick(ServerLevel level, CataclysmData d) {
        if (level.getGameTime() % 4 == 0) {
            d.smokes.removeIf(s -> (s.life -= 4) <= 0);
            for (CataclysmData.Smoke s : d.smokes) {
                send(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, Vec3.atCenterOf(s.pos), 2, 0.3, 0.01);
            }
        }
        int budget = CataclysmConfig.BLOCKS_PER_TICK.get();
        int scans = budget * 8;
        Set<Block> excluded = d.blasts.isEmpty() ? Set.of() : excluded();
        while (budget > 0 && scans > 0 && !d.blasts.isEmpty()) {
            Job job = d.blasts.peek();
            BlockPos pos = job.queue.poll();
            if (pos == null) {
                d.blasts.poll();
                if (CataclysmConfig.FLOATING.get() > 0 && !job.destroyed.isEmpty()) d.scans.add(new FloatingBlocks.Scan(job));
                continue;
            }
            scans--;
            if (damage(level, d, job, pos, excluded)) budget--;
        }
    }

    static Set<Block> excluded() {
        Set<Block> set = new HashSet<>();
        for (String s : CataclysmConfig.EXCLUDED.get().split(",")) {
            ResourceLocation id = ResourceLocation.tryParse(s.trim());
            if (id != null) BuiltInRegistries.BLOCK.getOptional(id).ifPresent(set::add);
        }
        return set;
    }

    private static boolean damage(ServerLevel level, CataclysmData d, Job job, BlockPos pos, Set<Block> excluded) {
        if (!level.hasChunkAt(pos) || level.isOutsideBuildHeight(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.is(Blocks.WATER) || state.is(Blocks.LAVA)) return false;
        if (state.is(CataclysmMod.SCORCH_FIRE.get())) return false;
        if (excluded.contains(state.getBlock()) || state.is(BLAST_PROOF) || d.isProtected(pos)) return false;
        if (state.getDestroySpeed(level, pos) < 0) return false;
        if (state.hasBlockEntity() && CataclysmConfig.KEEP_CONTAINERS.get()) return false;

        var random = level.random;
        double dist = Math.sqrt(pos.distSqr(job.center));
        double ratio = dist / job.radius;
        boolean vegetation = state.is(BlockTags.LEAVES) || state.is(BlockTags.FLOWERS) || state.canBeReplaced();
        boolean glass = state.getSoundType() == net.minecraft.world.level.block.SoundType.GLASS;
        boolean below = pos.getY() < job.center.getY();
        // без кратеров землю ниже точки удара не трогаем
        if (below && !CataclysmConfig.CRATERS.get()) return false;
        // кратер - приплюснутая чаша
        double shaped = below ? Math.sqrt(dist * dist + Math.pow(job.center.getY() - pos.getY(), 2)) / job.radius : ratio;
        float resistance = state.getBlock().getExplosionResistance();
        double force = job.power * (1.15 - shaped) * (0.75 + random.nextDouble() * 0.5) * 1.6;

        BlockState result = null;
        if ((vegetation || glass) && ratio < 1.5) {
            result = state.getFluidState().createLegacyBlock();
        } else if (shaped < 1 && force > resistance * 0.6) {
            result = state.getFluidState().createLegacyBlock();
        } else if (ratio < 1.35 && random.nextInt(3) == 0) {
            if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT)) result = Blocks.COARSE_DIRT.defaultBlockState();
            else if (state.is(Blocks.STONE)) result = Blocks.COBBLESTONE.defaultBlockState();
            else if (state.is(Blocks.STONE_BRICKS)) result = Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            else if (state.is(Blocks.SAND) && random.nextBoolean()) result = Blocks.GRAVEL.defaultBlockState();
        }
        if (result == null || result == state) return false;

        level.setBlock(pos, result, FLAGS);
        if (result.isAir()) job.destroyed.add(pos);
        d.eventDestroyed++;
        BlockState original = state;
        for (CataclysmData.Gas g : d.gas) { // запоминаем чистую землю, а не загрязнённую
            BlockState clean = g.polluted.remove(pos);
            if (clean != null) original = clean;
        }
        d.record(pos, original, result, level.getGameTime());
        if (random.nextInt(60) == 0) {
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, state),
                    pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.3);
        }
        if (job.fire && result.isAir() && random.nextInt(25) == 0) {
            EnvironmentalEffectsManager.ignite(level, d, pos, 2);
        }
        return true;
    }

    /** Белая вспышка, искры, огонь и слепота тем, кто видит разрыв. Стена защищает. */
    private static void phosphorus(ServerLevel level, CataclysmData d, Vec3 at) {
        Vec3 burst = at.add(0, 2, 0);
        send(level, ParticleTypes.FIREWORK, burst, 250, 0.5, 0.45);
        send(level, ParticleTypes.END_ROD, burst, 120, 2.0, 0.2);
        send(level, ParticleTypes.CLOUD, burst, 80, 3.0, 0.05);
        for (int i = 0; i < 16; i++) {
            int x = (int) Math.floor(at.x) + level.random.nextInt(13) - 6;
            int z = (int) Math.floor(at.z) + level.random.nextInt(13) - 6;
            BlockPos pos = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z), z);
            EnvironmentalEffectsManager.ignite(level, d, pos, 2);
        }
        if (!CataclysmConfig.HURT.get()) return;
        double radius = CataclysmConfig.BLIND_RADIUS.get();
        int ticks = CataclysmConfig.BLIND_SECONDS.get() * 20;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius))) {
            if (e.position().distanceTo(at) > radius || d.isProtected(e.blockPosition())) continue;
            var sight = level.clip(new net.minecraft.world.level.ClipContext(burst, e.getEyePosition(),
                    net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, e));
            if (sight.getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, ticks));
            d.casualty(e);
            if (e instanceof ServerPlayer p) Network.shake(p, 0.2f, true);
        }
    }

    /** Оглушение рядом с разрывом и долгий дым, если снаряд попал в постройку. */
    private static void artillery(ServerLevel level, CataclysmData d, Vec3 at) {
        BlockPos hit = BlockPos.containing(at);
        for (BlockPos p : BlockPos.betweenClosed(hit.offset(-2, -1, -2), hit.offset(2, 2, 2))) {
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.PLANKS) || s.is(BlockTags.DOORS) || s.is(BlockTags.STAIRS) || s.is(BlockTags.SLABS)
                    || s.is(BlockTags.WOOL) || s.is(BlockTags.STONE_BRICKS) || s.is(Blocks.BRICKS) || s.is(Blocks.GLASS)) {
                if (d.smokes.size() < CataclysmConfig.MAX_TEMPORARY.get()) {
                    CataclysmData.Smoke smoke = new CataclysmData.Smoke(hit.above());
                    smoke.life = (int) (smoke.life * AttackTuning.of(BombType.ARTILLERY, AttackTuning.Tune.EFFECTS));
                    d.smokes.add(smoke);
                }
                break;
            }
        }
        double radius = CataclysmConfig.STUN_RADIUS.get();
        if (radius <= 0 || !CataclysmConfig.HURT.get()) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius))) {
            if (e.position().distanceTo(at) > radius || d.isProtected(e.blockPosition())) continue;
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(CataclysmMod.STUN.get(),
                    CataclysmConfig.STUN_SECONDS.get() * 20));
            d.casualty(e);
            if (e instanceof ServerPlayer p) Network.shake(p, 0.8f, false);
        }
    }

    private static final ResourceKey<DamageType> BOMB_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(CataclysmMod.ID, "bombardment"));

    /**
     * Урон без брони: вплотную - directDamage, рядом - от nearDamage до edgeDamage (10 блоков),
     * дальше плавно до нуля. Броню и защиту от взрывов учитывает сама игра.
     */
    private static void hurt(ServerLevel level, CataclysmData d, Vec3 at, BombType type, boolean sub) {
        double size = sub || type == BombType.PHOSPHORUS || type == BombType.DRONE ? 0.5
                : type == BombType.HEAVY ? 1.6 : type == BombType.NUCLEAR ? 1.4 : 1;
        double edge = 10 * size, reach = edge + CataclysmConfig.DAMAGE_FALLOFF.get() * size;
        var source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(BOMB_DAMAGE), at);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(reach))) {
            double dist = e.getBoundingBox().getCenter().distanceTo(at);
            if (dist > reach || d.isProtected(e.blockPosition())) continue;
            double damage;
            if (dist <= 3 * size) damage = CataclysmConfig.DIRECT_DAMAGE.get();
            else if (dist <= edge) {
                double t = (dist - 3 * size) / (edge - 3 * size);
                damage = CataclysmConfig.NEAR_DAMAGE.get() * (1 - t) + CataclysmConfig.EDGE_DAMAGE.get() * t;
            } else damage = CataclysmConfig.EDGE_DAMAGE.get() * (1 - (dist - edge) / (reach - edge));
            // стена между разрывом и целью гасит три четверти урона (кроме ядерного и мощного)
            if (type != BombType.NUCLEAR && type != BombType.HEAVY && level.clip(new net.minecraft.world.level.ClipContext(
                    at.add(0, 0.6, 0), e.getEyePosition(), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, e)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) {
                damage *= 0.25;
            }
            e.invulnerableTime = 0;
            if (e.hurt(source, (float) damage)) d.casualty(e);
            double f = 1 - dist / reach;
            Vec3 push = e.position().subtract(at).add(0, 0.6, 0).normalize().scale(f * 1.6);
            e.push(push.x, push.y, push.z);
            e.hurtMarked = true;
        }
    }

    private static void effects(ServerLevel level, Vec3 at, BombType type, boolean sub, int radius) {
        boolean heavy = type == BombType.HEAVY || type == BombType.NUCLEAR;
        double amount = AttackTuning.of(type, AttackTuning.Tune.EFFECTS);
        send(level, CataclysmMod.FLASH.get(), at.add(0, 1, 0), heavy ? 6 : 1, heavy ? 2 : 0.1, 0);
        send(level, ParticleTypes.EXPLOSION_EMITTER, at, heavy ? 4 : 1, radius * 0.3, 0);
        send(level, CataclysmMod.SMOKE.get(), at.add(0, 1, 0), (int) (radius * (sub ? 4 : 10) * amount), radius * 0.4, 0.08);
        send(level, ParticleTypes.LAVA, at, sub ? 5 : radius * 3, radius * 0.3, 0.1);
        if (heavy) { // кольцо ударной волны и грибовидный столб
            for (int i = 0; i < 72; i++) {
                double a = Math.PI * 2 * i / 72;
                send(level, ParticleTypes.CLOUD, at.add(Math.cos(a) * radius, 0.5, Math.sin(a) * radius), 2, 0.3, 0.05);
            }
            for (int h = 2; h < 24; h += 2) {
                send(level, CataclysmMod.SMOKE.get(), at.add(0, h, 0), (int) ((h > 18 ? 60 : 12) * amount), h > 18 ? 5 : 1, 0.02);
            }
        }
        float volume = (float) ((heavy ? 14 : sub ? 4 : 8) * CataclysmConfig.VOLUME.get()
                * AttackTuning.of(type, AttackTuning.Tune.SOUND));
        level.playSound(null, at.x, at.y, at.z, (heavy ? CataclysmMod.HEAVY_BLAST : CataclysmMod.BLAST).get(),
                SoundSource.WEATHER, volume, (sub ? 1.3f : 0.9f) + level.random.nextFloat() * 0.2f);
        if (!sub) {
            for (ServerPlayer p : level.players()) {
                double dist = p.position().distanceTo(at);
                double reach = heavy ? 120 : 48;
                if (dist < reach) Network.shake(p, (float) ((heavy ? 1.0 : 0.45) * (1 - dist / reach)), heavy && dist < 80);
            }
        }
    }

    /** Кровотечение, замедление и оглушение от взрыва дрона. Повторный эффект только обновляет срок. */
    private static void droneEffects(ServerLevel level, CataclysmData d, Vec3 at) {
        drone(level, d, at, net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, CataclysmConfig.SLOW_ON.get(),
                CataclysmConfig.SLOW_RADIUS.get(), CataclysmConfig.SLOW_CHANCE.get(), CataclysmConfig.SLOW_SECONDS.get());
        drone(level, d, at, CataclysmMod.BLEEDING.get(), CataclysmConfig.BLEED_ON.get(),
                CataclysmConfig.BLEED_RADIUS.get(), CataclysmConfig.BLEED_CHANCE.get(), CataclysmConfig.BLEED_SECONDS.get());
        drone(level, d, at, CataclysmMod.STUN.get(), CataclysmConfig.DSTUN_ON.get(),
                CataclysmConfig.DSTUN_RADIUS.get(), CataclysmConfig.DSTUN_CHANCE.get(), CataclysmConfig.DSTUN_SECONDS.get());
    }

    private static void drone(ServerLevel level, CataclysmData d, Vec3 at, net.minecraft.world.effect.MobEffect effect,
                              boolean on, int radius, int chance, int seconds) {
        if (!on) return;
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius))) {
            if (e.position().distanceTo(at) > radius || d.isProtected(e.blockPosition())
                    || level.random.nextInt(100) >= chance) continue;
            if (e instanceof ServerPlayer p && (p.isCreative() || p.isSpectator())) continue;
            e.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect, seconds * 20));
            d.casualty(e);
        }
    }

    static void send(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        int amount = Math.max(1, (int) (count * CataclysmConfig.PARTICLES.get()));
        for (ServerPlayer p : level.players()) {
            level.sendParticles(p, particle, true, at.x, at.y, at.z, amount, spread, spread * 0.6, spread, speed);
        }
    }

    private ExplosionManager() {}
}
