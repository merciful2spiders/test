package com.bossh.crownandbanner.unit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.UUIDUtil;

import java.util.List;
import java.util.UUID;

public final class RecruitableUnitData {
    public static final Codec<RecruitableUnitData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.STRING_CODEC.fieldOf("id").forGetter(RecruitableUnitData::id),
            UUIDUtil.STRING_CODEC.fieldOf("entity_id").forGetter(RecruitableUnitData::entityId),
            Codec.STRING.fieldOf("owner_player").forGetter(RecruitableUnitData::ownerPlayerId),
            Codec.STRING.fieldOf("role").forGetter(unit -> unit.role.name()),
            Codec.STRING.fieldOf("rank").forGetter(unit -> unit.rank.name()),
            Codec.INT.optionalFieldOf("level", 1).forGetter(RecruitableUnitData::level),
            Codec.INT.optionalFieldOf("kills", 0).forGetter(RecruitableUnitData::kills),
            Codec.INT.optionalFieldOf("battles_survived", 0).forGetter(RecruitableUnitData::battlesSurvived),
            Codec.STRING.listOf().optionalFieldOf("traits", List.of()).forGetter(RecruitableUnitData::traits),
            Codec.BOOL.optionalFieldOf("dead", false).forGetter(RecruitableUnitData::dead),
            Codec.STRING.optionalFieldOf("display_name", "").forGetter(unit -> unit.displayName == null ? "" : unit.displayName)
    ).apply(instance, RecruitableUnitData::fromCodec));

    private final UUID id;
    private UUID entityId;
    private final String ownerPlayerId;
    private UnitRole role;
    private UnitRank rank;
    private int level;
    private int kills;
    private int battlesSurvived;
    private List<String> traits;
    private boolean dead;
    private String displayName;

    public RecruitableUnitData(UUID id, UUID entityId, String ownerPlayerId, UnitRole role, String displayName) {
        this.id = id;
        this.entityId = entityId;
        this.ownerPlayerId = ownerPlayerId;
        this.role = role;
        this.rank = UnitRank.RECRUIT;
        this.level = 1;
        this.kills = 0;
        this.battlesSurvived = 0;
        this.traits = List.of();
        this.dead = false;
        this.displayName = displayName;
    }

    private static RecruitableUnitData fromCodec(
            UUID id,
            UUID entityId,
            String ownerPlayerId,
            String role,
            String rank,
            int level,
            int kills,
            int battlesSurvived,
            List<String> traits,
            boolean dead,
            String displayName
    ) {
        RecruitableUnitData unit = new RecruitableUnitData(
                id,
                entityId,
                ownerPlayerId,
                UnitRole.valueOf(role),
                displayName.isBlank() ? "Recruit" : displayName
        );
        unit.rank = UnitRank.valueOf(rank);
        unit.level = level;
        unit.kills = kills;
        unit.battlesSurvived = battlesSurvived;
        unit.traits = List.copyOf(traits);
        unit.dead = dead;
        return unit;
    }

    public UUID id() {
        return id;
    }

    public UUID entityId() {
        return entityId;
    }

    public String ownerPlayerId() {
        return ownerPlayerId;
    }

    public UnitRole role() {
        return role;
    }

    public UnitRank rank() {
        return rank;
    }

    public int level() {
        return level;
    }

    public int kills() {
        return kills;
    }

    public int battlesSurvived() {
        return battlesSurvived;
    }

    public List<String> traits() {
        return traits;
    }

    public boolean dead() {
        return dead;
    }

    public String displayName() {
        return displayName;
    }

    public int combatPower() {
        return role.basePower() + rank.powerBonus() + level;
    }

    public void setRole(UnitRole role) {
        this.role = role;
    }

    public void setEntityId(UUID entityId) {
        this.entityId = entityId;
    }

    public void recordKill() {
        kills++;
        if (kills % 5 == 0) {
            level = Math.min(10, level + 1);
            promoteIfEligible();
        }
    }

    public void recordBattleSurvived() {
        battlesSurvived++;
        promoteIfEligible();
    }

    public void markDead() {
        dead = true;
    }

    private void promoteIfEligible() {
        if (level >= 8) {
            rank = UnitRank.ELITE;
        } else if (level >= 5) {
            rank = UnitRank.VETERAN;
        } else if (level >= 2) {
            rank = UnitRank.SOLDIER;
        }
    }
}
