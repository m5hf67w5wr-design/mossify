package com.cc.mossify;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record MossifyConfig(
        boolean enableMoss,
        double mossSpeedMultiplier,
        boolean enableCracking,
        double crackSpeedMultiplier,
        boolean enableVines,
        double vineSpeedMultiplier
) {
    private static final String FILE_NAME = "mossify.properties";

    public static MossifyConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        Properties props = new Properties();

        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path)) {
                props.load(reader);
            } catch (IOException ignored) {
            }
        }

        MossifyConfig config = new MossifyConfig(
                parseBoolean(props, "enableMoss", true),
                parseMultiplier(props, "mossSpeedMultiplier", 1.0),
                parseBoolean(props, "enableCracking", true),
                parseMultiplier(props, "crackSpeedMultiplier", 1.0),
                parseBoolean(props, "enableVines", true),
                parseMultiplier(props, "vineSpeedMultiplier", 1.0)
        );

        props.setProperty("enableMoss", Boolean.toString(config.enableMoss()));
        props.setProperty("mossSpeedMultiplier", Double.toString(config.mossSpeedMultiplier()));
        props.setProperty("enableCracking", Boolean.toString(config.enableCracking()));
        props.setProperty("crackSpeedMultiplier", Double.toString(config.crackSpeedMultiplier()));
        props.setProperty("enableVines", Boolean.toString(config.enableVines()));
        props.setProperty("vineSpeedMultiplier", Double.toString(config.vineSpeedMultiplier()));

        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                props.store(writer,
                        "Mossify configuration. 1.0 = default speed, 0.5 = half speed, 2.0 = double speed. Restart Minecraft after editing.");
            }
        } catch (IOException ignored) {
        }

        return config;
    }

    private static boolean parseBoolean(Properties props, String key, boolean fallback) {
        String value = props.getProperty(key);
        return value == null ? fallback : Boolean.parseBoolean(value.trim());
    }

    private static double parseMultiplier(Properties props, String key, double fallback) {
        String value = props.getProperty(key);
        if (value == null) return fallback;

        try {
            double parsed = Double.parseDouble(value.trim());
            if (!Double.isFinite(parsed)) return fallback;
            return Math.max(0.0, Math.min(parsed, 100.0));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
