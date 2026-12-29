package com.gtnhplanner.blueprint;

import java.util.List;

import javax.annotation.Nullable;

/**
 * Shared Blueprint v1: machines, hatch seats, blocks, AE2 cables and optional constraints. Pure data; files and the
 * world overlay live elsewhere.
 */
public record Blueprint(String schemaVersion, String coordinateSpace, Meta meta, Origin origin, Facing facing,
    List<Node> nodes, List<Hatch> hatches, List<Block> blocks, List<Subnet> subnets, List<Ae2Endpoint> ae2Endpoints,
    List<Ae2Edge> ae2Edges, List<Constraint> constraints) {

    public static final String SCHEMA = "1.0";
    public static final String RELATIVE = "relative";
    public static final String WORLD = "world";

    public Blueprint {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank() ? SCHEMA : schemaVersion;
        coordinateSpace = WORLD.equalsIgnoreCase(coordinateSpace) ? WORLD : RELATIVE;
        meta = meta == null ? Meta.empty() : meta;
        origin = origin == null ? Origin.ZERO : origin;
        facing = facing == null ? Facing.SOUTH : facing;
        nodes = nodes == null ? List.of() : List.copyOf(nodes);
        hatches = hatches == null ? List.of() : List.copyOf(hatches);
        blocks = blocks == null ? List.of() : List.copyOf(blocks);
        subnets = subnets == null ? List.of() : List.copyOf(subnets);
        ae2Endpoints = ae2Endpoints == null ? List.of() : List.copyOf(ae2Endpoints);
        ae2Edges = ae2Edges == null ? List.of() : List.copyOf(ae2Edges);
        constraints = constraints == null ? List.of() : List.copyOf(constraints);
    }

    public boolean relative() {
        return RELATIVE.equals(coordinateSpace);
    }

    /** World block for a blueprint-local position. */
    public Vec3i world(final Vec3i position) {
        return relative() ? origin.position()
            .plus(position) : position;
    }

    public record Meta(String name, @Nullable String description, @Nullable String gtnhVersion, @Nullable String source,
        @Nullable String createdAt, @Nullable String plannerPlanId) {

        public static Meta empty() {
            return new Meta("", null, null, null, null, null);
        }

        public Meta {
            name = name == null ? "" : name;
        }
    }

    public record Origin(int x, int y, int z, int dimension) {

        public static final Origin ZERO = new Origin(0, 64, 0, 0);

        public Vec3i position() {
            return new Vec3i(x, y, z);
        }
    }

    public record Size(int w, int h, int d) {}

    public record Node(String id, @Nullable String label, @Nullable String kind, @Nullable String registryName,
        int meta, Vec3i position, Facing facing, @Nullable Integer gtMetaId, @Nullable String tier,
        @Nullable Double euPerTick, @Nullable Double amps, @Nullable String plannerCardId, @Nullable String nbt,
        @Nullable Size size) {}

    public record Hatch(String id, @Nullable String nodeId, HatchRole role, Vec3i position, @Nullable String side,
        @Nullable String registryName, int meta, @Nullable Integer gtMetaId, @Nullable String tier,
        @Nullable Integer slotIndex, @Nullable String filter, @Nullable String subnetId, @Nullable String label) {}

    public record Block(int x, int y, int z, @Nullable String registryName, int meta, @Nullable String category,
        @Nullable String nodeId, @Nullable String hatchId, @Nullable String label, @Nullable Integer gtMetaId,
        @Nullable String nbt, boolean optional, boolean placeholder) {

        public Vec3i position() {
            return new Vec3i(x, y, z);
        }
    }

    public record Subnet(String id, @Nullable String name, @Nullable String cableColor, List<Vec3i> controllerBlocks,
        @Nullable String purpose) {

        public Subnet {
            controllerBlocks = controllerBlocks == null ? List.of() : List.copyOf(controllerBlocks);
        }
    }

    public record Ae2Endpoint(String id, @Nullable String nodeId, @Nullable String hatchId, Vec3i position,
        @Nullable String subnetId, @Nullable String cableColor, int channels, @Nullable String role,
        @Nullable String label, @Nullable String preferredFace) {}

    public record Ae2Edge(String id, @Nullable String subnetId, @Nullable String cableColor, @Nullable String cableType,
        @Nullable String fromEndpointId, @Nullable String toEndpointId, List<Vec3i> path, int channelsUsed,
        @Nullable Integer peakChannels, int capacity, List<String> warnings, @Nullable String note) {

        public Ae2Edge {
            path = path == null ? List.of() : List.copyOf(path);
            warnings = warnings == null ? List.of() : List.copyOf(warnings);
        }
    }

    public record Constraint(String kind, @Nullable String severity, @Nullable String message, List<Vec3i> positions,
        @Nullable String subnetId, @Nullable String source) {

        public Constraint {
            positions = positions == null ? List.of() : List.copyOf(positions);
        }
    }

    public Blueprint withHatches(final List<Hatch> next) {
        return new Blueprint(
            schemaVersion,
            coordinateSpace,
            meta,
            origin,
            facing,
            nodes,
            next,
            blocks,
            subnets,
            ae2Endpoints,
            ae2Edges,
            constraints);
    }

    public Blueprint withBlocks(final List<Block> next) {
        return new Blueprint(
            schemaVersion,
            coordinateSpace,
            meta,
            origin,
            facing,
            nodes,
            hatches,
            next,
            subnets,
            ae2Endpoints,
            ae2Edges,
            constraints);
    }

    public Blueprint withNodes(final List<Node> next) {
        return new Blueprint(
            schemaVersion,
            coordinateSpace,
            meta,
            origin,
            facing,
            next,
            hatches,
            blocks,
            subnets,
            ae2Endpoints,
            ae2Edges,
            constraints);
    }

    public Blueprint withAe2(final List<Ae2Endpoint> ends, final List<Ae2Edge> edges) {
        return new Blueprint(
            schemaVersion,
            coordinateSpace,
            meta,
            origin,
            facing,
            nodes,
            hatches,
            blocks,
            subnets,
            ends,
            edges,
            constraints);
    }

    public Blueprint withConstraints(final List<Constraint> next) {
        return new Blueprint(
            schemaVersion,
            coordinateSpace,
            meta,
            origin,
            facing,
            nodes,
            hatches,
            blocks,
            subnets,
            ae2Endpoints,
            ae2Edges,
            next);
    }

    public Blueprint withMeta(final Meta next) {
        return new Blueprint(
            schemaVersion,
            coordinateSpace,
            next,
            origin,
            facing,
            nodes,
            hatches,
            blocks,
            subnets,
            ae2Endpoints,
            ae2Edges,
            constraints);
    }

    public Blueprint withOrigin(final Origin next) {
        return new Blueprint(
            schemaVersion,
            coordinateSpace,
            meta,
            next,
            facing,
            nodes,
            hatches,
            blocks,
            subnets,
            ae2Endpoints,
            ae2Edges,
            constraints);
    }
}
