package com.bossh.crownandbanner.settlement;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.CrownandBanner;
import com.bossh.crownandbanner.territory.TerritoryRegion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class OccupationController {
    private OccupationController() {
    }

    public static void applyOccupationVisuals(MinecraftServer server, Settlement settlement, String occupyingFactionId) {
        ServerLevel level = server.overworld();
        BlockPos bannerPos = findBannerPos(level, settlement.center());
        if (bannerPos == null) {
            return;
        }

        BlockState banner = switch (occupyingFactionId) {
            case "pillagers" -> Blocks.GRAY_BANNER.defaultBlockState();
            case "player" -> Blocks.BLUE_BANNER.defaultBlockState();
            default -> Blocks.WHITE_BANNER.defaultBlockState();
        };

        level.setBlockAndUpdate(bannerPos, banner);
        settlement.setStructureFlags(StructureFlags.set(settlement.structureFlags(), StructureFlags.CONTROL_BANNER));
        SettlementManager.get(server).setDirty();
        CabLog.settlement(CrownandBanner.LOGGER, "Placed occupation banner for {} at {}", settlement.id(), bannerPos);
    }

    public static void spawnPatrol(MinecraftServer server, Settlement settlement) {
        if (settlement.occupyingFactionId() == null || settlement.occupyingFactionId().isBlank()) {
            return;
        }
        if (!StructureFlags.has(settlement.structureFlags(), StructureFlags.PATROL_ACTIVE)) {
            PatrolSpawner.spawnPatrol(server, settlement);
            settlement.setStructureFlags(StructureFlags.set(settlement.structureFlags(), StructureFlags.PATROL_ACTIVE));
            SettlementManager.get(server).setDirty();
        }
    }

    private static BlockPos findBannerPos(ServerLevel level, BlockPos center) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos ground = level.getHeightmapPos(
                        net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        center.offset(dx, 0, dz)
                );
                BlockPos place = ground.above();
                if (level.getBlockState(place).isAir() && level.getBlockState(ground).isSolidRender()) {
                    return place;
                }
            }
        }
        return center.above();
    }
}
