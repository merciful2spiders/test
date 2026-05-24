package com.bossh.crownandbanner.territory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public final class TerritoryRegion {
    public static final int MAX_CAPTURE = 10_000;

    public static final Codec<TerritoryRegion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("owner", "").forGetter(region -> emptyIfNull(region.ownerFactionId)),
            Codec.STRING.optionalFieldOf("contested_by", "").forGetter(region -> emptyIfNull(region.contestedByFactionId)),
            Codec.INT.optionalFieldOf("capture", MAX_CAPTURE).forGetter(TerritoryRegion::captureProgress),
            Codec.STRING.optionalFieldOf("settlement_id", "").forGetter(region -> emptyIfNull(region.settlementId))
    ).apply(instance, TerritoryRegion::new));

    private String ownerFactionId;
    private String contestedByFactionId;
    private int captureProgress = MAX_CAPTURE;
    private String settlementId;

    public TerritoryRegion() {
    }

    private TerritoryRegion(String ownerFactionId, String contestedByFactionId, int captureProgress, String settlementId) {
        this.ownerFactionId = normalizeFactionId(ownerFactionId);
        this.contestedByFactionId = normalizeFactionId(contestedByFactionId);
        this.captureProgress = Math.clamp(captureProgress, 0, MAX_CAPTURE);
        this.settlementId = normalizeFactionId(settlementId);
    }

    public String ownerFactionId() {
        return ownerFactionId;
    }

    public String contestedByFactionId() {
        return contestedByFactionId;
    }

    public int captureProgress() {
        return captureProgress;
    }

    public String settlementId() {
        return settlementId;
    }

    public boolean isWilderness() {
        return ownerFactionId == null || ownerFactionId.isBlank();
    }

    public boolean isContested() {
        return contestedByFactionId != null && !contestedByFactionId.isBlank();
    }

    public void claim(String factionId) {
        ownerFactionId = normalizeFactionId(factionId);
        contestedByFactionId = null;
        captureProgress = MAX_CAPTURE;
    }

    public void release() {
        ownerFactionId = null;
        contestedByFactionId = null;
        captureProgress = MAX_CAPTURE;
        settlementId = null;
    }

    public void contest(String factionId) {
        String attacker = normalizeFactionId(factionId);
        if (attacker == null || attacker.equals(ownerFactionId)) {
            return;
        }

        if (!attacker.equals(contestedByFactionId)) {
            contestedByFactionId = attacker;
            captureProgress = MAX_CAPTURE;
        }
    }

    public boolean advanceCapture(int amount) {
        if (!isContested()) {
            return false;
        }

        captureProgress = Math.max(0, captureProgress - Math.max(1, amount));
        if (captureProgress > 0) {
            return false;
        }

        claim(contestedByFactionId);
        return true;
    }

    public void setSettlementId(String settlementId) {
        this.settlementId = normalizeFactionId(settlementId);
    }

    private static String normalizeFactionId(String factionId) {
        if (factionId == null || factionId.isBlank()) {
            return null;
        }
        return factionId.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
