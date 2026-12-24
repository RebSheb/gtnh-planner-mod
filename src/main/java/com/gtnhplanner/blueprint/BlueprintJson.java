package com.gtnhplanner.blueprint;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.gtnhplanner.blueprint.Blueprint.Ae2Edge;
import com.gtnhplanner.blueprint.Blueprint.Ae2Endpoint;
import com.gtnhplanner.blueprint.Blueprint.Block;
import com.gtnhplanner.blueprint.Blueprint.Constraint;
import com.gtnhplanner.blueprint.Blueprint.Hatch;
import com.gtnhplanner.blueprint.Blueprint.Meta;
import com.gtnhplanner.blueprint.Blueprint.Node;
import com.gtnhplanner.blueprint.Blueprint.Origin;
import com.gtnhplanner.blueprint.Blueprint.Size;
import com.gtnhplanner.blueprint.Blueprint.Subnet;
import com.gtnhplanner.blueprint.ae2.Ae2Color;

/**
 * Blueprint v1 JSON. Unknown and missing fields are ignored; required numbers default to 0. Writes the canonical keys
 * the Python toolkit and agentbridge-mod-planner share.
 */
public final class BlueprintJson {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting()
        .disableHtmlEscaping()
        .create();

    private BlueprintJson() {}

    public static Blueprint parse(final String json) {
        if (json == null || json.isBlank()) return empty();
        final JsonElement rootEl = new JsonParser().parse(json);
        if (!rootEl.isJsonObject()) return empty();
        final JsonObject root = rootEl.getAsJsonObject();
        final Meta meta = meta(root);
        return new Blueprint(
            str(root, "schemaVersion", Blueprint.SCHEMA),
            str(root, "coordinateSpace", Blueprint.RELATIVE),
            meta,
            origin(root),
            Facing.parse(str(root, "facing", "SOUTH")),
            nodes(arr(root, "nodes")),
            hatches(arr(root, "hatches")),
            blocks(arr(root, "blocks")),
            subnets(arr(root, "subnets")),
            endpoints(arr(root, "ae2Endpoints")),
            edges(arr(root, "ae2Edges")),
            constraints(arr(root, "constraints")));
    }

    public static String write(final Blueprint blueprint) {
        return GSON.toJson(toJson(blueprint));
    }

    public static JsonObject toJson(final Blueprint b) {
        final JsonObject root = new JsonObject();
        root.addProperty("schemaVersion", b.schemaVersion());
        root.addProperty("coordinateSpace", b.coordinateSpace());
        root.add("meta", metaJson(b.meta()));
        root.add("origin", originJson(b.origin()));
        root.addProperty(
            "facing",
            b.facing()
                .name());
        root.add("nodes", nodesJson(b.nodes()));
        root.add("hatches", hatchesJson(b.hatches()));
        root.add("blocks", blocksJson(b.blocks()));
        root.add("subnets", subnetsJson(b.subnets()));
        root.add("ae2Endpoints", endpointsJson(b.ae2Endpoints()));
        root.add("ae2Edges", edgesJson(b.ae2Edges()));
        root.add("constraints", constraintsJson(b.constraints()));
        return root;
    }

    public static Blueprint empty() {
        return new Blueprint(
            Blueprint.SCHEMA,
            Blueprint.RELATIVE,
            Meta.empty(),
            Origin.ZERO,
            Facing.SOUTH,
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of());
    }

    private static Meta meta(final JsonObject root) {
        final JsonObject meta = obj(root, "meta");
        return new Meta(
            first(meta, root, "name", ""),
            first(meta, null, "description", null),
            first(meta, root, "gtnhVersion", first(meta, root, "gtnh", null)),
            first(meta, root, "source", null),
            first(meta, root, "createdAt", first(meta, root, "created", null)),
            first(meta, root, "plannerPlanId", null));
    }

    private static JsonObject metaJson(final Meta meta) {
        final JsonObject o = new JsonObject();
        o.addProperty("name", meta.name());
        put(o, "description", meta.description());
        put(o, "gtnhVersion", meta.gtnhVersion());
        put(o, "source", meta.source());
        put(o, "createdAt", meta.createdAt());
        put(o, "plannerPlanId", meta.plannerPlanId());
        return o;
    }

    private static Origin origin(final JsonObject root) {
        final JsonObject o = obj(root, "origin");
        return new Origin(num(o, "x", 0), num(o, "y", 64), num(o, "z", 0), num(o, "dimension", num(o, "dim", 0)));
    }

