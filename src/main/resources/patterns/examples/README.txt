================================================================================
              Better Builder's Wands - Pattern Authoring Guide
================================================================================

Welcome! This guide will help you create custom Lua patterns for your wands.

================================================================================
TABLE OF CONTENTS
================================================================================

1. Getting Started
2. Pattern Function Basics
3. Understanding Coordinates
4. Available APIs
   - Noise Functions
   - Palette Functions
   - Utility Functions
   - Math Functions
5. Pattern Examples
6. Tips & Best Practices
7. Troubleshooting
8. Advanced Techniques

================================================================================
1. GETTING STARTED
================================================================================

Pattern scripts are Lua files (.lua) that define how blocks are placed.

QUICK START:
1. Create a .lua file in config/betterbuilderswands/patterns/
2. Define a pattern function
3. Return the function
4. Use /bbw pattern <name> to load it

MINIMAL EXAMPLE:

    function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
        return 0  -- Always place first palette block
    end
    
    return pattern


CHECKERBOARD EXAMPLE:

    function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
        -- Alternate between two blocks
        if (relX + relZ) % 2 == 0 then
            return 0  -- First block
        else
            return 1  -- Second block
        end
    end
    
    return pattern


================================================================================
2. PATTERN FUNCTION BASICS
================================================================================

Every pattern must define a function with this signature:

    function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)

PARAMETERS:
  - x, y, z       : World coordinates (where block will be placed)
  - relX, relY, relZ : Position relative to start block (0-based)
  - palette       : API object for palette operations
  - noise         : API object for noise functions
  - seed          : Random seed for this pattern

RETURN VALUE:
  - Number (0-26) : Place block from that palette slot
  - nil           : Skip this block (create a gap)

IMPORTANT: You must return the function at the end:

    return pattern


================================================================================
3. UNDERSTANDING COORDINATES
================================================================================

WORLD COORDINATES (x, y, z):
  - Absolute position in the Minecraft world
  - Example: x=100, y=64, z=-200
  - Use for: Noise patterns, world-based randomness

RELATIVE COORDINATES (relX, relY, relZ):
  - Position relative to where you clicked
  - Start block is (0, 0, 0)
  - Example: First block right is (1, 0, 0)
  - Use for: Geometric patterns, distance calculations

COORDINATE EXAMPLE:

    function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
        -- Place different blocks in a 3x3 grid
        if relX < 3 and relZ < 3 then
            return 0  -- First 3x3 area
        else
            return 1  -- Everything else
        end
    end


================================================================================
4. AVAILABLE APIS
================================================================================

----------------------------------------
4.1 NOISE FUNCTIONS
----------------------------------------

Use noise for organic, natural-looking patterns.

noise.perlin(x, z)
  - 2D Perlin noise
  - Returns: -1 to 1
  - Use for: Smooth, rolling patterns
  - Example: noise.perlin(x * 0.1, z * 0.1)

noise.perlin3d(x, y, z)
  - 3D Perlin noise
  - Returns: -1 to 1
  - Use for: 3D structures, ore veins

noise.simplex(x, z)
  - 2D Simplex noise (faster than Perlin)
  - Returns: -1 to 1
  - Use for: Similar to Perlin but better for large patterns

noise.fbm(x, z, octaves)
  - Fractal Brownian Motion (layered noise)
  - octaves: 1-8 (more = more detail)
  - Returns: -1 to 1
  - Use for: Terrain, clouds, detailed patterns
  - Example: noise.fbm(x * 0.05, z * 0.05, 4)

noise.ridged(x, z, octaves)
  - Ridged multifractal noise
  - Returns: 0 to 1
  - Use for: Mountain ridges, veins

noise.turbulence(x, z, octaves)
  - Turbulent noise
  - Returns: 0 to 1
  - Use for: Chaotic, swirling patterns

noise.voronoi(x, z)
  - Voronoi cell noise
  - Returns: Cell ID (integer)
  - Use for: Cellular patterns, tiles, scales

noise.worley(x, z)
  - Worley noise (distance to nearest point)
  - Returns: 0 to 1
  - Use for: Cell outlines, organic patterns

NOISE TIPS:
  - Multiply coordinates by small values (0.01-0.2) for smooth patterns
  - Larger multipliers = tighter, busier patterns
  - Combine multiple noise calls for complex effects


----------------------------------------
4.2 PALETTE FUNCTIONS
----------------------------------------

The palette contains the blocks in your wand.

palette.size()
  - Returns number of blocks in palette
  - Example: if palette.size() < 2 then return 0 end

palette.getWeight(index)
  - Get the stack size (weight) of a palette slot
  - index: 0-based palette position
  - Returns: Stack size (1-64)
  - Example: palette.getWeight(0)  -- might return 64

palette.pickWeighted()
  - Randomly pick a palette slot based on stack sizes
  - Bigger stacks = higher probability
  - Returns: Palette index
  - Example: return palette.pickWeighted()

