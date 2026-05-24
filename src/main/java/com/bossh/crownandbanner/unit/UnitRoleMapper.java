package com.bossh.crownandbanner.unit;

import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class UnitRoleMapper {
    private UnitRoleMapper() {
    }

    public static UnitRole fromVillager(Villager villager) {
        return fromEquipment(villager);
    }

    public static UnitRole fromEquipment(Villager villager) {
        String profession = villager.getVillagerData().profession().unwrapKey()
                .map(key -> key.identifier().getPath())
                .orElse("");
        UnitRole professionRole = switch (profession) {
            case "farmer" -> UnitRole.SPEARMAN;
            case "fletcher" -> UnitRole.ARCHER;
            case "armorer", "weaponsmith", "toolsmith" -> UnitRole.HEAVY_INFANTRY;
            case "cleric" -> UnitRole.SUPPORT;
            case "mason" -> UnitRole.SHIELD_INFANTRY;
            default -> UnitRole.MILITIA;
        };

        UnitRole equipmentRole = fromHeldItems(villager);
        return equipmentRole != null ? equipmentRole : professionRole;
    }

    private static UnitRole fromHeldItems(Villager villager) {
        UnitRole main = roleFromStack(villager.getMainHandItem());
        if (main != null) {
            return main;
        }
        if (villager.getOffhandItem().is(Items.SHIELD)) {
            return UnitRole.SHIELD_INFANTRY;
        }
        return null;
    }

    private static UnitRole roleFromStack(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(Items.BOW) || stack.is(Items.CROSSBOW)) {
            return UnitRole.ARCHER;
        }
        if (stack.is(Items.IRON_SWORD) || stack.is(Items.DIAMOND_SWORD) || stack.is(Items.NETHERITE_SWORD)
                || stack.is(Items.IRON_AXE) || stack.is(Items.DIAMOND_AXE)) {
            return UnitRole.HEAVY_INFANTRY;
        }
        if (stack.is(Items.SHIELD)) {
            return UnitRole.SHIELD_INFANTRY;
        }
        if (stack.is(Items.TRIDENT) || stack.is(Items.WOODEN_SPEAR) || stack.is(Items.STONE_SPEAR)
                || stack.is(Items.IRON_SPEAR) || stack.is(Items.DIAMOND_SPEAR) || stack.is(Items.GOLDEN_SPEAR)
                || stack.is(Items.COPPER_SPEAR)) {
            return UnitRole.SPEARMAN;
        }
        if (stack.is(Items.GOLDEN_APPLE) || stack.is(Items.POTION)) {
            return UnitRole.SUPPORT;
        }
        return null;
    }
}
