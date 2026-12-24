package com.gtnhplanner.logistics;

import com.gtnhplanner.blueprint.HatchRole;

/**
 * Whether a GregTech tile's class is a hatch of a given kind. Pipe routing still uses only item buses and fluid
 * hatches; energy, dynamo, maintenance, muffler and ME buses are classified separately for blueprints.
 */
public final class HatchKind {

    private HatchKind() {}

    public static final int FLUID_IN = HatchRole.FLUID_IN.bit();
    public static final int FLUID_OUT = HatchRole.FLUID_OUT.bit();
    public static final int ITEM_IN = HatchRole.ITEM_IN.bit();
    public static final int ITEM_OUT = HatchRole.ITEM_OUT.bit();
    public static final int ENERGY = HatchRole.ENERGY.bit();
    public static final int DYNAMO = HatchRole.DYNAMO.bit();
    public static final int MAINTENANCE = HatchRole.MAINTENANCE.bit();
    public static final int MUFFLER = HatchRole.MUFFLER.bit();
    public static final int ME_ITEM_IN = HatchRole.ME_ITEM_IN.bit();
    public static final int ME_ITEM_OUT = HatchRole.ME_ITEM_OUT.bit();
    public static final int ME_FLUID_IN = HatchRole.ME_FLUID_IN.bit();
    public static final int ME_FLUID_OUT = HatchRole.ME_FLUID_OUT.bit();
    public static final int KIND_COUNT = HatchRole.KIND_COUNT;
    public static final int PIPE_MASK = FLUID_IN | FLUID_OUT | ITEM_IN | ITEM_OUT;

    /** An item bus or fluid hatch a pipe can leave or enter. Energy, ME, muffler and the like are left out. */
    public static boolean matches(final String name, final boolean fluid, final boolean output) {
        if (energyLike(name) || meLike(name)) return false;
        final boolean bus = name.contains("Bus");
        final boolean in = name.contains("Input");
        final boolean out = name.contains("Output");
        if (in == out) return false;
        if (output != out) return false;
        return fluid ? !bus && name.contains("Hatch") : bus;
    }

    /**
     * Hatch kinds named in a tooltip, lang key or class: bits from {@link HatchRole#bit()}. Several kinds can share one
     * name ("Input Hatch or Output Hatch").
     */
    public static int kindsIn(final String text) {
        if (text == null || text.isEmpty()) return 0;
        int bits = 0;
        for (final String part : text.toLowerCase()
            .split("\\bor\\b|,")) bits |= one(part);
        return bits;
    }

    /** The primary role of a GT tile class name, or null when it is not a hatch. */
    public static HatchRole roleOf(final String name) {
        final int bits = kindsIn(name);
        if (bits == 0) return null;
        for (int i = HatchRole.KIND_COUNT - 1; i >= 0; i--) if ((bits & 1 << i) != 0) return HatchRole.ofBitIndex(i);
        return null;
    }

    private static int one(final String name) {
        final String n = name.trim();
        if (n.contains("dynamo")) return DYNAMO;
        if (n.contains("energy") && n.contains("hatch")) return ENERGY;
        if (n.contains("maintenance")) return MAINTENANCE;
        if (n.contains("muffler")) return MUFFLER;
        final boolean me = meToken(n);
        final boolean hatch = n.contains("hatch");
        final boolean bus = n.contains("bus");
        final boolean in = n.contains("input");
        final boolean out = n.contains("output");
        int bits = 0;
        if (in && hatch && !bus) bits |= FLUID_IN | (me ? ME_FLUID_IN : 0);
        if (out && hatch && !bus) bits |= FLUID_OUT | (me ? ME_FLUID_OUT : 0);
        if (in && bus) bits |= ITEM_IN | (me ? ME_ITEM_IN : 0);
        if (out && bus) bits |= ITEM_OUT | (me ? ME_ITEM_OUT : 0);
        return bits;
    }

    /** Class names such as {@code MTEHatchEnergy} / {@code MTEHatchInputBattery}. */
    private static boolean energyLike(final String name) {
        return name.contains("Energy") || name.contains("Dynamo")
            || name.contains("Muffler")
            || name.contains("Maintenance")
            || name.contains("Data")
            || name.contains("Battery");
    }

    /**
     * ME Input/Output Bus/Hatch. Matches {@code MTEHatchInputBusME} and "ME Input Bus" without hitting "Maintenance".
     */
    private static boolean meLike(final String name) {
        return name.contains("BusME") || name.contains("HatchME")
            || name.contains("MEBus")
            || name.contains("MEHatch")
            || name.contains("ME Input")
            || name.contains("ME Output")
            || name.contains("InputBus_ME")
            || name.contains("OutputBus_ME")
            || name.contains("InputME")
            || name.contains("OutputME");
    }

    private static boolean meToken(final String lower) {
        return lower.contains("busme") || lower.contains("hatchme")
            || lower.contains("mebus")
            || lower.contains("mehatch")
            || lower.contains("inputme")
            || lower.contains("outputme")
            || lower.contains("me input")
            || lower.contains("me output")
            || lower.contains(" me ")
            || lower.startsWith("me ");
    }
}