PALETTE EXAMPLE:

    function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
        -- Use weighted random in one area, specific blocks in another
        local dist = math.sqrt(relX*relX + relZ*relZ)
        
        if dist < 5 then
            return 0  -- Always first block in center
        else
            return palette.pickWeighted()  -- Random mix elsewhere
        end
    end


----------------------------------------
4.3 UTILITY FUNCTIONS
----------------------------------------

Helper functions for common calculations.

util.hash(x, z)
  - Deterministic hash function
  - Returns: Integer
  - Use for: Pseudorandom without noise
  - Example: if util.hash(x, z) % 10 < 3 then return 1 end

util.hash3d(x, y, z)
  - 3D hash function
  - Returns: Integer

util.distance(x1, y1, x2, y2)
  - Euclidean distance
  - Returns: Distance as number
  - Example: util.distance(relX, relZ, 0, 0)

util.manhattan(x1, y1, x2, y2)
  - Manhattan (taxicab) distance
  - Returns: Distance as number
  - Example: util.manhattan(relX, relZ, 5, 5)

util.map(value, inMin, inMax, outMin, outMax)
  - Map a value from one range to another
  - Example: util.map(noise.perlin(x, z), -1, 1, 0, 2)
    Maps noise output [-1,1] to palette indices [0,2]

util.clamp(value, min, max)
  - Restrict value to range
  - Example: util.clamp(index, 0, palette.size()-1)


----------------------------------------
4.4 MATH FUNCTIONS
----------------------------------------

Standard Lua math library is available.

BASIC:
  math.abs(x)      -- Absolute value
  math.floor(x)    -- Round down
  math.ceil(x)     -- Round up
  math.min(x, y)   -- Minimum
  math.max(x, y)   -- Maximum

TRIGONOMETRY:
  math.sin(x)
  math.cos(x)
  math.tan(x)
  math.asin(x)
  math.acos(x)
  math.atan(x)
  math.atan2(y, x)

POWER/ROOT:
  math.sqrt(x)
  math.pow(x, y)  or  x ^ y

RANDOM:
  math.random()        -- Random float 0-1
  math.random(n)       -- Random integer 1-n
  math.random(m, n)    -- Random integer m-n

CONSTANTS:
  math.pi = 3.14159...
  math.huge = Infinity


================================================================================
5. PATTERN EXAMPLES
================================================================================

----------------------------------------
SIMPLE CHECKERBOARD
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    return (relX + relZ) % 2
end

return pattern


----------------------------------------
RANDOM MIX
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    return math.random(0, palette.size() - 1)
end

return pattern


----------------------------------------
NOISE-BASED STONE MIX
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local value = noise.perlin(x * 0.05, z * 0.05)
    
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


----------------------------------------
CIRCULAR PATTERN
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local dist = math.sqrt(relX*relX + relZ*relZ)
    
    if dist < 5 then
        return 0  -- Center circle
    elseif dist < 10 then
        return 1  -- Middle ring
    else
        return 2  -- Outer area
    end
end

return pattern


----------------------------------------
RIPPLE EFFECT
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local dist = math.sqrt(relX*relX + relZ*relZ)
    local wave = math.sin(dist * 0.5)
    
    if wave > 0.5 then
        return 0
    elseif wave > 0 then
        return 1
    else
        return 2
    end
end

return pattern


----------------------------------------
BRICK PATTERN
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local brickWidth = 4
    local brickHeight = 2
    
    local brickX = relX % brickWidth
    local brickY = relY % brickHeight
    
    -- Offset alternate rows
    local row = math.floor(relY / brickHeight)
    if row % 2 == 1 then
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


----------------------------------------
VORONOI CELLS
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local cellId = noise.voronoi(x * 0.1, z * 0.1)
    return cellId % palette.size()
end

return pattern


----------------------------------------
GRADIENT
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local maxDist = 20  -- Gradient over 20 blocks
    local dist = math.sqrt(relX*relX + relZ*relZ)
    local ratio = math.min(dist / maxDist, 1.0)
    
    -- Map ratio to palette
    local index = math.floor(ratio * (palette.size() - 1))
    return index
end

return pattern


================================================================================
6. TIPS & BEST PRACTICES
================================================================================

PERFORMANCE:
  ✓ Keep calculations simple and fast
  ✓ Avoid deep loops (especially nested)
  ✓ Use fewer noise octaves (1-4 is usually enough)
  ✗ Don't use infinite loops (they timeout)

NOISE USAGE:
  ✓ Use small multipliers (0.01-0.2) for smooth patterns
  ✓ Combine multiple noise functions for complexity
  ✓ Use different coordinates for independent noise
  ✗ Don't use huge multipliers (makes noisy static)

PALETTE:
  ✓ Check palette.size() before accessing specific indices
  ✓ Use % (modulo) to wrap indices: index % palette.size()
  ✓ Use palette.pickWeighted() for natural random distribution
  ✗ Don't assume palette has certain blocks

