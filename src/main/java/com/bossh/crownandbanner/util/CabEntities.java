package com.bossh.crownandbanner.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.illager.Pillager;

public final class CabEntities {
    private CabEntities() {
    }

    public static Pillager spawnPillager(ServerLevel level, BlockPos pos) {
        Pillager pillager = EntityType.PILLAGER.create(level, EntitySpawnReason.STRUCTURE);
        if (pillager == null) {
            return null;
        }
        pillager.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        pillager.setPersistenceRequired();
        pillager.setCanPickUpLoot(false);
        level.addFreshEntity(pillager);
        return pillager;
    }
}