    private static JsonObject originJson(final Origin origin) {
        final JsonObject o = new JsonObject();
        o.addProperty("x", origin.x());
        o.addProperty("y", origin.y());
        o.addProperty("z", origin.z());
        o.addProperty("dimension", origin.dimension());
        return o;
    }

    private static List<Node> nodes(final JsonArray arr) {
        final List<Node> out = new ArrayList<>();
        for (final JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            final JsonObject o = el.getAsJsonObject();
            out.add(
                new Node(
                    str(o, "id", "n" + out.size()),
                    str(o, "label", null),
                    str(o, "kind", null),
                    str(o, "registryName", str(o, "block", null)),
                    num(o, "meta", 0),
                    vec(o, "position", "pos"),
                    Facing.parse(str(o, "facing", "SOUTH")),
                    boxed(o, "gtMetaId"),
                    str(o, "tier", null),
                    boxedDouble(o, "euPerTick"),
                    boxedDouble(o, "amps"),
                    str(o, "plannerCardId", str(o, "planCardId", null)),
                    nbt(o),
                    size(o)));
        }
        return out;
    }

    private static JsonArray nodesJson(final List<Node> nodes) {
        final JsonArray arr = new JsonArray();
        for (final Node n : nodes) {
            final JsonObject o = new JsonObject();
            o.addProperty("id", n.id());
            put(o, "label", n.label());
            put(o, "kind", n.kind());
            put(o, "registryName", n.registryName());
            o.addProperty("meta", n.meta());
            o.add("position", vecJson(n.position()));
            o.addProperty(
                "facing",
                n.facing()
                    .name());
            if (n.gtMetaId() != null) o.addProperty("gtMetaId", n.gtMetaId());
            put(o, "tier", n.tier());
            if (n.euPerTick() != null) o.addProperty("euPerTick", n.euPerTick());
            if (n.amps() != null) o.addProperty("amps", n.amps());
            put(o, "plannerCardId", n.plannerCardId());
            putNbt(o, n.nbt());
            if (n.size() != null) o.add("size", sizeJson(n.size()));
            arr.add(o);
        }
        return arr;
    }

    private static List<Hatch> hatches(final JsonArray arr) {
        final List<Hatch> out = new ArrayList<>();
        for (final JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            final JsonObject o = el.getAsJsonObject();
            out.add(
                new Hatch(
                    str(o, "id", "h" + out.size()),
                    str(o, "nodeId", null),
                    HatchRole.parse(str(o, "role", "input_bus")),
                    vec(o, "position", "pos"),
                    str(o, "side", null),
                    str(o, "registryName", str(o, "block", null)),
                    num(o, "meta", 0),
                    boxed(o, "gtMetaId"),
                    str(o, "tier", null),
                    boxed(o, "slotIndex"),
                    str(o, "filter", null),
                    str(o, "subnetId", null),
                    str(o, "label", null)));
        }
        return out;
    }

    private static JsonArray hatchesJson(final List<Hatch> hatches) {
        final JsonArray arr = new JsonArray();
        for (final Hatch h : hatches) {
            final JsonObject o = new JsonObject();
            o.addProperty("id", h.id());
            put(o, "nodeId", h.nodeId());
            o.addProperty(
                "role",
                h.role()
                    .id());
            o.add("position", vecJson(h.position()));
            put(o, "side", h.side());
            put(o, "registryName", h.registryName());
            o.addProperty("meta", h.meta());
            if (h.gtMetaId() != null) o.addProperty("gtMetaId", h.gtMetaId());
            put(o, "tier", h.tier());
            if (h.slotIndex() != null) o.addProperty("slotIndex", h.slotIndex());
            put(o, "filter", h.filter());
            put(o, "subnetId", h.subnetId());
            put(o, "label", h.label());
            arr.add(o);
        }
        return arr;
    }

    private static List<Block> blocks(final JsonArray arr) {
        final List<Block> out = new ArrayList<>();
        for (final JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            final JsonObject o = el.getAsJsonObject();
            final Vec3i p = vec(o, "position", "pos");
            out.add(
                new Block(
                    has(o, "x") ? num(o, "x", 0) : p.x(),
                    has(o, "y") ? num(o, "y", 0) : p.y(),
                    has(o, "z") ? num(o, "z", 0) : p.z(),
                    str(o, "registryName", str(o, "block", null)),
                    num(o, "meta", 0),
                    str(o, "category", str(o, "role", null)),
                    str(o, "nodeId", null),
                    str(o, "hatchId", null),
                    str(o, "label", null),
                    boxed(o, "gtMetaId"),
                    nbt(o),
                    bool(o, "optional", false),
                    bool(o, "placeholder", false)));
        }
        return out;
    }

