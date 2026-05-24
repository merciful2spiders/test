package com.bossh.crownandbanner.settlement;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.CrownandBanner;
import com.bossh.crownandbanner.territory.TerritoryRegion;
import net.minecraft.server.MinecraftServer;

public final class SettlementCaptureService {
    private SettlementCaptureService() {
    }

    public static void onRegionCaptured(MinecraftServer server, TerritoryRegion region, String previousOwner, String newOwner) {
        if (region.settlementId() == null || region.settlementId().isBlank()) {
            return;
        }

        SettlementManager manager = SettlementManager.get(server);
        manager.get(region.settlementId()).ifPresent(settlement -> {
            if (newOwner.equals(settlement.factionId())) {
                liberateSettlement(manager, settlement);
                return;
            }

            if (previousOwner != null && previousOwner.equals(settlement.factionId()) && !newOwner.equals(previousOwner)) {
                occupySettlement(server, manager, settlement, newOwner);
            }
        });
    }

    private static void occupySettlement(MinecraftServer server, SettlementManager manager, Settlement settlement, String occupyingFactionId) {
        settlement.setOccupyingFactionId(occupyingFactionId);
        settlement.setPopulation(Math.max(2, (int) (settlement.population() * 0.55)));
        settlement.setMorale(Math.max(5, (int) (settlement.morale() * 0.4)));
        settlement.setSecurity(Math.max(5, settlement.security() / 2));
        settlement.setDamage(Math.min(100, settlement.damage() + 35));
        settlement.setFood(Math.max(10, settlement.food() / 2));
        settlement.setTier(SettlementTier.OUTPOST);
        settlement.setStructureFlags(StructureFlags.set(
                StructureFlags.set(settlement.structureFlags(), StructureFlags.DAMAGED_BELL),
                StructureFlags.DAMAGED_FARMLAND
        ));

        manager.setDirty();
        OccupationController.applyOccupationVisuals(server, settlement, occupyingFactionId);
        OccupationController.spawnPatrol(server, settlement);
        CabLog.settlement(CrownandBanner.LOGGER, "Settlement {} occupied by {}", settlement.id(), occupyingFactionId);
    }

    private static void liberateSettlement(SettlementManager manager, Settlement settlement) {
        if (settlement.occupyingFactionId() == null) {
            return;
        }
        settlement.setOccupyingFactionId(null);
        settlement.setMorale(Math.min(100, settlement.morale() + 20));
        settlement.setSecurity(Math.min(100, settlement.security() + 15));
        settlement.setStructureFlags(settlement.structureFlags() & ~StructureFlags.CONTROL_BANNER);
        manager.setDirty();
        CabLog.settlement(CrownandBanner.LOGGER, "Settlement {} liberated.", settlement.id());
    }
}
