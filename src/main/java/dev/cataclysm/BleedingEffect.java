package dev.cataclysm;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/** Кровотечение: урон раз в две секунды, не добивает. */
public class BleedingEffect extends MobEffect {
    public BleedingEffect() { super(MobEffectCategory.HARMFUL, 0x9A1010); }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) { return duration % 40 == 0; }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.getHealth() > 2f) entity.hurt(entity.damageSources().magic(), 1f);
    }
}
