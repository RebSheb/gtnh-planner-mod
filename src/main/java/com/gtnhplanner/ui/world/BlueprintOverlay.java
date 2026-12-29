package com.gtnhplanner.ui.world;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.gtnhplanner.blueprint.Blueprint;
import com.gtnhplanner.blueprint.Blueprint.Ae2Edge;
import com.gtnhplanner.blueprint.Blueprint.Block;
import com.gtnhplanner.blueprint.Blueprint.Hatch;
import com.gtnhplanner.blueprint.Blueprint.Node;
import com.gtnhplanner.blueprint.BlueprintBom;
import com.gtnhplanner.blueprint.BlueprintDiff;
import com.gtnhplanner.blueprint.BlueprintP2p;
import com.gtnhplanner.blueprint.BlueprintSlice;
import com.gtnhplanner.blueprint.DiffTint;
import com.gtnhplanner.blueprint.Vec3i;
import com.gtnhplanner.blueprint.ae2.Ae2CableType;
import com.gtnhplanner.blueprint.ae2.Ae2Color;
import com.gtnhplanner.blueprint.ae2.Ae2Edges;
import com.gtnhplanner.blueprint.game.BlueprintSession;
import com.gtnhplanner.blueprint.game.PlanHologram;
import com.gtnhplanner.ui.PlannerSettings;
import com.gtnhplanner.ui.theme.Hyb;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Optional hologram for a loaded blueprint: tinted ghosts, hatch seats, AE2 cable tubes. Does nothing when the gear
 * toggle is off or no file is loaded.
 */
public final class BlueprintOverlay {

    public static final BlueprintOverlay INSTANCE = new BlueprintOverlay();

    private static final int P2P = 0xEA80FC;
    private static final int GHOST = 0x80DEEA;

    private BlueprintOverlay() {}

    public static boolean on() {
        return PlannerSettings.blueprints() && BlueprintSession.loaded();
    }

    @SubscribeEvent
    public void onWorldUnload(final WorldEvent.Unload event) {
        if (event.world != null && event.world.isRemote) BlueprintSession.releaseWorld();
    }

    @SubscribeEvent
    public void onRenderWorld(final RenderWorldLastEvent event) {
        final Minecraft mc = Minecraft.getMinecraft();
        if (!on() || !BlueprintSession.drawable(mc)) return;
        final Blueprint b = BlueprintSession.blueprint();
        final BlueprintDiff diff = BlueprintSession.diff();
        final Map<Vec3i, DiffTint> tints = diff.index(b);
        boolean begun = false;
        try {
            WorldMarks.begin();
            begun = true;
            final Set<Vec3i> drawn = new HashSet<>();
            for (final Block block : b.blocks()) {
                final Vec3i w = b.world(block.position());
                if (!BlueprintSession.showsLayer(w.y())) continue;
                final DiffTint tint = tintOf(block, w, tints);
                if (tint == DiffTint.MATCHED && PlannerSettings.blueprintHideMatched()) continue;
                drawGhost(w, tint, block.placeholder());
                drawn.add(w);
            }
            for (final Map.Entry<Vec3i, DiffTint> e : tints.entrySet()) {
                final DiffTint tint = e.getValue();
                if (tint != DiffTint.OBSTACLE && tint != DiffTint.UNLOADED) continue;
                final Vec3i w = e.getKey();
                if (drawn.contains(w) || !BlueprintSession.showsLayer(w.y())) continue;
                drawGhost(w, tint, tint == DiffTint.PLACEHOLDER);
            }
            for (final Node node : b.nodes()) {
                final Vec3i w = b.world(node.position());
                if (!BlueprintSession.showsLayer(w.y())) continue;
                WorldMarks.outline(w.x(), w.y(), w.z(), Hyb.GOLD & 0xFFFFFF, 0.02f, 2f, 0.7f);
            }
            for (final Hatch hatch : b.hatches()) {
                final Vec3i w = b.world(hatch.position());
                if (!BlueprintSession.showsLayer(w.y())) continue;
                WorldMarks.outline(w.x(), w.y(), w.z(), 0xFFD54F, 0.03f, 2.2f, 0.9f);
            }
            for (final Blueprint.Constraint c : b.constraints()) drawConstraint(c);
            for (final Ae2Edge edge : b.ae2Edges()) drawCable(b, edge);
            for (final BlueprintP2p.Pair pair : BlueprintP2p.pairs(b)) {
                if (!BlueprintSession.showsLayer(
                    pair.a()
                        .y())
                    && !BlueprintSession.showsLayer(
                        pair.b()
                            .y()))
                    continue;
                WorldMarks.outlineDashed(
                    pair.a()
                        .x(),
                    pair.a()
                        .y(),
                    pair.a()
                        .z(),
                    P2P,
                    0.06f,
                    2.4f,
                    0.95f);
                WorldMarks.outlineDashed(
                    pair.b()
                        .x(),
                    pair.b()
                        .y(),
                    pair.b()
                        .z(),
                    P2P,
                    0.06f,
                    2.4f,
                    0.95f);
                WorldMarks.lineDashed(
                    pair.a()
                        .x() + 0.5,
                    pair.a()
                        .y() + 0.5,
                    pair.a()
                        .z() + 0.5,
                    pair.b()
                        .x() + 0.5,
                    pair.b()
                        .y() + 0.5,
                    pair.b()
                        .z() + 0.5,
                    P2P,
                    2.6f);
            }
            badges(b);
        } finally {
            if (begun) WorldMarks.end();
        }
    }

