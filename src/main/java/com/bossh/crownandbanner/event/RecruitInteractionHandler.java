package com.bossh.crownandbanner.event;

import com.bossh.crownandbanner.unit.RecruitEquipmentService;
import com.bossh.crownandbanner.unit.RecruitService;
import com.bossh.crownandbanner.unit.UnitManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class RecruitInteractionHandler {
    private RecruitInteractionHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getTarget() instanceof Villager villager)) {
            return;
        }

        if (player.isShiftKeyDown()) {
            if (!RecruitService.isRecruit(villager) && RecruitService.recruit(player, villager)) {
                event.setCanceled(true);
            }
            return;
        }

        if (!RecruitService.isRecruit(villager)) {
            return;
        }

        event.setCanceled(true);

        if (!RecruitEquipmentService.isOwnedBy(player, villager)) {
            return;
        }

        ItemStack held = player.getItemInHand(event.getHand());
        if (held.isEmpty()) {
            RecruitEquipmentService.dropEquipment(player, villager);
        } else {
            RecruitEquipmentService.equipFromHand(player, villager, event.getHand());
        }
    }

    @SubscribeEvent
    public static void onUnitDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide()) {
            return;
        }
        UnitManager.get(event.getEntity().level().getServer()).markDead(event.getEntity().getUUID());
    }
}