TESTING:
  ✓ Test on small builds first (5x5 or 10x10)
  ✓ Test with different palette sizes
  ✓ Test with single-block palette
  ✗ Don't test on huge builds until verified

CODE STYLE:
  ✓ Add comments explaining your logic
  ✓ Use descriptive variable names
  ✓ Break complex formulas into steps
  ✓ Add a header comment with pattern description


================================================================================
7. TROUBLESHOOTING
================================================================================

ERROR: "Execution timeout"
  CAUSE: Pattern calculations took too long (>5ms)
  FIX:   - Simplify calculations
         - Reduce noise octaves
         - Remove loops or reduce iterations
         - Use simpler pattern logic

ERROR: "Invalid return type"
  CAUSE: Pattern returned something other than number or nil
  FIX:   - Return a number (palette index) or nil (gap)
         - Check: return 0, return 1, or return nil
         - Don't return: strings, tables, booleans

ERROR: "Script must return a function"
  CAUSE: Missing "return pattern" at end of file
  FIX:   - Add "return pattern" as last line
         - Make sure it's outside the function definition

ERROR: "Pattern not found"
  CAUSE: File not in patterns directory or wrong name
  FIX:   - Check file is in config/betterbuilderswands/patterns/
         - File must end with .lua
         - Use filename without .lua: /bbw pattern mypattern

ERROR: "Attempt to call forbidden function"
  CAUSE: Tried to use blocked functions (io, os, require, etc.)
  FIX:   - Don't use file operations (io.open, io.read, etc.)
         - Don't use OS commands (os.execute, os.getenv, etc.)
         - Don't use require() or dofile()
         - Use only provided APIs (noise, util, palette, math)

ERROR: "Division by zero"
  CAUSE: Divided by a variable that was zero
  FIX:   - Check before dividing: if x ~= 0 then result = 10 / x end
         - Use math.max to avoid zero: result = 10 / math.max(x, 0.001)

PATTERN DOESN'T WORK AS EXPECTED:
  - Add print() statements to debug values
  - Check coordinate system (world vs relative)
  - Verify palette has expected blocks
  - Test with simpler pattern first
  - Check noise multipliers aren't too large/small


================================================================================
8. ADVANCED TECHNIQUES
================================================================================

----------------------------------------
COMBINING NOISE FUNCTIONS
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Combine multiple noise for complexity
    local large = noise.perlin(x * 0.02, z * 0.02)  -- Large features
    local small = noise.perlin(x * 0.2, z * 0.2)    -- Small details
    local combined = large * 0.7 + small * 0.3       -- Weighted mix
    
    if combined > 0 then
        return 0
    else
        return 1
    end
end

return pattern


----------------------------------------
DOMAIN WARPING
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Use noise to distort coordinates
    local offsetX = noise.perlin(x * 0.05, z * 0.05) * 10
    local offsetZ = noise.perlin(x * 0.05 + 100, z * 0.05 + 100) * 10
    
    -- Sample noise at warped position
    local value = noise.perlin(x + offsetX, z + offsetZ)
    
    return value > 0 and 0 or 1
end

return pattern


----------------------------------------
CONDITIONAL ZONES
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Different patterns in different zones
    local zone = noise.perlin(x * 0.01, z * 0.01)
    
    if zone > 0.5 then
        -- Zone 1: Checkerboard
        return (relX + relZ) % 2
    elseif zone > 0 then
        -- Zone 2: Noise-based
        local n = noise.perlin(x * 0.1, z * 0.1)
        return n > 0 and 0 or 1
    else
        -- Zone 3: Random weighted
        return palette.pickWeighted()
    end
end

return pattern


----------------------------------------
THRESHOLDING NOISE
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    local value = noise.fbm(x * 0.08, z * 0.08, 3)
    
    -- Multiple thresholds for fine control
    if value > 0.6 then
        return 0
    elseif value > 0.3 then
        return 1
    elseif value > 0 then
        return 2
    elseif value > -0.3 then
        return 3
    else
        return nil  -- Gap
    end
end

return pattern


----------------------------------------
POLAR COORDINATES
----------------------------------------

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Convert to polar coordinates
    local angle = math.atan2(relZ, relX)
    local dist = math.sqrt(relX*relX + relZ*relZ)
    
    -- Spiral pattern
    local spiral = (angle + dist * 0.3) % (2 * math.pi)
    
    if spiral < math.pi then
        return 0
    else
        return 1
    end
end

return pattern


================================================================================
MORE EXAMPLES
================================================================================

See the other .lua files in this directory for more examples:
  - checkerboard.lua    : Simple alternating pattern
  - natural_stone.lua   : Noise-based stone mixture
  - ripples.lua         : Concentric circles
  - bricks.lua          : Brick pattern with mortar
  - voronoi_cells.lua   : Cellular pattern

================================================================================
NEED HELP?
================================================================================

For more help:
  - Check existing examples in this directory
  - Read the full API reference documentation
  - Report issues to the mod's GitHub page
  - Join the GTNH Discord for community support

Happy pattern making!

================================================================================