    private static DiffTint tintOf(final Block block, final Vec3i world, final Map<Vec3i, DiffTint> tints) {
        final DiffTint tint = tints.get(world);
        if (tint != null) return tint;
        return block.placeholder() ? DiffTint.PLACEHOLDER : null;
    }

    private static void drawGhost(final Vec3i w, @Nullable final DiffTint tint, final boolean placeholder) {
        final boolean dash = placeholder || tint != null && tint.dashed();
        final int rgb = tint == null ? (dash ? DiffTint.PLACEHOLDER.rgb() : GHOST) : tint.rgb();
        final float alpha = tint == DiffTint.OBSTACLE ? 0.35f : dash ? 0.10f : 0.18f;
        WorldMarks.fill(w.x(), w.y(), w.z(), rgb, alpha, 0.04f);
        if (dash) WorldMarks.outlineDashed(w.x(), w.y(), w.z(), rgb, 0.01f, 1.4f, 0.7f);
        else WorldMarks.outline(w.x(), w.y(), w.z(), rgb, 0.01f, 1.4f, tint == null ? 0.45f : 0.8f);
    }

    @SubscribeEvent
    public void onTick(final TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        PlanHologram.tick();
    }

    private static void drawConstraint(final Blueprint.Constraint c) {
        if (c.positions()
            .size() < 2) return;
        if (!"power_route".equals(c.kind())) return;
        final Vec3i a = c.positions()
            .get(0),
            b = c.positions()
                .get(
                    c.positions()
                        .size() - 1);
        if (!BlueprintSession.showsLayer(a.y()) && !BlueprintSession.showsLayer(b.y())) return;
        WorldMarks
            .lineDashed(a.x() + 0.5, a.y() + 0.5, a.z() + 0.5, b.x() + 0.5, b.y() + 0.5, b.z() + 0.5, 0xFFD54F, 2f);
    }

