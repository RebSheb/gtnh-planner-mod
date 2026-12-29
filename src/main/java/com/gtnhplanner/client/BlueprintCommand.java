package com.gtnhplanner.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

import com.gtnhplanner.blueprint.Blueprint;
import com.gtnhplanner.blueprint.BlueprintBom;
import com.gtnhplanner.blueprint.BlueprintDiff;
import com.gtnhplanner.blueprint.BlueprintNames;
import com.gtnhplanner.blueprint.BlueprintSlice;
import com.gtnhplanner.blueprint.WorldScan;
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
        return "/" + COMMAND_NAME
            + " <list|load|export|diff|route|slice|bom|reload|legend|clear|layout|scan|schematic> [arg]";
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
            case "slice" -> slice(sender, arg(args, 1));
            case "bom" -> bom(sender);
            case "reload" -> reload(sender);
            case "legend" -> legend(sender);
            case "layout" -> layout(sender);
            case "scan" -> scan(sender);
            case "schematic" -> schematic(sender, arg(args, 1));
            case "clear" -> {
                BlueprintSession.clear();
                say(sender, EnumChatFormatting.GRAY, "Blueprint cleared.");
            }
            default -> say(sender, EnumChatFormatting.RED, getCommandUsage(sender));
        }
    }

    @Override
    public List addTabCompletionOptions(final ICommandSender sender, final String[] args) {
        if (args.length == 1) return getListOfStringsMatchingLastWord(
            args,
            "list",
            "load",
            "export",
            "diff",
            "route",
            "slice",
            "bom",
            "reload",
            "legend",
            "layout",
            "scan",
            "schematic",
            "clear");
        if (args.length == 2 && ("load".equals(args[0]) || "diff".equals(args[0]) || "export".equals(args[0]))) {
            final List<String> names = new ArrayList<>(BlueprintStore.list());
            return getListOfStringsMatchingLastWord(args, names.toArray(new String[0]));
        }
        if (args.length == 2 && "slice".equals(args[0])) {
            return getListOfStringsMatchingLastWord(args, "all", "up", "down");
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
            loadedSay(sender);
        } catch (final IOException e) {
            say(sender, EnumChatFormatting.RED, e.getMessage() == null ? "Could not load that file." : e.getMessage());
        }
    }

    private static void reload(final ICommandSender sender) {
        try {
            BlueprintSession.reload();
            say(sender, EnumChatFormatting.GREEN, "Reloaded " + BlueprintSession.fileName() + ".");
            loadedSay(sender);
        } catch (final IOException e) {
            say(sender, EnumChatFormatting.RED, e.getMessage() == null ? "Nothing to reload." : e.getMessage());
        }
    }

    private static void loadedSay(final ICommandSender sender) {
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
        else say(
            sender,
            EnumChatFormatting.AQUA,
            "Diff loaded for " + file
                + " (placeholders "
                + d.placeholders()
                    .size()
                + ", unloaded "
                + d.unloaded()
                    .size()
                + ").");
    }

    private static void route(final ICommandSender sender) {
        if (!BlueprintSession.loaded()) {
            say(sender, EnumChatFormatting.RED, "Load a blueprint first.");
            return;
        }
        final WorldScan.Report report = BlueprintSession.routeFromWorld();
        say(
            sender,
            EnumChatFormatting.GREEN,
            "AE2 routes updated (" + BlueprintSession.blueprint()
                .ae2Edges()
                .size() + " cables).");
        say(
            sender,
            report.truncated() || report.skippedUnloaded() > 0 ? EnumChatFormatting.YELLOW : EnumChatFormatting.GRAY,
            report.chat());
    }

    private static void slice(final ICommandSender sender, final String arg) {
        if (!BlueprintSession.loaded()) {
            say(sender, EnumChatFormatting.RED, "Load a blueprint first.");
            return;
        }
        final Minecraft mc = Minecraft.getMinecraft();
        final int playerY = mc.thePlayer == null ? 64 : (int) Math.floor(mc.thePlayer.posY);
        try {
            BlueprintSession.setSliceY(BlueprintSlice.apply(BlueprintSession.sliceY(), arg, playerY, 0, 255));
            say(sender, EnumChatFormatting.AQUA, BlueprintSlice.label(BlueprintSession.sliceY()));
        } catch (final IllegalArgumentException e) {
            say(sender, EnumChatFormatting.RED, "/gtnhbp slice <y|all|up|down>");
        }
    }

    private static void bom(final ICommandSender sender) {
        if (!BlueprintSession.loaded()) {
            say(sender, EnumChatFormatting.RED, "Load a blueprint first.");
            return;
        }
        final BlueprintBom.Report report = BlueprintBom.of(BlueprintSession.blueprint(), BlueprintSession.diff());
        if (report.empty()) {
            say(sender, EnumChatFormatting.GRAY, "Nothing to craft on this blueprint.");
            return;
        }
        say(sender, EnumChatFormatting.GOLD, "Materials (remaining / needed):");
        for (final BlueprintBom.Line line : report.craft()) {
            say(
                sender,
                line.remaining() == 0 ? EnumChatFormatting.DARK_GREEN : EnumChatFormatting.WHITE,
                "  " + line.remaining() + "/" + line.needed() + "  " + line.name());
        }
        if (!report.placeholders()
            .isEmpty()) {
            say(sender, EnumChatFormatting.GRAY, "Placeholders / verify ID:");
            for (final BlueprintBom.Line line : report.placeholders()) {
                say(
                    sender,
                    EnumChatFormatting.DARK_GRAY,
                    "  " + line.needed() + "  " + line.name() + "  (placeholder)");
            }
        }
        if (report.matchedSubtracted() > 0)
            say(sender, EnumChatFormatting.AQUA, "Subtracted " + report.matchedSubtracted() + " matched cell(s).");
    }

    private static void layout(final ICommandSender sender) {
        final String msg = com.gtnhplanner.blueprint.game.PlanHologram.layoutNow();
        say(sender, EnumChatFormatting.AQUA, msg == null ? "Could not lay the plan out." : msg);
    }

    private static void scan(final ICommandSender sender) {
        if (!BlueprintSession.loaded()) {
            say(sender, EnumChatFormatting.RED, "Load a blueprint first.");
            return;
        }
        BlueprintSession.scanLive();
        final BlueprintBom.Report report = BlueprintBom.of(BlueprintSession.blueprint(), BlueprintSession.diff());
        int missing = 0, wrong = 0, ok = 0;
        for (final BlueprintBom.Line line : report.craft()) {
            missing += line.remaining();
            ok += line.needed() - line.remaining();
        }
        if (!BlueprintSession.diff()
            .wrong()
            .isEmpty())
            wrong = BlueprintSession.diff()
                .wrong()
                .size();
        say(
            sender,
            EnumChatFormatting.AQUA,
            "World scan: " + ok + " built, " + missing + " missing, " + wrong + " wrong.");
    }

    private static void schematic(final ICommandSender sender, final String name) {
        if (!BlueprintSession.loaded()) {
            say(sender, EnumChatFormatting.RED, "Load a blueprint first.");
            return;
        }
        final String file = name != null ? name : BlueprintSession.fileName();
        if (file == null || !BlueprintNames.safe(file)) {
            say(sender, EnumChatFormatting.RED, "Need a safe name: /gtnhbp schematic <name>");
            return;
        }
        try {
            final var path = com.gtnhplanner.blueprint.game.SchematicExport.write(file, BlueprintSession.blueprint());
            say(sender, EnumChatFormatting.GREEN, "Wrote " + path.getFileName() + " (blocks this pack knows).");
        } catch (final IOException e) {
            say(sender, EnumChatFormatting.RED, e.getMessage() == null ? "Could not write schematic." : e.getMessage());
        }
    }

    private static void legend(final ICommandSender sender) {
        PlannerSettings.setBlueprintLegend(!PlannerSettings.blueprintLegend());
        say(
            sender,
            EnumChatFormatting.AQUA,
            PlannerSettings.blueprintLegend() ? "Blueprint legend on." : "Blueprint legend off.");
    }

    private static String arg(final String[] args, final int i) {
        return i < args.length ? args[i] : null;
    }

    private static void say(final ICommandSender sender, final EnumChatFormatting color, final String text) {
        sender.addChatMessage(new ChatComponentText(color + text));
    }
}
