# Blueprint hologram — local testing

Client-only. Nothing talks to a server, agentbridge, or port 8765. The gear toggle **Blueprints** is off until you turn it on.

## Folder

Drop JSON into:

```
.minecraft/config/gtnhplanner/blueprints/<name>.json
.minecraft/config/gtnhplanner/blueprints/<name>.diff.json   # optional sidecar
```

Dev game: `run/client/config/gtnhplanner/blueprints/`. Names are a basename only (`ore-line.json`). Paths, `..`, and `.diff.json` as the load name are refused.

Turn on **In the world → Blueprints**. Optional: **Hide matched**, **Blueprint legend**, **ME hatches**, **Live build list**.

## From an in-game plan

1. Open a plan with machines (recipe cards). The board's **Holo** key, a card's place menu **Lay the plan out in the world**, `/gtnhbp layout`, or the unbound Controls key **Lay the open plan out as holograms**.
2. The planner closes. Look at a block: new machines sit on the face in front of it, in board order, with a gap. Cards you already placed with L stay where they are. Sneak+R / G / Del still turn, move and remove them.
3. Right-click a gold hatch seat to pick Input/Output bus or hatch, energy, muffler, maintenance, or ME. Only seats that structure allows are listed when the hologram came from a plan.
4. AE2 cables (and GT pipes between wired cards) route off the render thread. Channel badges are planned channels. `/gtnhbp route` runs it again against live obstacles in loaded chunks.
5. The corner list is remaining / needed, from this client's world (no sidecar). `/gtnhbp scan` refreshes it. Cyan = missing, amber = wrong, green = built (hidden if Hide matched).
6. The layout is written as Blueprint v1 under `config/gtnhplanner/blueprints/<plan-name>.json`. `/gtnhbp export` and `load` round-trip it. `/gtnhbp schematic <name>` writes a `.schematic` of blocks whose names this pack actually has.

Ghost casings fill in a machine at a time after you have looked at that multiblock (the existing world ghosts build the structure). Until then the hologram still shows controllers, hatches and cables.

## Commands (`/gtnhbp`)

| Command | What it does |
| --- | --- |
| `list` | Files in the folder |
| `load <file>` | Read JSON + sidecar; resets the Y slice |
| `reload` | Re-read the same files; keeps slice / legend |
| `export <name>` | Write into that folder only |
| `diff [file]` | Re-read `<stem>.diff.json` |
| `route` | AE2 A* using live obstacles (chunk-safe, cap 65536) |
| `slice <y\|all\|up\|down>` | Ghosts and hatch markers on one world Y |
| `bom` | Materials; placeholders listed separately |
| `legend` | Toggle the corner colour key |
| `layout` | Lay the open plan out in the world |
| `scan` | Compare hologram cells to this world |
| `schematic [name]` | Write a Schematica file of known blocks |
| `clear` | Unload |

Right-click a hatch ghost to pick its role (Esc cancels). A blueprint for dimension 0 does not draw in the Nether or End.

## Diff tints

Sidecar arrays: `matched`, `missing`, `wrong`, `extraObstacles`, `placeholders`, `unloaded`. Optional `summary`, `syntheticFixture`, `ae2LiveChannelsNote` are ignored if odd-shaped.

`/planner/diff` from agentbridge-474cf22 may arrive as `{"ok":true,"data":{...}}` (or `{"ok":false,"error":"..."}`). The hologram unwraps `data` and treats **row** `x,y,z` as **world** (`origin + local`, so `y` is already 64 when the origin is 64). `coordinateSpace: "relative"` on that payload is the *blueprint's* space, not the rows — it must not add origin again. A tiny legacy sidecar with only `"coordinateSpace":"relative"` and local xyz still shifts by origin. Rows are usually flat (`registryName` / `actualRegistryName`), not nested `expected`/`found`.

| Kind | Look |
| --- | --- |
| matched | green (hidden if Hide matched) |
| missing | cyan |
| wrong | amber |
| extraObstacles | red |
| placeholders | muted grey **dashed** — not a mismatch |
| unloaded | muted slate/violet outline — chunk not loaded on the server |

Priority when a cell is in several lists: obstacle > wrong > missing > unloaded > placeholder > matched.

## AE2 legend

- Thin tube: covered/smart, **8** channels.
- Thicker tube: dense / P2P, **32** channels.
- Red fill: mixed colour or overload warning.
- Magenta dashed line + label: `p2p_in` / `p2p_out` pair on the same subnet.
- Channel badges are **planned channels only**, not live AE2.

## Mock diff

1. Load a small relative blueprint (a few casings + one hatch).
2. Copy `<name>.json` to `<name>.diff.json` and replace the body with:

```json
{
  "matched": [{ "x": 100, "y": 64, "z": 200 }],
  "missing": [{ "x": 101, "y": 64, "z": 200 }],
  "wrong": [{ "x": 102, "y": 64, "z": 200 }],
  "placeholders": [{ "x": 103, "y": 64, "z": 200 }],
  "unloaded": [{ "x": 104, "y": 64, "z": 200 }],
  "extraObstacles": [{ "x": 105, "y": 64, "z": 200 }],
  "summary": { "ok": true },
  "syntheticFixture": true,
  "ae2LiveChannelsNote": "planned channels only"
}
```

Use world coordinates (origin + local) for each cell.

3. `/gtnhbp reload` or `diff`. Grey dashed ≠ red. Violet ≠ missing cyan.
4. `agentbridge_client.py pull-diff` (elsewhere) writes that sidecar; `/gtnhbp reload` picks it up without clearing `/gtnhbp slice`.

Headless fixtures under `src/test/resources/blueprint/`: ore-proc (48 placeholders) and vacuum-nuke (**2** placeholders — coolant chest + ME interface stubs). Nuclear Reactor is `IC2:blockGenerator` meta 5 and the six chambers are `IC2:blockReactorChamber` meta 0 (uppercase `IC2:`).

## Troubleshooting

- Nothing in the world: gear **Blueprints** off, wrong dimension, or slice Y filtering every ghost (`/gtnhbp slice all`).
- Freeze on `/gtnhbp route`: should not. Chat says `truncated at 65536` or `unloaded skipped`. Fly to load chunks and route again.
- Export missing: the file is only under `config/gtnhplanner/blueprints/`. A name with `/` or `..` is refused.
- Hatch picker stuck: Esc, or leave the world — it closes on unload and disconnect.
- GL artefacts after the hologram: report a screenshot; world-last draw restores blend / depth / line width in `finally`.
