# Custom Pattern Guide - Better Builder's Wands

**Version:** 2.0.0  
**Last Updated:** 2026-08-05

## Table of Contents

1. [Introduction](#introduction)
2. [Getting Started](#getting-started)
3. [Schema Structure](#schema-structure)
4. [Pattern Types](#pattern-types)
5. [Complete Examples](#complete-examples)
6. [Advanced Techniques](#advanced-techniques)
7. [Troubleshooting](#troubleshooting)

---

## Introduction

Custom patterns allow you to define your own block placement rules using JSON files. These patterns run **entirely on the client** - the server never sees your pattern definitions, only the final block positions you want to place.

### What You Can Do

- Create custom grid patterns (checkerboard, stripes, frames, etc.)
- Add noise-based organic patterns (speckled, terrain-like)
- Layer multiple patterns together (composite)
- Scale patterns up for larger designs
- True randomization for natural looks
- All without modifying server files or restarting the server!

### How It Works

1. You create a JSON file in `config/betterbuilderswands/patterns/`
2. The client loads it on startup (hot-reload available)
3. You select blocks in the pattern wand's palette GUI
4. The pattern determines which palette slot to use at each position
5. Client sends final positions to server, server validates and places

---

## Getting Started

### Step 1: Create the Patterns Directory

Create this folder structure if it doesn't exist:
```
config/
└── betterbuilderswands/
    └── patterns/
        └── (your .json files go here)
```

### Step 2: Create Your First Pattern

Create a file named `my_checkerboard.json`:

```json
{
  "schemaVersion": 1,
  "id": "myname:my_checkerboard",
  "displayName": "My Checkerboard",
  "type": "grid",
  "params": {
    "tileWidth": 2,
    "tileHeight": 2,
    "mode": "checker"
  }
}
```

### Step 3: Reload Patterns

- Restart Minecraft, OR
- Use the pattern reload keybind (if configured)

### Step 4: Use Your Pattern

1. Get a pattern wand
2. Shift + Right-click to open palette GUI
3. Fill palette slots with blocks
4. Scroll through patterns to find yours
5. Place blocks - the pattern decides which palette slot to use at each position!

---

## Schema Structure

Every pattern JSON file must follow this structure:

```json
{
  "schemaVersion": 1,
  "id": "namespace:pattern_name",
  "displayName": "Human Readable Name",
  "type": "pattern_type_here",
  "params": {
    // Type-specific parameters (see next section)
  }
}
```

### Required Fields

| Field | Type | Description | Example |
|-------|------|-------------|---------|
| `schemaVersion` | integer | Must be `1` | `1` |
| `id` | string | Unique identifier (use namespace) | `"myname:cool_pattern"` |
| `displayName` | string | Name shown in-game | `"Cool Pattern"` |
| `type` | string | Pattern type (see below) | `"grid"` |
| `params` | object | Type-specific parameters | `{}` |

### ID Naming Convention

Use a namespace to avoid conflicts:
- ✅ Good: `"yourname:brick_wall"`, `"experimental:noise_test"`
- ❌ Bad: `"pattern1"`, `"test"` (too generic, may conflict)

---

## Pattern Types

Better Builder's Wands supports **6 pattern types**. Each has different parameters and use cases.



### 1. Grid Patterns (`"type": "grid"`)

**Use Case:** Repeating tile patterns - checkerboards, stripes, frames, diagonals

**How It Works:** Divides the plane into a grid and assigns each cell a palette index.

#### Parameters

| Parameter | Type | Required | Range | Description |
|-----------|------|----------|-------|-------------|
| `tileWidth` | integer | Yes | 1-16 | Width of repeating tile |
| `tileHeight` | integer | Yes | 1-16 | Height of repeating tile |
| `mode` | string | No | See below | Pre-defined pattern mode |

#### Mode Options

| Mode | Description | Example Use |
|------|-------------|-------------|
| `"checker"` | Classic checkerboard | Alternating floor tiles |
| `"stripe"` | Horizontal stripes | Layered walls |
| `"frame"` | Border with center | Window frames, picture frames |
| `"diagonal"` | Diagonal stripes | Dynamic wall patterns |

**Default:** `"checker"` if not specified

#### How Grid Cells Work

The grid repeats infinitely. Each cell is assigned a palette index (0 or 1 for 2-slot patterns).

Example with `tileWidth: 2, tileHeight: 2, mode: "checker"`:
```
Pattern grid:     Palette slots used:
0 1               Slot 0  Slot 1
1 0               Slot 1  Slot 0
```

#### Complete Examples

**Simple 2x2 Checkerboard:**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:checker_2x2",
  "displayName": "Checkerboard 2x2",
  "type": "grid",
  "params": {
    "tileWidth": 2,
    "tileHeight": 2,
    "mode": "checker"
  }
}
```

**Horizontal Stripes (4 blocks wide):**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:wide_stripes",
  "displayName": "Wide Horizontal Stripes",
  "type": "grid",
  "params": {
    "tileWidth": 4,
    "tileHeight": 4,
    "mode": "stripe"
  }
}
```

**3x3 Frame Pattern:**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:window_frame",
  "displayName": "Window Frame",
  "type": "grid",
  "params": {
    "tileWidth": 3,
    "tileHeight": 3,
    "mode": "frame"
  }
}
```

**Diagonal Pattern:**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:diagonal_stripe",
  "displayName": "Diagonal Stripes",
  "type": "grid",
  "params": {
    "tileWidth": 3,
    "tileHeight": 3,
    "mode": "diagonal"
  }
}
```

---

### 2. Noise Patterns (`"type": "noise"`)

**Use Case:** Organic, speckled patterns - weathered walls, mixed stone

**How It Works:** Uses Perlin noise to randomly vary between palette slots. High frequency = lots of variation.

#### Parameters

| Parameter | Type | Required | Range | Description |
|-----------|------|----------|-------|-------------|
| `frequency` | float | Yes | 0.0-1.0 | How often pattern changes (higher = more speckled) |
| `octaves` | integer | Yes | 1-8 | Detail levels (more = finer detail) |
| `seed` | long | No | any | Random seed (omit for random) |

#### Parameter Effects

**Frequency:**
- `0.05` or less: Very large blobs, smooth transitions
- `0.15`: Medium-sized patches
- `0.25` or more: Fine speckles, very mixed

**Octaves:**
- `1`: Smooth, blob-like
- `2-3`: Balanced detail
- `4+`: Very detailed, almost fractal

**Seed:**
- Same seed = same pattern every time
- Omit or change seed = different pattern

#### Complete Examples

**Fine Speckled (Mixed Stone):**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:mixed_stone",
  "displayName": "Mixed Stone",
  "type": "noise",
  "params": {
    "frequency": 0.25,
    "octaves": 3,
    "seed": 12345
  }
}
```

**Medium Patches (Weathered Wall):**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:weathered",
  "displayName": "Weathered Wall",
  "type": "noise",
  "params": {
    "frequency": 0.15,
    "octaves": 2,
    "seed": 67890
  }
}
```

**Large Blobs (Ore Veins):**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:ore_veins",
  "displayName": "Ore Veins",
  "type": "noise",
  "params": {
    "frequency": 0.05,
    "octaves": 1,
    "seed": 99999
  }
}
```

---

### 3. Gradient Noise Patterns (`"type": "gradient_noise"`)

**Use Case:** Smooth, flowing patterns - terrain-like layers, marble

**How It Works:** Like noise but smoother - creates gentle gradients instead of sharp changes.

#### Parameters

**IDENTICAL to `noise` type** (see above):
- `frequency`: 0.0-1.0 (lower = smoother transitions)
- `octaves`: 1-8 (detail levels)
- `seed`: optional random seed

#### Difference from Regular Noise

- `noise`: Sharp transitions, speckled
- `gradient_noise`: Smooth transitions, flowing

Think of it like:
- Noise = mixed cobblestone and stone
- Gradient Noise = smooth stone flowing into cobblestone

#### Complete Examples

**Terrain Layers:**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:terrain_layers",
  "displayName": "Terrain Layers",
  "type": "gradient_noise",
  "params": {
    "frequency": 0.05,
    "octaves": 3,
    "seed": 11111
  }
}
```

**Marble Effect:**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:marble",
  "displayName": "Marble",
  "type": "gradient_noise",
  "params": {
    "frequency": 0.08,
    "octaves": 4,
    "seed": 22222
  }
}
```

**Rough Terrain:**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:rough_terrain",
  "displayName": "Rough Terrain",
  "type": "gradient_noise",
  "params": {
    "frequency": 0.12,
    "octaves": 5,
    "seed": 33333
  }
}
```



---

### 4. Random Patterns (`"type": "random"`)

**Use Case:** True randomization - each block completely random

**How It Works:** Every block position gets a weighted random selection from the palette.

#### Parameters

| Parameter | Type | Required | Range | Description |
|-----------|------|----------|-------|-------------|
| `seed` | long | No | any | Random seed (omit for random) |

**That's it!** Random patterns are simple - just pure randomness.

#### How Weighting Works

The random pattern respects your **palette slot stack sizes** as weights:

Example:
- Slot 0: Stone x5 → 5/7 chance (~71%)
- Slot 1: Cobble x2 → 2/7 chance (~29%)

Use stack size to control how often each block appears!

#### Complete Examples

**Pure Random (Equal Weights):**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:pure_random",
  "displayName": "Pure Random",
  "type": "random",
  "params": {
    "seed": 42069
  }
}
```

**Random Without Seed (Different Every Time):**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:chaos",
  "displayName": "Chaos",
  "type": "random",
  "params": {}
}
```

**Pro Tip:** Use with different stack sizes in palette for weighted randomization!
- 10x stone, 5x cobble, 1x mossy cobble = mostly stone, some cobble, rare mossy

---

### 5. Scaled Patterns (`"type": "scaled"`)

**Use Case:** Make any pattern bigger - scale up small patterns

**How It Works:** Wraps another pattern and multiplies its size by a scale factor.

#### Parameters

| Parameter | Type | Required | Range | Description |
|-----------|------|----------|-------|-------------|
| `wraps` | string | Yes | pattern ID | The pattern to scale up |
| `scale` | integer | Yes | 1-16 | Scale multiplier |

#### Important Notes

- The wrapped pattern must exist and be loaded BEFORE this one
- Alphabetical loading order matters (see tips below)
- Scale of 1 = no change, 2 = double size, etc.

#### Complete Examples

**2x2 Checkerboard Scaled to 4x4:**

First, create the base pattern (`a_base_checker.json`):
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:base_checker",
  "displayName": "Base Checker",
  "type": "grid",
  "params": {
    "tileWidth": 2,
    "tileHeight": 2,
    "mode": "checker"
  }
}
```

Then, create the scaled version (`b_big_checker.json`):
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:big_checker",
  "displayName": "Big Checkerboard",
  "type": "scaled",
  "params": {
    "wraps": "mypatterns:base_checker",
    "scale": 2
  }
}
```

