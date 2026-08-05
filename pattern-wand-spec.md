# Pattern Wand — Technical Spec

**Base project:** `xXseesXx/BetterBuildersWands` (GTNH fork, MC 1.7.10, Forge `cpw.mods.fml` / `ForgeDirection` API)
**Feature:** New wand variant that places multi-block patterns (grid, noise, or layered/advanced noise), with flood-fill matching extended across an entire block palette instead of a single block type.
**Status:** Draft v1
**Integration strategy:** Additive, composition-based. Existing wand classes are touched only to extract two behavior-identical helpers; no existing wand's runtime behavior changes.

---

## 1. Goals

- Add one or more new wand items that place **more than one block type per activation**, driven by a **pattern** (grid / noise / composite).
- Flood-fill traversal must match against **any block used by the active pattern's palette**, not just the block the player clicked on.
- Pattern definitions must be **data-driven** (JSON), not hardcoded, so new patterns can be added without recompiling.
- Preserve all existing wand behavior exactly (wood/stone/iron/diamond tiers, direction lock, face lock, fluid lock, blacklists, custom mappings).
- Keep the flood-fill/pattern-selection logic **unit-testable without a running Minecraft instance**, using the project's existing `IWorldShim`/`IPlayerShim` abstraction.

## 2. Non-goals (v1)

- No in-game pattern editor GUI (patterns are authored as JSON files, not built in-world).
- No "adaptive" palette binding that samples an existing structure to infer palette blocks (flagged as a v2 extension).
- No multiplayer pattern-sharing/sync beyond standard NBT itemstack sync.
- No changes to recipe/crafting balance philosophy — new wand(s) slot into the existing tiering.

---

## 3. Architecture Overview

```
                         ┌────────────────────┐
 Right-click event ───▶  │     BlockEvents      │
                         │ (extended, branches   │
                         │ on item type)         │
                         └─────────┬──────────┘
                    IWandItem      │      IPatternWandItem
                        │          │              │
                        ▼          │              ▼
                 ┌─────────────┐   │      ┌──────────────────┐
                 │ WandWorker  │   │      │ PatternWandWorker │
                 └──────┬──────┘   │      └─────────┬─────────┘
                        │          │                │
        ┌───────────────┴───┐     │     ┌────────────┴─────────────┐
        │ PlaneExpansion    │◀────┴────▶│ IPlacementPattern         │
        │ (shared geometry) │            │ (GridPattern/NoisePattern │
        └───────────────────┘            │  /CompositePattern)      │
                        │                └────────────┬─────────────┘
                        ▼                              ▼
                 ┌────────────────────┐        ┌──────────────┐
                 │ BlockItemResolver  │◀───────▶│ PatternPalette│
                 │ (shared item/drop  │        └──────────────┘
                 │  resolution)       │
                 └────────────────────┘
```

`PlaneExpansion` and `BlockItemResolver` are extracted, behavior-preserving helpers used by **both** workers. Everything else is new and additive.

---

## 4. Package Layout

```
portablejim.bbw.core.pattern/
  IPlacementPattern.java
  GridPattern.java
  NoisePattern.java
  CompositePattern.java
  PaletteEntry.java
  PatternPalette.java
  BlockKey.java
  PatternDefinitionLoader.java     // JSON -> in-memory pattern registry
  PatternWandWorker.java
  PlaneCandidate.java              // Point3d + (u,v) plane coords

portablejim.bbw.core/
  PlaneExpansion.java              // extracted from WandWorker (geometry only)
  BlockItemResolver.java           // extracted from WandWorker (item/drop resolution)

portablejim.bbw.core.items/
  IPatternWandItem.java
  ItemPatternWand.java

portablejim.bbw.core.wands/
  (existing IWand implementations, unchanged)

config/bbw/patterns/
  *.json                           // pattern + palette definitions, user-editable
```

---

## 5. Component Specifications

### 5.1 `BlockKey`
Immutable value type for `(Block, meta)` set membership.

| Field | Type | Notes |
|---|---|---|
| `block` | `Block` | |
| `meta` | `int` | |

