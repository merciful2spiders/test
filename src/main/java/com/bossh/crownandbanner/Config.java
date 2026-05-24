package com.bossh.crownandbanner;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue REGION_SHIFT = BUILDER
            .comment("Territory region size as a power of two in chunks. 2 means 4x4 chunks.")
            .defineInRange("regionShift", 2, 1, 5);

    public static final ModConfigSpec.IntValue CAPTURE_STEP = BUILDER
            .comment("Capture progress applied by one conflict simulation tick. 10000 is full ownership.")
            .defineInRange("captureStep", 250, 1, 10000);

    public static final ModConfigSpec.IntValue STRATEGIC_TICK_SECONDS = BUILDER
            .comment("How often pillager factions evaluate border pressure.")
            .defineInRange("strategicTickSeconds", 120, 10, 3600);

    public static final ModConfigSpec.IntValue CONFLICT_TICK_SECONDS = BUILDER
            .comment("How often active contested regions advance capture progress.")
            .defineInRange("conflictTickSeconds", 10, 1, 600);

    public static final ModConfigSpec.IntValue SQUAD_SPAWN_RADIUS = BUILDER
            .comment("Distance in blocks from a player before physical squads may spawn for a conflict.")
            .defineInRange("squadSpawnRadius", 128, 32, 512);

    public static final ModConfigSpec.IntValue SETTLEMENT_CLAIM_RADIUS = BUILDER
            .comment("How many region steps outward a detected settlement claims territory.")
            .defineInRange("settlementClaimRadius", 2, 1, 8);

    public static final ModConfigSpec.IntValue MAX_PHYSICAL_SQUAD_SIZE = BUILDER
            .comment("Maximum pillager entities spawned for a nearby physical battle.")
            .defineInRange("maxPhysicalSquadSize", 6, 1, 20);

    public static final ModConfigSpec.IntValue SQUAD_TICK_INTERVAL = BUILDER
            .comment("How many server ticks between squad movement updates.")
            .defineInRange("squadTickInterval", 5, 1, 20);

    static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
