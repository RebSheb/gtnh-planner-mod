package com.gtnhplanner.blueprint;

/**
 * AE2 block names used in Blueprint v1 fixtures and in this pack's Applied Energistics 2
 * ({@code rv3-beta-1080-GTNH}). Cable is Forge Multipart's cable bus; a dedicated controller block is looked up in game
 * and omitted from JSON when that name is not registered.
 */
public final class Ae2CableIds {

    /**
     * Covered/smart/dense cables in 1.7.10 GTNH AE2. Same name as the ore-proc Blueprint v1 fixture
     * ({@code appliedenergistics2:tile.BlockCableBus}).
     */
    public static final String CABLE_BUS = "appliedenergistics2:tile.BlockCableBus";

    /** Candidate controller names; the game layer picks the first that {@code Block.blockRegistry} knows. */
    public static final String[] CONTROLLER_CANDIDATES = { "appliedenergistics2:tile.BlockController",
        "appliedenergistics2:tile.BlockEnergyAcceptor" };

    private Ae2CableIds() {}
}
