# Sortbox

Server-side chest and inventory sorting for Fabric. Vanilla clients connect with no mods —
the trigger is a click gesture and the result goes back through normal menu sync.

## Use

**Double-click an empty slot** (with an empty cursor) to sort:

- in a **chest / barrel / ender chest / shulker box / hopper / dropper** section → sorts that container
- in your **own inventory** section (any screen) → sorts your main storage (rows 1–3; the hotbar is never touched)

Two plain clicks on the same empty slot are a vanilla no-op, so the gesture is safe to hijack.
Furnaces, villagers, anvils, and other menus with special slots are deliberately not sortable.

## Commands (per-player, persisted)

| Command | Effect |
|---|---|
| `/sort` | show current settings |
| `/sort alpha` | order by display name (renamed items file under their name) — default |
| `/sort id` | order by registry id (`minecraft:oak_*` families stay adjacent) |
| `/sort merge on\|off` | combine partial stacks of identical items when sorting — default **on** |
| `/sort stack on\|off` | quick-stack: on chest sort, pull matching items in from your main inventory (only types the chest already holds; hotbar/armor/offhand never touched) — default **off** |

## Split stacks & merging

Only stacks that are *identical* (item + all components) ever merge — different enchantments,
damage, or anvil renames are always kept separate. Deliberately split stacks of identical items
will recombine when `merge` is on; there is no signal that distinguishes an intentional split
from leftovers, which is exactly why it's a per-player toggle. With `merge off`, sorting is
order-only: every stack keeps its exact count, identical items just end up adjacent, fullest first.

Sorting only runs on the explicit gesture — nothing rearranges on its own.

## Safety

Before writing anything back, the arrangement is re-verified against the snapshot (same item
totals per bucket, same slot budget). On any mismatch the container is left untouched and the
attempt is logged — a refused sort beats a lost stack.

## Config (`config/sortbox.json`)

- `doubleClickWindowMs` (400) — gesture window
- `hintOnJoin` (true) — one-time gesture hint on first join

## Build

```
./gradlew build
```

Jar lands in `build/libs/`. Targets MC 26.1.2, Java 25, Fabric API.
