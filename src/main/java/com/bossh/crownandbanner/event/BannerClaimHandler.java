package com.bossh.crownandbanner.event;

import com.bossh.crownandbanner.CabLog;
import com.bossh.crownandbanner.CrownandBanner;
import com.bossh.crownandbanner.faction.FactionManager;
import com.bossh.crownandbanner.simulation.ConflictManager;
import com.bossh.crownandbanner.territory.TerritoryKey;
import com.bossh.crownandbanner.territory.TerritoryManager;
import com.bossh.crownandbanner.territory.TerritoryRegion;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.AbstractBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class BannerClaimHandler {
    private static final String PLAYER_FACTION = "player";

    private BannerClaimHandler() {
    }

    @SubscribeEvent
    public static void onBannerPlaced(BlockEvent.EntityPlaceEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        BlockState state = event.getPlacedBlock();
        if (!(state.getBlock() instanceof AbstractBannerBlock)) {
            return;
        }

        ServerLevel level = (ServerLevel) event.getLevel();
        int chunkX = event.getPos().getX() >> 4;
        int chunkZ = event.getPos().getZ() >> 4;
        TerritoryManager territories = TerritoryManager.get(level);
        TerritoryRegion region = territories.getByChunk(chunkX, chunkZ);
        FactionManager factions = FactionManager.get(level.getServer());
        factions.ensureStarterFactions();

        if (region == null || region.isWilderness()) {
            territories.claimChunk(level.getServer(), chunkX, chunkZ, PLAYER_FACTION);
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                    Component.literal("Your banner claims this region for your faction.")
            ));
            CabLog.territory(CrownandBanner.LOGGER, "Player {} claimed region via banner at {},{}", player.getName().getString(), chunkX, chunkZ);
            return;
        }

        if (PLAYER_FACTION.equals(region.ownerFactionId())) {
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                    Component.literal("This region already belongs to your faction.")
            ));
            return;
        }

        if (factions.areHostile(PLAYER_FACTION, region.ownerFactionId())) {
            territories.contestChunk(level.getServer(), chunkX, chunkZ, PLAYER_FACTION);
            long regionKey = TerritoryKey.fromChunk(chunkX, chunkZ);
            ConflictManager.get(level.getServer()).startConflict(
                    regionKey,
                    PLAYER_FACTION,
                    region.ownerFactionId() == null ? "" : region.ownerFactionId()
            );
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                    Component.literal("Your banner challenges control of this region.")
            ));
            CabLog.territory(CrownandBanner.LOGGER, "Player {} contested region via banner at {},{}", player.getName().getString(), chunkX, chunkZ);
        } else {
            player.connection.send(new net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket(
                    Component.literal("You cannot claim territory held by a neutral faction.")
            ));
            event.setCanceled(true);
        }
    }
}
