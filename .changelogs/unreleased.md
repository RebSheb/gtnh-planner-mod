## New

- **Blueprints in the world** – optional hologram of a dropped blueprint file (hatches you can pick, AE2 cables with channel load). Off in the gear until you turn it on. `/gtnhbp` lists, loads, exports, reloads, slices one Y layer, shows a materials list and a colour legend.
- **Plan holograms** – the board's **Holo** key lays the open plan out in the world. Machines you already placed stay put; the rest follow the board. Hatches (including ME) sit on seats the structure actually takes. AE2 cables and pipes are drawn with channel load. The corner list is what is still missing, read from this world. Save and load as a blueprint file; `/gtnhbp schematic` writes a Schematica file of blocks this pack knows.
- **Pipe routes in the world** – placed machines show the blocks of pipe between them, and the hatch the pipe leaves from. That hatch sits where the machine actually allows it (a Distillation Tower's input stays on the bottom, and each distilled fluid leaves from its own height — Benzene from Wood Tar on layer 5). A 2× card pipes each placed machine — the upper one to the upper one, a leftover to another hatch on the last — and each run is sized on its own share. Each item or fluid takes its own hatch and its own blocks — Light Fuel and Fuel do not share, and a single-block machine gives each one its own side — and the pipes join at corners so a run looks like one line. The coloured wire follows those blocks. A run no longer walks through a neighbour and loops back into the controller, and a pipe only docks the face it leaves from. In the gear, under In the world, Shared bus joins machines moving the same thing onto one pipe.
- **Pipe sizes in the world** – a wire between two placed machines names the item or fluid pipe that can carry what that wire moves. The smallest pipe that fits, and more than one when a single pipe can't.

## Better

- Blueprint diffs mark placeholders as grey dashed ghosts and unloaded chunks as violet. They are not drawn as a mismatch. A helper diff already in world space stays on those blocks.
- `/gtnhbp route` skips chunks that are not loaded and stops after a large volume instead of walking the whole box.
- Deleting a drawer puts its rate back on the machine it hung off. Deleting a drawer between machines wires them straight together when there is only one way to.

## Fixed

- The "Nothing to calculate yet" line no longer sits over a task board.
- Fluid tanks from plan links and codes no longer run on their own. They pushed 20 cells a second through the plan with nothing set.
