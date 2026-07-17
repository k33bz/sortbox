package com.k33bz.sortbox;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * Preference surface (permission 0). Commands can't be typed while a chest is open, so these
 * set the saved per-player settings; the double-click gesture applies them:
 * <ul>
 *   <li>{@code /sort} — show current settings + the gesture reminder.</li>
 *   <li>{@code /sort alpha | id} — sort order: display name vs registry id.</li>
 *   <li>{@code /sort merge on|off} — combine partial stacks of identical items when sorting.</li>
 *   <li>{@code /sort stack on|off} — quick-stack matching items from inventory into the chest.</li>
 * </ul>
 */
public final class SortboxCommands {

    private SortboxCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("sort")
                    .executes(SortboxCommands::status)
                    .then(Commands.literal("alpha").executes(ctx -> setMode(ctx, PlayerSettings.MODE_ALPHA)))
                    .then(Commands.literal("id").executes(ctx -> setMode(ctx, PlayerSettings.MODE_ID)))
                    .then(toggle("merge", (s, v) -> s.merge = v))
                    .then(toggle("stack", (s, v) -> s.stack = v)));
        });
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> toggle(
            String name, BiConsumer<PlayerSettings.Settings, Boolean> apply) {
        return Commands.literal(name)
                .then(Commands.literal("on").executes(ctx -> setToggle(ctx, name, apply, true)))
                .then(Commands.literal("off").executes(ctx -> setToggle(ctx, name, apply, false)));
    }

    private static ServerPlayer playerOrFail(CommandContext<CommandSourceStack> ctx) {
        if (ctx.getSource().getEntity() instanceof ServerPlayer player) {
            return player;
        }
        ctx.getSource().sendFailure(Component.literal("Players only."));
        return null;
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = playerOrFail(ctx);
        if (player == null) {
            return 0;
        }
        PlayerSettings.Settings s = PlayerSettings.of(player);
        ctx.getSource().sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                        "Sort: %s order · merge %s · quick-stack %s",
                        s.mode, s.merge ? "ON" : "OFF", s.stack ? "ON" : "OFF"))
                .withStyle(ChatFormatting.GOLD), false);
        ctx.getSource().sendSuccess(() -> Component.literal(
                        "Double-click an empty slot in a chest or your inventory to sort. "
                                + "/sort alpha|id · /sort merge on|off · /sort stack on|off")
                .withStyle(ChatFormatting.GRAY), false);
        return 1;
    }

    private static int setMode(CommandContext<CommandSourceStack> ctx, String mode) {
        ServerPlayer player = playerOrFail(ctx);
        if (player == null) {
            return 0;
        }
        PlayerSettings.of(player).mode = mode;
        PlayerSettings.save();
        ctx.getSource().sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                        "Sort order: %s (%s).", mode,
                        PlayerSettings.MODE_ALPHA.equals(mode) ? "by display name" : "by registry id"))
                .withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    private static int setToggle(CommandContext<CommandSourceStack> ctx, String name,
                                 BiConsumer<PlayerSettings.Settings, Boolean> apply, boolean value) {
        ServerPlayer player = playerOrFail(ctx);
        if (player == null) {
            return 0;
        }
        apply.accept(PlayerSettings.of(player), value);
        PlayerSettings.save();
        ctx.getSource().sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
                "%s %s.", "merge".equals(name) ? "Stack merging" : "Quick-stack",
                value ? "ON" : "OFF")).withStyle(ChatFormatting.GOLD), false);
        return 1;
    }
}
