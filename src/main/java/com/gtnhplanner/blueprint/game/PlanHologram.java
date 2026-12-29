package com.gtnhplanner.blueprint.game;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.gtnhplanner.blueprint.Blueprint;
import com.gtnhplanner.blueprint.BlueprintNames;
import com.gtnhplanner.blueprint.Blueprints;
import com.gtnhplanner.blueprint.HatchAssign;
import com.gtnhplanner.blueprint.HatchRole;
import com.gtnhplanner.blueprint.LiveDiff;
import com.gtnhplanner.blueprint.PipeRoutes;
import com.gtnhplanner.blueprint.PlanBlueprint;
import com.gtnhplanner.blueprint.PlanLayout;
import com.gtnhplanner.blueprint.Vec3i;
import com.gtnhplanner.blueprint.WorldScan;
import com.gtnhplanner.data.flowchart.Graph;
import com.gtnhplanner.data.flowchart.Node;
import com.gtnhplanner.data.flowchart.Plan;
import com.gtnhplanner.logistics.HatchKind;
import com.gtnhplanner.ui.Planner;
import com.gtnhplanner.ui.PlannerSettings;
import com.gtnhplanner.ui.gt.StructureGhosts;
import com.gtnhplanner.ui.world.PlanSnapshot;
import com.gtnhplanner.ui.world.WorldLinks;
import com.gtnhplanner.ui.world.WorldView;

/**
 * Lays the open plan out in the world as holograms: existing placements stay, the rest follow the board, hatches are
 * picked from each structure's seats, AE2 and pipes are routed off the render thread.
 */
public final class PlanHologram {

    private static final ExecutorService ROUTER = Executors.newSingleThreadExecutor(r -> {
        final Thread t = new Thread(r, "gtnhplanner-plan-route");
        t.setDaemon(true);
        return t;
    });

    private static boolean pending;
    private static int ghostAt;
    private static int liveTick;
    @Nullable
    private static Future<Blueprint> routeJob;
    private static final Map<Vec3i, Integer> seatBits = new HashMap<>();

    private PlanHologram() {}

    public static int seatBits(final Vec3i world) {
        final Integer bits = seatBits.get(world);
        return bits == null ? 0 : bits;
    }

    /** Close the planner if it is open, then lay the plan out on the next tick. */
    public static void requestFromPlan() {
        pending = true;
        final Minecraft mc = Minecraft.getMinecraft();
        if (mc != null && Planner.isPlanner(mc.currentScreen)) mc.displayGuiScreen(null);
    }

    public static void tick() {
        if (pending) {
            pending = false;
            final String msg = layoutNow();
            if (msg != null) WorldView.say(msg);
        }
        fillOneGhost();
        collectRoute();
        if (PlannerSettings.blueprintLiveScan() && BlueprintSession.loaded() && BlueprintSession.liveDiff()) {
            liveTick++;
            if (liveTick % 40 == 0) BlueprintSession.scanLive();
        }
    }

