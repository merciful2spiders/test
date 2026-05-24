package com.bossh.crownandbanner.command;

import com.bossh.crownandbanner.Config;
import com.bossh.crownandbanner.faction.Faction;
import com.bossh.crownandbanner.faction.FactionManager;
import com.bossh.crownandbanner.settlement.SettlementManager;
import com.bossh.crownandbanner.squad.Squad;
import com.bossh.crownandbanner.squad.SquadCommand;
import com.bossh.crownandbanner.squad.SquadFormation;
import com.bossh.crownandbanner.squad.SquadManager;
import com.bossh.crownandbanner.squad.SquadService;
import com.bossh.crownandbanner.territory.TerritoryKey;
import com.bossh.crownandbanner.territory.TerritoryManager;
import com.bossh.crownandbanner.territory.TerritoryRegion;
import com.bossh.crownandbanner.unit.RecruitService;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.EntityHitResult;

import java.util.stream.Collectors;

public final class CabCommands {
    private CabCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("cab")
                .then(Commands.literal("info")
                        .executes(context -> sendInfo(context.getSource())))
                .then(Commands.literal("faction")
                        .then(Commands.literal("list")
                                .executes(context -> listFactions(context.getSource())))
                        .then(Commands.literal("info")
                                .then(Commands.argument("id", StringArgumentType.word())
                                        .executes(context -> factionInfo(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "id")
                                        )))))
                .then(Commands.literal("territory")
                        .then(Commands.literal("info")
                                .executes(context -> territoryInfo(context.getSource())))
                        .then(Commands.literal("claim")
                                .then(Commands.argument("faction", StringArgumentType.word())
                                        .executes(context -> claimTerritory(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "faction")
                                        ))))
                        .then(Commands.literal("release")
                                .executes(context -> releaseTerritory(context.getSource())))
                        .then(Commands.literal("contest")
                                .then(Commands.argument("faction", StringArgumentType.word())
                                        .executes(context -> contestTerritory(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "faction")
                                        ))))
                        .then(Commands.literal("advance")
                                .executes(context -> advanceTerritory(context.getSource()))))
                .then(Commands.literal("recruit")
                        .executes(context -> recruitLookTarget(context.getSource())))
                .then(Commands.literal("squad")
                        .then(Commands.literal("create")
                                .executes(context -> squadCreate(context.getSource())))
                        .then(Commands.literal("follow")
                                .executes(context -> squadCommand(context.getSource(), SquadCommand.FOLLOW)))
                        .then(Commands.literal("hold")
                                .executes(context -> squadCommand(context.getSource(), SquadCommand.HOLD)))
                        .then(Commands.literal("patrol")
                                .executes(context -> squadCommand(context.getSource(), SquadCommand.PATROL)))
                        .then(Commands.literal("defend")
                                .executes(context -> squadCommand(context.getSource(), SquadCommand.DEFEND)))
                        .then(Commands.literal("attack")
                                .executes(context -> squadAttack(context.getSource())))
                        .then(Commands.literal("retreat")
                                .executes(context -> squadCommand(context.getSource(), SquadCommand.RETREAT)))
                        .then(Commands.literal("formation")
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .executes(context -> squadFormation(
                                                context.getSource(),
                                                StringArgumentType.getString(context, "type")
                                        ))))
                        .then(Commands.literal("info")
                                .executes(context -> squadInfo(context.getSource())))));
    }

    private static int sendInfo(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(
                "Crown and Banner: place a banner to claim, shift-right-click villagers to recruit, right-click recruits to equip or drop gear."
        ), false);
        return 1;
    }

    private static int listFactions(CommandSourceStack source) {
        FactionManager factions = FactionManager.get(source.getServer());
        factions.ensureStarterFactions();
        String names = factions.all().stream()
                .map(Faction::displayName)
                .collect(Collectors.joining(", "));
        source.sendSuccess(() -> Component.literal("Factions: " + names), false);
        return factions.all().size();
    }

    private static int factionInfo(CommandSourceStack source, String factionId) {
        FactionManager factions = FactionManager.get(source.getServer());
        factions.ensureStarterFactions();

        return factions.get(factionId).map(faction -> {
            String hostiles = faction.hostileTo().isEmpty()
                    ? "none"
                    : String.join(", ", faction.hostileTo());
            source.sendSuccess(() -> Component.literal(
                    faction.displayName() + " (" + faction.id() + ")"
                            + " | power: " + faction.power()
                            + " | territories: " + faction.territoryCount()
                            + " | hostile to: " + hostiles
            ), false);
            return 1;
        }).orElseGet(() -> {
            source.sendFailure(Component.literal("Unknown faction: " + factionId));
            return 0;
        });
    }

    private static int territoryInfo(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = (ServerLevel) player.level();
        ChunkPos chunk = player.chunkPosition();
        long key = TerritoryKey.fromChunk(chunk.x(), chunk.z());
        TerritoryRegion region = TerritoryManager.get(level).getByChunk(chunk.x(), chunk.z());

        String owner = region == null || region.isWilderness() ? "wilderness" : region.ownerFactionId();
        String contested = region != null && region.isContested() ? region.contestedByFactionId() : "none";
        int capture = region == null ? TerritoryRegion.MAX_CAPTURE : region.captureProgress();
        String settlement = region == null || region.settlementId() == null ? "none" : region.settlementId();
        String settlementState = "none";

        if (region != null && region.settlementId() != null) {
            settlementState = SettlementManager.get(source.getServer()).get(region.settlementId())
                    .map(s -> s.isOccupied() ? "occupied by " + s.occupyingFactionId() : "free")
                    .orElse("unknown");
        }

        String finalSettlementState = settlementState;
        source.sendSuccess(() -> Component.literal(
                "Region " + TerritoryKey.regionX(key) + ", " + TerritoryKey.regionZ(key)
                        + " | owner: " + owner
                        + " | contested by: " + contested
                        + " | control: " + capture + "/" + TerritoryRegion.MAX_CAPTURE
                        + " | settlement: " + settlement
                        + " | state: " + finalSettlementState
        ), false);
        return 1;
    }

    private static int claimTerritory(CommandSourceStack source, String factionId) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = (ServerLevel) player.level();
        ChunkPos chunk = player.chunkPosition();
        TerritoryManager.get(level).claimChunk(source.getServer(), chunk.x(), chunk.z(), factionId);
        source.sendSuccess(() -> Component.literal("Claimed this region for " + factionId + "."), true);
        return 1;
    }

    private static int releaseTerritory(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = (ServerLevel) player.level();
        ChunkPos chunk = player.chunkPosition();
        TerritoryManager.get(level).releaseChunk(source.getServer(), chunk.x(), chunk.z());
        source.sendSuccess(() -> Component.literal("Released this region back to wilderness."), true);
        return 1;
    }

    private static int contestTerritory(CommandSourceStack source, String factionId) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = (ServerLevel) player.level();
        ChunkPos chunk = player.chunkPosition();
        TerritoryManager.get(level).contestChunk(source.getServer(), chunk.x(), chunk.z(), factionId);
        source.sendSuccess(() -> Component.literal(factionId + " is now contesting this region."), true);
        return 1;
    }

    private static int advanceTerritory(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = (ServerLevel) player.level();
        ChunkPos chunk = player.chunkPosition();
        TerritoryManager manager = TerritoryManager.get(level);
        boolean captured = manager.advanceCapture(source.getServer(), chunk.x(), chunk.z(), Config.CAPTURE_STEP.getAsInt());

        TerritoryRegion region = manager.getByChunk(chunk.x(), chunk.z());
        if (captured) {
            source.sendSuccess(() -> Component.literal("The contested faction captured this region."), true);
        } else {
            source.sendSuccess(() -> Component.literal(
                    "Capture advanced. Remaining control: "
                            + (region == null ? TerritoryRegion.MAX_CAPTURE : region.captureProgress())
                            + "/" + TerritoryRegion.MAX_CAPTURE
            ), true);
        }
        return 1;
    }

    private static int recruitLookTarget(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!(player.pick(5, 0, false) instanceof EntityHitResult hit) || !(hit.getEntity() instanceof Villager villager)) {
            source.sendFailure(Component.literal("Look at a villager to recruit."));
            return 0;
        }
        if (RecruitService.recruit(player, villager)) {
            source.sendSuccess(() -> Component.literal("Recruited " + villager.getName().getString()), true);
            return 1;
        }
        source.sendFailure(Component.literal("Could not recruit that villager."));
        return 0;
    }

    private static int squadCreate(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Squad squad = SquadService.createFromNearbyRecruits(player, 16);
        if (squad == null) {
            source.sendFailure(Component.literal("No recruited villagers nearby."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(
                "Squad created with " + (1 + squad.memberEntityIds().size()) + " members."
        ), true);
        return 1;
    }

    private static int squadCommand(CommandSourceStack source, SquadCommand command) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        return SquadManager.get(source.getServer()).getActive(player.getStringUUID()).map(squad -> {
            squad.setCommand(command);
            if (command == SquadCommand.HOLD || command == SquadCommand.PATROL || command == SquadCommand.DEFEND) {
                squad.setAnchor(player.blockPosition());
            }
            SquadManager.get(source.getServer()).setDirtyPublic();
            source.sendSuccess(() -> Component.literal("Squad order: " + command.name()), true);
            return 1;
        }).orElseGet(() -> {
            source.sendFailure(Component.literal("No active squad. Use /cab squad create first."));
            return 0;
        });
    }

    private static int squadAttack(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Entity target = SquadService.findNearestHostile(player, 24);
        if (target == null) {
            source.sendFailure(Component.literal("No hostile target nearby."));
            return 0;
        }
        return SquadManager.get(source.getServer()).getActive(player.getStringUUID()).map(squad -> {
            squad.setCommand(SquadCommand.ATTACK);
            squad.setAttackTarget(target.getUUID());
            SquadManager.get(source.getServer()).setDirtyPublic();
            source.sendSuccess(() -> Component.literal("Squad attacking " + target.getName().getString()), true);
            return 1;
        }).orElseGet(() -> {
            source.sendFailure(Component.literal("No active squad. Use /cab squad create first."));
            return 0;
        });
    }

    private static int squadFormation(CommandSourceStack source, String type) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        SquadFormation formation;
        try {
            formation = SquadFormation.valueOf(type.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            if ("ring".equalsIgnoreCase(type)) {
                formation = SquadFormation.DEFENSIVE_RING;
            } else {
                source.sendFailure(Component.literal("Unknown formation. Use line, column, or ring."));
                return 0;
            }
        }

        SquadFormation finalFormation = formation;
        return SquadManager.get(source.getServer()).getActive(player.getStringUUID()).map(squad -> {
            squad.setFormation(finalFormation);
            SquadManager.get(source.getServer()).setDirtyPublic();
            source.sendSuccess(() -> Component.literal("Squad formation: " + finalFormation.name()), true);
            return 1;
        }).orElseGet(() -> {
            source.sendFailure(Component.literal("No active squad. Use /cab squad create first."));
            return 0;
        });
    }

    private static int squadInfo(CommandSourceStack source) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        return SquadManager.get(source.getServer()).getActive(player.getStringUUID()).map(squad -> {
            source.sendSuccess(() -> Component.literal(
                    "Squad | command: " + squad.command()
                            + " | formation: " + squad.formation()
                            + " | members: " + (1 + squad.memberEntityIds().size())
            ), false);
            return 1;
        }).orElseGet(() -> {
            source.sendFailure(Component.literal("No active squad."));
            return 0;
        });
    }
}