Requires correct `equals`/`hashCode`. No mutable state.

### 5.2 `PaletteEntry`

| Field | Type | Notes |
|---|---|---|
| `block` | `Block` | null-safe sentinel `GAP` constant with `isGap = true` |
| `meta` | `int` | |
| `weight` | `float` | used by noise-threshold selection; ignored by grid patterns |
| `isGap` | `boolean` | if true, cell is traversed but never placed |

### 5.3 `PatternPalette`

| Method | Signature | Behavior |
|---|---|---|
| `matches` | `boolean matches(Block b, int meta)` | true if `(b, meta)` is in the palette's match set (used by flood-fill `shouldContinuePattern`) |
| `pickByThreshold` | `PaletteEntry pickByThreshold(float n01, float[] cumulativeThresholds)` | maps a `0..1` noise sample to a weighted palette entry |
| `get` | `PaletteEntry get(int index)` | indexed lookup for grid patterns |

**Invariant:** `matchSet` is derived once at load time from all non-gap entries; gap entries never contribute to `matchSet`.

### 5.4 `IPlacementPattern`

```java
public interface IPlacementPattern {
    /**
     * relU, relV: coordinates within the placement plane, relative to the
     * clicked block (0,0). Axis meaning depends on placeDirection and is
     * resolved by PatternWandWorker before calling sample().
     */
    PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed);
}
```

Implementations: `GridPattern`, `NoisePattern`, `CompositePattern` (see §7 for algorithmic detail).

### 5.5 `PatternWandWorker`

Responsibilities:
- Run the flood-fill (via shared `PlaneExpansion` geometry) using `PatternPalette.matches()` instead of single-block equality.
- Track `(u, v)` plane coordinates per queued candidate.
- Sample `IPlacementPattern` per candidate to decide gap vs. placement, and which `PaletteEntry` to place.
- Continue flood expansion through gap cells without placing anything there.
- Resolve each non-gap `PaletteEntry` to a real `ItemStack` via `BlockItemResolver`, check inventory availability via `IPlayerShim.countItems`, and either skip, substitute a configured fallback entry, or (config flag) abort the whole placement.
- Return a `LinkedHashMap<Point3d, PaletteEntry>` plan; a second method (`placePatternBlocks`) commits it to the world.

**Not** a subclass of `WandWorker`. Constructed the same way (`new PatternWandWorker(wand, playerShim, worldShim, pattern, palette)`), used from its own branch in `BlockEvents`.

### 5.6 `PlaneExpansion` (extracted, unchanged behavior)

```java
static void enqueueNeighbors(Deque<PlaneCandidate> queue, PlaneCandidate current,
        ForgeDirection placeDirection, EnumLock directionLock, EnumLock faceLock);
```

Byte-for-byte port of the existing `UP/DOWN/NORTH/SOUTH/EAST/WEST` branch from `WandWorker.getBlockPositionList`, generalized to also propagate `(u, v)` deltas. `WandWorker` is refactored to call this instead of holding the switch inline; its output for existing wands must be unchanged (see §9, characterization tests).

### 5.7 `BlockItemResolver` (extracted, unchanged behavior)

Ports `getProperItemStack` / `getEquivalentItemStack` out of `WandWorker` unchanged, including `CustomMapping`, blacklist set checks, and silk-touch drop resolution. Used by both `WandWorker` and `PatternWandWorker`.

### 5.8 `IPatternWandItem` / `ItemPatternWand`

```java
public interface IPatternWandItem extends IWandItem {
    IPlacementPattern getPattern(ItemStack wand);
    PatternPalette getPalette(ItemStack wand);
    void cyclePattern(ItemStack wand, boolean forward);
}
```

`ItemPatternWand` stores selected pattern id (and any palette bindings) in itemstack NBT, following the existing convention used for `getMode`/`getFaceLock`/`getFluidMode`.

---

## 6. Data Formats

### 6.1 Pattern JSON schema

Location: `config/bbw/patterns/<id>.json`

