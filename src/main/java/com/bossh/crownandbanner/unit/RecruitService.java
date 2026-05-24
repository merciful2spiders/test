package com.bossh.crownandbanner.unit;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.CrownandBanner;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.villager.Villager;

import java.util.UUID;

public final class RecruitService {
    public static final String RECRUIT_TAG = "cab_recruit";

    private RecruitService() {
    }

    public static boolean recruit(ServerPlayer player, Villager villager) {
        if (villager.getPersistentData().getBoolean(RECRUIT_TAG).orElse(false)) {
            return false;
        }
        if (villager.isBaby()) {
            return false;
        }

        UnitRole role = UnitRoleMapper.fromVillager(villager);
        String displayName = villager.getName().getString();
        UUID unitId = UUID.randomUUID();

        RecruitableUnitData unit = new RecruitableUnitData(
                unitId,
                villager.getUUID(),
                player.getStringUUID(),
                role,
                displayName
        );

        UnitManager.get(((ServerLevel) player.level()).getServer()).register(unit);
        villager.getPersistentData().putBoolean(RECRUIT_TAG, true);
        villager.setCustomName(Component.literal("[Recruit] " + displayName));
        villager.setCustomNameVisible(true);
        villager.setPersistenceRequired();
        villager.setCanPickUpLoot(true);
        RecruitEquipmentService.disableTrading(villager);

        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                Component.literal("Recruited " + displayName + " as " + role.name().toLowerCase().replace('_', ' '))
        ));
        CabLog.squad(CrownandBanner.LOGGER, "Player {} recruited villager as {}", player.getName().getString(), role);
        return true;
    }

    public static boolean isRecruit(Villager villager) {
        return villager.getPersistentData().getBoolean(RECRUIT_TAG).orElse(false);
    }

    public static void ensureRecruitState(Villager villager) {
        if (!isRecruit(villager)) {
            return;
        }
        RecruitEquipmentService.disableTrading(villager);
        villager.setCanPickUpLoot(true);
    }
}
