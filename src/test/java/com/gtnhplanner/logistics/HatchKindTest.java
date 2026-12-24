package com.gtnhplanner.logistics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.gtnhplanner.blueprint.HatchRole;

/** A pipe hatch is an item bus or a fluid hatch; energy, ME and the like are classified but not piped. */
class HatchKindTest {

    @Test
    void fluidInputIsAPipeHatch() {
        assertTrue(HatchKind.matches("MTEHatchInput", true, false));
        assertFalse(HatchKind.matches("MTEHatchInput", true, true));
        assertFalse(HatchKind.matches("MTEHatchInput", false, false));
    }

    @Test
    void itemOutputIsABus() {
        assertTrue(HatchKind.matches("MTEHatchOutputBus", false, true));
        assertFalse(HatchKind.matches("MTEHatchOutputBus", true, true));
    }

    @Test
    void energyAndBatteryAreNotPipes() {
        assertFalse(HatchKind.matches("MTEHatchEnergy", true, false));
        assertFalse(HatchKind.matches("MTEHatchInputBattery", true, false));
        assertFalse(HatchKind.matches("MTEHatchMaintenance", false, false));
        assertFalse(HatchKind.matches("MTEHatchInputBusME", false, false));
        assertFalse(HatchKind.matches("MTEHatchOutputME", true, true));
    }

    @Test
    void tooltipNamesPickAPipeHatch() {
        assertEquals(HatchKind.FLUID_IN, HatchKind.kindsIn("GT5U.MBTT.InputHatch"));
        assertEquals(HatchKind.FLUID_OUT, HatchKind.kindsIn("Output Hatch"));
        assertEquals(HatchKind.ITEM_IN, HatchKind.kindsIn("Input Bus"));
        assertEquals(HatchKind.ENERGY, HatchKind.kindsIn("Energy Hatch"));
        assertEquals(0, HatchKind.kindsIn("Heating Coil"));
        assertEquals(
            HatchKind.FLUID_IN | HatchKind.FLUID_OUT | HatchKind.ITEM_IN,
            HatchKind.kindsIn("of type Input Hatch or Output Hatch or Input Bus"));
    }

    @Test
    void extraRolesAreNamed() {
        assertEquals(HatchKind.DYNAMO, HatchKind.kindsIn("Dynamo Hatch"));
        assertEquals(HatchKind.MAINTENANCE, HatchKind.kindsIn("Maintenance Hatch"));
        assertEquals(HatchKind.MUFFLER, HatchKind.kindsIn("Muffler Hatch"));
        assertEquals(HatchKind.ITEM_IN | HatchKind.ME_ITEM_IN, HatchKind.kindsIn("ME Input Bus"));
        assertEquals(HatchKind.FLUID_OUT | HatchKind.ME_FLUID_OUT, HatchKind.kindsIn("ME Output Hatch"));
        assertEquals(HatchRole.ENERGY, HatchKind.roleOf("MTEHatchEnergy"));
        assertEquals(HatchRole.ME_ITEM_IN, HatchKind.roleOf("MTEHatchInputBusME"));
    }
}
