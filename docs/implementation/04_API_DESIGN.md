# Lua API Design

## API Principles

1. **Simple & Intuitive:** Easy for beginners to understand
2. **Powerful:** Enables advanced patterns
3. **Safe:** No side effects, pure functions
4. **Deterministic:** Same inputs = same outputs
5. **Well-Documented:** Clear examples

---

## Pattern Function Signature

### Main Entry Point

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Your pattern logic here
    return 0  -- palette index, or nil for gap
end

return pattern  -- Return the function
```

### Parameters

| Parameter | Type | Description |
|-----------|------|-------------|
| `x` | number | World X coordinate (integer) |
| `y` | number | World Y coordinate (integer) |
| `z` | number | World Z coordinate (integer) |
| `relX` | number | X relative to pattern origin (0-based) |
| `relY` | number | Y relative to pattern origin (0-based) |
| `relZ` | number | Z relative to pattern origin (0-based) |
| `palette` | table | Palette API object |
| `noise` | table | Noise function API |
| `seed` | number | Pattern-specific seed |

### Return Value

- **number (0-26):** Palette slot index
- **nil:** Gap (don't place block)

---

## Noise API

**Global:** `noise`

### 2D Perlin Noise

```lua
noise.perlin(x, z)
-- Returns: number in range [-1, 1]
-- Use: Smooth, natural-looking patterns
```

**Example:**
```lua
local value = noise.perlin(x * 0.1, z * 0.1)
-- Scale coordinates for different frequencies
```

### 3D Perlin Noise

```lua
noise.perlin3d(x, y, z)
-- Returns: number in range [-1, 1]
-- Use: 3D structures, caves, ore veins
```

### 2D Simplex Noise

```lua
noise.simplex(x, z)
-- Returns: number in range [-1, 1]
-- Use: Similar to Perlin but faster, less directional artifacts
```

### 3D Simplex Noise

```lua
noise.simplex3d(x, y, z)
-- Returns: number in range [-1, 1]
```

### Fractal Brownian Motion (FBM)

```lua
noise.fbm(x, z, octaves)
-- octaves: number of noise layers (1-8)
-- Returns: number in range [-1, 1]
-- Use: Natural terrain, clouds
```

**Example:**
```lua
-- Detailed terrain
local terrain = noise.fbm(x * 0.05, z * 0.05, 4)
```

### Ridged Multifractal

```lua
noise.ridged(x, z, octaves)
-- Returns: number in range [0, 1]
-- Use: Mountain ridges, veins
```

### Turbulence

```lua
noise.turbulence(x, z, octaves)
-- Returns: number in range [0, 1]
-- Use: Chaotic, swirling patterns
```

### Voronoi / Worley Noise

```lua
noise.voronoi(x, z)
-- Returns: number (cell ID)
-- Use: Cellular patterns, tiles, dragon scales
```

```lua
noise.worley(x, z)
-- Returns: number in range [0, 1] (distance to nearest point)
-- Use: Cell outlines, organic patterns
```

---

## Palette API

**Parameter:** `palette`

### Get Size

```lua
palette.size()
-- Returns: number of palette slots
```

**Example:**
```lua
if palette.size() < 2 then
    return 0  -- Only one block type available
end
```

### Get Weight

```lua
palette.getWeight(index)
-- index: palette slot (0-based)
-- Returns: stack size (weight) of that slot
```

**Example:**
```lua
local weight0 = palette.getWeight(0)  -- e.g., 64 (full stack)
local weight1 = palette.getWeight(1)  -- e.g., 16 (partial stack)
```

### Pick Weighted Random

```lua
palette.pickWeighted()
-- Returns: palette index chosen by weighted random
-- Higher stack sizes = higher probability
```

**Example:**
```lua
-- 80% chance of block 0, 20% chance of block 1
return palette.pickWeighted()
```

---

## Utility API

**Global:** `util`

### Hash Function

```lua
util.hash(x, z)
util.hash3d(x, y, z)
-- Returns: deterministic integer hash
-- Use: Pseudorandom patterns without noise
```

**Example:**
```lua
-- Deterministic randomness
local h = util.hash(x, z)
if h % 10 < 3 then  -- 30% chance
    return 1
