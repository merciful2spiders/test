package com.bossh.crownandbanner.territory;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.CrownandBanner;
import com.bossh.crownandbanner.faction.FactionManager;
import com.bossh.crownandbanner.settlement.SettlementCaptureService;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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

public final class TerritoryManager extends SavedData {
    private static final Codec<TerritoryEntry> ENTRY_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("key").forGetter(TerritoryEntry::key),
            TerritoryRegion.CODEC.fieldOf("region").forGetter(TerritoryEntry::region)
    ).apply(instance, TerritoryEntry::new));

    public static final Codec<TerritoryManager> CODEC = ENTRY_CODEC.listOf()
            .optionalFieldOf("regions", List.of())
            .xmap(TerritoryManager::new, TerritoryManager::asEntryList)
            .codec();

    public static final SavedDataType<TerritoryManager> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrownandBanner.MODID, "territories"),
            TerritoryManager::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<Long, TerritoryRegion> regions = new HashMap<>();

    public TerritoryManager() {
    }

    private TerritoryManager(List<TerritoryEntry> entries) {
        for (TerritoryEntry entry : entries) {
            regions.put(entry.key(), entry.region());
        }
    }

    public static TerritoryManager get(MinecraftServer server) {
        return get(server.overworld());
    }

    public static TerritoryManager get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    public TerritoryRegion getOrCreateByChunk(int chunkX, int chunkZ) {
        long key = TerritoryKey.fromChunk(chunkX, chunkZ);
        TerritoryRegion region = regions.computeIfAbsent(key, ignored -> new TerritoryRegion());
        setDirty();
        return region;
    }

    public TerritoryRegion getByChunk(int chunkX, int chunkZ) {
        return regions.get(TerritoryKey.fromChunk(chunkX, chunkZ));
    }

    public TerritoryRegion getByKey(long key) {
        return regions.get(key);
    }

    public void claimChunk(MinecraftServer server, int chunkX, int chunkZ, String factionId) {
        long key = TerritoryKey.fromChunk(chunkX, chunkZ);
        TerritoryRegion existing = regions.get(key);
        String previousOwner = existing == null ? null : existing.ownerFactionId();

        getOrCreateByChunk(chunkX, chunkZ).claim(factionId);
        setDirty();

        FactionManager factions = FactionManager.get(server);
        factions.registerIfMissing(factionId, factionId, 0xFFFFFFFF);
        if (previousOwner != null && !previousOwner.isBlank() && !previousOwner.equals(factionId)) {
            factions.onTerritoryTransferred(previousOwner, factionId);
        } else if (previousOwner == null || previousOwner.isBlank()) {
            factions.onTerritoryClaimed(factionId);
        }

        CabLog.territory(CrownandBanner.LOGGER, "Claimed region {} for {}", key, factionId);
    }

    public void releaseChunk(MinecraftServer server, int chunkX, int chunkZ) {
        long key = TerritoryKey.fromChunk(chunkX, chunkZ);
        TerritoryRegion existing = regions.remove(key);
        setDirty();

        if (existing != null && existing.ownerFactionId() != null && !existing.ownerFactionId().isBlank()) {
            FactionManager.get(server).onTerritoryReleased(existing.ownerFactionId());
            CabLog.territory(CrownandBanner.LOGGER, "Released region {} from {}", key, existing.ownerFactionId());
        }
    }

    public void contestChunk(MinecraftServer server, int chunkX, int chunkZ, String factionId) {
        getOrCreateByChunk(chunkX, chunkZ).contest(factionId);
        setDirty();
        FactionManager.get(server).registerIfMissing(factionId, factionId, 0xFFFFFFFF);
        CabLog.territory(CrownandBanner.LOGGER, "Region at chunk {},{} contested by {}", chunkX, chunkZ, factionId);
    }

    public boolean advanceCapture(MinecraftServer server, int chunkX, int chunkZ, int amount) {
        TerritoryRegion region = getOrCreateByChunk(chunkX, chunkZ);
        String previousOwner = region.ownerFactionId();
        boolean captured = region.advanceCapture(amount);
        setDirty();

        if (captured) {
            FactionManager.get(server).onTerritoryTransferred(previousOwner, region.ownerFactionId());
            SettlementCaptureService.onRegionCaptured(server, region, previousOwner, region.ownerFactionId());
            CabLog.territory(CrownandBanner.LOGGER, "Region at chunk {},{} captured by {}", chunkX, chunkZ, region.ownerFactionId());
        }
        return captured;
    }

    public Collection<Map.Entry<Long, TerritoryRegion>> entries() {
        return Map.copyOf(regions).entrySet();
    }

    private List<TerritoryEntry> asEntryList() {
        return regions.entrySet().stream()
                .map(entry -> new TerritoryEntry(entry.getKey(), entry.getValue()))
                .toList();
    }

    private record TerritoryEntry(long key, TerritoryRegion region) {
    }
}
