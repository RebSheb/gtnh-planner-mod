package com.gtnhplanner.blueprint;

import javax.annotation.Nullable;

import com.gtnhplanner.machines.web.EnergyHatches;

/**
 * Known hatch item ids from data this mod already ships. Energy families use {@link EnergyHatches} resource ids
 * ({@code gregtech:gt.blockmachines@meta}). Other roles leave the registry name empty rather than guessing.
 */
public final class HatchIds {

    private HatchIds() {}

    public record Item(String registryName, int meta) {}

    @Nullable
    public static Item of(final HatchRole role, @Nullable final String energyFamily) {
        if (role == HatchRole.ENERGY) {
            final EnergyHatches.Type type = EnergyHatches.type(energyFamily);
            return parse(
                type == null ? EnergyHatches.TYPES.get(0)
                    .resourceId() : type.resourceId());
        }
        return null;
    }

    @Nullable
    public static Item parse(@Nullable final String resourceId) {
        if (resourceId == null || resourceId.isBlank()) return null;
        final int at = resourceId.indexOf('@');
        if (at <= 0) return new Item(resourceId, 0);
        try {
            return new Item(resourceId.substring(0, at), Integer.parseInt(resourceId.substring(at + 1)));
        } catch (final NumberFormatException e) {
            return new Item(resourceId.substring(0, at), 0);
        }
    }
}