end
```

### Distance Functions

```lua
util.distance(x1, y1, x2, y2)
-- Returns: Euclidean distance
```

```lua
util.manhattan(x1, y1, x2, y2)
-- Returns: Manhattan (taxicab) distance
```

**Example:**
```lua
-- Circular pattern
local dist = util.distance(relX, relZ, 0, 0)
if dist < 10 then
    return 0  -- Center block
else
    return 1  -- Outer block
end
```

### Map Range

```lua
util.map(value, inMin, inMax, outMin, outMax)
-- Maps value from one range to another
-- Returns: mapped number
```

**Example:**
```lua
-- Map noise [-1, 1] to palette index [0, 2]
local noise_val = noise.perlin(x, z)
return util.map(noise_val, -1, 1, 0, 2)
```

### Clamp

```lua
util.clamp(value, min, max)
-- Restricts value to range [min, max]
```

---

## Math Library (Standard Lua)

All standard Lua math functions available:

### Trigonometry
```lua
math.sin(x)
math.cos(x)
math.tan(x)
math.asin(x)
math.acos(x)
math.atan(x)
math.atan2(y, x)
```

### Rounding
```lua
math.floor(x)  -- Round down
math.ceil(x)   -- Round up
math.abs(x)    -- Absolute value
```

### Min/Max
```lua
math.min(x, y, ...)
math.max(x, y, ...)
```

### Power/Root
```lua
math.sqrt(x)
math.pow(x, y)  -- or x ^ y
```

### Random
```lua
math.random()        -- [0, 1)
math.random(n)       -- [1, n]
math.random(m, n)    -- [m, n]
```

**Note:** Uses pattern seed for determinism

### Constants
```lua
math.pi
math.huge  -- Infinity
```

---

## Pattern Examples

### Example 1: Simple Checkerboard

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Alternate between two blocks
    if (relX + relZ) % 2 == 0 then
        return 0
    else
        return 1
    end
end

return pattern
```

### Example 2: Noise-Based Stone

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local value = noise.perlin(x * 0.05, z * 0.05)
    
    -- Map to palette
    if value > 0.3 then
        return 0  -- Stone
    elseif value > 0 then
        return 1  -- Cobblestone
    elseif value > -0.3 then
        return 2  -- Andesite
    else
        return 3  -- Gravel
    end
end

return pattern
```

### Example 3: Ripple Effect

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Distance from center
    local dist = math.sqrt(relX*relX + relZ*relZ)
    
    -- Sine wave based on distance
    local wave = math.sin(dist * 0.3)
    
    -- Choose block
    if wave > 0.5 then
        return 0
    elseif wave > 0 then
        return 1
    else
        return 2
    end
end

return pattern
```

### Example 4: Brick Pattern

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local brickWidth = 4
    local brickHeight = 2
    
    -- Calculate position in brick
    local brickX = relX % brickWidth
    local brickY = relY % brickHeight
    
    -- Offset alternate rows
    local rowOffset = math.floor(relY / brickHeight) % 2
    if rowOffset == 1 then
        brickX = (relX + 2) % brickWidth
    end
    
    -- Mortar on edges
    if brickX == 0 or brickY == 0 then
        return 1  -- Mortar
    else
        return 0  -- Brick
    end
end

return pattern
```

### Example 5: Voronoi Cells

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Get Voronoi cell ID
    local cellId = noise.voronoi(x * 0.1, z * 0.1)
    
    -- Map to palette
    return cellId % palette.size()
end

return pattern
```

### Example 6: Weighted Random Zones

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Use noise to create zones
    local zoneValue = noise.perlin(x * 0.02, z * 0.02)
    
    if zoneValue > 0.5 then
        -- High zone: mostly block 0
        if math.random() < 0.8 then
            return 0
        else
            return 1
        end
    else
        -- Low zone: use weighted random
        return palette.pickWeighted()
    end
end

return pattern
```

### Example 7: Ore Veins

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- 3D noise for ore veins
    local vein1 = noise.perlin3d(x * 0.08, y * 0.08, z * 0.08)
    local vein2 = noise.perlin3d(x * 0.05, y * 0.05, z * 0.05)
    
    -- Threshold for ore
    if vein1 > 0.6 and vein2 > 0.4 then
        return 1  -- Ore
    else
        return 0  -- Stone
    end
end

return pattern
```