| Field | Type | Required | Notes |
|---|---|---|---|
| `id` | string | yes | unique, referenced by wand NBT |
| `displayName` | string | yes | shown in tooltip/chat on cycle |
| `type` | enum: `grid`, `noise`, `composite` | yes | |
| `alignToWallOrientation` | bool | no (default true) | rotates grid axes to match clicked face |
| `palette` | array of `{block, meta, weight}` | yes | |
| `grid` | object `{width, height, cells: [int]}` | required if `type=grid` or `composite.base` | `cells` values index into `palette`; `-1` = gap |
| `noise` | object `{frequency, octaves, thresholds: [float]}` | required if `type=noise` or `composite.overlay` | `thresholds` cumulative, length = `palette.length` |
| `composite` | object `{base: <grid>, overlay: <noise>, overlayInfluence: float}` | required if `type=composite` | |

**Example — brick wall with mossy-noise overlay:**

```json
{
  "id": "mossy_brick_wall",
  "displayName": "Mossy Brick Wall",
  "type": "composite",
  "alignToWallOrientation": true,
  "palette": [
    { "block": "minecraft:brick_block", "meta": 0, "weight": 1.0 },
    { "block": "minecraft:mossy_cobblestone", "meta": 0, "weight": 1.0 }
  ],
  "composite": {
    "base": { "width": 1, "height": 1, "cells": [0] },
    "overlay": { "frequency": 0.35, "octaves": 2, "thresholds": [0.8, 1.0] },
    "overlayInfluence": 0.8
  }
}
```

### 6.2 Wand itemstack NBT schema

| Tag | Type | Notes |
|---|---|---|
| `bbwPatternId` | String | matches a loaded pattern's `id` |
| `bbwPaletteOverride` | (optional, v2) compound list | per-slot block/meta overrides for adaptive binding |
| existing tags (`mode`, `faceLock`, `fluidMode`, `blocksPlaced`, etc.) | unchanged | inherited from `IWandItem` contract |

---

## 7. Algorithm Spec

### 7.1 Flood-fill match rule (replaces single-block equality)

```
shouldContinuePattern(candidate, palette, supportBlock, supportMeta, bb, fluidLock):
    if candidate is not air:
        if not (fluidLock == IGNORE and supportBlock is fluid): return false
    if not palette.matches(supportBlock, supportMeta): return false
    return not world.entitiesInBox(bb)
```

### 7.2 Gap-cell traversal rule