Result: Each cell of the checkerboard is now 2x2 blocks instead of 1x1!

**Scaled Noise (Larger Blobs):**

Base noise (`a_fine_noise.json`):
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:fine_noise",
  "displayName": "Fine Noise",
  "type": "noise",
  "params": {
    "frequency": 0.25,
    "octaves": 3,
    "seed": 11111
  }
}
```

Scaled up (`b_chunky_noise.json`):
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:chunky_noise",
  "displayName": "Chunky Noise",
  "type": "scaled",
  "params": {
    "wraps": "mypatterns:fine_noise",
    "scale": 4
  }
}
```

**Extreme Scaling (Giant Patterns):**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:mega_checker",
  "displayName": "Mega Checkerboard",
  "type": "scaled",
  "params": {
    "wraps": "mypatterns:base_checker",
    "scale": 16
  }
}
```

**Pro Tip:** Name files with `a_`, `b_`, etc. prefixes to control load order!

---

### 6. Composite Patterns (`"type": "composite"`)

**Use Case:** Layer two patterns together - grid base with noise overlay

**How It Works:** Samples two patterns and blends them based on influence factor.

#### Parameters

| Parameter | Type | Required | Range | Description |
|-----------|------|----------|-------|-------------|
| `a` | string | Yes | pattern ID | Base pattern (usually grid) |
| `b` | string | Yes | pattern ID | Overlay pattern (usually noise) |
| `mode` | string | No | percentage | Blend mode (0-100 or "overlay") |
| `seed` | long | No | any | Blending randomness seed |

#### Mode Parameter

- **Numeric (0-100):** Percentage of overlay influence
  - `"0"`: 100% base pattern (pattern A only)
  - `"50"`: 50/50 blend
  - `"100"`: 100% overlay (pattern B only)
- **`"overlay"` (default):** 50/50 blend

#### Important Notes

- Both patterns must exist before the composite
- Load order matters (use filename prefixes)
- Works best with grid base + noise overlay

#### Complete Examples

**Brick Wall with Moss (50% noise overlay):**

Base grid (`a_brick_grid.json`):
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:brick_grid",
  "displayName": "Brick Grid",
  "type": "grid",
  "params": {
    "tileWidth": 4,
    "tileHeight": 2,
    "mode": "checker"
  }
}
```

