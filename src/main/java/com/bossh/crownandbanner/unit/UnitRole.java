package com.bossh.crownandbanner.unit;

public enum UnitRole {
    MILITIA(10),
    SPEARMAN(12),
    ARCHER(11),
    HEAVY_INFANTRY(16),
    SUPPORT(8),
    SHIELD_INFANTRY(14);

    private final int basePower;

    UnitRole(int basePower) {
        this.basePower = basePower;
    }

    public int basePower() {
        return basePower;
    }
}