### Example 8: Spiral

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Polar coordinates
    local angle = math.atan2(relZ, relX)
    local dist = math.sqrt(relX*relX + relZ*relZ)
    
    -- Spiral equation
    local spiral = (angle + dist * 0.5) % (2 * math.pi)
    
    -- Choose block based on spiral position
    if spiral < math.pi then
        return 0
    else
        return 1
    end
end

return pattern
```

---

## API Implementation Classes

### NoiseAPI.java

```java
package portablejim.bbw.patterns.scripted.api;

public class NoiseAPI {
    private final PerlinNoise perlin;
    private final SimplexNoise simplex;
    private final VoronoiNoise voronoi;
    
    public NoiseAPI(long seed) {
        this.perlin = new PerlinNoise(seed);
        this.simplex = new SimplexNoise(seed);
        this.voronoi = new VoronoiNoise(seed);
    }
    
    // 2D Perlin
    public double perlin(double x, double z) {
        return perlin.noise(x, z);
    }
    
    // 3D Perlin
    public double perlin3d(double x, double y, double z) {
        return perlin.noise(x, y, z);
    }
    
    // 2D Simplex
    public double simplex(double x, double z) {
        return simplex.noise(x, z);
    }
    
    // 3D Simplex
    public double simplex3d(double x, double y, double z) {
        return simplex.noise(x, y, z);
    }
    
    // Fractal Brownian Motion
    public double fbm(double x, double z, int octaves) {
        octaves = Math.max(1, Math.min(8, octaves));
        
        double result = 0;
        double amplitude = 1;
        double frequency = 1;
        double maxValue = 0;
        
        for (int i = 0; i < octaves; i++) {
            result += perlin.noise(x * frequency, z * frequency) * amplitude;
            maxValue += amplitude;
            amplitude *= 0.5;
            frequency *= 2;
        }
        
        return result / maxValue;
    }
    
    // Ridged multifractal
    public double ridged(double x, double z, int octaves) {
        double signal = Math.abs(perlin.noise(x, z));
        signal = 1.0 - signal;
        return signal;
    }
    
    // Turbulence
    public double turbulence(double x, double z, int octaves) {
        double result = 0;
        double amplitude = 1;
        double frequency = 1;
        
        for (int i = 0; i < octaves; i++) {
            result += Math.abs(perlin.noise(x * frequency, z * frequency)) * amplitude;
            amplitude *= 0.5;
            frequency *= 2;
        }
        
        return result;
    }
    
    // Voronoi
    public int voronoi(double x, double z) {
        return voronoi.getCellId(x, z);
    }
    
    // Worley
    public double worley(double x, double z) {
        return voronoi.getDistance(x, z);
    }
}
```

### UtilAPI.java

```java
package portablejim.bbw.patterns.scripted.api;

public class UtilAPI {
    
    // Hash functions
    public int hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >> 13)) * 1274126177;
        return h ^ (h >> 16);
    }
    
    public int hash3d(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1771875;
        h = (h ^ (h >> 13)) * 1274126177;
        return h ^ (h >> 16);
    }
    
    // Distance functions
    public double distance(double x1, double y1, double x2, double y2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        return Math.sqrt(dx*dx + dy*dy);
    }
    
    public double manhattan(double x1, double y1, double x2, double y2) {
        return Math.abs(x2 - x1) + Math.abs(y2 - y1);
    }
    
    // Map range
    public double map(double value, double inMin, double inMax, double outMin, double outMax) {
        return outMin + (value - inMin) * (outMax - outMin) / (inMax - inMin);
    }
    
    // Clamp
    public double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
```

---

## Documentation Format

### Pattern File Header Template

```lua
--[[
    Pattern Name: Natural Stone Mix
    Author: YourName
    Description: Creates a natural-looking stone pattern using Perlin noise
    Palette Required: 
        - Slot 0: Stone
        - Slot 1: Cobblestone
        - Slot 2: Andesite
        - Slot 3: Gravel (optional)
]]--

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Pattern implementation
end

return pattern
```

---

## Next: Noise Functions

See `05_NOISE_FUNCTIONS.md` for noise implementation details.