Moss noise (`a_moss_noise.json`):
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:moss_spots",
  "displayName": "Moss Spots",
  "type": "noise",
  "params": {
    "frequency": 0.2,
    "octaves": 2,
    "seed": 77777
  }
}
```

Composite (`b_mossy_bricks.json`):
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:mossy_bricks",
  "displayName": "Mossy Brick Wall",
  "type": "composite",
  "params": {
    "a": "mypatterns:brick_grid",
    "b": "mypatterns:moss_spots",
    "mode": "50",
    "seed": 88888
  }
}
```

**Heavy Overlay (75% noise):**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:weathered_bricks",
  "displayName": "Heavily Weathered Bricks",
  "type": "composite",
  "params": {
    "a": "mypatterns:brick_grid",
    "b": "mypatterns:moss_spots",
    "mode": "75",
    "seed": 99999
  }
}
```

**Light Overlay (25% noise):**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:lightly_mossy",
  "displayName": "Lightly Mossy Bricks",
  "type": "composite",
  "params": {
    "a": "mypatterns:brick_grid",
    "b": "mypatterns:moss_spots",
    "mode": "25",
    "seed": 12121
  }
}
```

**Two Noise Patterns Blended:**
```json
{
  "schemaVersion": 1,
  "id": "mypatterns:dual_noise",
  "displayName": "Complex Texture",
  "type": "composite",
  "params": {
    "a": "mypatterns:fine_noise",
    "b": "mypatterns:chunky_noise",
    "mode": "50",
    "seed": 34343
  }
}
```



