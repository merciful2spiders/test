package com.bossh.crownandbanner.unit;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;

public final class RecruitCombatHelper {
    private RecruitCombatHelper() {
    }

    public static void tickRecruits(MinecraftServer server) {
        ServerLevel level = server.overworld();
        UnitManager units = UnitManager.get(server);

        for (RecruitableUnitData unit : units.allActive()) {
            Entity entity = level.getEntity(unit.entityId());
            if (entity instanceof Villager villager && villager.isAlive()) {
                RecruitService.ensureRecruitState(villager);
                RecruitEquipmentService.tickShieldUse(villager);
            }
        }
    }
}
