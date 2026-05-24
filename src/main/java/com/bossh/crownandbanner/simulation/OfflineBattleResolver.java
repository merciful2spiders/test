package com.bossh.crownandbanner.simulation;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.Config;
import com.bossh.crownandbanner.CrownandBanner;
import com.bossh.crownandbanner.faction.Faction;
import com.bossh.crownandbanner.faction.FactionManager;
import com.bossh.crownandbanner.territory.TerritoryKey;
import com.bossh.crownandbanner.territory.TerritoryManager;
import com.bossh.crownandbanner.territory.TerritoryRegion;
import net.minecraft.server.MinecraftServer;

import java.util.concurrent.ThreadLocalRandom;

public final class OfflineBattleResolver {
    private OfflineBattleResolver() {
    }

    public static void resolveConflict(MinecraftServer server, Conflict conflict) {
        TerritoryManager territories = TerritoryManager.get(server);
        TerritoryRegion region = territories.getByKey(conflict.regionKey());
        if (region == null || !region.isContested()) {
            ConflictManager.get(server).endConflict(conflict.regionKey());
            return;
        }

        FactionManager factions = FactionManager.get(server);
        int attackerPower = factions.get(conflict.attackerId()).map(Faction::power).orElse(50);
        int defenderPower = factions.get(conflict.defenderId()).map(Faction::power).orElse(50);

        int terrainBonus = region.settlementId() == null ? 0 : 20;
        int attackerScore = attackerPower + ThreadLocalRandom.current().nextInt(0, 25);
        int defenderScore = defenderPower + terrainBonus + ThreadLocalRandom.current().nextInt(0, 25);

        int chunkX = TerritoryKey.minChunkX(conflict.regionKey());
        int chunkZ = TerritoryKey.minChunkZ(conflict.regionKey());
        int step = Config.CAPTURE_STEP.getAsInt();

        if (attackerScore >= defenderScore) {
            boolean captured = territories.advanceCapture(server, chunkX, chunkZ, step);
            if (captured) {
                ConflictManager.get(server).endConflict(conflict.regionKey());
                CabLog.battle(CrownandBanner.LOGGER, "Offline battle captured region {} for {}", conflict.regionKey(), conflict.attackerId());
            }
        } else {
            CabLog.battle(CrownandBanner.LOGGER, "Offline battle held region {} for {}", conflict.regionKey(), conflict.defenderId());
        }
    }
}