    private static JsonArray blocksJson(final List<Block> blocks) {
        final JsonArray arr = new JsonArray();
        for (final Block b : blocks) {
            final JsonObject o = new JsonObject();
            o.addProperty("x", b.x());
            o.addProperty("y", b.y());
            o.addProperty("z", b.z());
            put(o, "registryName", b.registryName());
            o.addProperty("meta", b.meta());
            put(o, "category", b.category());
            put(o, "nodeId", b.nodeId());
            put(o, "hatchId", b.hatchId());
            put(o, "label", b.label());
            if (b.gtMetaId() != null) o.addProperty("gtMetaId", b.gtMetaId());
            putNbt(o, b.nbt());
            if (b.optional()) o.addProperty("optional", true);
            if (b.placeholder()) o.addProperty("placeholder", true);
            arr.add(o);
        }
        return arr;
    }

    private static List<Subnet> subnets(final JsonArray arr) {
        final List<Subnet> out = new ArrayList<>();
        for (final JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            final JsonObject o = el.getAsJsonObject();
            out.add(
                new Subnet(
                    str(o, "id", "s" + out.size()),
                    str(o, "name", null),
                    color(str(o, "cableColor", str(o, "colour", null))),
                    vecList(o, "controllerBlocks"),
                    str(o, "purpose", str(o, "isolation", null))));
        }
        return out;
    }

    private static JsonArray subnetsJson(final List<Subnet> subnets) {
        final JsonArray arr = new JsonArray();
        for (final Subnet s : subnets) {
            final JsonObject o = new JsonObject();
            o.addProperty("id", s.id());
            put(o, "name", s.name());
            put(o, "cableColor", color(s.cableColor()));
            if (!s.controllerBlocks()
                .isEmpty()) o.add("controllerBlocks", vecListJson(s.controllerBlocks()));
            put(o, "purpose", s.purpose());
            arr.add(o);
        }
        return arr;
    }

    private static List<Ae2Endpoint> endpoints(final JsonArray arr) {
        final List<Ae2Endpoint> out = new ArrayList<>();
        for (final JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            final JsonObject o = el.getAsJsonObject();
            out.add(
                new Ae2Endpoint(
                    str(o, "id", "e" + out.size()),
                    str(o, "nodeId", null),
                    str(o, "hatchId", null),
                    vec(o, "position", "pos"),
                    str(o, "subnetId", null),
                    color(str(o, "cableColor", str(o, "colour", null))),
                    Math.max(0, num(o, "channels", 1)),
                    str(o, "role", null),
                    str(o, "label", null),
                    str(o, "preferredFace", null)));
        }
        return out;
    }

    private static JsonArray endpointsJson(final List<Ae2Endpoint> endpoints) {
        final JsonArray arr = new JsonArray();
        for (final Ae2Endpoint e : endpoints) {
            final JsonObject o = new JsonObject();
            o.addProperty("id", e.id());
            put(o, "nodeId", e.nodeId());
            put(o, "hatchId", e.hatchId());
            o.add("position", vecJson(e.position()));
            put(o, "subnetId", e.subnetId());
            put(o, "cableColor", color(e.cableColor()));
            o.addProperty("channels", e.channels());
            put(o, "role", e.role());
            put(o, "label", e.label());
            put(o, "preferredFace", e.preferredFace());
            arr.add(o);
        }
        return arr;
    }

    private static List<Ae2Edge> edges(final JsonArray arr) {
        final List<Ae2Edge> out = new ArrayList<>();
        for (final JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            final JsonObject o = el.getAsJsonObject();
            out.add(
                new Ae2Edge(
                    str(o, "id", "edge" + out.size()),
                    str(o, "subnetId", null),
                    color(str(o, "cableColor", str(o, "colour", null))),
                    str(o, "cableType", null),
                    str(o, "fromEndpointId", str(obj(o, "from"), "id", null)),
                    str(o, "toEndpointId", str(obj(o, "to"), "id", null)),
                    vecList(o, "path"),
                    num(o, "channelsUsed", num(o, "channelLoad", 0)),
                    boxed(o, "peakChannels"),
                    num(o, "capacity", 8),
                    strings(o, "warnings"),
                    str(o, "note", null)));
        }
        return out;
    }

