package com.bossh.crownandbanner;

import com.bossh.crownandbanner.command.CabCommands;
import com.bossh.crownandbanner.event.BannerClaimHandler;
import com.bossh.crownandbanner.event.RecruitInteractionHandler;
import com.bossh.crownandbanner.faction.FactionManager;
import com.bossh.crownandbanner.settlement.SettlementSeeder;
import com.bossh.crownandbanner.unit.RecruitCombatHelper;
import com.bossh.crownandbanner.simulation.StrategicTickScheduler;
import com.bossh.crownandbanner.squad.SquadController;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;

@Mod(CrownandBanner.MODID)
public final class CrownandBanner {
    public static final String MODID = "crownandbanner";
    public static final Logger LOGGER = LogUtils.getLogger();

    private final StrategicTickScheduler strategicTickScheduler = new StrategicTickScheduler();
    private int squadTickCounter;

    public CrownandBanner(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(BannerClaimHandler.class);
        NeoForge.EVENT_BUS.register(SettlementSeeder.class);
        NeoForge.EVENT_BUS.register(RecruitInteractionHandler.class);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        CabLog.territory(LOGGER, "Preparing territory, faction, and simulation systems.");
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        CabCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        FactionManager factions = FactionManager.get(event.getServer());
        factions.ensureStarterFactions();
        factions.recountTerritories(event.getServer());
        CabLog.faction(LOGGER, "Starter factions and territory counts are ready.");
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().isPaused()) {
            return;
        }
        strategicTickScheduler.serverTick(event.getServer());

        squadTickCounter++;
        if (squadTickCounter >= Config.SQUAD_TICK_INTERVAL.getAsInt()) {
            squadTickCounter = 0;
            SquadController.tick(event.getServer());
            RecruitCombatHelper.tickRecruits(event.getServer());
        }
    }
}
