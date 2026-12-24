package com.gtnhplanner.blueprint;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HatchRoleTest {

    @Test
    void schemaIdsRoundTrip() {
        assertEquals("input_bus", HatchRole.ITEM_IN.id());
        assertEquals("energy_hatch", HatchRole.ENERGY.id());
        assertEquals("me_output_hatch", HatchRole.ME_FLUID_OUT.id());
        assertEquals(HatchRole.ENERGY, HatchRole.parse("energy_hatch"));
        assertEquals(HatchRole.ITEM_IN, HatchRole.parse("item_in"));
        assertEquals(HatchRole.OTHER, HatchRole.parse("mystery"));
    }
}
