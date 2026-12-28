package dev.cataclysm;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Жажда и лучевая болезнь. Данные сохраняются вместе с игроком. Считается раз в секунду. */
public final class SurvivalManager {
    private static final String THIRST = "cataclysmThirst", DOSE = "cataclysmDose",
            SICK = "cataclysmSick", CALM = "cataclysmCalm";
    static final String AID = "cataclysmAid";

    public static float thirst(Player p) {
        CompoundTag t = p.getPersistentData();
        return t.contains(THIRST) ? t.getFloat(THIRST) : 20f;
    }

    static void drink(Player p, float amount) {
        p.getPersistentData().putFloat(THIRST, Math.min(20f, thirst(p) + amount));
    }

    static void expose(ServerPlayer p) {
        if (p.isCreative() || p.isSpectator()) return;
        CompoundTag t = p.getPersistentData();
        // вызывается каждые полсекунды, radRate задан в единицах за секунду
        t.putFloat(DOSE, Math.min(300f, t.getFloat(DOSE) + CataclysmConfig.RAD_RATE.get().floatValue() / 2));
        t.putInt(SICK, CataclysmConfig.RAD_SICK.get());
    }

    static void takeIodine(Player p) {
        CompoundTag t = p.getPersistentData();
        t.putFloat(DOSE, Math.max(0f, t.getFloat(DOSE) - CataclysmConfig.IODINE.get()));
        t.putInt(CALM, 45);
        p.removeEffect(CataclysmMod.CONTAMINATION.get());
        p.removeEffect(MobEffects.CONFUSION);
        p.removeEffect(MobEffects.WEAKNESS);
    }

    static int stage(float dose) {
        return dose >= 200 ? 3 : dose >= 120 ? 2 : dose >= 60 ? 1 : 0;
    }

    static void second(ServerPlayer p) {
        CompoundTag t = p.getPersistentData();
        boolean survival = !p.isCreative() && !p.isSpectator() && p.isAlive();

        float thirst = thirst(p);
        if (CataclysmConfig.THIRST.get() && survival) {
            double drain = 20.0 / (CataclysmConfig.THIRST_MINUTES.get() * 60);
            if (p.isSprinting()) drain *= 2.5;
            else if (p.isSwimming()) drain *= 2;
            if (p.level().dimension() == Level.NETHER) drain *= 2;
            thirst = (float) Math.max(0, thirst - drain);
            t.putFloat(THIRST, thirst);
            if (thirst <= 6) effect(p, MobEffects.DIG_SLOWDOWN, 0);
            if (thirst <= 3) {
                effect(p, MobEffects.MOVEMENT_SLOWDOWN, 1);
                effect(p, MobEffects.WEAKNESS, 0);
                p.setSprinting(false);
            }
            if (thirst <= 0 && p.getHealth() > 2f) p.hurt(p.damageSources().starve(), 1f);
        }

        float dose = t.getFloat(DOSE);
        int before = stage(Math.max(0, t.getFloat("cataclysmLast")));
        if (CataclysmConfig.RADIATION.get()) {
            int sick = t.getInt(SICK);
            if (sick > 0) t.putInt(SICK, sick - 1);
            else if (dose > 0) {
                dose = Math.max(0, dose - CataclysmConfig.RAD_RECOVERY.get().floatValue());
                t.putFloat(DOSE, dose);
            }
            int calm = t.getInt(CALM);
            if (calm > 0) t.putInt(CALM, calm - 1);
            int stage = stage(dose);
            double strength = CataclysmConfig.RAD_STRENGTH.get();
            if (survival && stage > 0 && calm == 0 && strength > 0) {
                int extra = strength >= 2 ? 1 : 0;
                effect(p, MobEffects.HUNGER, extra);
                if (stage >= 2) {
                    effect(p, MobEffects.WEAKNESS, extra);
                    effect(p, MobEffects.MOVEMENT_SLOWDOWN, extra);
                }
                if (stage >= 3) {
                    effect(p, MobEffects.CONFUSION, 0);
                    effect(p, CataclysmMod.CONTAMINATION.get(), extra);
                }
            }
            if (stage > before) p.displayClientMessage(Component.translatable("cataclysm.radiation.stage" + stage), true);
            t.putFloat("cataclysmLast", dose);
        }
        Network.status(p, CataclysmConfig.THIRST.get() ? thirst : -1, CataclysmConfig.RADIATION.get() ? stage(dose) : 0);
    }

    private static void effect(ServerPlayer p, MobEffect effect, int amplifier) {
        p.addEffect(new MobEffectInstance(effect, 120, amplifier, true, false, true));
    }

    /** При смерти жажда и доза сбрасываются, а время получения помощи сохраняется. */
    static void copy(Player from, Player to, boolean death) {
        CompoundTag old = from.getPersistentData(), now = to.getPersistentData();
        if (old.contains(AID)) now.putLong(AID, old.getLong(AID));
        if (death) return;
        for (String key : new String[]{THIRST, DOSE, SICK, CALM, "cataclysmLast"}) {
            if (old.contains(key)) now.put(key, old.get(key).copy());
        }
    }

    private SurvivalManager() {}
}
