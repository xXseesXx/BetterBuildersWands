# World-Based Coordinate System Bug Report

## Summary

**The WORLD coordinate mode does not work as intended - it's identical to FIXED mode.** 

This affects **ALL pattern types** (GridPattern, NoisePattern, ScriptedPattern, etc.), not just Lua scripts. The root cause is that the `IPlacementPattern.sample()` interface only receives offset-adjusted coordinates, making it impossible for patterns to distinguish between world and relative positions.

## Evidence

### 1. The Data Flow

```
PatternWandWorker.getPatternBlockPositionList():
├─ PlaneCandidate has:
│  ├─ position: Point3d (world coordinates, e.g., x=1000, z=2000)
│  ├─ u: int (relative plane coordinate, e.g., 0, 1, 2, 3...)
│  └─ v: int (relative plane coordinate, e.g., 0, 1, 2, 3...)
│
├─ FIXED mode: uOffset=0, vOffset=0
├─ WORLD mode: uOffset=startPos.x, vOffset=startPos.z
│
└─> pattern.sample(currentCandidate.u + uOffset, currentCandidate.v + vOffset, ...)
```

### 2. The Bug in PatternWandWorker.java (line 173)

```java
PaletteEntry entry = pattern.sample(
    currentCandidate.u + uOffset,  // ← This is passed as relU
    currentCandidate.v + vOffset,  // ← This is passed as relV
    palette, 
    worldSeed
);
```

**In FIXED mode:**
- Passes: `u + 0 = 0, 1, 2, 3...`

**In WORLD mode:**
- Passes: `u + startPos.x = startPos.x, startPos.x+1, startPos.x+2...`

### 3. The Bug in ScriptedPattern.java (lines 104-110)

```java
public PaletteEntry sample(int relU, int relV, PatternPalette palette, long worldSeed) {
    // Convert 2D plane coordinates to 3D coordinates for the script
    // We treat the placement plane as the XZ plane with Y=0
    int x = relU;      // ← BUG: x should be world coordinate
    int y = 0;
    int z = relV;      // ← BUG: z should be world coordinate
    int relX = relU;   // ← These are correct (relative)
    int relY = 0;
    int relZ = relV;
```

**Result:**
- `x` always equals `relX`
- `z` always equals `relZ`
- Scripts cannot distinguish between FIXED and WORLD mode!

### 4. What Values Scripts Actually Receive

Let's say you click at world position (1000, 64, 2000) and the pattern expands 3 blocks:

**FIXED Mode:**
```
Block 1: x=0, z=0, relX=0, relZ=0  (correct)
Block 2: x=1, z=0, relX=1, relZ=0  (correct)
Block 3: x=2, z=0, relX=2, relZ=0  (correct)
```

**WORLD Mode (CURRENT - BUGGY):**
```
Block 1: x=1000, z=2000, relX=1000, relZ=2000  (WRONG: relX should be 0)
Block 2: x=1001, z=2000, relX=1001, relZ=2000  (WRONG: relX should be 1)
Block 3: x=1002, z=2000, relX=1002, relZ=2000  (WRONG: relX should be 2)
```

**WORLD Mode (EXPECTED - CORRECT):**
```
Block 1: x=1000, z=2000, relX=0, relZ=0
Block 2: x=1001, z=2000, relX=1, relZ=0
Block 3: x=1002, z=2000, relX=2, relZ=0
```

## Impact

### All Pattern Types Are Affected

The bug affects **every** pattern implementation:

1. **NoisePattern** - Uses `relU, relV` directly for noise sampling
   - WORLD mode: Noise restarts at each click (same as FIXED)
   - Expected: Continuous noise across world regardless of click position

2. **GridPattern** - Uses `Math.floorMod(relU, width)` for tiling
   - WORLD mode: Grid restarts at each click (same as FIXED)
   - Expected: Grid aligned to world coordinates, seamless between clicks

3. **ScriptedPattern** - Passes `x=relU, z=relV` to Lua scripts
   - WORLD mode: `x == relX` (both are offsetted values)
   - Expected: `x` = world coord, `relX` = relative coord

4. **RandomPattern, GradientNoisePattern, etc.** - Same issue

### Patterns That Don't Work in WORLD Mode

Any pattern using world coordinates for:
- **Seamless noise across multiple wand uses**: Intended to create continuous patterns
- **World-aligned grids**: e.g., every 16 blocks matches chunk boundaries
- **Position-based randomness**: Same world position always same block

Example from documentation (docs/legacy/CUSTOM_PATTERN_GUIDE.md:1043):
```
- Use **WORLD** mode for seamless large walls
```
**This doesn't work!** The pattern will restart from 0 each click, just like FIXED mode.

## The Fix

### Option 1: Pass World Position Separately (Recommended)

**Change `IPlacementPattern.sample()` signature:**
```java
PaletteEntry sample(int relU, int relV, int worldX, int worldZ, PatternPalette palette, long worldSeed);
```

**In PatternWandWorker.java:**
```java
PaletteEntry entry = pattern.sample(
    currentCandidate.u,            // Relative U (0, 1, 2...)
    currentCandidate.v,            // Relative V (0, 1, 2...)
    currentCandidate.position.x,   // Absolute world X
    currentCandidate.position.z,   // Absolute world Z
    palette, 
    worldSeed
);
```

**In ScriptedPattern.java:**
```java
public PaletteEntry sample(int relU, int relV, int worldX, int worldZ, PatternPalette palette, long worldSeed) {
    int x = worldX;     // Actual world coordinate
    int y = worldY;     // Would need to pass this too
    int z = worldZ;     // Actual world coordinate
    int relX = relU;    // Relative to start
    int relY = 0;       // Always 0 for 2D plane
    int relZ = relV;    // Relative to start
    
    // Now scripts receive correct values in both modes!
}
```

Then in PatternWandWorker.setNoiseOffset(), remove the offset logic entirely since we're passing world coords directly.

### Option 2: Remove uOffset/vOffset and Calculate in ScriptedPattern

Pass both the relative coords and start position, let ScriptedPattern decide what to use.

### Option 3: Keep Current API, Add Position Tracking

Add a field to ScriptedPattern to track the start position and mode, calculate world coords internally.

## Testing

Create a test pattern:
```lua
-- This should show DIFFERENT patterns in FIXED vs WORLD mode
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Use world coords for world-aligned 10-block grid
    if (x % 10 < 5) then
        return 0
    else
        return 1
    end
end
return pattern
```

**Current behavior:** Pattern shifts when you click at different world positions (broken)
**Expected behavior:** Pattern stays aligned to world grid regardless of where you click

## Files to Modify

1. `src/main/java/portablejim/bbw/core/pattern/IPlacementPattern.java` - Update interface
2. `src/main/java/portablejim/bbw/patterns/scripted/ScriptedPattern.java` - Fix coordinate mapping
3. `src/main/java/portablejim/bbw/core/pattern/PatternWandWorker.java` - Pass world coordinates
4. All implementations of IPlacementPattern (GridPattern, NoisePattern, etc.)
5. All tests that call sample()

## Conclusion

**Yes, you're correct** - the world-based coordinate system does not work. It behaves identically to FIXED mode because the bug causes `x == relX` and `z == relZ` in both modes.

This is a fundamental design flaw in how coordinates are passed through the system. The offset is applied too early, and then the same offsetted value is used for both world and relative coordinates.