---

## Complete Examples

This section shows full pattern recipes for common use cases.

### Example 1: Classic Floor Tiles

**Goal:** Alternating stone and cobblestone floor tiles in a 2x2 pattern

**File:** `floor_tiles.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:floor_tiles",
  "displayName": "Floor Tiles",
  "type": "grid",
  "params": {
    "tileWidth": 2,
    "tileHeight": 2,
    "mode": "checker"
  }
}
```

**Palette Setup:**
- Slot 0: Stone (x1)
- Slot 1: Cobblestone (x1)

**Result:** Perfect alternating floor tiles!

---

### Example 2: Brick Wall with Random Cracks

**Goal:** Mostly brick with occasional cracked brick

**File:** `cracked_bricks.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:cracked_bricks",
  "displayName": "Cracked Brick Wall",
  "type": "random",
  "params": {
    "seed": 55555
  }
}
```

**Palette Setup:**
- Slot 0: Brick Block (x9) → 90% of wall
- Slot 1: Cracked Stone Brick (x1) → 10% of wall

**Result:** Mostly solid bricks with occasional cracks!

---

### Example 3: Natural Stone Wall

**Goal:** Mixed stone, cobble, and andesite for natural cave look

**File:** `natural_stone.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:natural_stone",
  "displayName": "Natural Stone",
  "type": "noise",
  "params": {
    "frequency": 0.2,
    "octaves": 3,
    "seed": 12345
  }
}
```

**Palette Setup:**
- Slot 0: Stone (x5)
- Slot 1: Cobblestone (x3)
- Slot 2: Andesite (x2)

**Result:** Natural-looking stone with varied texture!

---

### Example 4: Layered Sedimentary Rock

**Goal:** Smooth horizontal layers like real sedimentary rock

**File:** `sedimentary.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:sedimentary",
  "displayName": "Sedimentary Layers",
  "type": "gradient_noise",
  "params": {
    "frequency": 0.03,
    "octaves": 2,
    "seed": 67890
  }
}
```

