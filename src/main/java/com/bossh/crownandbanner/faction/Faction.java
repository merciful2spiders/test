package com.bossh.crownandbanner.faction;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashSet;
import java.util.Set;

public final class Faction {
    public static final Codec<Faction> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("id").forGetter(Faction::id),
            Codec.STRING.fieldOf("name").forGetter(Faction::displayName),
            Codec.INT.fieldOf("color").forGetter(Faction::color),
            Codec.INT.optionalFieldOf("power", 100).forGetter(Faction::power),
            Codec.INT.optionalFieldOf("territory_count", 0).forGetter(Faction::territoryCount),
            DiplomacyState.HOSTILE_CODEC.optionalFieldOf("hostile_to", Set.of()).forGetter(Faction::hostileTo)
    ).apply(instance, Faction::new));

    private final String id;
    private String displayName;
    private int color;
    private int power;
    private int territoryCount;
    private final Set<String> hostileTo = new HashSet<>();

    public Faction(String id, String displayName, int color) {
        this(id, displayName, color, 100, 0, Set.of());
    }

  private Faction(String id, String displayName, int color, int power, int territoryCount, Set<String> hostileTo) {
        this.id = FactionManager.normalizeId(id);
        this.displayName = displayName;
        this.color = color;
        this.power = power;
        this.territoryCount = Math.max(0, territoryCount);
        this.hostileTo.addAll(hostileTo);
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public int color() {
        return color;
    }

    public int power() {
        return power;
    }

    public int territoryCount() {
        return territoryCount;
    }

    public Set<String> hostileTo() {
        return Set.copyOf(hostileTo);
    }

    public boolean isHostileTo(String factionId) {
        return hostileTo.contains(FactionManager.normalizeId(factionId));
    }

    public void setHostile(String factionId, boolean hostile) {
        String normalized = FactionManager.normalizeId(factionId);
        if (normalized.isEmpty() || normalized.equals(id)) {
            return;
        }
        if (hostile) {
            hostileTo.add(normalized);
        } else {
            hostileTo.remove(normalized);
        }
    }

    public void adjustTerritoryCount(int delta) {
        territoryCount = Math.max(0, territoryCount + delta);
    }

    public void setTerritoryCount(int count) {
        territoryCount = Math.max(0, count);
    }

    public void setPower(int power) {
        this.power = Math.max(0, power);
    }
}
