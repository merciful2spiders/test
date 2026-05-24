package com.bossh.crownandbanner.settlement;

public enum SettlementTier {
    CAMP(0),
    OUTPOST(1),
    VILLAGE(2),
    FORTIFIED_TOWN(3),
    FORTRESS(4);

    private final int level;

    SettlementTier(int level) {
        this.level = level;
    }

    public int level() {
        return level;
    }

    public static SettlementTier fromName(String name) {
        if (name == null || name.isBlank()) {
            return CAMP;
        }
        try {
            return valueOf(name.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return CAMP;
        }
    }
}
