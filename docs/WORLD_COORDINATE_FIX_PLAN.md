# World Coordinate System Fix - Implementation Plan

## Overview

Fix the world coordinate system so that WORLD mode works as documented - patterns are aligned to world coordinates and seamless across multiple wand uses.

**Target:** patternv0.1.5
**Priority:** High (documented feature that doesn't work)
**Complexity:** Medium (requires interface change, affects all patterns)

## Problem Summary

Currently, WORLD mode is identical to FIXED mode because:
1. `IPlacementPattern.sample()` only receives offset-adjusted coordinates
2. Patterns cannot distinguish between world position and relative position
3. Scripts receive `x == relX`, making them identical

## Design Decision: API Change Approach

### Chosen Approach: Add World Coordinates to Interface

**Extend `IPlacementPattern.sample()` to include world coordinates:**

```java
// OLD (v0.1.4 and earlier)
PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed);

// NEW (v0.1.5+)
PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ, 
                   PatternPalette palette, long worldSeed);
```

**Rationale:**
- ✅ Clean separation of concerns (relative vs world)
- ✅ All pattern types can access world coords if needed
- ✅ Backward compatible behavior (patterns can ignore world coords)
- ✅ No need to track mode in each pattern
- ❌ Requires updating all pattern implementations

### Alternative Approaches Considered

**A. Pass EnumNoiseMode to patterns:**
- ❌ Each pattern must implement mode logic
- ❌ Doesn't provide actual world coordinates
- ❌ Couples patterns to noise mode concept

**B. Keep current API, add getWorldCoords() method:**
- ❌ Requires state management in patterns
- ❌ Thread safety concerns
- ❌ More complex implementation

**C. Create separate IWorldAwarePattern interface:**
- ❌ Splits pattern types unnecessarily
- ❌ More complex type system
- ✅ Backward compatible with old patterns

## Implementation Steps

### Phase 1: Core Interface Changes

#### Step 1.1: Update IPlacementPattern Interface
**File:** `src/main/java/portablejim/bbw/core/pattern/IPlacementPattern.java`

```java
public interface IPlacementPattern {
    /**
     * Sample the pattern at the given coordinates.
     * 
     * @param relU      U-axis coordinate relative to clicked block (0, 1, 2...)
     * @param relV      V-axis coordinate relative to clicked block (0, 1, 2...)
     * @param worldX    Absolute world X coordinate
     * @param worldY    Absolute world Y coordinate  
     * @param worldZ    Absolute world Z coordinate
     * @param palette   Palette to select blocks from
     * @param worldSeed World seed for deterministic randomness
     * @return Palette entry to place at this position, or gap
     */
    PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ,
                       PatternPalette palette, long worldSeed);
    
    String getName();
}
```

**Tests to write:**
- None needed - interface only

#### Step 1.2: Update PatternWandWorker
**File:** `src/main/java/portablejim/bbw/core/pattern/PatternWandWorker.java`

**Changes:**

1. **Remove offset application before sample()** (line ~173):
```java
// OLD - applies offset before calling sample
PaletteEntry entry = pattern.sample(
    currentCandidate.u + uOffset,  // ← Remove this offset
    currentCandidate.v + vOffset,  // ← Remove this offset
    palette, 
    worldSeed
);

// NEW - pass world coords, let pattern decide what to use
PaletteEntry entry = pattern.sample(
    currentCandidate.u,              // Relative (0, 1, 2...)
    currentCandidate.v,              // Relative (0, 1, 2...)
    currentCandidate.position.x,     // World X
    currentCandidate.position.y,     // World Y
    currentCandidate.position.z,     // World Z
    palette,
    worldSeed
);
```

2. **Remove setNoiseOffset() method entirely** (lines 60-89):
   - No longer needed since patterns handle mode internally
   - Mode is determined by which coordinates the pattern uses

3. **Update method that calls setNoiseOffset()**:
   - Find call site in ItemPatternWand
   - Remove the call

**Tests to write:**
- Update PatternWandWorkerTest (if exists) to pass new parameters
- Verify relative coords start at (0, 0)
- Verify world coords match actual block positions

#### Step 1.3: Update ItemPatternWand
**File:** `src/main/java/portablejim/bbw/core/items/ItemPatternWand.java`

Remove call to `worker.setNoiseOffset()` (around line 161):
```java
// OLD
worker.setNoiseOffset(getNoiseMode(itemstack), clickedPos, world.getSeed());

// NEW - remove this line entirely
```

Note: Keep `getNoiseMode()` method for now - patterns may use it in future

**Tests to write:**
- None (removing dead code)

### Phase 2: Update Built-in Pattern Implementations

#### Step 2.1: GridPattern
**File:** `src/main/java/portablejim/bbw/core/pattern/GridPattern.java`

**Current behavior:** Uses relative coords only (FIXED mode behavior)

**Options for WORLD mode:**
1. **Option A - Keep FIXED behavior (recommended):**
   - Grid patterns are typically meant to tile from placement point
   - Most intuitive for small grids (2x2, 3x3, etc.)
   
2. **Option B - Support WORLD alignment:**
   - Grid aligns to world coordinates
   - Seamless between multiple placements
   - Useful for large-scale tiling

**Implementation (Option A - simpler):**
```java
@Override
public PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ,
                          PatternPalette palette, long worldSeed) {
    // Ignore world coords - always use relative for grid tiling
    int u = Math.floorMod(relU, height);
    int v = Math.floorMod(relV, width);
    
    int index = u * width + v;
    int paletteIndex = cells[index];
    
    if (paletteIndex < 0) {
        return PaletteEntry.gap();
    }
    
    return palette.getNonGap(paletteIndex);
}
```

**Tests to update:**
- GridPatternTest - add world coord parameters (can be 0, 0, 0)
- Verify tiling still works correctly

#### Step 2.2: NoisePattern
**File:** `src/main/java/portablejim/bbw/core/pattern/NoisePattern.java`

**Change:** Add config flag for coordinate space (relative vs world)

**Implementation:**
```java
public class NoisePattern implements IPlacementPattern {
    private final boolean useWorldCoords; // NEW field
    
    public NoisePattern(String name, double frequency, int octaves, long seed, 
                       boolean useWorldCoords) {
        // ... existing code ...
        this.useWorldCoords = useWorldCoords;
    }
    
    @Override
    public PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ,
                              PatternPalette palette, long worldSeed) {
        // Choose coordinate space based on mode
        int u = useWorldCoords ? worldX : relU;
        int v = useWorldCoords ? worldZ : relV;
        
        // Generate fractal noise value
        double noiseValue = sampleNoise(u, v);
        
        // ... rest of existing code ...
    }
}
```

**Tests to update:**
- NoisePatternTest - add world coord parameters
- Test FIXED mode (useWorldCoords=false): same noise at (0,0) regardless of world position
- Test WORLD mode (useWorldCoords=true): noise changes based on world position

#### Step 2.3: RandomPattern
**File:** `src/main/java/portablejim/bbw/core/pattern/RandomPattern.java`

**Current behavior:** Uses worldSeed - already deterministic

**Implementation:**
```java
@Override
public PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ,
                          PatternPalette palette, long worldSeed) {
    // Use world coords for seed to ensure same world position = same block
    long seed = worldSeed ^ (worldX * 374761393L + worldZ * 668265263L);
    Random random = new Random(seed);
    
    // ... rest of existing code ...
}
```

**Tests to update:**
- RandomPatternTest - add world coord parameters
- Verify determinism: same world coords = same result
- Verify randomness: different world coords = different results

#### Step 2.4: GradientNoisePattern
**File:** `src/main/java/portablejim/bbw/core/pattern/GradientNoisePattern.java`

Similar to NoisePattern - add useWorldCoords flag.

#### Step 2.5: ScaledPattern (Decorator)
**File:** `src/main/java/portablejim/bbw/core/pattern/ScaledPattern.java`

**Implementation:**
```java
@Override
public PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ,
                          PatternPalette palette, long worldSeed) {
    // Scale relative coords
    int scaledU = relU / scale;
    int scaledV = relV / scale;
    
    // Scale world coords proportionally
    int scaledWorldX = worldX / scale;
    int scaledWorldZ = worldZ / scale;
    
    // Delegate to wrapped pattern with scaled coords
    return wrappedPattern.sample(scaledU, scaledV, scaledWorldX, worldY, scaledWorldZ, 
                                palette, worldSeed);
}
```

#### Step 2.6: CompositePattern (Decorator)
**File:** `src/main/java/portablejim/bbw/core/pattern/CompositePattern.java`

**Implementation:**
```java
@Override
public PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ,
                          PatternPalette palette, long worldSeed) {
    // Pass through to selected layer pattern
    return layers[currentLayer].sample(relU, relV, worldX, worldY, worldZ, 
                                       palette, worldSeed);
}
```

### Phase 3: Update ScriptedPattern

#### Step 3.1: Fix ScriptedPattern Coordinate Mapping
**File:** `src/main/java/portablejim/bbw/patterns/scripted/ScriptedPattern.java`

**Critical fix - this is the main bug:**

```java
@Override
public PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ,
                          PatternPalette palette, long worldSeed) {
    // NOW CORRECT: x/y/z are world coords, relX/relY/relZ are relative
    int x = worldX;      // ✅ Actual world X
    int y = worldY;      // ✅ Actual world Y  
    int z = worldZ;      // ✅ Actual world Z
    int relX = relU;     // ✅ Relative U (0, 1, 2...)
    int relY = 0;        // Still 0 for 2D plane
    int relZ = relV;     // ✅ Relative V (0, 1, 2...)
    
    // Acquire script engine and execute
    ScriptEngine engine = ScriptEnginePool.getInstance().acquire();
    try {
        // ... rest of existing code ...
        int paletteIndex = engine.executePattern(
            script, x, y, z, relX, relY, relZ, paletteAPI, worldSeed
        );
        // ... rest of existing code ...
    } finally {
        ScriptEnginePool.getInstance().release(engine);
    }
}
```

**Tests to update:**
- ScriptedPatternTest.testCoordinateTransform():
  - Update to pass world coords (e.g., 1000, 64, 2000)
  - Verify x != relX when world coords are different
  - Verify relX starts at 0

**New tests to write:**
```java
@Test
public void testWorldVsRelativeCoordinates() throws Exception {
    String source = 
        "function pattern(x, y, z, relX, relY, relZ)\n" +
        "    -- Return 0 if using world coords, 1 if using relative\n" +
        "    if x == relX then return 1 else return 0 end\n" +
        "end\n" +
        "return pattern";
    
    CompiledScript script = engine.compile(source, "test.lua");
    ScriptedPattern pattern = new ScriptedPattern(script, "test");
    PatternPalette palette = createTestPalette();
    
    // Test: world coords different from relative
    PaletteEntry entry = pattern.sample(
        0, 0,           // relU=0, relV=0
        1000, 64, 2000, // worldX=1000, worldZ=2000
        palette, 12345L
    );
    
    // Should return 0 (world coords used) since x != relX
    assertEquals(0, entry.meta);
}

@Test
public void testWorldCoordinateSeamless() throws Exception {
    // Pattern based on world X coordinate - should be seamless
    String source = 
        "function pattern(x, y, z, relX, relY, relZ)\n" +
        "    return math.floor(x / 10) % 2\n" +
        "end\n" +
        "return pattern";
    
    CompiledScript script = engine.compile(source, "test.lua");
    ScriptedPattern pattern = new ScriptedPattern(script, "test");
    PatternPalette palette = createTestPalette();
    
    // Two separate placements at different world positions
    // Should produce same pattern if on same 10-block boundary
    
    PaletteEntry entry1 = pattern.sample(0, 0, 95, 64, 0, palette, 12345L);
    PaletteEntry entry2 = pattern.sample(0, 0, 96, 64, 0, palette, 12345L);
    
    // 95/10 = 9, 96/10 = 9 - same block
    assertEquals(entry1.meta, entry2.meta);
    
    PaletteEntry entry3 = pattern.sample(0, 0, 100, 64, 0, palette, 12345L);
    
    // 100/10 = 10 - different block
    assertNotEquals(entry1.meta, entry3.meta);
}
```

### Phase 4: Update Pattern Loaders

#### Step 4.1: PatternScriptLoader
**File:** `src/main/java/portablejim/bbw/patterns/scripted/PatternScriptLoader.java`

No changes needed - ScriptedPattern handles the new parameters automatically.

#### Step 4.2: Pattern JSON/Config Loaders (if any)

Check for any pattern configuration loaders that create NoisePattern or other patterns:
- Add support for `useWorldCoords` field in config
- Default to `false` (FIXED mode) for backward compatibility

### Phase 5: Documentation Updates

#### Step 5.1: Update API Reference
**File:** `docs/API_REFERENCE.md`

Add clarification about coordinate systems:

```markdown
## Coordinate Systems

Pattern scripts receive two sets of coordinates:

### World Coordinates (x, y, z)
- Absolute position in the Minecraft world
- Example: x=1000, y=64, z=2000
- Use for: World-aligned patterns, seamless noise, position-based logic

### Relative Coordinates (relX, relY, relZ)  
- Position relative to where you clicked
- Always starts at (0, 0, 0) for first block
- Example: relX=0, relX=1, relX=2...
- Use for: Player-relative patterns, simple grids, centered designs

### When to Use Each

**WORLD coordinates** for patterns that should be:
- Seamless across multiple wand uses
- Aligned to world grid (e.g., every 16 blocks = chunk)
- Based on absolute position

**RELATIVE coordinates** for patterns that should be:
- Centered on where you click
- Reset each time you place
- Independent of world position
```

#### Step 5.2: Update Examples
**File:** `src/main/resources/patterns/examples/README.txt`

Update coordinate examples to show the difference.

#### Step 5.3: Create Migration Guide

**File:** `docs/MIGRATION_v0.1.4_to_v0.1.5.md`

```markdown
# Migration Guide: v0.1.4 → v0.1.5

## Breaking Changes

### IPlacementPattern.sample() Signature Change

The `sample()` method now includes world coordinates:

**Old (v0.1.4):**
```java
PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed)
```

**New (v0.1.5):**
```java
PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ,
                   PatternPalette palette, long worldSeed)
