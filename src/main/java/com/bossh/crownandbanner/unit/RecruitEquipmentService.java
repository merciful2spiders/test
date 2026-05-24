package com.bossh.crownandbanner.unit;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.CrownandBanner;
import com.mojang.datafixers.util.Pair;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class RecruitEquipmentService {
    private RecruitEquipmentService() {
    }

    public static boolean isOwnedBy(ServerPlayer player, Villager villager) {
        return UnitManager.get(server(player))
                .getByEntity(villager.getUUID())
                .map(unit -> player.getStringUUID().equals(unit.ownerPlayerId()))
                .orElse(false);
    }

    public static void equipFromHand(ServerPlayer player, Villager villager, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) {
            return;
        }

        ServerLevel level = (ServerLevel) player.level();
        UnitManager units = UnitManager.get(level.getServer());
        Optional<RecruitableUnitData> unitOpt = units.getByEntity(villager.getUUID());
        if (unitOpt.isEmpty()) {
            return;
        }

        ItemStack toGive = held.copyWithCount(1);
        EquipmentSlot slot = slotForItem(toGive);

        ItemStack existing = villager.getItemBySlot(slot);
        if (!existing.isEmpty()) {
            dropStack(level, villager, existing.copy());
        }

        villager.setItemSlot(slot, toGive);
        held.shrink(1);
        syncEquipment(villager);

        RecruitableUnitData unit = unitOpt.get();
        unit.setRole(UnitRoleMapper.fromEquipment(villager));
        units.markDirtyPublic();

        String slotName = slot == EquipmentSlot.OFFHAND ? "off hand" : "main hand";
        sendActionBar(player, "Equipped " + toGive.getHoverName().getString() + " (" + slotName + ").");
        CabLog.squad(CrownandBanner.LOGGER, "Player {} equipped recruit with {}", player.getName().getString(), toGive.getItem());
    }

    public static void dropEquipment(ServerPlayer player, Villager villager) {
        ServerLevel level = (ServerLevel) player.level();
        dropIfPresent(level, villager, EquipmentSlot.MAINHAND);
        dropIfPresent(level, villager, EquipmentSlot.OFFHAND);
        syncEquipment(villager);
        sendActionBar(player, "Recruit dropped their equipment.");
    }

    public static void tickShieldUse(Villager villager) {
        if (!RecruitService.isRecruit(villager) || villager.isDeadOrDying()) {
            return;
        }

        ItemStack offhand = villager.getOffhandItem();
        if (!offhand.is(Items.SHIELD)) {
            if (villager.isUsingItem() && villager.getUsedItemHand() == InteractionHand.OFF_HAND) {
                villager.stopUsingItem();
            }
            return;
        }

        boolean shouldBlock = villager.getTarget() != null
                || villager.hurtTime > 0
                || villager.getLastHurtByMob() != null;

        if (shouldBlock) {
            if (!villager.isUsingItem()) {
                villager.startUsingItem(InteractionHand.OFF_HAND);
            }
        } else if (villager.isUsingItem() && villager.getUsedItemHand() == InteractionHand.OFF_HAND) {
            villager.stopUsingItem();
        }
    }

    public static void disableTrading(Villager villager) {
        villager.setOffers(new MerchantOffers());
    }

    private static void syncEquipment(Villager villager) {
        if (!(villager.level() instanceof ServerLevel level)) {
            return;
        }

        List<Pair<EquipmentSlot, ItemStack>> equipment = new ArrayList<>();
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            equipment.add(Pair.of(slot, villager.getItemBySlot(slot).copy()));
        }

        ClientboundSetEquipmentPacket packet = new ClientboundSetEquipmentPacket(villager.getId(), equipment);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(villager) < 128 * 128) {
                player.connection.send(packet);
            }
        }
    }

    private static void dropIfPresent(ServerLevel level, Villager villager, EquipmentSlot slot) {
        ItemStack stack = villager.getItemBySlot(slot);
        if (!stack.isEmpty()) {
            dropStack(level, villager, stack.copy());
            villager.setItemSlot(slot, ItemStack.EMPTY);
        }
    }

    private static void dropStack(ServerLevel level, Villager villager, ItemStack stack) {
        ItemEntity itemEntity = new ItemEntity(
                level,
                villager.getX(),
                villager.getY() + 0.5,
                villager.getZ(),
                stack
        );
        itemEntity.setDefaultPickUpDelay();
        level.addFreshEntity(itemEntity);
    }

    private static EquipmentSlot slotForItem(ItemStack stack) {
        if (stack.getItem() instanceof ShieldItem) {
            return EquipmentSlot.OFFHAND;
        }
        return EquipmentSlot.MAINHAND;
    }

    private static void sendActionBar(ServerPlayer player, String message) {
        player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                Component.literal(message)
        ));
    }

    private static net.minecraft.server.MinecraftServer server(ServerPlayer player) {
        return ((ServerLevel) player.level()).getServer();
    }
}
