package dev.smparsenal.core;

import java.util.Locale;
import java.util.Optional;

/** The three horns. Minecraft-free on purpose. */
public enum HornType {
    NUKE("nuke", "Nuke Horn", "red", "Layered TNT bombardment", "ponder_goat_horn"),
    SEEK("seek", "Seek", "dark_gray", "Wither Horn", "seek_goat_horn"),
    CALL("call", "Call", "gold", "Orbital Cannons Horn", "call_goat_horn");

    public final String id;
    public final String displayName;
    public final String color;
    public final String subtitle;
    public final String instrument;

    HornType(String id, String displayName, String color, String subtitle, String instrument) {
        this.id = id;
        this.displayName = displayName;
        this.color = color;
        this.subtitle = subtitle;
        this.instrument = instrument;
    }

    public static Optional<HornType> byId(String id) {
        if (id == null) return Optional.empty();
        String s = id.toLowerCase(Locale.ROOT);
        for (HornType t : values()) if (t.id.equals(s)) return Optional.of(t);
        return Optional.empty();
    }
}
