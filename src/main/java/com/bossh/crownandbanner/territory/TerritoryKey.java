package com.bossh.crownandbanner.territory;

import com.bossh.crownandbanner.Config;

public final class TerritoryKey {
    private TerritoryKey() {
    }

    public static long fromChunk(int chunkX, int chunkZ) {
        int shift = regionShift();
        return pack(chunkX >> shift, chunkZ >> shift);
    }

    public static long pack(int regionX, int regionZ) {
        return ((long) regionX << 32) | ((long) regionZ & 0xFFFFFFFFL);
    }

    public static int regionX(long key) {
        return (int) (key >> 32);
    }

    public static int regionZ(long key) {
        return (int) key;
    }

    public static int minChunkX(long key) {
        return regionX(key) << regionShift();
    }

    public static int minChunkZ(long key) {
        return regionZ(key) << regionShift();
    }

    public static int regionSize() {
        return 1 << regionShift();
    }

    public static int regionShift() {
        return Config.REGION_SHIFT.getAsInt();
    }
}