A cell whose sampled `PaletteEntry.isGap == true`:
- **is not** added to the placement plan (`toPlace`),
- **is still** expanded for neighbors (so checkerboard/lattice patterns don't get cut off mid-flood),
- **does not** require its own supporting-block match beyond the base air/entity check — the palette match check in §7.1 still applies to whatever *is* under it, since that's what the flood is walking across.

### 7.3 Plane coordinate mapping

`(u, v)` are assigned once at the flood-fill origin (`u=0, v=0` at the clicked block) and incremented/decremented by `PlaneExpansion` alongside the existing N/S/E/W/diagonal branches, using the same axis pairing the branches already imply per `placeDirection`:

| `placeDirection` | u-axis | v-axis |
|---|---|---|
| UP / DOWN | North↔South | East↔West |
| NORTH / SOUTH | Up↔Down | East↔West |
| EAST / WEST | Up↔Down | North↔South |

`GridPattern.sample` uses `Math.floorMod(u, width)`, `Math.floorMod(v, height)` for tiling. `NoisePattern.sample` uses raw `(u, v)` (or world coordinates, config flag `noiseCoordinateSpace: plane|world`) as the noise input, `plane` for tiling that recenters per-click, `world` for seams that stay continuous across separate wand uses on the same wall.

### 7.4 Noise implementation

Use vanilla `net.minecraft.world.gen.NoiseGeneratorSimplex` (already present on the 1.7.10 classpath, used internally by terrain gen) rather than adding a new noise dependency. `octaves > 1` sums successive calls at doubled frequency / halved amplitude (standard FBM) for the "advanced noise" case.

---

## 8. Integration Points

- **`BlockEvents.blockHighlightEvent`**: add an `instanceof IPatternWandItem` branch parallel to the existing `IWandItem` branch, constructing `PatternWandWorker` and rendering per-cell outlines colored/keyed by palette entry (visual distinction between placed vs. gap cells during preview).
- **Block-placement event handler** (right-click-place): same branching; calls `PatternWandWorker.getPatternBlockPositionList()` then `placePatternBlocks()`.
- **`WandWorker`**: refactored only to call `PlaneExpansion.enqueueNeighbors()` and `BlockItemResolver` methods instead of inline code. No behavioral change.
- **Item registration**: new `ItemPatternWand` instance(s) registered alongside existing wand tiers in the mod's item registry init.
- **Config**: `PatternDefinitionLoader` scans `config/bbw/patterns/*.json` on mod init (or `FMLServerStartingEvent`/equivalent for 1.7.10), validates each file, logs and skips malformed entries rather than hard-crashing.

---

## 9. Testing Plan

All logic in `PatternWandWorker`, `PlaneExpansion`, `BlockItemResolver`, and the `IPlacementPattern` implementations is exercised via **mock `IWorldShim`/`IPlayerShim`** — no Minecraft runtime required.

1. **Characterization tests (write first):** capture `WandWorker`'s exact current output for a representative set of scenarios (each direction, each `EnumLock` combination, fluid-lock on/off, entity-in-box) *before* extracting `PlaneExpansion`/`BlockItemResolver`. Re-run after extraction; outputs must be identical.
2. **`GridPattern` unit tests:** tiling correctness (non-multiple-of-size flood extents), gap handling, rotation alignment per `placeDirection`.
3. **`NoisePattern` unit tests:** deterministic given a fixed seed/coordinates; threshold boundaries land on expected palette entries.
4. **`PatternWandWorker` flood tests:** palette-membership matching across ≥2 block types; gap-traversal doesn't truncate connected regions; `maxBlocks` cap still respected.
5. **Inventory-shortfall tests:** missing palette item → skip / substitute / abort behaviors, each independently testable via mock `IPlayerShim.countItems`.
6. **JSON schema tests:** malformed pattern files are rejected with a logged reason, not a crash; valid files round-trip into correct `IPlacementPattern` + `PatternPalette` objects.

---

## 10. Implementation Phases

| Phase | Scope |
|---|---|
| 0 | Characterization tests for existing `WandWorker` behavior (safety net) |
| 1 | Extract `PlaneExpansion` + `BlockItemResolver`; confirm existing wands unchanged (tests from Phase 0 pass) |
| 2 | `BlockKey`, `PaletteEntry`, `PatternPalette`, `GridPattern` + unit tests |
| 3 | `PatternWandWorker` (grid-only) + `IPatternWandItem`/`ItemPatternWand` + `BlockEvents` integration; playable end-to-end with hardcoded test pattern |
| 4 | `PatternDefinitionLoader` + JSON schema; move test pattern to config |
| 5 | `NoisePattern` + `CompositePattern` |
| 6 | Pattern cycling UX (sneak+scroll or GUI), tooltip/chat feedback |
| 7 | Balance pass (max blocks per pattern tier, crafting recipe placement in existing tier progression) |
| 8 (v2, out of scope for v1) | Adaptive palette binding from existing structures |

---

## 11. Risks / Open Questions

- **Collision-box source for gap-adjacent placement checks:** `shouldContinuePattern` needs *some* concrete block to compute `AxisAlignedBB` for the entity check even before the pattern is sampled at that cell — need to confirm whether the palette's "representative" block (e.g., palette[0]) is an adequate stand-in, or whether the check should be deferred until after sampling.
- **Fallback substitution UX:** silently skipping cells when a palette item runs out could produce visually broken patterns mid-build; may want a chat warning or a "stop and report" mode as the default rather than silent skip.
- **`alignToWallOrientation` interaction with noise coordinate space:** rotating the grid but sampling noise in world-space could desync the two layers in `CompositePattern`; needs an explicit test case.
- **Balance:** multi-block-per-use wands are strictly more powerful than single-block wands at equal `maxBlocks`; needs a tiering decision (e.g., pattern wands sit above diamond, or `maxBlocks` is scaled down per pattern cell count).
