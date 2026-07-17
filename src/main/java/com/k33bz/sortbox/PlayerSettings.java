package com.k33bz.sortbox;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-player sort preferences, persisted to {@code config/sortbox_players.json}.
 * Saved eagerly on every change — the file is tiny and writes are rare (command use only).
 */
public final class PlayerSettings {

    public static final String MODE_ALPHA = "alpha";
    public static final String MODE_ID = "id";

    public static final class Settings {
        /** {@link #MODE_ALPHA} (display name) or {@link #MODE_ID} (registry id). */
        public String mode = MODE_ALPHA;
        /** Combine partial stacks of identical items when sorting. */
        public boolean merge = true;
        /** On chest sort, pull matching items in from the player's main inventory. */
        public boolean stack = false;
        /** One-time join hint already sent. */
        public boolean hinted = false;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, Settings> byUuid = new ConcurrentHashMap<>();

    private PlayerSettings() {
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("sortbox_players.json");
    }

    public static Settings of(ServerPlayer player) {
        return byUuid.computeIfAbsent(player.getUUID().toString(), u -> new Settings());
    }

    public static void load() {
        try {
            if (Files.exists(path())) {
                Map<String, Settings> read = GSON.fromJson(Files.readString(path()),
                        new TypeToken<Map<String, Settings>>() {
                        }.getType());
                if (read != null) {
                    byUuid = new ConcurrentHashMap<>(read);
                }
            }
        } catch (Exception e) {
            Sortbox.LOGGER.warn("[sortbox] could not read player settings, starting fresh", e);
        }
    }

    public static synchronized void save() {
        try {
            Files.writeString(path(), GSON.toJson(byUuid));
        } catch (IOException e) {
            Sortbox.LOGGER.warn("[sortbox] could not save player settings", e);
        }
    }
}
