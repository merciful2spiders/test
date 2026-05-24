package com.bossh.crownandbanner.squad;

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

public final class SquadManager extends SavedData {
    public static final Codec<SquadManager> CODEC = Squad.CODEC.listOf()
            .optionalFieldOf("squads", List.of())
            .xmap(SquadManager::new, manager -> List.copyOf(manager.squads.values()))
            .codec();

    public static final SavedDataType<SquadManager> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(CrownandBanner.MODID, "squads"),
            SquadManager::new,
            CODEC,
            DataFixTypes.SAVED_DATA_COMMAND_STORAGE
    );

    private final Map<UUID, Squad> squads = new HashMap<>();
    private final Map<String, UUID> activeByOwner = new HashMap<>();

    public SquadManager() {
    }

    private SquadManager(List<Squad> squads) {
        for (Squad squad : squads) {
            this.squads.put(squad.id(), squad);
            this.activeByOwner.put(squad.ownerPlayerId(), squad.id());
        }
    }

    public static SquadManager get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    public Squad create(String ownerPlayerId, UUID leaderEntityId, List<UUID> memberEntityIds) {
        UUID squadId = UUID.randomUUID();
        Squad squad = new Squad(squadId, ownerPlayerId, leaderEntityId, memberEntityIds);
        squads.put(squadId, squad);
        activeByOwner.put(ownerPlayerId, squadId);
        setDirty();
        CabLog.squad(CrownandBanner.LOGGER, "Created squad {} for player {}", squadId, ownerPlayerId);
        return squad;
    }

    public Optional<Squad> getActive(String ownerPlayerId) {
        UUID squadId = activeByOwner.get(ownerPlayerId);
        return squadId == null ? Optional.empty() : Optional.ofNullable(squads.get(squadId));
    }

    public Optional<Squad> get(UUID squadId) {
        return Optional.ofNullable(squads.get(squadId));
    }

    public Collection<Squad> all() {
        return squads.values();
    }

    public List<Squad> inRegion(long regionKey, MinecraftServer server) {
        List<Squad> present = new ArrayList<>();
        for (Squad squad : squads.values()) {
            if (SquadController.isSquadInRegion(server, squad, regionKey)) {
                present.add(squad);
            }
        }
        return present;
    }

    public void setDirtyPublic() {
        setDirty();
    }
}
