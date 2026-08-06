# World Coordinate Fix - Quick Summary

## The Problem
WORLD coordinate mode doesn't work - it's identical to FIXED mode because patterns receive the same value for both world and relative coordinates.

## The Solution
Update `IPlacementPattern.sample()` to receive both coordinate systems:

```java
// Add world coordinates to interface
PaletteEntry sample(int relU, int relV, int worldX, int worldY, int worldZ, 
                   PatternPalette palette, long worldSeed);
```

## Key Changes

### 1. PatternWandWorker (Core)
**Remove offset logic, pass world coords directly:**
```java
// Pass both relative (0,1,2...) and world (1000, 1001...) coords
pattern.sample(
    currentCandidate.u,          // Relative U  
    currentCandidate.v,          // Relative V
    currentCandidate.position.x, // World X
    currentCandidate.position.y, // World Y
    currentCandidate.position.z  // World Z
    palette, worldSeed
);
```

### 2. ScriptedPattern (Bug Fix)
**Fix coordinate mapping so x != relX:**
```java
int x = worldX;    // ✅ Now truly world coords
int relX = relU;   // ✅ Now truly relative coords
```

### 3. Pattern Implementations
Each pattern chooses which coords to use:
- **GridPattern**: Use `relU, relV` (FIXED behavior)
- **NoisePattern**: Add flag to choose `worldX/worldZ` or `relU/relV`
- **RandomPattern**: Use `worldX/worldZ` for seed (seamless)

## Benefits

✅ WORLD mode finally works as documented
✅ Seamless patterns across multiple placements
✅ Scripts can use world-aligned logic (chunk grids, etc.)
✅ No more x == relX bug
✅ Backward compatible (patterns can ignore world coords)

## Implementation Status

📋 **Branch:** patternv0.1.5
📋 **Planning:** Complete
📋 **Implementation:** Not started
📋 **Estimated time:** 14-19 hours

## Files Created

1. `COORDINATE_SYSTEM_BUG.md` - Detailed bug analysis
2. `docs/WORLD_COORDINATE_FIX_PLAN.md` - Full implementation plan
3. `docs/WORLD_COORDINATE_FIX_CHECKLIST.md` - Progress tracker
4. `coordinate_debug.lua` - Test pattern

## Next Steps

1. Start Phase 1: Update IPlacementPattern interface
2. Update PatternWandWorker
3. Update all pattern implementations
4. Write tests
5. Test in-game
6. Merge to main

---

**Created:** 2026-08-06
**Status:** Planning Complete, Ready to Implement
