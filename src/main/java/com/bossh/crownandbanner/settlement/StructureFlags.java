package com.bossh.crownandbanner.settlement;

public final class StructureFlags {
    public static final int DAMAGED_BELL = 1;
    public static final int DAMAGED_FARMLAND = 2;
    public static final int CONTROL_BANNER = 4;
    public static final int PATROL_ACTIVE = 8;

    private StructureFlags() {
    }

    public static boolean has(int flags, int flag) {
        return (flags & flag) != 0;
    }

    public static int set(int flags, int flag) {
        return flags | flag;
    }
}
