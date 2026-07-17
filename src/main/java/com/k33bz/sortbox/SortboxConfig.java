package com.k33bz.sortbox;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * GSON-backed server config, written to {@code config/sortbox.json} on first run.
 * Per-player preferences live in {@link PlayerSettings}, not here.
 */
public class SortboxConfig {

    /** Two clicks on the same empty slot within this window count as the sort gesture. */
    public int doubleClickWindowMs = 400;

    /** Send the one-time gesture hint the first time a player joins. */
    public boolean hintOnJoin = true;

    // ------------------------------------------------------------------

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("sortbox.json");
    }

    public static SortboxConfig load() {
        SortboxConfig cfg = null;
        try {
            if (Files.exists(path())) {
                cfg = GSON.fromJson(Files.readString(path()), SortboxConfig.class);
            }
        } catch (Exception e) {
            Sortbox.LOGGER.warn("[sortbox] could not read config, using defaults", e);
        }
        if (cfg == null) {
            cfg = new SortboxConfig();
        }
        cfg.save(); // write back so new knobs appear in the file
        return cfg;
    }

    public void save() {
        try {
            Files.writeString(path(), GSON.toJson(this));
        } catch (IOException e) {
            Sortbox.LOGGER.warn("[sortbox] could not save config", e);
        }
    }
}
