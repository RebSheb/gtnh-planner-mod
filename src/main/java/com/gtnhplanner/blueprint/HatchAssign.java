package com.gtnhplanner.blueprint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Picks a unique seat on a structure for each hatch the plan needs. ME buses sit on the matching item/fluid seats.
 */
public final class HatchAssign {

    private HatchAssign() {}

    public record Need(HatchRole role, String label, int channels, boolean preferMe) {

        public Need {
            role = role == null ? HatchRole.ITEM_IN : role;
            label = label == null ? "" : label;
            channels = Math.max(0, channels);
        }
    }

    /** Unrotated seat from the structure definition: offsets from the controller, front to the south. */
    public record Seat(int dx, int dy, int dz, int fx, int fy, int fz, int roles) {}

    public record Pick(Seat seat, HatchRole role, String label, int channels) {}

    public static List<Pick> assign(final List<Seat> seats, final List<Need> needs) {
        final List<Seat> available = seats == null ? List.of() : List.copyOf(seats);
        final List<Need> wanted = new ArrayList<>(needs == null ? List.of() : needs);
        wanted.sort(Comparator.comparingInt(HatchAssign::rarity));
        final Set<Long> used = new HashSet<>();
        final List<Pick> out = new ArrayList<>();
        for (final Need need : wanted) {
            final HatchRole want = need.preferMe() ? need.role()
                .meVariant() : need.role();
            Seat best = null;
            int bestD = Integer.MAX_VALUE;
            for (final Seat seat : available) {
                final long key = pack(seat.dx(), seat.dy(), seat.dz());
                if (used.contains(key)) continue;
                if (!want.takes(seat.roles()) && !need.role()
                    .takes(seat.roles())) continue;
                final int d = Math.abs(seat.dx()) + Math.abs(seat.dy()) + Math.abs(seat.dz());
                if (d < bestD) {
                    bestD = d;
                    best = seat;
                }
            }
            if (best == null) continue;
            used.add(pack(best.dx(), best.dy(), best.dz()));
            HatchRole role = want.takes(best.roles()) ? want : need.role();
            if (need.preferMe() && role.meVariant()
                .takes(best.roles())) role = role.meVariant();
            out.add(new Pick(best, role, need.label(), need.channels()));
        }
        return List.copyOf(out);
    }

    /** Fewer seats first so energy/muffler/maintenance are not stolen by a bus. */
    private static int rarity(final Need need) {
        return switch (need.role()
            .seatRole()) {
            case MUFFLER -> 0;
            case MAINTENANCE -> 1;
            case DYNAMO -> 2;
            case ENERGY -> 3;
            case FLUID_OUT, ITEM_OUT -> 4;
            case FLUID_IN, ITEM_IN -> 5;
            default -> 6;
        };
    }

    private static long pack(final int x, final int y, final int z) {
        return (x + 512L & 0x3FF) << 20 | (y + 512L & 0x3FF) << 10 | (z + 512L & 0x3FF);
    }
}
