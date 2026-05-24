package com.bossh.crownandbanner.settlement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

public final class Settlement {
    public static final Codec<Settlement> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(Settlement::id),
            Codec.STRING.fieldOf("faction_id").forGetter(Settlement::factionId),
            Codec.STRING.optionalFieldOf("occupying_faction", "").forGetter(s -> emptyIfNull(s.occupyingFactionId)),
            Codec.STRING.fieldOf("tier").forGetter(settlement -> settlement.tier.name()),
            BlockPos.CODEC.fieldOf("center").forGetter(Settlement::center),
            Codec.INT.optionalFieldOf("population", 10).forGetter(Settlement::population),
            Codec.INT.optionalFieldOf("food", 50).forGetter(Settlement::food),
            Codec.INT.optionalFieldOf("security", 50).forGetter(Settlement::security),
            Codec.INT.optionalFieldOf("morale", 70).forGetter(Settlement::morale),
            Codec.INT.optionalFieldOf("damage", 0).forGetter(Settlement::damage),
            Codec.INT.optionalFieldOf("structure_flags", 0).forGetter(Settlement::structureFlags)
    ).apply(instance, Settlement::fromCodec));

    private final String id;
    private final String factionId;
    private String occupyingFactionId;
    private SettlementTier tier;
    private final BlockPos center;
    private int population;
    private int food;
    private int security;
    private int morale;
    private int damage;
    private int structureFlags;

    public Settlement(String id, String factionId, SettlementTier tier, BlockPos center) {
        this.id = id;
        this.factionId = factionId;
        this.tier = tier;
        this.center = center.immutable();
        this.morale = 70;
    }

    private static Settlement fromCodec(
            String id,
            String factionId,
            String occupyingFaction,
            String tier,
            BlockPos center,
            int population,
            int food,
            int security,
            int morale,
            int damage,
            int structureFlags
    ) {
        Settlement settlement = new Settlement(id, factionId, SettlementTier.fromName(tier), center);
        settlement.occupyingFactionId = normalize(occupyingFaction);
        settlement.population = population;
        settlement.food = food;
        settlement.security = security;
        settlement.morale = morale;
        settlement.damage = damage;
        settlement.structureFlags = structureFlags;
        return settlement;
    }

    public String id() {
        return id;
    }

    public String factionId() {
        return factionId;
    }

    public String occupyingFactionId() {
        return occupyingFactionId;
    }

    public boolean isOccupied() {
        return occupyingFactionId != null && !occupyingFactionId.isBlank();
    }

    public SettlementTier tier() {
        return tier;
    }

    public BlockPos center() {
        return center;
    }

    public int population() {
        return population;
    }

    public int food() {
        return food;
    }

    public int security() {
        return security;
    }

    public int morale() {
        return morale;
    }

    public int damage() {
        return damage;
    }

    public int structureFlags() {
        return structureFlags;
    }

    public void setTier(SettlementTier tier) {
        this.tier = tier;
    }

    public void setOccupyingFactionId(String occupyingFactionId) {
        this.occupyingFactionId = normalize(occupyingFactionId);
    }

    public void setPopulation(int population) {
        this.population = Math.max(0, population);
    }

    public void setFood(int food) {
        this.food = Math.max(0, food);
    }

    public void setSecurity(int security) {
        this.security = Math.clamp(security, 0, 100);
    }

    public void setMorale(int morale) {
        this.morale = Math.clamp(morale, 0, 100);
    }

    public void setDamage(int damage) {
        this.damage = Math.clamp(damage, 0, 100);
    }

    public void setStructureFlags(int structureFlags) {
        this.structureFlags = structureFlags;
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value;
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
