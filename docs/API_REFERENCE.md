# Lua Pattern API Reference

**Version:** 1.0.0  
**Last Updated:** 2026-08-06

Complete reference for all Lua APIs available in Better Builder's Wands pattern scripts.

---

## Table of Contents

1. [Pattern Function](#pattern-function)
2. [Noise API](#noise-api)
3. [Palette API](#palette-api)
4. [Utility API](#utility-api)
5. [Math Library](#math-library)
6. [String Library](#string-library)
7. [Table Library](#table-library)

---

## Pattern Function

### Signature

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Your pattern logic here
    return paletteIndex  -- or nil
end
```

### Parameters

| Parameter | Type | Range | Description |
|-----------|------|-------|-------------|
| `x` | number (int) | -∞ to +∞ | World X coordinate |
| `y` | number (int) | 0 to 255 | World Y coordinate (height) |
| `z` | number (int) | -∞ to +∞ | World Z coordinate |
| `relX` | number (int) | ≥ 0 | X position relative to start block |
| `relY` | number (int) | ≥ 0 | Y position relative to start block |
| `relZ` | number (int) | ≥ 0 | Z position relative to start block |
| `palette` | table | - | Palette API object |
| `noise` | table | - | Noise API object |
| `seed` | number (long) | -∞ to +∞ | Pattern-specific random seed |

### Return Value

| Type | Meaning |
|------|---------|
| `number` (0-26) | Place block from palette slot at this index |
| `nil` | Skip this position (create a gap) |

### Example

```lua
function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    if (relX + relZ) % 2 == 0 then
        return 0
    else
        return 1
    end
end

return pattern
```

---

## Noise API

Access via global `noise` parameter.

### noise.perlin(x, z)

2D Perlin noise function.

**Parameters:**
- `x` (number): X coordinate
- `z` (number): Z coordinate

**Returns:** `number` in range `[-1, 1]`

**Use:** Smooth, organic patterns; terrain generation

**Example:**
```lua
local value = noise.perlin(x * 0.1, z * 0.1)
if value > 0 then
    return 0
else
    return 1
end
```

---

### noise.perlin3d(x, y, z)

3D Perlin noise function.

**Parameters:**
- `x` (number): X coordinate
- `y` (number): Y coordinate
- `z` (number): Z coordinate

**Returns:** `number` in range `[-1, 1]`

**Use:** 3D structures, ore veins, caves

**Example:**
```lua
local density = noise.perlin3d(x * 0.05, y * 0.05, z * 0.05)
if density > 0.6 then
    return 1  -- Ore vein
else
    return 0  -- Stone
end
```

---

### noise.simplex(x, z)

2D Simplex noise function (faster than Perlin with fewer artifacts).

**Parameters:**
- `x` (number): X coordinate
- `z` (number): Z coordinate

**Returns:** `number` in range `[-1, 1]`

**Use:** Large-scale patterns, performance-critical applications

**Example:**
```lua
local value = noise.simplex(x * 0.15, z * 0.15)
return value > 0 and 0 or 1
```

---

### noise.simplex3d(x, y, z)

3D Simplex noise function.

**Parameters:**
- `x` (number): X coordinate
- `y` (number): Y coordinate
- `z` (number): Z coordinate

**Returns:** `number` in range `[-1, 1]`

**Use:** 3D patterns with better performance than Perlin

---

### noise.fbm(x, z, octaves)

Fractal Brownian Motion - layered noise for natural detail.

**Parameters:**
- `x` (number): X coordinate
- `z` (number): Z coordinate
- `octaves` (number): Number of noise layers (1-8)

**Returns:** `number` in range `[-1, 1]`

**Use:** Terrain, clouds, detailed organic patterns

**Example:**
```lua
-- 4 octaves for detailed terrain
local terrain = noise.fbm(x * 0.03, z * 0.03, 4)
local index = math.floor(util.map(terrain, -1, 1, 0, palette.size()-1))
return index
```

**Note:** Higher octaves = more detail but slower performance.

---

### noise.ridged(x, z, octaves)

Ridged multifractal noise - creates sharp ridges.

**Parameters:**
- `x` (number): X coordinate
- `z` (number): Z coordinate
- `octaves` (number): Number of noise layers (1-8)

**Returns:** `number` in range `[0, 1]`

**Use:** Mountain ridges, veins, sharp features

**Example:**
```lua
local ridge = noise.ridged(x * 0.05, z * 0.05, 3)
if ridge > 0.7 then
    return 0  -- Ridge peak
else
    return 1  -- Valley
end
```

---

### noise.turbulence(x, z, octaves)

Turbulence noise - creates chaotic, swirling patterns.

**Parameters:**
- `x` (number): X coordinate
- `z` (number): Z coordinate
- `octaves` (number): Number of noise layers (1-8)

**Returns:** `number` in range `[0, 1]`

**Use:** Chaotic patterns, marble textures, distortion

**Example:**
```lua
local turb = noise.turbulence(x * 0.1, z * 0.1, 3)
return turb > 0.5 and 0 or 1
```

---

### noise.voronoi(x, z)

Voronoi/cellular noise - returns cell ID.

**Parameters:**
- `x` (number): X coordinate
- `z` (number): Z coordinate

**Returns:** `number` (integer) - Cell identifier

**Use:** Cellular patterns, tiles, dragon scales, paving stones

**Example:**
```lua
local cellId = noise.voronoi(x * 0.1, z * 0.1)
return cellId % palette.size()
```

---

### noise.worley(x, z)

Worley noise - returns distance to nearest feature point.

**Parameters:**
- `x` (number): X coordinate
- `z` (number): Z coordinate

**Returns:** `number` in range `[0, 1]`

**Use:** Cell outlines, organic patterns, cracked ground

**Example:**
```lua
local dist = noise.worley(x * 0.15, z * 0.15)
if dist < 0.1 then
    return 1  -- Cell edge
else
    return 0  -- Cell interior
end
```

---

## Palette API

Access via `palette` parameter.

### palette.size()

Get the number of blocks in the palette.

**Parameters:** None

**Returns:** `number` (integer) - Number of palette slots

**Example:**
```lua
if palette.size() < 2 then
    return 0  -- Only one block available
end
```

---

### palette.getWeight(index)

Get the stack size (weight) of a palette slot.

**Parameters:**
- `index` (number): Palette slot index (0-based)

**Returns:** `number` (integer) - Stack size (1-64)

**Throws:** Error if index out of range

**Example:**
```lua
local weight0 = palette.getWeight(0)  -- e.g., 64 (full stack)
local weight1 = palette.getWeight(1)  -- e.g., 16 (partial stack)

-- Use weight to influence selection
if math.random(1, weight0 + weight1) <= weight0 then
    return 0
else
    return 1
end
```

---

### palette.pickWeighted()

Pick a random palette slot based on stack sizes (weights).

**Parameters:** None

**Returns:** `number` (integer) - Palette index

**Use:** Natural random distribution where larger stacks appear more often

**Example:**
```lua
-- If palette has: 64 stone, 16 cobblestone
-- This gives ~80% stone, ~20% cobblestone
return palette.pickWeighted()
```

---

## Utility API

Access via global `util`.

### util.hash(x, z)

Deterministic hash function for 2D coordinates.

**Parameters:**
- `x` (number): X coordinate
- `z` (number): Z coordinate

**Returns:** `number` (integer) - Hash value

**Use:** Pseudorandom patterns without noise; deterministic randomness

**Example:**
```lua
local h = util.hash(x, z)
if h % 10 < 3 then  -- 30% probability
    return 1
else
    return 0
end
```

---

### util.hash3d(x, y, z)

Deterministic hash function for 3D coordinates.

**Parameters:**
- `x` (number): X coordinate
- `y` (number): Y coordinate
- `z` (number): Z coordinate

**Returns:** `number` (integer) - Hash value

---

### util.distance(x1, y1, x2, y2)

Calculate Euclidean distance between two 2D points.

**Parameters:**
- `x1`, `y1` (number): First point coordinates
- `x2`, `y2` (number): Second point coordinates

**Returns:** `number` - Distance

**Formula:** `sqrt((x2-x1)² + (y2-y1)²)`

**Example:**
```lua
-- Circular pattern centered at (0, 0)
local dist = util.distance(relX, relZ, 0, 0)
if dist < 10 then
    return 0  -- Center
else
    return 1  -- Edge
end
```

---

### util.manhattan(x1, y1, x2, y2)

Calculate Manhattan (taxicab) distance between two 2D points.

**Parameters:**
- `x1`, `y1` (number): First point coordinates
- `x2`, `y2` (number): Second point coordinates

**Returns:** `number` - Distance

**Formula:** `|x2-x1| + |y2-y1|`

**Use:** Diamond-shaped patterns, grid-based distances

**Example:**
```lua
local dist = util.manhattan(relX, relZ, 0, 0)
if dist <= 5 then
    return 0  -- Diamond shape
else
    return 1
end
```

---

### util.map(value, inMin, inMax, outMin, outMax)

Map a value from one range to another (linear interpolation).

**Parameters:**
- `value` (number): Input value
- `inMin` (number): Input range minimum
- `inMax` (number): Input range maximum
- `outMin` (number): Output range minimum
- `outMax` (number): Output range maximum

**Returns:** `number` - Mapped value

**Formula:** `outMin + (value - inMin) * (outMax - outMin) / (inMax - inMin)`

**Example:**
```lua
-- Map noise [-1, 1] to palette indices [0, 3]
local n = noise.perlin(x * 0.1, z * 0.1)
local index = math.floor(util.map(n, -1, 1, 0, 3))
return index
```

---

### util.clamp(value, min, max)

Restrict a value to a range.

**Parameters:**
- `value` (number): Input value
- `min` (number): Minimum allowed value
- `max` (number): Maximum allowed value

**Returns:** `number` - Clamped value

**Example:**
```lua
local index = someCalculation()
return util.clamp(index, 0, palette.size() - 1)
```

---

## Math Library

Standard Lua `math` library is available.

### Trigonometric Functions

| Function | Description | Example |
|----------|-------------|---------|
| `math.sin(x)` | Sine (radians) | `math.sin(angle)` |
| `math.cos(x)` | Cosine (radians) | `math.cos(angle)` |
| `math.tan(x)` | Tangent (radians) | `math.tan(angle)` |
| `math.asin(x)` | Arc sine | `math.asin(0.5)` |
| `math.acos(x)` | Arc cosine | `math.acos(0.5)` |
| `math.atan(x)` | Arc tangent | `math.atan(1)` |
| `math.atan2(y, x)` | Arc tangent of y/x | `math.atan2(relZ, relX)` |
| `math.rad(degrees)` | Degrees to radians | `math.rad(90)` |
| `math.deg(radians)` | Radians to degrees | `math.deg(math.pi)` |

### Rounding Functions

| Function | Description | Example |
|----------|-------------|---------|
| `math.floor(x)` | Round down | `math.floor(2.7)` → 2 |
| `math.ceil(x)` | Round up | `math.ceil(2.3)` → 3 |
| `math.abs(x)` | Absolute value | `math.abs(-5)` → 5 |

### Comparison Functions

| Function | Description | Example |
|----------|-------------|---------|
| `math.min(x, y, ...)` | Minimum value | `math.min(5, 2, 8)` → 2 |
| `math.max(x, y, ...)` | Maximum value | `math.max(5, 2, 8)` → 8 |

### Power and Root

| Function | Description | Example |
|----------|-------------|---------|
| `math.sqrt(x)` | Square root | `math.sqrt(16)` → 4 |
| `math.pow(x, y)` | Power (x^y) | `math.pow(2, 3)` → 8 |
| `x ^ y` | Power operator | `2 ^ 3` → 8 |

### Random Functions

| Function | Description | Example |
|----------|-------------|---------|
| `math.random()` | Random float [0, 1) | `math.random()` |
| `math.random(n)` | Random int [1, n] | `math.random(10)` |
| `math.random(m, n)` | Random int [m, n] | `math.random(5, 15)` |

**Note:** Random is seeded with pattern seed for determinism.

### Constants

| Constant | Value | Description |
|----------|-------|-------------|
| `math.pi` | 3.14159265... | Pi (π) |
| `math.huge` | Infinity | Positive infinity |

---

## String Library

Standard Lua `string` library (limited operations).

| Function | Description | Example |
|----------|-------------|---------|
| `string.len(s)` | String length | `string.len("hello")` → 5 |
| `string.sub(s, i, j)` | Substring | `string.sub("hello", 2, 4)` → "ell" |
| `string.upper(s)` | To uppercase | `string.upper("hello")` → "HELLO" |
| `string.lower(s)` | To lowercase | `string.lower("HELLO")` → "hello" |
| `string.format(fmt, ...)` | Format string | `string.format("%.2f", 3.14159)` → "3.14" |

---

## Table Library

Standard Lua `table` library (limited operations).

| Function | Description | Example |
|----------|-------------|---------|
| `table.insert(t, val)` | Append to table | `table.insert(t, 5)` |
| `table.remove(t, pos)` | Remove from table | `table.remove(t, 2)` |
| `#t` | Table length | `#myTable` |

---

## Forbidden Operations

The following are **NOT ALLOWED** and will cause errors:

- **File I/O:** `io.open()`, `io.read()`, `io.write()`, etc.
- **OS Operations:** `os.execute()`, `os.getenv()`, `os.exit()`, etc.
- **Module Loading:** `require()`, `dofile()`, `loadfile()`, etc.
- **Debug Library:** `debug.*` (except for internal use)
- **Coroutines:** `coroutine.*`
- **Package Management:** `package.*`

---

## Performance Considerations

### Execution Limits

- **Time Limit:** 5 milliseconds per block
- **Instruction Limit:** ~1,000,000 instructions per block

### Optimization Tips

1. **Avoid loops** - Especially nested or large loops
2. **Limit noise octaves** - Use 1-4 octaves, not 8
3. **Cache calculations** - Store repeated calculations in variables
4. **Use simpler noise** - `perlin()` instead of `fbm()` when possible
5. **Reduce coordinate scaling** - Larger multipliers = more calculations

**Bad Example (slow):**
```lua
for i = 1, 1000 do
    for j = 1, 1000 do
        result = result + noise.fbm(i * x, j * z, 8)
    end
end
```

**Good Example (fast):**
```lua
local value = noise.perlin(x * 0.1, z * 0.1)
return value > 0 and 0 or 1
```

---

## Version History

| Version | Date | Changes |
|---------|------|---------|
| 1.0.0 | 2026-08-06 | Initial API release |

---

## See Also

- [Pattern Authoring Guide](../src/main/resources/patterns/examples/README.txt)
- [Troubleshooting Guide](TROUBLESHOOTING.md)
- [Example Patterns](../src/main/resources/patterns/examples/)