    @Nullable
    public static String layoutNow() {
        final Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || mc.theWorld == null || mc.thePlayer == null) return "No world.";
        final Plan plan = Plan.loaded();
        final PlanSnapshot snap = PlanSnapshot.latest();
        if (plan == null || snap == null
            || snap.cards()
                .isEmpty())
            return "Open a plan first.";
        final Graph graph = snap.graph();
        if (graph == null) return "Open a plan first.";
        final int dim = mc.theWorld.provider.dimensionId;
        final Blueprint.Origin origin = lookOrigin(mc, dim);
        final boolean preferMe = PlannerSettings.blueprintPreferMe();
        final List<PlanLayout.Machine> machines = new ArrayList<>();
        final Map<String, Node> nodes = new HashMap<>();
        for (final PlanSnapshot.Card card : snap.cards()) {
            final Node node = graph.nodes.get(card.id());
            if (node == null) continue;
            nodes.put(
                card.id()
                    .toString(),
                node);
            machines.add(machineOf(card, node, dim, preferMe));
        }
        if (machines.isEmpty()) return "This plan has no machines.";
        final PlanLayout.Result laid = PlanLayout.arrange(machines, origin);
        final List<WorldLinks.Place> places = new ArrayList<>();
        for (final PlanLayout.Placed p : laid.machines()) {
            final Node node = nodes.get(p.id());
            if (node == null) continue;
            if (!node.worldLinks.isEmpty()) continue;
            places.add(
                new WorldLinks.Place(
                    node,
                    laid.origin()
                        .dimension(),
                    laid.origin()
                        .x()
                        + p.local()
                            .x(),
                    laid.origin()
                        .y()
                        + p.local()
                            .y(),
                    laid.origin()
                        .z()
                        + p.local()
                            .z(),
                    p.facing()
                        .index(),
                    p.size()));
        }
        if (!places.isEmpty()) WorldLinks.assignAll(graph, places);
        final Set<Vec3i> occupied = new HashSet<>();
        final List<PipeRoutes.Stop> stops = new ArrayList<>();
        for (final PlanLayout.Placed p : laid.machines()) {
            final Vec3i world = new Vec3i(
                laid.origin()
                    .x()
                    + p.local()
                        .x(),
                laid.origin()
                    .y()
                    + p.local()
                        .y(),
                laid.origin()
                    .z()
                    + p.local()
                        .z());
            occupied.add(world);
            stops.add(new PipeRoutes.Stop(p.id(), world, p.facing(), p.hatches()));
        }
        final List<PipeRoutes.Link> links = pipeLinks(snap);
        final List<PipeRoutes.Run> pipes = PipeRoutes.route(stops, links, occupied);
        Blueprint blueprint = PlanBlueprint.assemble(snap.planName(), graph.planId(), laid, pipes, List.of());
        rememberSeats(blueprint, laid);
        blueprint = withPowerConstraints(blueprint, snap, laid);
        final String file = safeName(snap.planName());
        try {
            BlueprintStore.write(file, blueprint);
            BlueprintSession.loadFromPlan(file, blueprint, true);
        } catch (final IOException e) {
            BlueprintSession.loadFromPlan(file, blueprint, true);
        }
        PlannerSettings.setBlueprints(true);
        ghostAt = 0;
        queueRoute();
        return "Laid out " + laid.machines()
            .size() + " machines. Sneak+R turns, G moves, Del removes. Right-click a hatch to change it.";
    }

    public static Blueprint exportCurrent() {
        final PlanSnapshot snap = PlanSnapshot.latest();
        if (snap == null) return BlueprintSession.blueprint();
        final Minecraft mc = Minecraft.getMinecraft();
        final int dim = mc.theWorld == null ? 0 : mc.theWorld.provider.dimensionId;
        final List<PlanLayout.Machine> machines = new ArrayList<>();
        final Graph graph = snap.graph();
        if (graph == null) return BlueprintSession.blueprint();
        for (final PlanSnapshot.Card card : snap.cards()) {
            final Node node = graph.nodes.get(card.id());
            if (node == null) continue;
            machines.add(machineOf(card, node, dim, PlannerSettings.blueprintPreferMe()));
        }
        final PlanLayout.Result laid = PlanLayout.arrange(machines, lookOrigin(mc, dim));
        return PlanBlueprint.assemble(snap.planName(), graph.planId(), laid, List.of(), List.of());
    }

    private static void fillOneGhost() {
        if (!BlueprintSession.loaded() || !BlueprintSession.fromPlan()) return;
        final Blueprint b = BlueprintSession.blueprint();
        if (b.nodes()
            .isEmpty()) return;
        final int i = ghostAt % b.nodes()
            .size();
        ghostAt++;
        final Blueprint.Node n = b.nodes()
            .get(i);
        final PlanSnapshot snap = PlanSnapshot.latest();
        if (snap == null) return;
        UUID id;
        try {
            id = UUID.fromString(n.id());
        } catch (final RuntimeException e) {
            return;
        }
        final PlanSnapshot.Card card = snap.cardOf(id);
        if (card == null || card.machine() == null) return;
        final int size = card.links()
            .isEmpty() ? 0
                : WorldLinks.size(
                    card.links()
                        .get(0));
        final StructureGhosts.Ghost ghost = StructureGhosts.peek(card.machine(), card.needs(), size);
        if (ghost == null) return;
        final List<Blueprint.Block> extra = new ArrayList<>(b.blocks());
        final Set<Vec3i> have = new HashSet<>();
        for (final Blueprint.Block block : extra) have.add(block.position());
        for (final Blueprint.Hatch h : b.hatches()) have.add(h.position());
        final int facing = n.facing()
            .index();
        for (final StructureGhosts.NamedCell cell : StructureGhosts.namedCells(ghost)) {
            final int[] t = StructureGhosts.turn(cell.dx(), cell.dz(), facing);
            final Vec3i local = new Vec3i(
                n.position()
                    .x() + t[0],
                n.position()
                    .y() + cell.dy(),
                n.position()
                    .z() + t[1]);
            if (!have.add(local)) continue;
            extra.add(
                new Blueprint.Block(
                    local.x(),
                    local.y(),
                    local.z(),
                    cell.registryName(),
                    cell.meta(),
                    cell.hatch() ? "hatch" : "casing",
                    n.id(),
                    null,
                    null,
                    null,
                    null,
                    cell.registryName() == null,
                    cell.registryName() == null));
        }
        if (extra.size() != b.blocks()
            .size()) BlueprintSession.setBlueprint(b.withBlocks(extra), false);
    }

    static void queueRoute() {
        if (!BlueprintSession.loaded()) return;
        final WorldScan.Report report = BlueprintSession.scanWorld();
        final Blueprint snap = BlueprintSession.blueprint();
        final Set<Vec3i> blocked = new HashSet<>(report.blocked());
        routeJob = ROUTER.submit(() -> Blueprints.routed(snap, blocked));
    }

    private static void collectRoute() {
        final Future<Blueprint> job = routeJob;
        if (job == null || !job.isDone()) return;
        routeJob = null;
        try {
            final Blueprint next = job.get();
            if (next != null) BlueprintSession.setBlueprint(next, true);
        } catch (final Exception ignored) {}
    }

    private static PlanLayout.Machine machineOf(final PlanSnapshot.Card card, final Node node, final int dim,
        final boolean preferMe) {
        Vec3i world = null;
        int facing = 0, size = 0;
        for (final int[] link : node.worldLinks) {
            if (link.length < 4 || link[0] != dim) continue;
            world = new Vec3i(link[1], link[2], link[3]);
            facing = WorldLinks.facing(link);
            size = WorldLinks.size(link);
            break;
        }
        int minX = 0, minY = 0, minZ = 0, maxX = 0, maxY = 0, maxZ = 0;
        final List<HatchAssign.Seat> seats = new ArrayList<>();
        final StructureGhosts.Ghost ghost = StructureGhosts.peek(card.machine(), card.needs(), size);
        if (ghost != null) {
            minX = ghost.minX();
            minY = ghost.minY();
            minZ = ghost.minZ();
            maxX = ghost.maxX();
            maxY = ghost.maxY();
            maxZ = ghost.maxZ();
            for (final StructureGhosts.Hatch h : StructureGhosts.allHatches(ghost)) {
                seats.add(new HatchAssign.Seat(h.dx(), h.dy(), h.dz(), h.fx(), h.fy(), h.fz(), h.roles()));
            }
        }
        final ItemStack stack = card.machine();
        return new PlanLayout.Machine(
            card.id()
                .toString(),
            card.name(),
            card.x(),
            card.y(),
            card.w(),
            card.h(),
            world,
            facing,
            size,
            minX,
            minY,
            minZ,
            maxX,
            maxY,
            maxZ,
            blockName(stack),
            stack == null ? 0 : stack.getItemDamage(),
            card.tier(),
            card.euPerTick(),
            needsOf(card, seats, preferMe),
            seats);
    }

    private static List<HatchAssign.Need> needsOf(final PlanSnapshot.Card card, final List<HatchAssign.Seat> seats,
        final boolean preferMe) {
        final List<HatchAssign.Need> needs = new ArrayList<>();
        int energy = 0;
        for (final PlanSnapshot.Flow f : card.inputs()) {
            if (f.power()) {
                energy++;
                continue;
            }
            needs.add(
                new HatchAssign.Need(
                    f.fluid() != null ? HatchRole.FLUID_IN : HatchRole.ITEM_IN,
                    f.name(),
                    1,
                    preferMe));
        }
        for (final PlanSnapshot.Flow f : card.outputs()) {
            if (f.power()) continue;
            needs.add(
                new HatchAssign.Need(
                    f.fluid() != null ? HatchRole.FLUID_OUT : HatchRole.ITEM_OUT,
                    f.name(),
                    1,
                    preferMe));
        }
        int seatBitsAll = 0;
        for (final HatchAssign.Seat s : seats) seatBitsAll |= s.roles();
        if ((seatBitsAll & HatchKind.ENERGY) != 0 && energy >= 0)
            needs.add(new HatchAssign.Need(HatchRole.ENERGY, "EU", 1, false));
        if ((seatBitsAll & HatchKind.MAINTENANCE) != 0)
            needs.add(new HatchAssign.Need(HatchRole.MAINTENANCE, "Maintenance", 0, false));
        if ((seatBitsAll & HatchKind.MUFFLER) != 0)
            needs.add(new HatchAssign.Need(HatchRole.MUFFLER, "Muffler", 0, false));
        if ((seatBitsAll & HatchKind.DYNAMO) != 0 && card.madeEuPerTick() > 0)
            needs.add(new HatchAssign.Need(HatchRole.DYNAMO, "Dynamo", 1, false));
        return needs;
    }

    private static List<PipeRoutes.Link> pipeLinks(final PlanSnapshot snap) {
        final List<PipeRoutes.Link> out = new ArrayList<>();
        for (final PlanSnapshot.Line line : snap.wires()) {
            if (line.from() == null || line.to() == null || line.perSecond() <= 0) continue;
            boolean fluid = false, power = false;
            for (final PlanSnapshot.Card c : snap.cards()) {
                for (final PlanSnapshot.Flow f : c.inputs()) {
                    if (line.resource()
                        .equals(f.key())) {
                        fluid = f.fluid() != null;
                        power = f.power();
                    }
                }
                for (final PlanSnapshot.Flow f : c.outputs()) {
                    if (line.resource()
                        .equals(f.key())) {
                        fluid = f.fluid() != null;
                        power = f.power();
                    }
                }
            }
            if (power) continue;
            out.add(
                new PipeRoutes.Link(
                    line.from()
                        .toString(),
                    line.to()
                        .toString(),
                    line.resource(),
                    fluid,
                    line.perSecond(),
                    64));
        }
        return out;
    }

    private static Blueprint withPowerConstraints(final Blueprint b, final PlanSnapshot snap,
        final PlanLayout.Result laid) {
        final Map<String, Vec3i> at = new HashMap<>();
        for (final PlanLayout.Placed p : laid.machines()) at.put(p.id(), b.world(p.local()));
        final List<Blueprint.Constraint> extra = new ArrayList<>(b.constraints());
        for (final PlanSnapshot.Line line : snap.wires()) {
            if (line.from() == null || line.to() == null) continue;
            boolean power = false;
            for (final PlanSnapshot.Card c : snap.cards()) {
                for (final PlanSnapshot.Flow f : c.outputs()) if (line.resource()
                    .equals(f.key()) && f.power()) power = true;
                for (final PlanSnapshot.Flow f : c.inputs()) if (line.resource()
                    .equals(f.key()) && f.power()) power = true;
            }
            if (!power) continue;
            final Vec3i from = at.get(
                line.from()
                    .toString());
            final Vec3i to = at.get(
                line.to()
                    .toString());
            if (from == null || to == null) continue;
            extra
                .add(new Blueprint.Constraint("power_route", "info", line.resource(), List.of(from, to), null, "plan"));
        }
        return extra.isEmpty() ? b : b.withConstraints(extra);
    }

    private static void rememberSeats(final Blueprint b, final PlanLayout.Result laid) {
        seatBits.clear();
        final Map<String, PlanLayout.Placed> byId = new HashMap<>();
        for (final PlanLayout.Placed p : laid.machines()) byId.put(p.id(), p);
        for (final Blueprint.Hatch h : b.hatches()) {
            final PlanLayout.Placed p = h.nodeId() == null ? null : byId.get(h.nodeId());
            if (p == null) continue;
            for (final HatchAssign.Pick pick : p.hatches()) {
                final int[] t = PlanLayout.turn(
                    pick.seat()
                        .dx(),
                    pick.seat()
                        .dz(),
                    p.facing()
                        .index());
                final Vec3i local = new Vec3i(
                    p.local()
                        .x() + t[0],
                    p.local()
                        .y()
                        + pick.seat()
                            .dy(),
                    p.local()
                        .z() + t[1]);
                if (local.equals(h.position())) seatBits.put(
                    b.world(local),
                    pick.seat()
                        .roles());
            }
        }
    }

    static Blueprint.Origin lookOrigin(final Minecraft mc, final int dim) {
        if (mc == null || mc.thePlayer == null) return new Blueprint.Origin(0, 64, 0, dim);
        final MovingObjectPosition mop = mc.objectMouseOver;
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            final int[] at = WorldLinks.inFront(mop);
            return new Blueprint.Origin(at[0], Math.max(1, at[1]), at[2], dim);
        }
        return new Blueprint.Origin(
            (int) Math.floor(mc.thePlayer.posX),
            Math.max(1, (int) Math.floor(mc.thePlayer.posY)),
            (int) Math.floor(mc.thePlayer.posZ),
            dim);
    }

    @Nullable
    static String blockName(@Nullable final ItemStack stack) {
        if (stack == null) return null;
        try {
            final Block block = Block.getBlockFromItem(stack.getItem());
            if (block != null && block != Blocks.air) {
                final Object n = Block.blockRegistry.getNameForObject(block);
                if (n != null) return n.toString();
            }
            final Object n = Item.itemRegistry.getNameForObject(stack.getItem());
            return n == null ? null : n.toString();
        } catch (final RuntimeException e) {
            return null;
        }
    }

    private static String safeName(final String planName) {
        final String raw = planName == null || planName.isBlank() ? "plan" : planName;
        final StringBuilder s = new StringBuilder();
        for (int i = 0; i < raw.length() && s.length() < 40; i++) {
            final char c = raw.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '-' || c == '_') s.append(c);
            else if (c == ' ') s.append('-');
        }
        final String name = s.length() == 0 ? "plan" : s.toString();
        return BlueprintNames.safe(name) ? name : "plan";
    }

    public static LiveDiff.Seen probe(final World world, final int x, final int y, final int z) {
        if (world == null || !world.blockExists(x, y, z)) return LiveDiff.Seen.unloaded();
        if (world.isAirBlock(x, y, z)) return LiveDiff.Seen.empty();
        final Block block = world.getBlock(x, y, z);
        final Object n = Block.blockRegistry.getNameForObject(block);
        int meta = world.getBlockMetadata(x, y, z);
        try {
            final net.minecraft.tileentity.TileEntity tile = world.getTileEntity(x, y, z);
            if (tile instanceof gregtech.api.interfaces.tileentity.IGregTechTileEntity gt) {
                meta = gt.getMetaTileID();
            }
        } catch (final LinkageError | RuntimeException ignored) {}
        return LiveDiff.Seen.block(n == null ? null : n.toString(), meta);
    }

}