```

### Required Changes for Custom Patterns

If you implemented custom pattern types:

1. **Update method signature** to include world coordinates
2. **Choose coordinate system:**
   - Use `relU, relV` for FIXED-style behavior (pattern resets each click)
   - Use `worldX, worldZ` for WORLD-style behavior (seamless patterns)

**Example - keeping FIXED behavior:**
```java
@Override
public PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ,
                          PatternPalette palette, long worldSeed) {
    // Just ignore worldX, worldY, worldZ
    // Your existing code using relU, relV works as before
    return yourExistingLogic(relU, relV);
}
```

### Lua Scripts

**No changes needed!** Scripts automatically receive corrected coordinates:
- `x, y, z` are now true world coordinates
- `relX, relY, relZ` are relative to placement start
- Previously both were identical (bug fix)

### Behavior Changes

**WORLD mode now works correctly:**
- Noise patterns are seamless across multiple placements
- Grid patterns can align to world coordinates (if configured)
- Scripts can distinguish world vs relative position

**If you relied on the bug** (WORLD mode acting like FIXED), patterns may look different.
```

### Phase 6: Testing

#### Step 6.1: Unit Tests

**Priority tests:**
1. ✅ Interface compliance - all patterns implement new signature
2. ✅ Coordinate separation - verify x != relX in scripts
3. ✅ Seamless patterns - same world position → same block across placements
4. ✅ Relative patterns - same relU/relV → same block regardless of world pos
5. ✅ NoisePattern - both modes work correctly
6. ✅ RandomPattern - deterministic based on world coords
7. ✅ ScriptedPattern - receives correct coordinates

