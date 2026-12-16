package com.example.coinbow;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class CoinSettings {
    public enum Mode { NEAREST_MOB, NEAREST_PLAYER, SPECIFIC_PLAYER }

    public static final class Entry {
        public Mode mode = Mode.NEAREST_MOB;
        public UUID target = null;
        public String targetName = "";
    }

    private static final Map<UUID, Entry> SETTINGS = new HashMap<>();

    private CoinSettings() {}

    public static Entry get(UUID player) {
        return SETTINGS.computeIfAbsent(player, k -> new Entry());
    }
}
