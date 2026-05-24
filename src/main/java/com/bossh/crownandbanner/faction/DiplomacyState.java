package com.bossh.crownandbanner.faction;

import com.mojang.serialization.Codec;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class DiplomacyState {
    public static final Codec<Set<String>> HOSTILE_CODEC = Codec.STRING.listOf()
            .xmap(list -> {
                Set<String> hostile = new HashSet<>();
                for (String id : list) {
                    String normalized = FactionManager.normalizeId(id);
                    if (!normalized.isEmpty()) {
                        hostile.add(normalized);
                    }
                }
                return hostile;
            }, set -> set.stream().sorted().toList());

    private final Set<String> hostileTo = new HashSet<>();

    public DiplomacyState() {
    }

    public DiplomacyState(Set<String> hostileTo) {
        this.hostileTo.addAll(hostileTo);
    }

    public Set<String> hostileTo() {
        return Set.copyOf(hostileTo);
    }

    public boolean isHostileTo(String factionId) {
        return hostileTo.contains(FactionManager.normalizeId(factionId));
    }

    public void setHostile(String factionId, boolean hostile) {
        String normalized = FactionManager.normalizeId(factionId);
        if (normalized.isEmpty()) {
            return;
        }
        if (hostile) {
            hostileTo.add(normalized);
        } else {
            hostileTo.remove(normalized);
        }
    }

    public static void applyStarterRelations(FactionManager manager) {
        manager.setHostile("pillagers", "villagers", true);
        manager.setHostile("pillagers", "player", true);
        manager.setHostile("villagers", "pillagers", true);
        manager.setHostile("player", "pillagers", true);
    }
}
