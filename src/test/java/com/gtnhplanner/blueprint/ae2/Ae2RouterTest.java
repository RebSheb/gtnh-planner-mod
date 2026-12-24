package com.gtnhplanner.blueprint.ae2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.gtnhplanner.blueprint.Vec3i;
import com.gtnhplanner.blueprint.ae2.Ae2Router.Endpoint;
import com.gtnhplanner.blueprint.ae2.Ae2Router.Hazard;
import com.gtnhplanner.blueprint.ae2.Ae2Router.Result;
import com.gtnhplanner.blueprint.ae2.Ae2Router.RoutedEdge;

class Ae2RouterTest {

    @Test
    void fluixIsTransparentUncolouredCable() {
        assertEquals(
            "fluix",
            Ae2Color.parse("transparent")
                .id());
        assertEquals(Ae2Color.FLUIX, Ae2Color.parse("uncoloured"));
        assertTrue(Ae2Color.FLUIX.connectsTo(Ae2Color.BLUE));
        assertEquals("p2p", Ae2CableType.P2P.id());
    }

    @Test
    void routesAroundABlockedCell() {
        final Endpoint a = end("a", 0, 0, 0, "device");
        final Endpoint c = end("c", 4, 0, 0, "controller");
        final Result r = Ae2Router.route(List.of(a, c), Set.of(new Vec3i(2, 0, 0)));
        assertEquals(
            1,
            r.edges()
                .size());
        final List<Vec3i> path = r.edges()
            .get(0)
            .path();
        assertFalse(path.contains(new Vec3i(2, 0, 0)));
        assertEquals(new Vec3i(0, 0, 0), path.get(0));
        assertEquals(new Vec3i(4, 0, 0), path.get(path.size() - 1));
        for (int i = 1; i < path.size(); i++) {
            assertEquals(
                1,
                path.get(i - 1)
                    .manhattan(path.get(i)));
        }
    }

    @Test
    void unreachableWhenTheGoalIsWalledIn() {
        final Endpoint a = end("a", 0, 0, 0, "device");
        final Endpoint c = end("c", 2, 0, 0, "controller");
        final Set<Vec3i> walls = new HashSet<>();
        walls.add(new Vec3i(2, 0, 0));
        final Result r = Ae2Router.route(List.of(a, c), walls);
        assertTrue(
            r.edges()
                .get(0)
                .path()
                .isEmpty());
        assertTrue(
            r.edges()
                .get(0)
                .warnings()
                .contains("unreachable"));
    }

    @Test
    void upgradesToDenseThenSuggestsP2p() {
        assertEquals(Ae2CableType.COVERED, Ae2CableType.forLoad(8));
        assertEquals(Ae2CableType.DENSE, Ae2CableType.forLoad(9));
        assertEquals(32, Ae2CableType.DENSE.channels());
        assertEquals(0, Ae2CableType.QUARTZ_FIBER.channels());

        final List<Endpoint> ends = new java.util.ArrayList<>();
        ends.add(end("c", 0, 0, 0, "controller"));
        for (int i = 1; i <= 9; i++)
            ends.add(new Endpoint("d" + i, new Vec3i(0, 0, i), "main", Ae2Color.BLUE, 1, "device"));
        final Result dense = Ae2Router.route(ends, Set.of());
        assertTrue(
            dense.edges()
                .stream()
                .anyMatch(
                    e -> e.type() == Ae2CableType.DENSE || e.warnings()
                        .contains("dense")));

        final List<Endpoint> fat = new java.util.ArrayList<>();
        fat.add(end("c", 0, 0, 0, "controller"));
        for (int i = 1; i <= 33; i++)
            fat.add(new Endpoint("d" + i, new Vec3i(0, 0, i), "main", Ae2Color.BLUE, 1, "device"));
        final Result p2p = Ae2Router.route(fat, Set.of());
        assertTrue(
            p2p.edges()
                .stream()
                .anyMatch(RoutedEdge::p2pSuggested)
                || p2p.hazards()
                    .stream()
                    .map(Hazard::kind)
                    .anyMatch("p2p"::equals));
    }

    @Test
    void dyedColoursMustNotTouch() {
        assertTrue(Ae2Color.BLUE.connectsTo(Ae2Color.FLUIX));
        assertTrue(Ae2Color.BLUE.connectsTo(Ae2Color.BLUE));
        assertFalse(Ae2Color.BLUE.connectsTo(Ae2Color.RED));

        final Endpoint blueDev = new Endpoint("b", new Vec3i(0, 0, 0), "blue", Ae2Color.BLUE, 1, "device");
        final Endpoint blueHub = new Endpoint("bc", new Vec3i(2, 0, 0), "blue", Ae2Color.BLUE, 0, "controller");
        final Endpoint redDev = new Endpoint("r", new Vec3i(0, 0, 1), "red", Ae2Color.RED, 1, "device");
        final Endpoint redHub = new Endpoint("rc", new Vec3i(2, 0, 1), "red", Ae2Color.RED, 0, "controller");
        final Result r = Ae2Router.route(List.of(blueDev, blueHub, redDev, redHub), Set.of());
        final boolean mixed = r.hazards()
            .stream()
            .anyMatch(h -> "mixed-colour".equals(h.kind()));
        final boolean separated = r.occupancy()
            .entrySet()
            .stream()
            .noneMatch(e -> {
                if (e.getValue() != Ae2Color.BLUE) return false;
                final Vec3i p = e.getKey();
                for (final int[] s : new int[][] { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 1, 0 }, { 0, -1, 0 }, { 0, 0, 1 },
                    { 0, 0, -1 } }) {
                    final Ae2Color n = r.occupancy()
                        .get(new Vec3i(p.x() + s[0], p.y() + s[1], p.z() + s[2]));
                    if (n == Ae2Color.RED) return true;
                }
                return false;
            });
        assertTrue(mixed || separated);
    }

    @Test
    void quartzFiberCarriesNoChannels() {
        assertTrue(Ae2Router.fiberBarrier(new Vec3i(1, 0, 0), Set.of(new Vec3i(1, 0, 0))));
        assertFalse(Ae2Router.fiberBarrier(new Vec3i(1, 0, 0), Set.of()));
        assertEquals("quartz_fiber", Ae2CableType.QUARTZ_FIBER.id());
    }

    @Test
    void controllerFaceCapsAt32() {
        final List<Endpoint> ends = new java.util.ArrayList<>();
        ends.add(end("c", 0, 0, 0, "controller"));
        for (int i = 1; i <= 40; i++)
            ends.add(new Endpoint("d" + i, new Vec3i(1, 0, 0), "main", Ae2Color.FLUIX, 1, "device"));
        final Result r = Ae2Router.route(ends, Set.of());
        // Many devices share the same cell next to the controller; load there exceeds 32.
        assertTrue(
            r.hazards()
                .stream()
                .anyMatch(
                    h -> "controller-face".equals(h.kind()) || "p2p".equals(h.kind()) || "overload".equals(h.kind()))
                || r.edges()
                    .stream()
                    .anyMatch(e -> e.channelsUsed() > 32 || e.p2pSuggested()));
    }

    private static Endpoint end(final String id, final int x, final int y, final int z, final String role) {
        return new Endpoint(id, new Vec3i(x, y, z), "main", Ae2Color.FLUIX, 1, role);
    }
}
