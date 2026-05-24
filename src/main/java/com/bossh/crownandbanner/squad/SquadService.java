package com.bossh.crownandbanner.squad;

import com.bossh.crownandbanner.unit.RecruitService;
import com.bossh.crownandbanner.unit.UnitManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class SquadService {
    private SquadService() {
    }

    public static Squad createFromNearbyRecruits(ServerPlayer player, double radius) {
        ServerLevel level = (ServerLevel) player.level();
        List<Villager> recruits = level.getEntitiesOfClass(
                Villager.class,
                player.getBoundingBox().inflate(radius),
                villager -> RecruitService.isRecruit(villager)
                        && UnitManager.get(server(player)).getByEntity(villager.getUUID())
                        .map(unit -> unit.ownerPlayerId().equals(player.getStringUUID()) && !unit.dead())
                        .orElse(false)
        );

        if (recruits.isEmpty()) {
            return null;
        }

        recruits.sort(Comparator.comparingDouble(v -> v.distanceToSqr(player)));
        Villager leader = recruits.getFirst();
        List<UUID> members = new ArrayList<>();
        for (int i = 1; i < Math.min(recruits.size(), 8); i++) {
            members.add(recruits.get(i).getUUID());
        }

        return SquadManager.get(server(player)).create(player.getStringUUID(), leader.getUUID(), members);
    }

    private static net.minecraft.server.MinecraftServer server(ServerPlayer player) {
        return ((ServerLevel) player.level()).getServer();
    }

    public static Entity findNearestHostile(ServerPlayer player, double radius) {
        ServerLevel level = (ServerLevel) player.level();
        List<net.minecraft.world.entity.monster.Monster> hostiles = level.getEntitiesOfClass(
                net.minecraft.world.entity.monster.Monster.class,
                player.getBoundingBox().inflate(radius),
                mob -> player.hasLineOfSight(mob)
        );
        if (hostiles.isEmpty()) {
            return null;
        }
        hostiles.sort(Comparator.comparingDouble(m -> m.distanceToSqr(player)));
        return hostiles.getFirst();
    }
}