    private static void drawCable(final Blueprint b, final Ae2Edge edge) {
        final List<Vec3i> path = edge.path();
        if (path.isEmpty()) return;
        final Ae2Color color = Ae2Color.parse(edge.cableColor());
        final Ae2CableType type = Ae2CableType.parse(edge.cableType());
        final boolean warn = !edge.warnings()
            .isEmpty();
        final int rgb = warn ? 0xE53935 : color.rgb();
        final float inset = type == Ae2CableType.DENSE || type == Ae2CableType.P2P ? 0.18f
            : type == Ae2CableType.QUARTZ_FIBER ? 0.38f : 0.30f;
        for (final Vec3i local : path) {
            final Vec3i w = b.world(local);
            if (!BlueprintSession.showsLayer(w.y())) continue;
            WorldMarks.fill(w.x(), w.y(), w.z(), rgb, warn ? 0.45f : 0.28f, inset);
        }
        for (int i = 1; i < path.size(); i++) {
            final Vec3i a = b.world(path.get(i - 1)), c = b.world(path.get(i));
            if (!BlueprintSession.showsLayer(a.y()) && !BlueprintSession.showsLayer(c.y())) continue;
            final float width = type == Ae2CableType.DENSE || type == Ae2CableType.P2P ? 3.2f : 2.0f;
            WorldMarks.line(a.x() + 0.5, a.y() + 0.5, a.z() + 0.5, c.x() + 0.5, c.y() + 0.5, c.z() + 0.5, rgb, width);
        }
    }

    private static void badges(final Blueprint b) {
        final FontRenderer font = Hyb.font();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        try {
            for (final Ae2Edge edge : b.ae2Edges()) {
                if (edge.path()
                    .isEmpty()) continue;
                final Vec3i mid = b.world(
                    edge.path()
                        .get(
                            edge.path()
                                .size() / 2));
                if (!BlueprintSession.showsLayer(mid.y())) continue;
                final String cap = edge.capacity() <= 0 ? "0" : Integer.toString(edge.capacity());
                final String text = edge.channelsUsed() + "/" + cap;
                final Ae2Color color = Ae2Color.parse(edge.cableColor());
                final boolean warn = !edge.warnings()
                    .isEmpty();
                final String extra = Ae2Edges.badgeExtra(edge);
                final double d = WorldMarks.distance(mid.x(), mid.y(), mid.z());
                if (d > PlannerSettings.arRange()) continue;
                final float scale = (float) (0.012 * Math.max(1, d / 10));
                WorldMarks.beginPanel(mid.x() + 0.5, mid.y() + 1.15, mid.z() + 0.5, scale);
                try {
                    final int w = Math.max(font.getStringWidth(text), extra.isEmpty() ? 0 : font.getStringWidth(extra));
                    GL11.glDisable(GL11.GL_TEXTURE_2D);
                    Hyb.rect(-w / 2f - 3, -2, w + 6, extra.isEmpty() ? 12 : 22, 0xC0101114);
                    GL11.glEnable(GL11.GL_TEXTURE_2D);
                    font.drawString(text, -font.getStringWidth(text) / 2, 0, warn ? 0xFF8A80 : color.rgb());
                    if (!extra.isEmpty()) font.drawString(extra, -font.getStringWidth(extra) / 2, 10, 0xFFCC80);
                } finally {
                    WorldMarks.endPanel();
                }
            }
            for (final BlueprintP2p.Pair pair : BlueprintP2p.pairs(b)) {
                if (!BlueprintSession.showsLayer(
                    pair.a()
                        .y()))
                    continue;
                final double d = WorldMarks.distance(
                    pair.a()
                        .x(),
                    pair.a()
                        .y(),
                    pair.a()
                        .z());
                if (d > PlannerSettings.arRange()) continue;
                final float scale = (float) (0.012 * Math.max(1, d / 10));
                WorldMarks.beginPanel(
                    pair.a()
                        .x() + 0.5,
                    pair.a()
                        .y() + 1.2,
                    pair.a()
                        .z() + 0.5,
                    scale);
                try {
                    GL11.glEnable(GL11.GL_TEXTURE_2D);
                    font.drawString(pair.label(), -font.getStringWidth(pair.label()) / 2, 0, P2P);
                } finally {
                    WorldMarks.endPanel();
                }
            }
        } finally {
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
        }
    }

