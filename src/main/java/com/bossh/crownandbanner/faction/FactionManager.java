package com.bossh.crownandbanner.faction;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.CrownandBanner;
import com.bossh.crownandbanner.territory.TerritoryManager;
import com.bossh.crownandbanner.territory.TerritoryRegion;
import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class FactionManager extends SavedData {
    public static final Codec<FactionManager> CODEC = Faction.CODEC.listOf()
            .optionalFieldOf("factions", List.of())
            .xmap(FactionManager::new, manager -> List.copyOf(manager.factions.values()))
            .codec();

    public static final SavedDataType<FactionManager> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrownandBanner.MODID, "factions"),
            FactionManager::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<String, Faction> factions = new LinkedHashMap<>();

    public FactionManager() {
    }

    private FactionManager(List<Faction> factions) {
        for (Faction faction : factions) {
            this.factions.put(faction.id(), faction);
        }
    }

    public static FactionManager get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public void ensureStarterFactions() {
        registerIfMissing("villagers", "Villagers", 0xFF55AA55, 120);
        registerIfMissing("pillagers", "Pillagers", 0xFF555555, 140);
        registerIfMissing("player", "Player", 0xFF4A90E2, 100);
        DiplomacyState.applyStarterRelations(this);
        setDirty();
    }

    public Faction registerIfMissing(String id, String displayName, int color) {
        return registerIfMissing(id, displayName, color, 100);
    }

    public Faction registerIfMissing(String id, String displayName, int color, int power) {
        String normalizedId = normalizeId(id);
        Faction faction = factions.computeIfAbsent(normalizedId, ignored -> new Faction(normalizedId, displayName, color));
        faction.setPower(power);
        setDirty();
        return faction;
    }

    public Optional<Faction> get(String id) {
        return Optional.ofNullable(factions.get(normalizeId(id)));
    }

    public Faction require(String id) {
        return get(id).orElseThrow(() -> new IllegalStateException("Unknown faction: " + id));
    }

    public Collection<Faction> all() {
        return factions.values();
    }

    public boolean areHostile(String factionA, String factionB) {
        String a = normalizeId(factionA);
        String b = normalizeId(factionB);
        if (a.isEmpty() || b.isEmpty() || a.equals(b)) {
            return false;
        }
        return get(a).map(f -> f.isHostileTo(b)).orElse(false)
                || get(b).map(f -> f.isHostileTo(a)).orElse(false);
    }

    public void setHostile(String factionId, String targetId, boolean hostile) {
        get(factionId).ifPresent(faction -> {
            faction.setHostile(targetId, hostile);
            setDirty();
            CabLog.faction(CrownandBanner.LOGGER, "Set {} hostile to {}: {}", faction.id(), normalizeId(targetId), hostile);
        });
    }

    public void onTerritoryClaimed(String factionId) {
        get(factionId).ifPresent(faction -> {
            faction.adjustTerritoryCount(1);
            setDirty();
        });
    }

    public void onTerritoryReleased(String factionId) {
        get(factionId).ifPresent(faction -> {
            faction.adjustTerritoryCount(-1);
            setDirty();
        });
    }

    public void onTerritoryTransferred(String oldOwnerId, String newOwnerId) {
        if (oldOwnerId != null && !oldOwnerId.isBlank()) {
            onTerritoryReleased(oldOwnerId);
        }
        if (newOwnerId != null && !newOwnerId.isBlank()) {
            onTerritoryClaimed(newOwnerId);
        }
    }

    public void recountTerritories(MinecraftServer server) {
        for (Faction faction : factions.values()) {
            faction.setTerritoryCount(0);
        }

        TerritoryManager territories = TerritoryManager.get(server);
        for (Map.Entry<Long, TerritoryRegion> entry : territories.entries()) {
            String owner = entry.getValue().ownerFactionId();
            if (owner != null && !owner.isBlank()) {
                get(owner).ifPresent(faction -> faction.adjustTerritoryCount(1));
            }
        }

        setDirty();
        CabLog.faction(CrownandBanner.LOGGER, "Recounted faction territory totals.");
    }

    public static String normalizeId(String id) {
        if (id == null || id.isBlank()) {
            return "";
        }
        return id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
    }
}