**Test files to update:**
- `ScriptedPatternTest.java` - add world coord tests
- `GridPatternTest.java` - update signature
- `NoisePatternTest.java` - test both modes
- `PatternWandWorkerTest.java` - verify correct coords passed

#### Step 6.2: Integration Tests

**Manual testing in-game:**
1. Create noise pattern script using world coords
2. Place pattern at position A
3. Place pattern at position B (adjacent)
4. Verify seamless transition
5. Switch to FIXED mode - verify pattern resets each click

**Test patterns to create:**
- `test_world_grid.lua` - Shows 16-block world grid
- `test_seamless_noise.lua` - Continuous noise
- `test_position_debug.lua` - Prints coords for verification

#### Step 6.3: Regression Tests

Run full test suite to ensure:
- Existing patterns still work
- No performance regression
- No crashes or errors

### Phase 7: Example Patterns

#### Create demonstration patterns:

**1. world_aligned_grid.lua**
```lua
-- Shows chunks (16-block grid aligned to world)
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local inChunkBorder = (x % 16 == 0) or (z % 16 == 0)
    if inChunkBorder then
        return 1  -- Border block
    else
        return 0  -- Fill block
    end
end
return pattern
```

**2. seamless_noise.lua**
```lua
-- Continuous noise across multiple placements
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local value = noise.perlin(x * 0.1, z * 0.1)
    local normalized = (value + 1) * 0.5
    
    return math.floor(normalized * palette.count())
end
return pattern
```

