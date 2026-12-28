package dev.cataclysm;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Оглушение: медленное движение и медленные удары. */
public class StunEffect extends MobEffect {
    public StunEffect() {
        super(MobEffectCategory.HARMFUL, 0xC0C0C0);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, "7b1c2a10-5d0e-4a57-9a2b-1f6f3c9d8e01", -0.6,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, "7b1c2a10-5d0e-4a57-9a2b-1f6f3c9d8e02", -0.5,
                AttributeModifier.Operation.MULTIPLY_TOTAL);
    }
}
