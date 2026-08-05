# Client-Driven Pattern System - Technical Specification

**Date:** 2026-08-05  
**Status:** SPECIFICATION - NOT YET IMPLEMENTED  
**Test Pattern:** GradientNoisePattern (Layers variant)

---

## Executive Summary

Convert the pattern wand system from server-driven to client-driven architecture, where the client calculates all block positions and the server only validates and places them. This enables data-driven pattern design without server restarts.

---

## Current System State (WORKING - COMMITTED)

### Working Features
1. **GUI System** - 27-slot ghost inventory for block palette
2. **Pattern Types**
   - Grid patterns (Checkerboard, Stripes, Frame, Diagonal)
   - Random pattern (position-based seeding)
   - Noise patterns (Fine, Medium)
   - Gradient noise (Terrain, Rough Terrain, Layers)
3. **Pattern Controls**
   - Pattern cycling (keybind)
   - Scale adjustment (1-16x)
   - Noise mode (Fixed/World/Random)
4. **Network Sync**
   - Palette sync (client → server)
   - Pattern settings sync (client → server)
5. **Stacksize-Based Weights** - GUI stacksize affects noise pattern distribution

### Key Classes (Current)

#### Pattern System
- `IPlacementPattern` - Interface for all patterns
  - `sample(u, v, palette, worldSeed)` → PaletteEntry
- `PatternPalette` - Holds block entries with weights
  - `matches(block, meta)` - Flood-fill validation
  - `pickByThreshold(float)` - Weight-based selection
  - `getNonGap(index)` - Get nth non-gap entry
- `PaletteEntry` - Single block + metadata + weight
- `BlockKey` - Block+meta pair for HashMap keys

#### Pattern Implementations
- `GridPattern` - Tiling rectangular patterns
- `NoisePattern` - Multi-octave simplex noise
- `GradientNoisePattern` - Terrain-like elevation-based (**TEST PATTERN**)
- `RandomPattern` - True random per position
- `ScaledPattern` - Wrapper that scales any pattern
- `CompositePattern` - Combines two patterns

#### Worker & Placement
- `PatternWandWorker` - **SERVER-SIDE** flood-fill + pattern sampling
  - `getPatternBlockPositionList()` - Calculates positions
  - `placePatternBlocks()` - Places blocks
  - `setNoiseOffset()` - Applies noise mode offset
- `PlaneExpansion` - Flood-fill expansion logic
- `BlockItemResolver` - Maps blocks to items

#### Items & GUI
- `ItemPatternWand` - Pattern wand item
  - `getPattern()` - Current pattern
  - `getPalette()` - Loads from NBT
  - `getNoiseMode()` - Fixed/World/Random
  - `cyclePattern()`, `adjustScale()`, `cycleNoiseMode()`
