package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.gtnhplanner.logistics.HatchKind;

class PlanBlueprintTest {

    @Test
    void assembleWritesV1AndMeEndpoints() {
        final HatchAssign.Seat seat = new HatchAssign.Seat(1, 0, 0, 1, 0, 0, HatchKind.ITEM_IN);
        final PlanLayout.Machine m = new PlanLayout.Machine(
            "card-1",
            "Macerator",
            0,
            0,
            320,
            140,
            new Vec3i(10, 64, 20),
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            0,
            "gregtech:gt.blockmachines",
            50,
            "LV",
            32.0,
            List.of(new HatchAssign.Need(HatchRole.ITEM_IN, "dust", 1, true)),
            List.of(seat));
        final PlanLayout.Result layout = PlanLayout.arrange(List.of(m), new Blueprint.Origin(10, 64, 20, 0));
        final Blueprint b = PlanBlueprint.assemble("Ore line", "plan-1", layout, List.of(), List.of());
        assertEquals(Blueprint.SCHEMA, b.schemaVersion());
        assertEquals(Blueprint.RELATIVE, b.coordinateSpace());
        assertEquals(
            "Ore line",
            b.meta()
                .name());
        assertEquals(
            "plan-1",
            b.meta()
                .plannerPlanId());
        assertEquals(
            1,
            b.nodes()
                .size());
        assertEquals(
            1,
            b.hatches()
                .size());
        assertEquals(
            HatchRole.ME_ITEM_IN,
            b.hatches()
                .get(0)
                .role());
        assertFalse(
            b.ae2Endpoints()
                .isEmpty());
        final String json = BlueprintJson.write(b);
        final Blueprint again = BlueprintJson.parse(json);
        assertEquals(
            b.hatches()
                .get(0)
                .role(),
            again.hatches()
                .get(0)
                .role());
        assertEquals(
            "gregtech:gt.blockmachines",
            again.nodes()
                .get(0)
                .registryName());
    }

    @Test
    void energyHatchUsesShippedItemId() {
        final HatchIds.Item item = HatchIds.of(HatchRole.ENERGY, "standard");
        assertEquals("gregtech:gt.blockmachines", item.registryName());
        assertEquals(41, item.meta());
        assertTrue(HatchIds.of(HatchRole.ITEM_IN, null) == null);
    }

    @Test
    void meSeatTakesOnItemBits() {
        assertTrue(HatchRole.ME_ITEM_IN.takes(HatchKind.ITEM_IN));
        assertTrue(HatchRole.ENERGY.takes(HatchKind.ENERGY));
        assertFalse(HatchRole.ENERGY.takes(HatchKind.ITEM_IN));
    }
}
