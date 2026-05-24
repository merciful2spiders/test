package com.bossh.crownandbanner.simulation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public final class Conflict {
    public static final Codec<Conflict> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("region_key").forGetter(Conflict::regionKey),
            Codec.STRING.fieldOf("attacker_id").forGetter(Conflict::attackerId),
            Codec.STRING.optionalFieldOf("defender_id", "").forGetter(conflict -> emptyIfNull(conflict.defenderId))
    ).apply(instance, Conflict::new));

    private final long regionKey;
    private final String attackerId;
    private final String defenderId;

    public Conflict(long regionKey, String attackerId, String defenderId) {
        this.regionKey = regionKey;
        this.attackerId = attackerId;
        this.defenderId = defenderId == null ? "" : defenderId;
    }

    public long regionKey() {
        return regionKey;
    }

    public String attackerId() {
        return attackerId;
    }

    public String defenderId() {
        return defenderId;
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
