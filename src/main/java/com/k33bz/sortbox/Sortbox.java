package com.k33bz.sortbox;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Sortbox — server-side chest and inventory sorting for vanilla clients.
 *
 * <p>Double-click an empty slot (empty cursor) in a chest, barrel, shulker box, ender chest,
 * or your own inventory to sort that section. {@code /sort} picks alpha vs registry-id order
 * and toggles stack merging and quick-stack. No client mod involved: the gesture arrives as
 * ordinary click packets and the rearranged slots go back through the normal menu sync.</p>
 */
public class Sortbox implements ModInitializer {

    public static final Logger LOGGER = LoggerFactory.getLogger("sortbox");
    public static SortboxConfig CONFIG = new SortboxConfig();

    @Override
    public void onInitialize() {
        CONFIG = SortboxConfig.load();
        PlayerSettings.load();
        SortboxCommands.register();

        if (CONFIG.hintOnJoin) {
            ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
                PlayerSettings.Settings s = PlayerSettings.of(handler.getPlayer());
                if (s.hinted) {
                    return;
                }
                s.hinted = true;
                PlayerSettings.save();
                handler.getPlayer().sendSystemMessage(Component.literal(
                                "Tip: double-click an empty slot in a chest (or your inventory) to sort it. "
                                        + "/sort for options.")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
            });
        }

        LOGGER.info("[sortbox] ready — double-click an empty slot to sort");
    }
}
