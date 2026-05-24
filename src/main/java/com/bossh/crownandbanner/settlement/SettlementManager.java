package com.bossh.crownandbanner.settlement;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.Config;
import com.bossh.crownandbanner.CrownandBanner;
import com.bossh.crownandbanner.territory.TerritoryKey;
import com.bossh.crownandbanner.territory.TerritoryManager;
import com.bossh.crownandbanner.territory.TerritoryRegion;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class SettlementManager extends SavedData {
    public static final Codec<SettlementManager> CODEC = Settlement.CODEC.listOf()
            .optionalFieldOf("settlements", List.of())
            .xmap(SettlementManager::new, manager -> List.copyOf(manager.settlements.values()))
            .codec();

    public static final SavedDataType<SettlementManager> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrownandBanner.MODID, "settlements"),
            SettlementManager::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<String, Settlement> settlements = new HashMap<>();

    public SettlementManager() {
    }

    private SettlementManager(List<Settlement> settlements) {
        for (Settlement settlement : settlements) {
            this.settlements.put(settlement.id(), settlement);
        }
    }

    public static SettlementManager get(MinecraftServer server) {
        return get(server.overworld());
    }

    public static SettlementManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public Optional<Settlement> get(String id) {
        return Optional.ofNullable(settlements.get(id));
    }

    public Collection<Settlement> all() {
        return settlements.values();
    }

    public Settlement createIfAbsent(String id, String factionId, SettlementTier tier, BlockPos center) {
        Settlement existing = settlements.get(id);
        if (existing != null) {
            return existing;
        }
        Settlement settlement = new Settlement(id, factionId, tier, center);
        settlements.put(id, settlement);
        setDirty();
        CabLog.settlement(CrownandBanner.LOGGER, "Registered settlement {} for {}", id, factionId);
        return settlement;
    }

    public void claimTerritoryAround(MinecraftServer server, Settlement settlement) {
        ServerLevel level = server.overworld();
        TerritoryManager territories = TerritoryManager.get(level);
        int centerRegionX = TerritoryKey.regionX(TerritoryKey.fromChunk(centerChunkX(settlement.center()), centerChunkZ(settlement.center())));
        int centerRegionZ = TerritoryKey.regionZ(TerritoryKey.fromChunk(centerChunkX(settlement.center()), centerChunkZ(settlement.center())));
        int radius = Config.SETTLEMENT_CLAIM_RADIUS.getAsInt();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int chunkX = (centerRegionX + dx) << TerritoryKey.regionShift();
                int chunkZ = (centerRegionZ + dz) << TerritoryKey.regionShift();
                territories.claimChunk(server, chunkX, chunkZ, settlement.factionId());
                TerritoryRegion region = territories.getByChunk(chunkX, chunkZ);
                if (region != null) {
                    region.setSettlementId(settlement.id());
                }
            }
        }

        setDirty();
        territories.setDirty();
        CabLog.settlement(CrownandBanner.LOGGER, "Settlement {} claimed surrounding territory.", settlement.id());
    }

    private static int centerChunkX(BlockPos center) {
        return center.getX() >> 4;
    }

    private static int centerChunkZ(BlockPos center) {
        return center.getZ() >> 4;
    }
}