- `ContainerPatternWand` - Server-side container for GUI
  - Ghost slots (display-only, don't consume items)
  - `savePaletteToWand()` - Writes to NBT
- `GuiPatternWand` - Client-side GUI rendering

#### Network
- `PacketSyncPalette` - Syncs palette (client → server)
- `PacketPatternWandUpdate` - Syncs pattern settings (client → server)

#### Enums
- `EnumNoiseMode` - FIXED, WORLD, RANDOM
- `EnumLock` - Direction locks
- `EnumFluidLock` - Fluid behavior

---

## Target Architecture (CLIENT-DRIVEN)

### Flow Comparison

**CURRENT (Server calculates):**
```
CLIENT: Right-click wand
  ↓
SERVER: Run PatternWandWorker
  ↓ Calculate flood-fill area
  ↓ Sample pattern at each position
  ↓ Validate & place blocks
  ↓
CLIENT: Blocks appear
```

**TARGET (Client calculates):**
```
CLIENT: Right-click wand
  ↓ Run flood-fill locally
  ↓ Sample pattern at each position
  ↓ Generate list: [(pos1, blockID1), (pos2, blockID2), ...]
  ↓ Send to server
  ↓
SERVER: Validate list
  ↓ Check positions in flood-fill area
  ↓ Check blocks in palette
  ↓ Place blocks
  ↓
CLIENT: Blocks appear
```

---

## Implementation Plan

### Phase 1: Create New Packet

**Class:** `PacketPlacePatternBlocks`  
**Direction:** Client → Server  
**Purpose:** Send calculated block placements

```java
class PacketPlacePatternBlocks {
    Point3d startPosition;           // Where player clicked
    int side;                         // Face clicked
    List<BlockPlacement> blocks;     // What to place
    
    class BlockPlacement {
        int x, y, z;                  // Relative to start
        String blockId;               // "minecraft:stone"
        int metadata;                 // 0-15
    }
}
```

**Limits:**
- Max 1000 blocks per packet (wand tier limit)
- Compressed format (relative positions)

### Phase 2: Server-Side Validator

**Class:** `PatternPlacementValidator`  
**Location:** `src/main/java/portablejim/bbw/core/pattern/`

**Responsibilities:**
1. **Area Validation**
   - Run flood-fill from start position
   - Check all requested positions are in flood-fill area
   - Use existing PatternPalette.matches() logic

2. **Block Validation**
   - Load palette from wand NBT
   - Verify each blockId+meta is in palette
   - Reject invalid blocks

3. **Resource Validation**
   - Check player inventory (if not creative)
   - Verify wand durability (if applicable)

4. **Placement**
   - Use existing placement code
   - Apply all validations
   - Return success/failure count

```java
class PatternPlacementValidator {
    boolean validateArea(Point3d start, List<BlockPlacement> blocks, PatternPalette palette);
    boolean validateBlocks(List<BlockPlacement> blocks, PatternPalette palette);
    int placeBlocks(EntityPlayer player, ItemStack wand, List<BlockPlacement> blocks);
}
```

### Phase 3: Move Pattern Calculation to Client

**Modified:** `ItemPatternWand.onItemUse()`

**Client-Side Logic:**
```java
// Client calculates
if (world.isRemote) {
    PatternWandWorker worker = new PatternWandWorker(...);
    worker.setNoiseOffset(...);
    
    LinkedHashMap<Point3d, PaletteEntry> blockMap = 
        worker.getPatternBlockPositionList(...);
    
    // Convert to network format
    List<BlockPlacement> placements = new ArrayList<>();
    for (Entry<Point3d, PaletteEntry> entry : blockMap) {
        if (!entry.getValue().isGap) {
            placements.add(new BlockPlacement(
                entry.getKey().x, 
                entry.getKey().y, 
                entry.getKey().z,
                getBlockId(entry.getValue().block),
                entry.getValue().meta
            ));
        }
    }
    
    // Send to server
    PacketPlacePatternBlocks packet = new PacketPlacePatternBlocks(
        clickedPos, side, placements
    );
    networkWrapper.sendToServer(packet);
    
    return true;
}

// Server does nothing (validation in packet handler)
return false;
```

### Phase 4: Data-Driven Patterns (Future)

**JSON Format:**
```json
{
  "type": "gradient_noise",
  "name": "Custom Layers",
  "frequency": 0.02,
  "octaves": 2,
  "seed": 77777
}
```

**Loader:**
- Read from `config/betterbuilderswands/patterns/*.json`
- Parse and instantiate pattern classes
- Register dynamically

---

## Testing Plan

### Test Pattern: GradientNoisePattern (Layers)

**Why this pattern:**
- Complex: Uses multi-octave noise
- Visual: Large gradients easy to verify
- Existing: Already implemented and working

**Test Cases:**

1. **Basic Functionality**
   - Place blocks with Layers pattern
   - Verify blocks match visual preview
   - Check server receives correct positions

2. **Noise Mode Tests**
   - FIXED: Pattern stays relative
   - WORLD: Pattern aligns to coordinates
   - RANDOM: Different each time

3. **Validation Tests**
   - Try to place blocks outside flood-fill area → reject
   - Try to place blocks not in palette → reject
   - Try with insufficient inventory → reject

4. **Performance Test**
   - Place 1000 blocks (max)
   - Measure client calculation time
   - Measure server validation time
   - Compare to old system

5. **Network Test**
   - Packet size for 1000 blocks
   - Verify compression works
   - Test with high latency

---

## Migration Path

### Step 1: Implement Both Systems
- Keep old server-side code
- Add new client-side code
- Use config flag to switch

### Step 2: Test in Parallel
- Run both calculations
- Compare results
- Log discrepancies

### Step 3: Switch Over
- Default to client-driven
- Remove old code after testing period

---

## Security Analysis

### Attack Vectors

1. **Position Spoofing**
   - Client sends invalid positions
   - **Mitigation:** Server runs flood-fill validation

2. **Block Injection**
   - Client requests blocks not in palette
   - **Mitigation:** Server validates against palette NBT

3. **Resource Duplication**
   - Client doesn't consume items
   - **Mitigation:** Server checks inventory

4. **Performance Attack**
   - Client sends huge packet
   - **Mitigation:** Hard limit 1000 blocks per packet

### Trust Model
- **Client:** Trusted for pattern calculation
- **Server:** Authority for validation & placement
- **NBT Data:** Server-side source of truth for palette

---

## Known Current System Details

### NBT Format (Wand ItemStack)
```
bbw: {
    palette: [
        {id: "minecraft:stone", Damage: 0, Count: 16},
        {id: "minecraft:cobblestone", Damage: 0, Count: 4},
        ... (27 slots total)
    ],
    patternId: "layers",
    patternScale: 2,
    noiseMode: 1,  // 0=FIXED, 1=WORLD, 2=RANDOM
    mask: 0,       // Direction lock
    fluidmask: 0   // Fluid behavior
}
```

### Pattern Registry (ItemPatternWand)
```java
Map<String, PatternWithPalette> patterns = {
    "checkerboard" → GridPattern(2x2),
    "stripes" → GridPattern(2x2),
    "frame" → GridPattern(3x3),
    "diagonal" → GridPattern(3x3),
    "random" → RandomPattern,
    "fine_noise" → NoisePattern(0.25, 3),
    "medium_noise" → NoisePattern(0.15, 2),
    "terrain" → GradientNoisePattern(0.05, 3),
    "rough_terrain" → GradientNoisePattern(0.08, 4),
    "layers" → GradientNoisePattern(0.02, 2)  ← TEST PATTERN
}
```

### GradientNoisePattern Details
```java
class GradientNoisePattern {
    frequency: 0.02   // Very low = large smooth gradients
    octaves: 2        // Minimal detail layers
    seed: 77777L      // Random seed
    
    // Algorithm:
    1. Generate noise value [-1, 1] at position
    2. Normalize to [0, 1] (elevation)
    3. Map to palette using pickByThreshold()
    4. Each block gets height range based on weight/stacksize
}
```

### Flood-Fill Area Validation
```java
// PatternWandWorker.shouldContinuePattern()
1. Check position is air or fluid
2. Check supporting block is in palette (matches())
3. Check no entities in way
4. Check height limits (0-255)
```

---

## File Checklist

### Files to Create
- [ ] `PacketPlacePatternBlocks.java`
- [ ] `PatternPlacementValidator.java`

### Files to Modify
- [ ] `ItemPatternWand.java` - Move calculation to client
- [ ] `BetterBuildersWandsMod.java` - Register new packet

### Files to Reference (Don't Change)
- `PatternWandWorker.java` - Will be used on client
- `GradientNoisePattern.java` - Test pattern
- `PatternPalette.java` - Validation logic
- `BlockItemResolver.java` - Block→Item mapping

---

## Success Criteria

1. ✅ Client calculates all positions locally
2. ✅ Server validates positions in flood-fill area
3. ✅ Server validates blocks in palette
4. ✅ Layers pattern works identically to current system
5. ✅ All noise modes work (Fixed/World/Random)
6. ✅ Performance equal or better than current
7. ✅ No security holes (validated)

---

## Rollback Plan

Git backup committed as: `559492c`

To rollback:
```bash
git reset --hard 559492c
```

---

## Next Steps for Implementation

1. Create `PacketPlacePatternBlocks` with ByteBuf serialization
2. Create `PatternPlacementValidator` with flood-fill check
3. Modify `ItemPatternWand.onItemUse()` to calculate client-side
4. Register packet and test with Layers pattern
5. Performance comparison testing
6. Security audit

---

**END OF SPECIFICATION**