    @SubscribeEvent
    public void onHud(final RenderGameOverlayEvent.Post event) {
        if (event.type != RenderGameOverlayEvent.ElementType.ALL) return;
        final Minecraft mc = Minecraft.getMinecraft();
        if (!on() || !BlueprintSession.drawable(mc)) return;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        try {
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glColor4f(1, 1, 1, 1);
            final FontRenderer font = mc.fontRenderer;
            final ScaledResolution res = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
            final int x = 4;
            int y = 4;
            font.drawStringWithShadow(BlueprintSlice.label(BlueprintSession.sliceY()), x, y, 0xFFE082);
            y += 12;
            if (PlannerSettings.blueprintLegend() && res.getScaledWidth() >= 160) {
                y = swatch(font, x, y, DiffTint.MATCHED.rgb(), "matched");
                y = swatch(font, x, y, DiffTint.MISSING.rgb(), "missing");
                y = swatch(font, x, y, DiffTint.WRONG.rgb(), "wrong");
                y = swatch(font, x, y, DiffTint.OBSTACLE.rgb(), "obstacle");
                y = swatch(font, x, y, DiffTint.PLACEHOLDER.rgb(), "placeholder (dashed)");
                y = swatch(font, x, y, DiffTint.UNLOADED.rgb(), "unloaded chunk");
                y = swatch(font, x, y, 0x3C44AA, "8 ch covered/smart");
                y = swatch(font, x, y, 0x3C44AA, "32 ch dense (thicker)");
                y = swatch(font, x, y, 0xE53935, "mixed colour / overload");
                y = swatch(font, x, y, P2P, "P2P pair");
                font.drawStringWithShadow("planned channels only", x, y, 0xB0BEC5);
                y += 12;
            }
            final BlueprintBom.Report bom = BlueprintBom.of(BlueprintSession.blueprint(), BlueprintSession.diff());
            int shown = 0;
            for (final BlueprintBom.Line line : bom.craft()) {
                if (line.remaining() <= 0) continue;
                font.drawStringWithShadow(line.remaining() + "/" + line.needed() + "  " + line.name(), x, y, 0xFFE082);
                y += 10;
                if (++shown >= 8) break;
            }
            if (shown == 0 && BlueprintSession.liveDiff()) {
                font.drawStringWithShadow("Build list: nothing left", x, y, 0x81C784);
            }
        } finally {
            GL11.glPopAttrib();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }

    private static int swatch(final FontRenderer font, final int x, final int y, final int rgb, final String label) {
        font.drawStringWithShadow("■ " + label, x, y, rgb | 0xFF000000);
        return y + 10;
    }

    @SubscribeEvent
    public void onMouse(final InputEvent.MouseInputEvent event) {
        if (!on() || !Mouse.getEventButtonState() || Mouse.getEventButton() != 1) return;
        final Minecraft mc = Minecraft.getMinecraft();
        if (!BlueprintSession.drawable(mc) || mc.currentScreen != null) return;
        final Vec3i hit = lookedHatch(mc);
        if (hit == null) return;
        mc.displayGuiScreen(new HatchPickerGui(hit, BlueprintSession.hatchAt(hit)));
    }

    @Nullable
    private static Vec3i lookedHatch(final Minecraft mc) {
        final MovingObjectPosition mop = mc.objectMouseOver;
        Vec3i look = null;
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK)
            look = new Vec3i(mop.blockX, mop.blockY, mop.blockZ);
        final Blueprint b = BlueprintSession.blueprint();
        Vec3i best = null;
        int bestD = 3;
        for (final Hatch h : b.hatches()) {
            final Vec3i w = b.world(h.position());
            if (!BlueprintSession.showsLayer(w.y())) continue;
            if (look != null && look.equals(w)) return w;
            if (look == null) continue;
            final int d = look.manhattan(w);
            if (d < bestD) {
                bestD = d;
                best = w;
            }
        }
        return best;
    }
}
