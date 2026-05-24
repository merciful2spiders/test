package com.bossh.crownandbanner.simulation;

import net.minecraft.server.MinecraftServer;

public final class BattleResolver {
    private BattleResolver() {
    }

    public static void resolveConflict(MinecraftServer server, Conflict conflict) {
        if (PhysicalBattleResolver.isPlayerNearby(server, conflict.regionKey())) {
            PhysicalBattleResolver.resolveConflict(server, conflict);
        } else {
            OfflineBattleResolver.resolveConflict(server, conflict);
        }
    }
}
