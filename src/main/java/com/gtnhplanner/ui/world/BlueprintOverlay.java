package com.gtnhplanner.ui.world;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.util.MovingObjectPosition;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import com.gtnhplanner.blueprint.Blueprint;
import com.gtnhplanner.blueprint.Blueprint.Ae2Edge;
import com.gtnhplanner.blueprint.Blueprint.Block;
import com.gtnhplanner.blueprint.Blueprint.Hatch;
import com.gtnhplanner.blueprint.Blueprint.Node;
import com.gtnhplanner.blueprint.BlueprintDiff;
import com.gtnhplanner.blueprint.DiffTint;
import com.gtnhplanner.blueprint.Vec3i;
import com.gtnhplanner.blueprint.ae2.Ae2CableType;
import com.gtnhplanner.blueprint.ae2.Ae2Color;
import com.gtnhplanner.blueprint.game.BlueprintSession;
import com.gtnhplanner.ui.PlannerSettings;
import com.gtnhplanner.ui.theme.Hyb;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;

/**
 * Optional hologram for a loaded blueprint: tinted ghosts, hatch seats, AE2 cable tubes. Does nothing when the gear
 * toggle is off or no file is loaded.
 */
public final class BlueprintOverlay {

    public static final BlueprintOverlay INSTANCE = new BlueprintOverlay();

    private BlueprintOverlay() {}

    public static boolean on() {
        return PlannerSettings.blueprints() && BlueprintSession.loaded();
    }

    @SubscribeEvent
    public void onRenderWorld(final RenderWorldLastEvent event) {
        if (!on() || Minecraft.getMinecraft().theWorld == null) return;
        final Blueprint b = BlueprintSession.blueprint();
        final BlueprintDiff diff = BlueprintSession.diff();
        final Map<Vec3i, DiffTint> tints = diff.index();
        WorldMarks.begin();
        for (final Block block : b.blocks()) {
            final Vec3i w = b.world(block.position());
            final DiffTint tint = tints.get(w);
            if (tint == DiffTint.MATCHED && PlannerSettings.blueprintHideMatched()) continue;
            final int rgb = tint == null ? 0x80DEEA : tint.rgb();
            final float alpha = tint == DiffTint.OBSTACLE ? 0.35f : 0.18f;
            WorldMarks.fill(w.x(), w.y(), w.z(), rgb, alpha, 0.04f);
            WorldMarks.outline(w.x(), w.y(), w.z(), rgb, 0.01f, 1.4f, tint == null ? 0.45f : 0.8f);
        }
        for (final Node node : b.nodes()) {
            final Vec3i w = b.world(node.position());
            WorldMarks.outline(w.x(), w.y(), w.z(), Hyb.GOLD & 0xFFFFFF, 0.02f, 2f, 0.7f);
        }
        for (final Hatch hatch : b.hatches()) {
            final Vec3i w = b.world(hatch.position());
            WorldMarks.outline(w.x(), w.y(), w.z(), 0xFFD54F, 0.03f, 2.2f, 0.9f);
        }
        for (final Ae2Edge edge : b.ae2Edges()) drawCable(b, edge);
        WorldMarks.end();
        badges(b);
    }

    private static void drawCable(final Blueprint b, final Ae2Edge edge) {
        final List<Vec3i> path = edge.path();
        if (path.isEmpty()) return;
        final Ae2Color color = Ae2Color.parse(edge.cableColor());
        final Ae2CableType type = Ae2CableType.parse(edge.cableType());
        final boolean warn = !edge.warnings()
            .isEmpty();
        final int rgb = warn ? 0xE53935 : color.rgb();
        final float inset = type == Ae2CableType.DENSE ? 0.22f : type == Ae2CableType.QUARTZ_FIBER ? 0.38f : 0.30f;
        for (final Vec3i local : path) {
            final Vec3i w = b.world(local);
            WorldMarks.fill(w.x(), w.y(), w.z(), rgb, warn ? 0.45f : 0.28f, inset);
        }
        for (int i = 1; i < path.size(); i++) {
            final Vec3i a = b.world(path.get(i - 1)), c = b.world(path.get(i));
            WorldMarks.line(a.x() + 0.5, a.y() + 0.5, a.z() + 0.5, c.x() + 0.5, c.y() + 0.5, c.z() + 0.5, rgb, 2.2f);
        }
    }

    private static void badges(final Blueprint b) {
        final FontRenderer font = Hyb.font();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        for (final Ae2Edge edge : b.ae2Edges()) {
            if (edge.path()
                .isEmpty()) continue;
            final Vec3i mid = b.world(
                edge.path()
                    .get(
                        edge.path()
                            .size() / 2));
            final String cap = edge.capacity() <= 0 ? "0" : Integer.toString(edge.capacity());
            final String text = edge.channelsUsed() + "/" + cap;
            final Ae2Color color = Ae2Color.parse(edge.cableColor());
            final boolean warn = !edge.warnings()
                .isEmpty();
            final String extra = extra(edge);
            final double d = WorldMarks.distance(mid.x(), mid.y(), mid.z());
            if (d > PlannerSettings.arRange()) continue;
            final float scale = (float) (0.012 * Math.max(1, d / 10));
            WorldMarks.beginPanel(mid.x() + 0.5, mid.y() + 1.15, mid.z() + 0.5, scale);
            final int w = Math.max(font.getStringWidth(text), extra.isEmpty() ? 0 : font.getStringWidth(extra));
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            Hyb.rect(-w / 2f - 3, -2, w + 6, extra.isEmpty() ? 12 : 22, 0xC0101114);
            GL11.glEnable(GL11.GL_TEXTURE_2D);
            font.drawString(text, -font.getStringWidth(text) / 2, 0, warn ? 0xFF8A80 : color.rgb());
            if (!extra.isEmpty()) font.drawString(extra, -font.getStringWidth(extra) / 2, 10, 0xFFCC80);
            WorldMarks.endPanel();
        }
        GL11.glDisable(GL11.GL_TEXTURE_2D);
    }

    private static String extra(final Ae2Edge edge) {
        final StringBuilder s = new StringBuilder();
        if (edge.subnetId() != null && !edge.subnetId()
            .isEmpty()) s.append(edge.subnetId());
        for (final String w : edge.warnings()) {
            if (s.length() > 0) s.append(' ');
            if ("p2p".equals(w)) s.append("P2P 2→32");
            else if ("mixed-colour".equals(w)) s.append("colour!");
            else if ("unreachable".equals(w)) s.append("no path");
            else if ("overload".equals(w)) s.append("overload");
            else if ("dense".equals(w)) s.append("dense");
        }
        return s.toString();
    }

    @SubscribeEvent
    public void onMouse(final InputEvent.MouseInputEvent event) {
        if (!on() || !Mouse.getEventButtonState() || Mouse.getEventButton() != 1) return;
        final Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null || mc.thePlayer == null) return;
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
