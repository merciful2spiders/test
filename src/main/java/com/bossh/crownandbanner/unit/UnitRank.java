package com.bossh.crownandbanner.unit;

public enum UnitRank {
    RECRUIT,
    SOLDIER,
    VETERAN,
    ELITE;

    public int powerBonus() {
        return ordinal() * 3;
    }
}
