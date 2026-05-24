package com.bossh.crownandbanner.simulation;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.Config;
import com.bossh.crownandbanner.CrownandBanner;
import com.bossh.crownandbanner.settlement.PatrolSpawner;
import com.bossh.crownandbanner.faction.Faction;
import com.bossh.crownandbanner.faction.FactionManager;
import com.bossh.crownandbanner.territory.TerritoryKey;
import com.bossh.crownandbanner.territory.TerritoryManager;
import com.bossh.crownandbanner.territory.TerritoryRegion;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class StrategicTickScheduler {
    private int conflictTickCounter;
    private int strategicTickCounter;

    public void serverTick(MinecraftServer server) {
        conflictTickCounter++;
        strategicTickCounter++;

        int conflictInterval = Config.CONFLICT_TICK_SECONDS.getAsInt() * 20;
        int strategicInterval = Config.STRATEGIC_TICK_SECONDS.getAsInt() * 20;

        if (conflictTickCounter >= conflictInterval) {
            conflictTickCounter = 0;
            tickConflicts(server);
        }

        if (strategicTickCounter >= strategicInterval) {
            strategicTickCounter = 0;
            tickStrategicPlanning(server);
            PatrolSpawner.tickPatrols(server);
        }
    }

    private void tickConflicts(MinecraftServer server) {
        ConflictManager conflicts = ConflictManager.get(server);
        for (Conflict conflict : conflicts.snapshot()) {
            BattleResolver.resolveConflict(server, conflict);
        }
    }

    private void tickStrategicPlanning(MinecraftServer server) {
        FactionManager factions = FactionManager.get(server);
        factions.ensureStarterFactions();

        Faction pillagers = factions.require("pillagers");
        TerritoryManager territories = TerritoryManager.get(server);
        List<Map.Entry<Long, TerritoryRegion>> pillagerRegions = new ArrayList<>();

        for (Map.Entry<Long, TerritoryRegion> entry : territories.entries()) {
            if ("pillagers".equals(entry.getValue().ownerFactionId())) {
                pillagerRegions.add(entry);
            }
        }

        for (Map.Entry<Long, TerritoryRegion> pillagerRegion : pillagerRegions) {
            long sourceKey = pillagerRegion.getKey();
            Map.Entry<Long, TerritoryRegion> target = findWeakestNeighbor(territories, sourceKey, "villagers");
            if (target == null) {
                continue;
            }

            long targetKey = target.getKey();
            TerritoryRegion targetRegion = target.getValue();
            if (targetRegion.isContested()) {
                continue;
            }

            int chunkX = TerritoryKey.minChunkX(targetKey);
            int chunkZ = TerritoryKey.minChunkZ(targetKey);
            territories.contestChunk(server, chunkX, chunkZ, pillagers.id());
            ConflictManager.get(server).startConflict(
                    targetKey,
                    pillagers.id(),
                    targetRegion.ownerFactionId() == null ? "" : targetRegion.ownerFactionId()
            );
            CabLog.simulation(CrownandBanner.LOGGER, "Pillagers marked region {} for attack.", targetKey);
            break;
        }
    }

    private static Map.Entry<Long, TerritoryRegion> findWeakestNeighbor(
            TerritoryManager territories,
            long sourceKey,
            String targetFactionId
    ) {
        int sourceX = TerritoryKey.regionX(sourceKey);
        int sourceZ = TerritoryKey.regionZ(sourceKey);
        List<Map.Entry<Long, TerritoryRegion>> candidates = new ArrayList<>();

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                long neighborKey = TerritoryKey.pack(sourceX + dx, sourceZ + dz);
                TerritoryRegion neighbor = territories.getByKey(neighborKey);
                if (neighbor != null && targetFactionId.equals(neighbor.ownerFactionId()) && !neighbor.isContested()) {
                    candidates.add(Map.entry(neighborKey, neighbor));
                }
            }
        }

        return candidates.stream()
                .min(Comparator.comparingInt(entry -> entry.getValue().captureProgress()))
                .orElse(null);
    }
}
