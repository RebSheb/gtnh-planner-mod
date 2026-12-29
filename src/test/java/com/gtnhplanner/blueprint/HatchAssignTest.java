package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.gtnhplanner.logistics.HatchKind;

class HatchAssignTest {

    @Test
    void meBusTakesAnItemSeat() {
        final HatchAssign.Seat seat = new HatchAssign.Seat(2, 0, 0, 1, 0, 0, HatchKind.ITEM_IN);
        final List<HatchAssign.Pick> picks = HatchAssign
            .assign(List.of(seat), List.of(new HatchAssign.Need(HatchRole.ITEM_IN, "ores", 1, true)));
        assertEquals(1, picks.size());
        assertEquals(
            HatchRole.ME_ITEM_IN,
            picks.get(0)
                .role());
    }

    @Test
    void energyIsNotStolenByABus() {
        final HatchAssign.Seat energy = new HatchAssign.Seat(0, 0, -1, 0, 0, -1, HatchKind.ENERGY);
        final HatchAssign.Seat bus = new HatchAssign.Seat(2, 0, 0, 1, 0, 0, HatchKind.ITEM_IN);
        final List<HatchAssign.Pick> picks = HatchAssign.assign(
            List.of(energy, bus),
            List.of(
                new HatchAssign.Need(HatchRole.ITEM_IN, "in", 1, false),
                new HatchAssign.Need(HatchRole.ENERGY, "eu", 1, false)));
        assertEquals(2, picks.size());
        HatchRole energyGot = null, busGot = null;
        for (final HatchAssign.Pick p : picks) {
            if (p.seat() == energy) energyGot = p.role();
            if (p.seat() == bus) busGot = p.role();
        }
        assertEquals(HatchRole.ENERGY, energyGot);
        assertEquals(HatchRole.ITEM_IN, busGot);
    }

    @Test
    void oneSeatEach() {
        final HatchAssign.Seat a = new HatchAssign.Seat(1, 0, 0, 1, 0, 0, HatchKind.ITEM_IN);
        final HatchAssign.Seat b = new HatchAssign.Seat(-1, 0, 0, -1, 0, 0, HatchKind.ITEM_IN);
        final List<HatchAssign.Pick> picks = HatchAssign.assign(
            List.of(a, b),
            List.of(
                new HatchAssign.Need(HatchRole.ITEM_IN, "a", 1, false),
                new HatchAssign.Need(HatchRole.ITEM_IN, "b", 1, false)));
        assertEquals(2, picks.size());
        assertTrue(
            picks.get(0)
                .seat()
                != picks.get(1)
                    .seat());
    }
}
