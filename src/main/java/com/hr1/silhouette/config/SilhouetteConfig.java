package com.hr1.silhouette.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class SilhouetteConfig {
    private static final Path CONFIG_PATH = FabricLoader.getInstance().getConfigDir().resolve("silhouette-client.properties");
    private static final Object LOCK = new Object();

    private static boolean loaded;
    private static SilhouetteLanguage language = SilhouetteLanguage.RU;
    private static boolean introAcknowledged;

    private SilhouetteConfig() {
    }

    public static void load() {
        synchronized (LOCK) {
            if (loaded) {
                return;
            }

            Properties properties = new Properties();
            if (Files.exists(CONFIG_PATH)) {
                try (InputStream input = Files.newInputStream(CONFIG_PATH)) {
                    properties.load(input);
                } catch (IOException ignored) {
                    // Best effort only.
                }
            }

            language = SilhouetteLanguage.fromCode(properties.getProperty("language"));
            introAcknowledged = Boolean.parseBoolean(properties.getProperty("introAcknowledged", "false"));
            loaded = true;
        }
    }

    public static SilhouetteLanguage language() {
        ensureLoaded();
        return language;
    }

    public static boolean introAcknowledged() {
        ensureLoaded();
        return introAcknowledged;
    }

    public static void selectLanguageAndAcknowledge(SilhouetteLanguage next) {
        ensureLoaded();
        language = next == null ? SilhouetteLanguage.RU : next;
        introAcknowledged = true;
        save();
    }

    public static void save() {
        ensureLoaded();

        Properties properties = new Properties();
        properties.setProperty("language", language.code());
        properties.setProperty("introAcknowledged", Boolean.toString(introAcknowledged));

        try {
            Files.createDirectories(CONFIG_PATH.getParent());
            try (OutputStream output = Files.newOutputStream(CONFIG_PATH)) {
                properties.store(output, "Silhouette client settings");
            }
        } catch (IOException ignored) {
            // Best effort only.
        }
    }

    private static void ensureLoaded() {
        if (!loaded) {
            load();
        }
    }
}