    private static JsonArray edgesJson(final List<Ae2Edge> edges) {
        final JsonArray arr = new JsonArray();
        for (final Ae2Edge e : edges) {
            final JsonObject o = new JsonObject();
            o.addProperty("id", e.id());
            put(o, "subnetId", e.subnetId());
            put(o, "cableColor", color(e.cableColor()));
            put(o, "cableType", e.cableType());
            put(o, "fromEndpointId", e.fromEndpointId());
            put(o, "toEndpointId", e.toEndpointId());
            o.add("path", xyzListJson(e.path()));
            o.addProperty("channelsUsed", e.channelsUsed());
            if (e.peakChannels() != null) o.addProperty("peakChannels", e.peakChannels());
            o.addProperty("capacity", e.capacity());
            o.add("warnings", stringsJson(e.warnings()));
            put(o, "note", e.note());
            arr.add(o);
        }
        return arr;
    }

    private static List<Constraint> constraints(final JsonArray arr) {
        final List<Constraint> out = new ArrayList<>();
        for (final JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            final JsonObject o = el.getAsJsonObject();
            out.add(
                new Constraint(
                    str(o, "kind", str(o, "type", "keep_clear")),
                    str(o, "severity", null),
                    str(o, "message", null),
                    vecList(o, "positions"),
                    str(o, "subnetId", null),
                    str(o, "source", null)));
        }
        return out;
    }

    private static JsonArray constraintsJson(final List<Constraint> constraints) {
        final JsonArray arr = new JsonArray();
        for (final Constraint c : constraints) {
            final JsonObject o = new JsonObject();
            o.addProperty("kind", c.kind());
            put(o, "severity", c.severity());
            put(o, "message", c.message());
            if (!c.positions()
                .isEmpty()) o.add("positions", xyzListJson(c.positions()));
            put(o, "subnetId", c.subnetId());
            put(o, "source", c.source());
            arr.add(o);
        }
        return arr;
    }

    private static Vec3i vec(final JsonObject o, final String key, final String alias) {
        if (o.has(key)) return vecEl(o.get(key));
        if (o.has(alias)) return vecEl(o.get(alias));
        return new Vec3i(num(o, "x", 0), num(o, "y", 0), num(o, "z", 0));
    }

    private static Vec3i vecEl(final JsonElement el) {
        if (el == null || el.isJsonNull()) return new Vec3i(0, 0, 0);
        if (el.isJsonArray()) {
            final JsonArray a = el.getAsJsonArray();
            return new Vec3i(
                a.size() > 0 ? num(a.get(0), 0) : 0,
                a.size() > 1 ? num(a.get(1), 0) : 0,
                a.size() > 2 ? num(a.get(2), 0) : 0);
        }
        if (el.isJsonObject()) {
            final JsonObject o = el.getAsJsonObject();
            return new Vec3i(num(o, "x", 0), num(o, "y", 0), num(o, "z", 0));
        }
        return new Vec3i(0, 0, 0);
    }

    private static JsonObject vecJson(final Vec3i v) {
        final JsonObject o = new JsonObject();
        o.addProperty("x", v.x());
        o.addProperty("y", v.y());
        o.addProperty("z", v.z());
        return o;
    }

    private static List<Vec3i> vecList(final JsonObject o, final String key) {
        final List<Vec3i> out = new ArrayList<>();
        for (final JsonElement el : arr(o, key)) out.add(vecEl(el));
        return out;
    }

    private static JsonArray vecListJson(final List<Vec3i> list) {
        final JsonArray arr = new JsonArray();
        for (final Vec3i v : list) arr.add(vecJson(v));
        return arr;
    }

    /** {@code ae2Edges[].path} and {@code constraints[].positions} emit {@code [x,y,z]}. */
    private static JsonArray xyzListJson(final List<Vec3i> list) {
        final JsonArray arr = new JsonArray();
        for (final Vec3i v : list) {
            final JsonArray p = new JsonArray();
            p.add(new JsonPrimitive(v.x()));
            p.add(new JsonPrimitive(v.y()));
            p.add(new JsonPrimitive(v.z()));
            arr.add(p);
        }
        return arr;
    }

    @Nullable
    private static String color(@Nullable final String text) {
        if (text == null || text.isBlank()) return null;
        return Ae2Color.parse(text)
            .id();
    }

    @Nullable
    private static Size size(final JsonObject o) {
        if (o == null || !o.has("size")
            || o.get("size")
                .isJsonNull())
            return null;
        final JsonElement el = o.get("size");
        if (el.isJsonPrimitive()) {
            final int n = num(el, 0);
            return n <= 0 ? null : new Size(n, n, n);
        }
        if (!el.isJsonObject()) return null;
        final JsonObject s = el.getAsJsonObject();
        final int w = num(s, "w", 1), h = num(s, "h", 1), d = num(s, "d", 1);
        return new Size(Math.max(1, w), Math.max(1, h), Math.max(1, d));
    }

