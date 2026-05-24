package com.bossh.crownandbanner.simulation;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.Config;
import com.bossh.crownandbanner.CrownandBanner;
import com.bossh.crownandbanner.faction.Faction;
import com.bossh.crownandbanner.faction.FactionManager;
import com.bossh.crownandbanner.squad.Squad;
import com.bossh.crownandbanner.squad.SquadController;
import com.bossh.crownandbanner.squad.SquadManager;
import com.bossh.crownandbanner.territory.TerritoryKey;
import com.bossh.crownandbanner.territory.TerritoryManager;
import com.bossh.crownandbanner.territory.TerritoryRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.bossh.crownandbanner.util.CabEntities;
import net.minecraft.world.entity.monster.illager.Pillager;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class PhysicalBattleResolver {
    private PhysicalBattleResolver() {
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
        int playerSquadBonus = calculatePlayerSquadBonus(server, conflict);
        int defenderSquadBonus = 0;
        int attackerSquadBonus = 0;

        if ("player".equals(conflict.defenderId()) || "villagers".equals(conflict.defenderId())) {
            defenderSquadBonus = playerSquadBonus;
        }
        if ("player".equals(conflict.attackerId())) {
            attackerSquadBonus = playerSquadBonus;
        }

        int attackerScore = attackerPower + attackerSquadBonus + ThreadLocalRandom.current().nextInt(0, 20);
        int defenderScore = defenderPower + terrainBonus + defenderSquadBonus + ThreadLocalRandom.current().nextInt(0, 20);

        if ("pillagers".equals(conflict.attackerId())) {
            spawnAttackerReinforcements(server, conflict.regionKey(), 2);
        }

        int chunkX = TerritoryKey.minChunkX(conflict.regionKey());
        int chunkZ = TerritoryKey.minChunkZ(conflict.regionKey());
        int step = Config.CAPTURE_STEP.getAsInt();

        if (attackerScore >= defenderScore) {
            boolean captured = territories.advanceCapture(server, chunkX, chunkZ, step);
            recordSquadBattles(server, conflict.regionKey());
            if (captured) {
                ConflictManager.get(server).endConflict(conflict.regionKey());
                CabLog.battle(CrownandBanner.LOGGER, "Physical battle captured region {} for {}", conflict.regionKey(), conflict.attackerId());
            }
        } else {
            CabLog.battle(CrownandBanner.LOGGER, "Physical battle held region {} (defender squads +{})", conflict.regionKey(), defenderSquadBonus);
        }
    }

    private static int calculatePlayerSquadBonus(MinecraftServer server, Conflict conflict) {
        List<Squad> squads = SquadManager.get(server).inRegion(conflict.regionKey(), server);
        int bonus = 0;
        for (Squad squad : squads) {
            bonus += SquadController.squadPower(server, squad);
        }
        return bonus;
    }

    private static void recordSquadBattles(MinecraftServer server, long regionKey) {
        for (Squad squad : SquadManager.get(server).inRegion(regionKey, server)) {
            for (var entityId : squad.allEntityIds()) {
                com.bossh.crownandbanner.unit.UnitManager.get(server).getByEntity(entityId)
                        .ifPresent(unit -> unit.recordBattleSurvived());
            }
        }
        com.bossh.crownandbanner.unit.UnitManager.get(server).markDirtyPublic();
    }

    private static void spawnAttackerReinforcements(MinecraftServer server, long regionKey, int count) {
        ServerLevel level = server.overworld();
        int centerX = (TerritoryKey.minChunkX(regionKey) + TerritoryKey.regionSize() / 2) << 4;
        int centerZ = (TerritoryKey.minChunkZ(regionKey) + TerritoryKey.regionSize() / 2) << 4;
        int existing = level.getEntitiesOfClass(Pillager.class, new net.minecraft.world.phys.AABB(
                centerX - 32, level.getMinY(), centerZ - 32,
                centerX + 32, level.getMaxY(), centerZ + 32
        )).size();
        if (existing >= Config.MAX_PHYSICAL_SQUAD_SIZE.getAsInt()) {
            return;
        }

        for (int i = 0; i < count; i++) {
            BlockPos spawnPos = level.getHeightmapPos(
                    net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    new BlockPos(centerX + ThreadLocalRandom.current().nextInt(-10, 11), 0, centerZ + ThreadLocalRandom.current().nextInt(-10, 11))
            ).above();
            CabEntities.spawnPillager(level, spawnPos);
        }
    }

    public static boolean isPlayerNearby(MinecraftServer server, long regionKey) {
        ServerLevel level = server.overworld();
        int centerX = (TerritoryKey.minChunkX(regionKey) + TerritoryKey.regionSize() / 2) << 4;
        int centerZ = (TerritoryKey.minChunkZ(regionKey) + TerritoryKey.regionSize() / 2) << 4;
        int radius = Config.SQUAD_SPAWN_RADIUS.getAsInt();
        double radiusSq = (double) radius * radius;

        for (ServerPlayer player : level.players()) {
            double dx = player.getX() - centerX;
            double dz = player.getZ() - centerZ;
            if (dx * dx + dz * dz <= radiusSq) {
                return true;
            }
        }
        return false;
    }
}
