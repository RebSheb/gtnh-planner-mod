package com.gtnhplanner.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.gtnhplanner.blueprint.Blueprint;
import com.gtnhplanner.blueprint.BlueprintDiff;
import com.gtnhplanner.blueprint.BlueprintNames;
import com.gtnhplanner.blueprint.game.BlueprintSession;
import com.gtnhplanner.blueprint.game.BlueprintStore;
import com.gtnhplanner.ui.PlannerSettings;

/**
 * Client-only file-drop blueprints: list, load, export, attach a diff sidecar, clear. Does not talk to any server.
 */
public class BlueprintCommand extends CommandBase {

    public static final String COMMAND_NAME = "gtnhbp";

    @Override
    public String getCommandName() {
        return COMMAND_NAME;
    }

    @Override
    public String getCommandUsage(final ICommandSender sender) {
        return "/" + COMMAND_NAME + " <list|load|export|diff|route|clear> [file]";
    }

    @Override
    public boolean canCommandSenderUseCommand(final ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(final ICommandSender sender, final String[] args) {
        if (args.length == 0) {
            say(sender, EnumChatFormatting.YELLOW, getCommandUsage(sender));
            return;
        }
        switch (args[0].toLowerCase()) {
            case "list" -> list(sender);
            case "load" -> load(sender, arg(args, 1));
            case "export" -> export(sender, arg(args, 1));
            case "diff" -> diff(sender, arg(args, 1));
            case "route" -> route(sender);
            case "clear" -> {
                BlueprintSession.clear();
                say(sender, EnumChatFormatting.GRAY, "Blueprint cleared.");
            }
            default -> say(sender, EnumChatFormatting.RED, getCommandUsage(sender));
        }
    }

    @Override
    public List addTabCompletionOptions(final ICommandSender sender, final String[] args) {
        if (args.length == 1)
            return getListOfStringsMatchingLastWord(args, "list", "load", "export", "diff", "route", "clear");
        if (args.length == 2 && ("load".equals(args[0]) || "diff".equals(args[0]) || "export".equals(args[0]))) {
            final List<String> names = new ArrayList<>(BlueprintStore.list());
            return getListOfStringsMatchingLastWord(args, names.toArray(new String[0]));
        }
        return null;
    }

    private static void list(final ICommandSender sender) {
        final List<String> names = BlueprintStore.list();
        if (names.isEmpty()) {
            say(sender, EnumChatFormatting.GRAY, "No blueprints in config/gtnhplanner/blueprints/");
            return;
        }
        say(sender, EnumChatFormatting.AQUA, names.size() + " blueprint(s):");
        for (final String name : names) {
            final boolean on = name.equals(BlueprintSession.fileName());
            say(sender, on ? EnumChatFormatting.GOLD : EnumChatFormatting.WHITE, "  " + name);
        }
        if (!PlannerSettings.blueprints())
            say(sender, EnumChatFormatting.YELLOW, "Hologram is off in the gear (In the world → Blueprints).");
    }

    private static void load(final ICommandSender sender, final String name) {
        if (name == null || !BlueprintNames.safe(name)) {
            say(sender, EnumChatFormatting.RED, "Need a safe file name: /gtnhbp load <file>");
            return;
        }
        try {
            BlueprintSession.load(name);
            final Blueprint b = BlueprintSession.blueprint();
            say(
                sender,
                EnumChatFormatting.GREEN,
                "Loaded " + b.meta()
                    .name()
                    + " ("
                    + b.nodes()
                        .size()
                    + " machines, "
                    + b.hatches()
                        .size()
                    + " hatches).");
            if (!BlueprintSession.diff()
                .empty()) say(sender, EnumChatFormatting.AQUA, "Diff sidecar applied.");
            if (!PlannerSettings.blueprints())
                say(sender, EnumChatFormatting.YELLOW, "Turn on Blueprints in the gear to see it in the world.");
        } catch (final IOException e) {
            say(sender, EnumChatFormatting.RED, e.getMessage() == null ? "Could not load that file." : e.getMessage());
        }
    }

    private static void export(final ICommandSender sender, final String name) {
        if (name == null || !BlueprintNames.safe(name)) {
            say(sender, EnumChatFormatting.RED, "Need a safe file name: /gtnhbp export <name>");
            return;
        }
        try {
            final Blueprint b = BlueprintSession.loaded() ? BlueprintSession.blueprint()
                : BlueprintSession.exportPlan(name);
            final var file = BlueprintStore.write(name, b);
            if (!BlueprintSession.loaded()) {
                BlueprintSession.load(name);
            }
            say(sender, EnumChatFormatting.GREEN, "Wrote " + file.getFileName());
        } catch (final IOException e) {
            say(sender, EnumChatFormatting.RED, e.getMessage() == null ? "Could not write that file." : e.getMessage());
        }
    }

    private static void diff(final ICommandSender sender, final String name) {
        final String file = name != null ? name : BlueprintSession.fileName();
        if (file == null || !BlueprintNames.safe(file)) {
            say(sender, EnumChatFormatting.RED, "Need a file: /gtnhbp diff <file>");
            return;
        }
        final BlueprintDiff d = BlueprintStore.readDiff(file);
        BlueprintSession.setDiff(d);
        if (d.empty()) say(sender, EnumChatFormatting.GRAY, "No diff sidecar for " + file + ".");
        else say(sender, EnumChatFormatting.AQUA, "Diff loaded for " + file + ".");
    }

    private static void route(final ICommandSender sender) {
        if (!BlueprintSession.loaded()) {
            say(sender, EnumChatFormatting.RED, "Load a blueprint first.");
            return;
        }
        BlueprintSession.routeFromWorld();
        say(
            sender,
            EnumChatFormatting.GREEN,
            "AE2 routes updated (" + BlueprintSession.blueprint()
                .ae2Edges()
                .size() + " cables).");
    }

    private static String arg(final String[] args, final int i) {
        return i < args.length ? args[i] : null;
    }

    private static void say(final ICommandSender sender, final EnumChatFormatting color, final String text) {
        sender.addChatMessage(new ChatComponentText(color + text));
    }
}
