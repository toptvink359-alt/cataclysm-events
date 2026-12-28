package dev.cataclysm;

/** Двухуровневые настройки: общий коэффициент умножается на коэффициент группы. Дроны настраиваются отдельно. */
public final class AttackTuning {
    public enum Tune { INTENSITY, SHARDS, EFFECTS, SOUND, DESTRUCTION }

    public static double of(BombType type, Tune tune) {
        int group = switch (type) {
            case NUCLEAR -> 1;
            case ARTILLERY -> 2;
            case CLUSTER, HEAVY, PHOSPHORUS -> 3;
            case DRONE -> 0;
        };
        if (group == 0) return 1;
        int i = tune.ordinal();
        return CataclysmConfig.TUNING[0][i].get() * CataclysmConfig.TUNING[group][i].get();
    }

    private AttackTuning() {}
}