**Palette Setup:**
- Slot 0: Stone (x1)
- Slot 1: Diorite (x1)
- Slot 2: Andesite (x1)

**Result:** Smooth flowing layers of different stone types!

---

### Example 5: Mossy Ancient Bricks

**Goal:** Brick pattern with moss overlay for ancient ruins

**File 1:** `a_brick_pattern.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:brick_pattern",
  "displayName": "Brick Pattern",
  "type": "grid",
  "params": {
    "tileWidth": 4,
    "tileHeight": 2,
    "mode": "checker"
  }
}
```

**File 2:** `a_moss_overlay.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:moss_overlay",
  "displayName": "Moss Overlay",
  "type": "noise",
  "params": {
    "frequency": 0.18,
    "octaves": 2,
    "seed": 99999
  }
}
```

**File 3:** `b_ancient_bricks.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:ancient_bricks",
  "displayName": "Ancient Mossy Bricks",
  "type": "composite",
  "params": {
    "a": "examples:brick_pattern",
    "b": "examples:moss_overlay",
    "mode": "40",
    "seed": 11111
  }
}
```

**Palette Setup:**
- Slot 0: Stone Brick (x1)
- Slot 1: Mossy Stone Brick (x1)
- Slot 2: Cracked Stone Brick (x1)

**Result:** Brick pattern with realistic moss growth!

---

### Example 6: Giant Checkerboard

**Goal:** Huge checkerboard tiles (8x8 blocks each)

**File 1:** `a_small_checker.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:small_checker",
  "displayName": "Small Checker",
  "type": "grid",
  "params": {
    "tileWidth": 2,
    "tileHeight": 2,
    "mode": "checker"
  }
}
```

**File 2:** `b_giant_checker.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:giant_checker",
  "displayName": "Giant Checkerboard",
  "type": "scaled",
  "params": {
    "wraps": "examples:small_checker",
    "scale": 4
  }
}
```

**Palette Setup:**
- Slot 0: Quartz Block (x1)
- Slot 1: Coal Block (x1)

**Result:** Each tile is 8x8 blocks = dramatic checkerboard!

---

### Example 7: Window Frame Pattern

**Goal:** 3x3 frame with glass center for windows

**File:** `window_frame.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:window_frame",
  "displayName": "Window Frame",
  "type": "grid",
  "params": {
    "tileWidth": 3,
    "tileHeight": 3,
    "mode": "frame"
  }
}
```

**Palette Setup:**
- Slot 0: Oak Wood Planks (x1) ← Frame
- Slot 1: Glass (x1) ← Center

**Result:** Perfect window frames every 3 blocks!

---

### Example 8: Diagonal Racing Stripes

**Goal:** Diagonal stripes for race track or danger markings

**File:** `racing_stripes.json`
```json
{
  "schemaVersion": 1,
  "id": "examples:racing_stripes",
  "displayName": "Racing Stripes",
  "type": "grid",
  "params": {
    "tileWidth": 4,
    "tileHeight": 4,
    "mode": "diagonal"
  }
}
```

**Palette Setup:**
- Slot 0: Yellow Wool (x1)
- Slot 1: Black Wool (x1)

**Result:** Diagonal warning stripes!

---

## Advanced Techniques

### Technique 1: Controlling Load Order

Patterns load in alphabetical order. Use prefixes to ensure dependencies load first:

```
a_base_pattern.json       ← Loads first
b_scaled_version.json     ← Loads second (can reference a_base)
c_composite_final.json    ← Loads third (can reference a_ and b_)
```

**Why this matters:**
- `scaled` patterns need their base loaded first
- `composite` patterns need both components loaded first

**Pro naming scheme:**
```
00_library_brick.json
00_library_moss.json
50_mossy_bricks.json      ← composite of above
```

---

### Technique 2: Multi-Layer Composites

You can chain composites for complex effects:

**Layer 1:** Base grid
**Layer 2:** Fine noise overlay (25%)
**Layer 3:** Coarse noise overlay (10%)

