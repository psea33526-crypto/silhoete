package com.hr1.silhouette.config;

import java.util.Locale;

public enum SilhouetteLanguage {
    RU("ru", "Русский"),
    EN("en", "English");

    private final String code;
    private final String displayName;

    SilhouetteLanguage(String code, String displayName) {
        this.code = code;
        this.displayName = displayName;
    }

    public String code() {
        return code;
    }

    public String displayName() {
        return displayName;
    }

    public static SilhouetteLanguage fromCode(String code) {
        if (code == null || code.isBlank()) {
            return RU;
        }

        String normalized = code.toLowerCase(Locale.ROOT);
        for (SilhouetteLanguage language : values()) {
            if (language.code.equals(normalized)) {
                return language;
            }
        }

        return RU;
    }
}
