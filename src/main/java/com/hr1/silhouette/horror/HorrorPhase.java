package com.hr1.silhouette.horror;

import java.util.Locale;

public enum HorrorPhase {
    IDLE("idle", 0),
    INVITED("invited", 0),
    PASSIVE_OBSERVATION("passive_observation", 1),
    CONSTRUCTION("construction", 1),
    INTERACTION("interaction", 2),
    FULL_AGGRESSION("full_aggression", 3),
    ROLE_SWAPPED("role_swapped", 0);

    private final String wireName;
    private final int fearDrip;

    HorrorPhase(String wireName, int fearDrip) {
        this.wireName = wireName;
        this.fearDrip = fearDrip;
    }

    public String wireName() {
        return wireName;
    }

    public int fearDrip() {
        return fearDrip;
    }

    public boolean isActive() {
        return this != IDLE;
    }

    public boolean blocksEscape() {
        return ordinal() >= INTERACTION.ordinal();
    }

    public static HorrorPhase tryParse(String value) {
        if (value == null) {
            return null;
        }

        return switch (value.toLowerCase(Locale.ROOT)) {
            case "idle" -> IDLE;
            case "invite", "invited", "invitation" -> INVITED;
            case "observe", "observing", "passive", "passive_observation", "passiveobservation" -> PASSIVE_OBSERVATION;
            case "construct", "construction", "builder", "build", "zero", "zero_layer", "layer_zero", "zerolayer" -> CONSTRUCTION;
            case "interaction", "interact", "return", "returning" -> INTERACTION;
            case "aggression", "aggressive", "hunt", "hunting", "full_aggression", "fullaggression" -> FULL_AGGRESSION;
            case "swap", "swapped", "role_swapped", "roleswapped" -> ROLE_SWAPPED;
            default -> null;
        };
    }

    public static HorrorPhase fromWireName(String value) {
        HorrorPhase phase = tryParse(value);
        return phase != null ? phase : IDLE;
    }
}