```json
// 01_base_grid.json
{"id": "x:grid", "type": "grid", ...}

// 02_fine_noise.json  
{"id": "x:fine", "type": "noise", "params": {"frequency": 0.25, ...}}

// 03_coarse_noise.json
{"id": "x:coarse", "type": "noise", "params": {"frequency": 0.05, ...}}

// 04_layer1.json
{"id": "x:layer1", "type": "composite", "params": {
  "a": "x:grid", "b": "x:fine", "mode": "25"}}

// 05_final.json
{"id": "x:final", "type": "composite", "params": {
  "a": "x:layer1", "b": "x:coarse", "mode": "10"}}
```

Result: Grid with two levels of noise detail!

---

### Technique 3: Weighted Randomization

Use stack sizes in your palette for precise control:

**Goal:** 70% stone, 20% cobble, 10% mossy

**Pattern:** Any random or noise pattern
**Palette:**
- Slot 0: Stone (x7)
- Slot 1: Cobblestone (x2)  
- Slot 2: Mossy Cobblestone (x1)

Total weight: 10  
Stone: 7/10 = 70%  
Cobble: 2/10 = 20%  
Mossy: 1/10 = 10%

**Works with:** `random`, `noise`, `gradient_noise`, `composite`

---

### Technique 4: Pattern Families

Create a family of related patterns with different scales:

```json
// tiny_checker.json
{"type": "grid", "params": {"tileWidth": 1, "tileHeight": 1}}

// small_checker.json  
{"type": "grid", "params": {"tileWidth": 2, "tileHeight": 2}}

// medium_checker.json
{"type": "grid", "params": {"tileWidth": 4, "tileHeight": 4}}

// large_checker.json
{"type": "grid", "params": {"tileWidth": 8, "tileHeight": 8}}
```

Now you can quickly switch between sizes for the same design!

---

### Technique 5: Noise Mode Synergy

Different noise modes create different effects with the wand's noise mode setting:

**Pattern:** Any noise or gradient_noise
**Wand Noise Modes:**
- **FIXED:** Pattern stays fixed relative to where you click
- **WORLD:** Pattern aligned to world coordinates (seamless between placements)
- **RANDOM:** Random offset each time (varied results)

**Best practices:**
- Use **WORLD** mode for seamless large walls
- Use **RANDOM** mode for varied natural looks
- Use **FIXED** mode for precise control

---

### Technique 6: Palette Gaps

Use empty palette slots to create "skip" positions:

**Pattern:** Any pattern type
**Palette:**
- Slot 0: Stone (x1)
- Slot 1: (empty) ← gaps!
- Slot 2: Cobblestone (x1)

Result: Pattern places stone and cobble, skips slot 1 positions!

**Use cases:**
- Sparse patterns
- Every-other-block placement
- Frames with holes



---

## Troubleshooting

### Pattern Not Loading

**Problem:** Created pattern file but it doesn't appear in-game

