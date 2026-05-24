package com.bossh.crownandbanner.simulation;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.CrownandBanner;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class ConflictManager extends SavedData {
    public static final Codec<ConflictManager> CODEC = Conflict.CODEC.listOf()
            .optionalFieldOf("conflicts", List.of())
            .xmap(ConflictManager::new, manager -> List.copyOf(manager.conflicts.values()))
            .codec();

    public static final SavedDataType<ConflictManager> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrownandBanner.MODID, "conflicts"),
            ConflictManager::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<Long, Conflict> conflicts = new LinkedHashMap<>();

    public ConflictManager() {
    }

    private ConflictManager(List<Conflict> conflicts) {
        for (Conflict conflict : conflicts) {
            this.conflicts.put(conflict.regionKey(), conflict);
        }
    }

    public static ConflictManager get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public Optional<Conflict> get(long regionKey) {
        return Optional.ofNullable(conflicts.get(regionKey));
    }

    public Collection<Conflict> all() {
        return conflicts.values();
    }

    public void startConflict(long regionKey, String attackerId, String defenderId) {
        conflicts.put(regionKey, new Conflict(regionKey, attackerId, defenderId));
        setDirty();
        CabLog.battle(CrownandBanner.LOGGER, "Conflict started at {} between {} and {}", regionKey, attackerId, defenderId);
    }

    public void endConflict(long regionKey) {
        if (conflicts.remove(regionKey) != null) {
            setDirty();
            CabLog.battle(CrownandBanner.LOGGER, "Conflict ended at {}", regionKey);
        }
    }

    public List<Conflict> snapshot() {
        return new ArrayList<>(conflicts.values());
    }
}
