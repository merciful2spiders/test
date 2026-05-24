package com.bossh.crownandbanner.unit;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.CrownandBanner;
import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public final class UnitManager extends SavedData {
    public static final Codec<UnitManager> CODEC = RecruitableUnitData.CODEC.listOf()
            .optionalFieldOf("units", List.of())
            .xmap(UnitManager::new, manager -> List.copyOf(manager.units.values()))
            .codec();

    public static final SavedDataType<UnitManager> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrownandBanner.MODID, "units"),
            UnitManager::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<UUID, RecruitableUnitData> units = new HashMap<>();
    private final Map<UUID, UUID> entityToUnit = new HashMap<>();

    public UnitManager() {
    }

    private UnitManager(List<RecruitableUnitData> units) {
        for (RecruitableUnitData unit : units) {
            this.units.put(unit.id(), unit);
            if (!unit.dead()) {
                this.entityToUnit.put(unit.entityId(), unit.id());
            }
        }
    }

    public static UnitManager get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public RecruitableUnitData register(RecruitableUnitData unit) {
        units.put(unit.id(), unit);
        entityToUnit.put(unit.entityId(), unit.id());
        setDirty();
        CabLog.squad(CrownandBanner.LOGGER, "Registered unit {} for player {}", unit.displayName(), unit.ownerPlayerId());
        return unit;
    }

    public Optional<RecruitableUnitData> get(UUID unitId) {
        return Optional.ofNullable(units.get(unitId));
    }

    public Optional<RecruitableUnitData> getByEntity(UUID entityId) {
        UUID unitId = entityToUnit.get(entityId);
        return unitId == null ? Optional.empty() : get(unitId);
    }

    public Collection<RecruitableUnitData> byOwner(String playerId) {
        List<RecruitableUnitData> owned = new ArrayList<>();
        for (RecruitableUnitData unit : units.values()) {
            if (!unit.dead() && unit.ownerPlayerId().equals(playerId)) {
                owned.add(unit);
            }
        }
        return owned;
    }

    public Collection<RecruitableUnitData> allActive() {
        return units.values().stream().filter(unit -> !unit.dead()).toList();
    }

    public void markDirtyPublic() {
        setDirty();
    }

    public void markDead(UUID entityId) {
        getByEntity(entityId).ifPresent(unit -> {
            unit.markDead();
            entityToUnit.remove(entityId);
            setDirty();
            CabLog.squad(CrownandBanner.LOGGER, "Unit {} permanently killed.", unit.displayName());
        });
    }
}
