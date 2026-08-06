# Coordinate System Analysis

## The Problem

Looking at the code flow, I found a critical issue with how "World" coordinates work:

### Flow Analysis

1. **PatternWandWorker.setNoiseOffset()** (lines 60-89):
   ```java
   switch (noiseMode) {
       case FIXED:
           uOffset = 0;
           vOffset = 0;
           break;
       case WORLD:
           uOffset = startPos.x;
           vOffset = startPos.z;
           break;
   }
   ```

2. **PatternWandWorker.getPatternBlockPositionList()** (line 173):
   ```java
   PaletteEntry entry = pattern.sample(
       currentCandidate.u + uOffset, 
       currentCandidate.v + vOffset, 
       palette, 
       worldSeed);
   ```

3. **ScriptedPattern.sample()** (lines 104-110):
   ```java
   public PaletteEntry sample(int relU, int relV, ...) {
       // Convert 2D plane coordinates to 3D coordinates for the script
       int x = relU;
       int y = 0;
       int z = relV;
       int relX = relU;
       int relY = 0;
       int relZ = relV;
   ```

## The Bug

**The parameters passed to `sample()` are already offsetted by `uOffset` and `vOffset`**, but then `ScriptedPattern` assigns them directly to BOTH `x, z` (world coordinates) AND `relX, relZ` (relative coordinates).

This means:
- In FIXED mode: `x = relX = 0, 1, 2, 3...` (relative to click)
- In WORLD mode: `x = relX = startPos.x + 0, startPos.x + 1, ...` (absolute)

**Both modes make `x == relX` and `z == relZ`**, so they behave identically!

## What Should Happen

When using WORLD mode:
- `x, y, z` should be **absolute world coordinates** (e.g., x=1000, z=2000)
- `relX, relY, relZ` should be **relative to the starting block** (e.g., relX=0, 1, 2, 3...)

When using FIXED mode:
- `x, y, z` should be **relative to the starting block** (same as relX, relY, relZ)
- Both should start at 0, 1, 2, 3...

## The Fix

`ScriptedPattern.sample()` needs to know:
1. The actual world position (for x, y, z)
2. The relative position (for relX, relY, relZ)

Currently it only receives the offset-adjusted coordinates which can't be separated back into world vs relative.

### Solution Options:

**Option A**: Pass world coordinates separately to sample()
- Change signature: `sample(int relU, int relV, int worldX, int worldZ, ...)`
- ScriptedPattern uses worldX/worldZ for x/z, relU/relV for relX/relZ

**Option B**: Pass the offset information to sample()
- ScriptedPattern can calculate: `x = relU + worldX offset`, `z = relV + worldZ offset`

**Option C**: Don't apply offset before calling sample()
- PatternWandWorker passes raw relU/relV and the start position
- ScriptedPattern calculates both world and relative coordinates

## Impact

This means **WORLD mode has never worked correctly** - it's been the same as FIXED mode this entire time because the script receives identical `x` and `relX` values in both modes.
