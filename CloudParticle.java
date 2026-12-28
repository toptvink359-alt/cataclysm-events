package dev.cataclysm.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.particles.SimpleParticleType;

public class CloudParticle extends TextureSheetParticle {
    enum Kind { SMOKE, FLASH, GAS, REPAIR }

    private final Kind kind;
    private final float startSize, startAlpha;

    private CloudParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz,
                          SpriteSet sprites, Kind kind) {
        super(level, x, y, z);
        this.kind = kind;
        xd = dx;
        yd = dy;
        zd = dz;
        hasPhysics = false;
        friction = 0.96f;
        float shade = 0.25f + random.nextFloat() * 0.35f;
        switch (kind) {
            case SMOKE -> {
                setColor(shade, shade, shade);
                lifetime = 50 + random.nextInt(60);
                quadSize = 0.7f + random.nextFloat() * 0.6f;
                alpha = 0.85f;
                yd += 0.01;
            }
            case FLASH -> {
                setColor(1f, 0.85f, 0.5f);
                lifetime = 7;
                quadSize = 7f;
                alpha = 1f;
            }
            case GAS -> {
                setColor(0.35f + random.nextFloat() * 0.2f, 0.85f, 0.2f);
                lifetime = 40 + random.nextInt(30);
                quadSize = 1.2f + random.nextFloat();
                alpha = 0.4f;
            }
            case REPAIR -> {
                setColor(0.4f, 1f, 0.9f);
                lifetime = 25 + random.nextInt(15);
                quadSize = 0.12f;
                alpha = 1f;
                yd += 0.04;
            }
        }
        startSize = quadSize;
        startAlpha = alpha;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float t = Math.min(1f, (float) age / lifetime);
        alpha = startAlpha * (1 - t * t);
        if (kind != Kind.REPAIR) quadSize = startSize * (1 + t * (kind == Kind.FLASH ? 0.5f : 1.5f));
    }

    @Override
    protected int getLightColor(float partial) {
        return kind == Kind.FLASH || kind == Kind.REPAIR ? 0xF000F0 : super.getLightColor(partial);
    }

    @Override
    public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }

    static ParticleProvider<SimpleParticleType> provider(SpriteSet sprites, Kind kind) {
        return (type, level, x, y, z, dx, dy, dz) -> new CloudParticle(level, x, y, z, dx, dy, dz, sprites, kind);
    }
}
