package com.bossh.crownandbanner.settlement;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.Config;
import com.bossh.crownandbanner.CrownandBanner;
import com.bossh.crownandbanner.util.CabEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.concurrent.ThreadLocalRandom;

public final class PatrolSpawner {
    private PatrolSpawner() {
    }

    public static void spawnPatrol(MinecraftServer server, Settlement settlement) {
        if (!"pillagers".equals(settlement.occupyingFactionId())) {
            return;
        }

        ServerLevel level = server.overworld();
        BlockPos center = settlement.center();
        int count = Math.min(3, Math.max(1, settlement.population() / 8));

        for (int i = 0; i < count; i++) {
            int offsetX = ThreadLocalRandom.current().nextInt(-6, 7);
            int offsetZ = ThreadLocalRandom.current().nextInt(-6, 7);
            BlockPos spawnPos = level.getHeightmapPos(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    center.offset(offsetX, 0, offsetZ)
            ).above();
            CabEntities.spawnPillager(level, spawnPos);
        }

        CabLog.settlement(CrownandBanner.LOGGER, "Spawned patrol at occupied settlement {}", settlement.id());
    }

    public static void tickPatrols(MinecraftServer server) {
        SettlementManager settlements = SettlementManager.get(server);
        for (Settlement settlement : settlements.all()) {
            if (settlement.occupyingFactionId() == null || settlement.occupyingFactionId().isBlank()) {
                continue;
            }
            if (ThreadLocalRandom.current().nextInt(0, Config.STRATEGIC_TICK_SECONDS.getAsInt()) != 0) {
                continue;
            }
            settlement.setStructureFlags(settlement.structureFlags() & ~StructureFlags.PATROL_ACTIVE);
            OccupationController.spawnPatrol(server, settlement);
        }
    }
}