**Solutions:**
1. Check file location: Must be in `config/betterbuilderswands/patterns/`
2. Check file extension: Must be `.json` (not `.txt`)
3. Check JSON syntax: Use a JSON validator (https://jsonlint.com)
4. Check console for errors: Look for pattern loading messages
5. Restart Minecraft: Patterns load on startup

**Common JSON errors:**
```json
// ❌ Wrong - missing comma
{
  "id": "test:pattern"
  "type": "grid"
}

// ✅ Right - has comma
{
  "id": "test:pattern",
  "type": "grid"
}

// ❌ Wrong - trailing comma
{
  "type": "grid",
}

// ✅ Right - no trailing comma
{
  "type": "grid"
}
```

---

### Pattern Shows Error in Console

**Error:** `Unsupported schema version`
- **Solution:** Set `"schemaVersion": 1` (must be integer, not string)

**Error:** `Unknown pattern type`
- **Solution:** Check spelling of `"type"` field
- Valid types: `grid`, `noise`, `gradient_noise`, `random`, `scaled`, `composite`

**Error:** `Pattern A not found` (composite/scaled)
- **Solution:** Dependency pattern not loaded yet
- Fix: Rename files to ensure load order (use `a_`, `b_` prefixes)

**Error:** `Invalid parameter range`
- **Solution:** Check parameter ranges (see tables above)
- Common issues:
  - `frequency` must be 0.0-1.0
  - `octaves` must be 1-8
  - `tileWidth`/`tileHeight` must be 1-16
  - `scale` must be 1-16

---

### Pattern Places Wrong Blocks

**Problem:** Pattern uses different palette slots than expected

**Solutions:**
1. Check palette in GUI: Shift + right-click with wand
2. Verify blocks are in correct slots (0-26)
3. Check pattern mode (checker vs stripe vs frame)
4. For composites: Verify influence percentage (mode parameter)

**Understanding palette indexing:**
- Patterns return index 0, 1, 2, etc.
- Index maps to palette slot (top-left = 0, counting left-to-right, top-to-bottom)
- Empty slots are skipped

---

### Scaled Pattern Too Small/Large

**Problem:** Pattern scale not as expected

**Solution:** 
- Scale multiplies the BASE pattern size
- Example: 2x2 grid with scale 3 = 6x6 grid (not 2x2x3)
- Use lower base size for giant patterns
- Use higher scale for bigger tiles

**Formula:** `Final Size = Base Size × Scale`

---

### Composite Pattern Looks Wrong

**Problem:** Composite doesn't blend as expected

**Solutions:**
1. Verify both patterns exist and load first
2. Check mode percentage:
   - `"0"` = 100% pattern A (base only)
   - `"50"` = 50/50 blend
   - `"100"` = 100% pattern B (overlay only)
3. Try different seeds for different blend results
4. Ensure patterns are compatible (grid + noise works best)

---

### Noise Pattern Too Uniform/Chaotic

**Problem:** Noise pattern is too smooth or too speckled

**Solutions:**

**Too uniform/smooth:**
- Increase `frequency` (try 0.2-0.3)
- Increase `octaves` (try 3-4)
- Use `noise` instead of `gradient_noise`

**Too chaotic/speckled:**
- Decrease `frequency` (try 0.05-0.1)
- Decrease `octaves` (try 1-2)
- Use `gradient_noise` instead of `noise`

**Quick reference:**
| Look | Frequency | Octaves | Type |
|------|-----------|---------|------|
| Smooth blobs | 0.05 | 1-2 | gradient_noise |
| Medium patches | 0.15 | 2-3 | noise or gradient_noise |
| Fine speckles | 0.25 | 3-4 | noise |

---

## Quick Reference Tables

### All Pattern Types Summary

| Type | Use Case | Key Parameters | Complexity |
|------|----------|----------------|------------|
| `grid` | Repeating tiles | tileWidth, tileHeight, mode | ⭐ Easy |
| `noise` | Organic speckles | frequency, octaves | ⭐⭐ Medium |
| `gradient_noise` | Smooth transitions | frequency, octaves | ⭐⭐ Medium |
| `random` | Pure randomness | seed (optional) | ⭐ Easy |
| `scaled` | Make patterns bigger | wraps, scale | ⭐⭐ Medium |
| `composite` | Layer patterns | a, b, mode | ⭐⭐⭐ Hard |

---

### Parameter Ranges

| Parameter | Type | Range | Default | Used In |
|-----------|------|-------|---------|---------|
| `schemaVersion` | int | 1 | - | All (required) |
| `id` | string | any | - | All (required) |
| `displayName` | string | any | - | All (required) |
| `type` | string | see above | - | All (required) |
| `tileWidth` | int | 1-16 | - | grid |
| `tileHeight` | int | 1-16 | - | grid |
| `mode` | string | see grid | "checker" | grid, composite |
| `frequency` | float | 0.0-1.0 | - | noise, gradient_noise |
| `octaves` | int | 1-8 | - | noise, gradient_noise |
| `seed` | long | any | random | noise, gradient_noise, random, composite |
| `wraps` | string | pattern ID | - | scaled |
| `scale` | int | 1-16 | - | scaled |
| `a` | string | pattern ID | - | composite |
| `b` | string | pattern ID | - | composite |

---

### Grid Mode Values

| Mode | Description | Best For |
|------|-------------|----------|
| `"checker"` | Alternating pattern | Floors, ceilings |
| `"stripe"` | Horizontal bands | Layered walls |
| `"frame"` | Border with center | Windows, picture frames |
| `"diagonal"` | Diagonal lines | Dynamic designs, racing stripes |

---

### Frequency Guidelines

| Frequency | Visual Effect | Use Case |
|-----------|---------------|----------|
| 0.02-0.05 | Very large smooth blobs | Terrain layers, large veins |
| 0.08-0.12 | Medium patches | Weathered walls, mixed materials |
| 0.15-0.20 | Balanced mixing | General natural looks |
| 0.25-0.30 | Fine speckles | Heavily mixed stone, gravel |

---

### Octaves Guidelines

| Octaves | Detail Level | Performance | Best Use |
|---------|--------------|-------------|----------|
| 1 | Smooth blobs | Fast | Simple terrain |
| 2-3 | Balanced detail | Good | Most patterns |
| 4-5 | High detail | Slower | Complex textures |
| 6-8 | Extreme detail | Slowest | Special effects |

---

## Best Practices

### ✅ Do This

1. **Use namespaces in IDs:** `"yourname:pattern"` not `"pattern"`
2. **Name files with prefixes:** `a_base.json`, `b_scaled.json` for load order
3. **Validate JSON:** Use online validators before loading
4. **Test with simple palettes:** 2-3 blocks first, then add more
5. **Document your patterns:** Add comments in separate text file
6. **Use consistent seeds:** Makes patterns reproducible
7. **Start simple:** Grid patterns first, then try noise
8. **Backup your patterns:** Keep copies of working patterns

### ❌ Don't Do This

1. **Don't use generic IDs:** `"test"`, `"pattern1"` will conflict
2. **Don't rely on load order:** Use filename prefixes instead
3. **Don't skip validation:** Broken JSON won't load silently
4. **Don't make octaves too high:** 6+ is usually overkill and slow
5. **Don't use scale > 16:** Will make patterns too large
6. **Don't forget schemaVersion:** Must be `1`
7. **Don't chain too many composites:** 2-3 layers max for performance
8. **Don't modify while game running:** Changes need restart to apply

---

## Pattern Ideas Collection

### Architectural Patterns

**Medieval Stone Wall:**
- Type: `composite` (grid + noise)
- Grid: 4x2 brick pattern
- Noise: 0.15 frequency, 2 octaves
- Palette: Stone Brick, Cracked Stone Brick, Mossy Stone Brick

**Roman Columns:**
- Type: `grid` (stripe mode)
- Tiles: 1 wide, 3 tall
- Palette: Quartz Block, Chiseled Quartz Block

**Castle Floor:**
- Type: `grid` (checker)
- Tiles: 3x3
- Palette: Stone Brick, Stone (for mortar lines)

---

### Natural Patterns

**Cave Wall:**
- Type: `noise`
- Frequency: 0.18, Octaves: 3
- Palette: Stone (x5), Cobblestone (x3), Andesite (x2)

**Ore Vein:**
- Type: `gradient_noise`
- Frequency: 0.04, Octaves: 1
- Palette: Stone (x8), Iron Ore (x2)

**Forest Floor:**
- Type: `random`
- Palette: Grass (x7), Dirt (x2), Coarse Dirt (x1)

---

### Decorative Patterns

**Checkered Ballroom Floor:**
- Type: `scaled` (checker x4)
- Palette: Quartz Block, Coal Block

**Stained Glass Window:**
- Type: `grid` (frame 5x5)
- Palette: Oak Planks, Stained Glass (any color)

**Racing Track:**
- Type: `grid` (diagonal)
- Palette: White Concrete, Black Concrete

---

## Version History

**v2.0.0** (2026-08-05)
- Initial pattern system implementation
- 6 pattern types supported
- JSON schema v1
- Client-authoritative placement

---

## Additional Resources

**JSON Validators:**
- https://jsonlint.com - Validate JSON syntax
- https://www.jsonschemavalidator.net - Advanced validation

**Pattern Sharing:**
- Share patterns with friends by copying JSON files
- Community pattern collections (check mod forums)

**Getting Help:**
- Check console logs for error messages
- Verify parameter ranges in this guide
- Test patterns in creative mode first

---

## Legal

Patterns are client-side configuration files, not code. You're free to:
- Create and use any patterns
- Share patterns with others
- Modify existing patterns
- Create pattern packs

The pattern system respects server rules - the server still validates all placements!

---

**End of Guide**

Happy pattern building! 🎨