**3. centered_vs_world.lua**
```lua
-- Compare relative (centered) vs world coordinates
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Alternating stripes based on relative position
    if (relX + relZ) % 4 < 2 then
        return 0
    else
        return 1
    end
end
return pattern
```

## Timeline Estimate

- **Phase 1** (Core Interface): 2-3 hours
- **Phase 2** (Built-in Patterns): 3-4 hours
- **Phase 3** (ScriptedPattern): 2-3 hours
- **Phase 4** (Loaders): 1 hour
- **Phase 5** (Documentation): 2 hours
- **Phase 6** (Testing): 3-4 hours
- **Phase 7** (Examples): 1-2 hours

**Total: 14-19 hours**

## Risk Assessment

### High Risk
- ⚠️ **Breaking change** - requires updating all pattern implementations
- ⚠️ **Behavior change** - existing patterns may look different

### Medium Risk
- ⚠️ **Performance** - passing extra parameters (minimal impact expected)
- ⚠️ **Testing coverage** - need thorough testing of all pattern types

### Low Risk
- ✅ **Compilation** - TypeScript/Java will catch missing parameters
- ✅ **Rollback** - can revert if issues found

## Success Criteria

1. ✅ All unit tests pass
2. ✅ WORLD mode creates seamless patterns
3. ✅ FIXED mode works as before (relative coords)
4. ✅ Scripts receive different x and relX values
5. ✅ No performance regression (< 5% impact)
6. ✅ Documentation complete and accurate
7. ✅ Example patterns demonstrate new features

## Next Steps

1. Review this plan with stakeholders
2. Create GitHub issue for tracking
3. Begin Phase 1 implementation
4. Checkpoint after each phase
5. Merge to main after testing complete

---

**Document Version:** 1.0  
**Created:** 2026-08-06  
**Branch:** patternv0.1.5  
**Author:** Kiro AI