    private static JsonObject sizeJson(final Size size) {
        final JsonObject o = new JsonObject();
        o.addProperty("w", size.w());
        o.addProperty("h", size.h());
        o.addProperty("d", size.d());
        return o;
    }

    @Nullable
    private static String nbt(final JsonObject o) {
        if (o == null || !o.has("nbt")
            || o.get("nbt")
                .isJsonNull())
            return null;
        final JsonElement el = o.get("nbt");
        if (el.isJsonPrimitive()) return el.getAsString();
        return el.toString();
    }

    private static void putNbt(final JsonObject o, @Nullable final String nbt) {
        if (nbt == null || nbt.isBlank()) return;
        try {
            o.add("nbt", new JsonParser().parse(nbt));
        } catch (final RuntimeException e) {
            o.addProperty("nbt", nbt);
        }
    }

    private static List<String> strings(final JsonObject o, final String key) {
        final List<String> out = new ArrayList<>();
        if (!o.has(key)) return out;
        final JsonElement el = o.get(key);
        if (el.isJsonArray()) {
            for (final JsonElement e : el.getAsJsonArray()) if (e.isJsonPrimitive()) out.add(e.getAsString());
        } else if (el.isJsonPrimitive()) out.add(el.getAsString());
        return out;
    }

    private static JsonArray stringsJson(final List<String> list) {
        final JsonArray arr = new JsonArray();
        for (final String s : list) arr.add(new JsonPrimitive(s));
        return arr;
    }

    private static JsonObject obj(final JsonObject o, final String key) {
        if (o == null || !o.has(key)
            || !o.get(key)
                .isJsonObject())
            return new JsonObject();
        return o.getAsJsonObject(key);
    }

    private static JsonArray arr(final JsonObject o, final String key) {
        if (o == null || !o.has(key)
            || !o.get(key)
                .isJsonArray())
            return new JsonArray();
        return o.getAsJsonArray(key);
    }

    private static boolean has(final JsonObject o, final String key) {
        return o != null && o.has(key)
            && !o.get(key)
                .isJsonNull();
    }

    @Nullable
    private static String str(final JsonObject o, final String key, @Nullable final String fallback) {
        if (o == null || !o.has(key)
            || o.get(key)
                .isJsonNull())
            return fallback;
        final JsonElement el = o.get(key);
        if (el.isJsonPrimitive()) return el.getAsString();
        return fallback;
    }

    @Nullable
    private static String first(final JsonObject a, @Nullable final JsonObject b, final String key,
        @Nullable final String fallback) {
        final String fromA = str(a, key, null);
        if (fromA != null) return fromA;
        return str(b, key, fallback);
    }

    private static int num(final JsonObject o, final String key, final int fallback) {
        if (o == null || !o.has(key)
            || !o.get(key)
                .isJsonPrimitive())
            return fallback;
        try {
            return o.get(key)
                .getAsInt();
        } catch (final RuntimeException e) {
            return fallback;
        }
    }

    private static int num(final JsonElement el, final int fallback) {
        try {
            return el.getAsInt();
        } catch (final RuntimeException e) {
            return fallback;
        }
    }

    @Nullable
    private static Integer boxed(final JsonObject o, final String key) {
        if (o == null || !o.has(key)
            || !o.get(key)
                .isJsonPrimitive())
            return null;
        try {
            return o.get(key)
                .getAsInt();
        } catch (final RuntimeException e) {
            return null;
        }
    }

    @Nullable
    private static Double boxedDouble(final JsonObject o, final String key) {
        if (o == null || !o.has(key)
            || !o.get(key)
                .isJsonPrimitive())
            return null;
        try {
            return o.get(key)
                .getAsDouble();
        } catch (final RuntimeException e) {
            return null;
        }
    }

    private static boolean bool(final JsonObject o, final String key, final boolean fallback) {
        if (o == null || !o.has(key)
            || !o.get(key)
                .isJsonPrimitive())
            return fallback;
        try {
            return o.get(key)
                .getAsBoolean();
        } catch (final RuntimeException e) {
            return fallback;
        }
    }

    private static void put(final JsonObject o, final String key, @Nullable final String value) {
        if (value != null && !value.isEmpty()) o.addProperty(key, value);
    }
}
