package com.bossh.crownandbanner.settlement;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.CrownandBanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

import java.util.Optional;

public final class SettlementSeeder {
    private static final ResourceKey<Structure> VILLAGE = ResourceKey.create(
            Registries.STRUCTURE,
            Identifier.withDefaultNamespace("village")
    );
    private static final ResourceKey<Structure> PILLAGER_OUTPOST = ResourceKey.create(
            Registries.STRUCTURE,
            Identifier.withDefaultNamespace("pillager_outpost")
    );

    private SettlementSeeder() {
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getLevel().isClientSide()) {
            return;
        }

        ChunkPos chunkPos = event.getChunk().getPos();
        BlockPos samplePos = chunkPos.getMiddleBlockPosition(64);
        scanStructure(level, samplePos, VILLAGE, "villagers", SettlementTier.VILLAGE, "village");
        scanStructure(level, samplePos, PILLAGER_OUTPOST, "pillagers", SettlementTier.OUTPOST, "outpost");
    }

    private static void scanStructure(
            ServerLevel level,
            BlockPos samplePos,
            ResourceKey<Structure> structureKey,
            String factionId,
            SettlementTier tier,
            String prefix
    ) {
        Optional<Structure> structure = level.registryAccess()
                .lookupOrThrow(Registries.STRUCTURE)
                .getOptional(structureKey);
        if (structure.isEmpty()) {
            return;
        }

        StructureStart start = level.structureManager().getStructureAt(samplePos, structure.get());
        if (!start.isValid()) {
            return;
        }

        BlockPos center = start.getBoundingBox().getCenter();
        String settlementId = prefix + "_" + center.getX() + "_" + center.getZ();
        SettlementManager settlements = SettlementManager.get(level);
        if (settlements.get(settlementId).isPresent()) {
            return;
        }

        Settlement settlement = settlements.createIfAbsent(settlementId, factionId, tier, center);
        settlements.claimTerritoryAround(level.getServer(), settlement);
        settlements.setDirty();
        CabLog.settlement(CrownandBanner.LOGGER, "Seeded {} at {}", settlementId, center);
    }
}
