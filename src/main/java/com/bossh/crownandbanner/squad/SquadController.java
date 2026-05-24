package com.bossh.crownandbanner.squad;

import com.bossh.crownandbanner.territory.TerritoryKey;
import com.bossh.crownandbanner.unit.UnitManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

public final class SquadController {
    private SquadController() {
    }

    public static void tick(MinecraftServer server) {
        ServerLevel level = server.overworld();
        SquadManager squads = SquadManager.get(server);
        UnitManager units = UnitManager.get(server);

        for (Squad squad : squads.all()) {
            ServerPlayer owner = server.getPlayerList().getPlayer(UUID.fromString(squad.ownerPlayerId()));
            Entity leaderEntity = level.getEntity(squad.leaderEntityId());
            if (!(leaderEntity instanceof Mob leader)) {
                continue;
            }

            switch (squad.command()) {
                case FOLLOW -> {
                    if (owner != null) {
                        moveMobTo(leader, owner.getX(), owner.getY(), owner.getZ(), 1.1);
                    }
                }
                case HOLD, DEFEND -> {
                    if (squad.anchor() != null) {
                        moveMobTo(leader, squad.anchor().getX() + 0.5, squad.anchor().getY(), squad.anchor().getZ() + 0.5, 1.0);
                    }
                    if (squad.command() == SquadCommand.DEFEND) {
                        attackNearestHostile(level, leader, 12);
                    }
                }
                case PATROL -> {
                    BlockPos anchor = squad.anchor() == null ? leader.blockPosition() : squad.anchor();
                    double[][] patrolPoints = {
                            {anchor.getX() + 8, anchor.getZ()},
                            {anchor.getX(), anchor.getZ() + 8},
                            {anchor.getX() - 8, anchor.getZ()},
                            {anchor.getX(), anchor.getZ() - 8}
                    };
                    double[] point = patrolPoints[squad.patrolIndex() % patrolPoints.length];
                    moveMobTo(leader, point[0], anchor.getY(), point[1], 0.9);
                    if (leader.distanceToSqr(point[0], anchor.getY(), point[1]) < 4) {
                        squad.advancePatrol();
                        squads.setDirtyPublic();
                    }
                }
                case ATTACK -> {
                    if (squad.attackTarget() != null) {
                        Entity target = level.getEntity(squad.attackTarget());
                        if (target instanceof LivingEntity living) {
                            moveMobTo(leader, living.getX(), living.getY(), living.getZ(), 1.2);
                            leader.setTarget(living);
                        }
                    }
                }
                case RETREAT -> {
                    if (owner != null) {
                        moveMobTo(leader, owner.getX(), owner.getY(), owner.getZ(), 1.3);
                    }
                }
            }

            List<UUID> members = squad.memberEntityIds();
            for (int i = 0; i < members.size(); i++) {
                Entity memberEntity = level.getEntity(members.get(i));
                if (!(memberEntity instanceof Mob member)) {
                    continue;
                }
                double[] offset = squad.formation().offset(i, members.size());
                float yaw = leader.getYRot();
                double rad = Math.toRadians(yaw);
                double ox = offset[0] * Math.cos(rad) - offset[2] * Math.sin(rad);
                double oz = offset[0] * Math.sin(rad) + offset[2] * Math.cos(rad);
                moveMobTo(member, leader.getX() + ox, leader.getY(), leader.getZ() + oz, 1.05);
                if (squad.command() == SquadCommand.DEFEND || squad.command() == SquadCommand.ATTACK) {
                    attackNearestHostile(level, member, 10);
                }
            }
        }
    }

    public static int squadPower(MinecraftServer server, Squad squad) {
        UnitManager units = UnitManager.get(server);
        int power = 0;
        for (UUID entityId : squad.allEntityIds()) {
            power += units.getByEntity(entityId).map(unit -> unit.combatPower()).orElse(5);
        }
        return power;
    }

    public static boolean isSquadInRegion(MinecraftServer server, Squad squad, long regionKey) {
        ServerLevel level = server.overworld();
        Entity leader = level.getEntity(squad.leaderEntityId());
        if (leader == null) {
            return false;
        }
        long leaderRegion = TerritoryKey.fromChunk(leader.blockPosition().getX() >> 4, leader.blockPosition().getZ() >> 4);
        return leaderRegion == regionKey;
    }

    private static void moveMobTo(Mob mob, double x, double y, double z, double speed) {
        mob.getNavigation().moveTo(x, y, z, speed);
    }

    private static void attackNearestHostile(ServerLevel level, Mob mob, double radius) {
        List<Monster> hostiles = level.getEntitiesOfClass(
                Monster.class,
                mob.getBoundingBox().inflate(radius),
                candidate -> candidate != mob && mob.hasLineOfSight(candidate)
        );
        if (hostiles.isEmpty()) {
            return;
        }
        Monster nearest = hostiles.getFirst();
        mob.setTarget(nearest);
    }
}
