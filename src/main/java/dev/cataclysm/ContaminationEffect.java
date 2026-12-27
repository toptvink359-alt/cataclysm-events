package dev.cataclysm;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

public class ContaminationEffect extends MobEffect {
    public ContaminationEffect() { super(MobEffectCategory.HARMFUL, 0x70D040); }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) { return duration % 30 == 0; }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.getHealth() > 2f) entity.hurt(entity.damageSources().magic(), 1f);
    }
}
