=== Better Builder's Wands - Pattern Authoring Guide ===

WHAT ARE PATTERN SCRIPTS?
Pattern scripts are Lua programs that determine which block to place at each
position in your build. They receive coordinates and return a palette index.

GETTING STARTED:
1. Copy any .lua file to: config/betterbuilderswands/patterns/
2. Scripts load automatically when the game starts
3. Edit with any text editor (Notepad++, VS Code, etc.)
4. Reload patterns with /bbw reload (if implemented)

=== EXAMPLE PATTERNS ===

BEGINNER:
  checkerboard.lua      - Simple alternating pattern (2 blocks)
  
INTERMEDIATE:
  natural_stone.lua     - Perlin noise blending multiple stones
  ripples.lua           - Sine wave creating concentric circles
  bricks.lua            - Brick wall with offset rows and mortar
  
ADVANCED:
  voronoi_cells.lua     - Voronoi/cellular organic patterns

=== PATTERN STRUCTURE ===

Every pattern script must follow this structure:

    function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
        -- Your logic here
        return 0  -- palette index (0-26) or nil for gap
    end
    
    return pattern

PARAMETERS:
  x, y, z       - World coordinates (absolute position)
  relX, relY, relZ - Relative coordinates (from pattern origin)
  palette       - Palette API (palette.size(), palette.pickWeighted())
  noise         - Noise API (noise.perlin(), noise.voronoi(), etc.)
  seed          - Pattern-specific seed for randomness

RETURN VALUE:
  - Number 0-26: Place block from that palette slot
  - nil: Don't place a block (create a gap)

=== AVAILABLE APIs ===

NOISE FUNCTIONS (for natural patterns):
  noise.perlin(x, z)              - Smooth 2D noise [-1, 1]
  noise.perlin3d(x, y, z)         - Smooth 3D noise [-1, 1]
  noise.simplex(x, z)             - Fast 2D noise [-1, 1]
  noise.simplex3d(x, y, z)        - Fast 3D noise [-1, 1]
  noise.fbm(x, z, octaves)        - Fractal Brownian Motion [-1, 1]
  noise.ridged(x, z, octaves)     - Ridged multifractal [0, 1]
  noise.turbulence(x, z, octaves) - Turbulent noise [0, 1]
  noise.voronoi(x, z)             - Cell ID (integer)
  noise.worley(x, z)              - Distance to cell [0, 1]

PALETTE FUNCTIONS:
  palette.size()              - Number of palette slots
  palette.getWeight(index)    - Stack size of slot
  palette.pickWeighted()      - Random slot by stack size

UTILITY FUNCTIONS:
  util.hash(x, z)                     - Deterministic hash
  util.hash3d(x, y, z)                - 3D hash
  util.distance(x1, y1, x2, y2)       - Euclidean distance
  util.manhattan(x1, y1, x2, y2)      - Manhattan distance
  util.map(val, inMin, inMax, outMin, outMax) - Map range
  util.clamp(value, min, max)         - Clamp to range

MATH LIBRARY (standard Lua):
  math.sin, math.cos, math.tan        - Trigonometry
  math.floor, math.ceil, math.abs     - Rounding
  math.min, math.max                  - Min/max
  math.sqrt, math.pow                 - Power/root
  math.random()                       - Random [0, 1)
  math.pi                             - Pi constant

=== TIPS AND TRICKS ===

SCALING COORDINATES:
  Multiply coordinates to change pattern scale:
    noise.perlin(x * 0.1, z * 0.1)  -- Large features
    noise.perlin(x * 1.0, z * 1.0)  -- Small features

COMBINING TECHNIQUES:
  Mix noise functions for complex patterns:
    local base = noise.perlin(x * 0.05, z * 0.05)
    local detail = noise.simplex(x * 0.2, z * 0.2)
    return (base + detail * 0.3) > 0 and 0 or 1

THRESHOLDS:
  Use conditional logic to map noise to palette:
    if value > 0.3 then return 0
    elseif value > 0 then return 1
    else return 2 end

GAPS:
  Return nil to skip blocks:
    if math.random() < 0.1 then return nil end  -- 10% gaps

RELATIVE VS ABSOLUTE:
  - Use relX, relY, relZ for patterns relative to start point
  - Use x, y, z for patterns aligned to world grid

=== TROUBLESHOOTING ===

PATTERN NOT LOADING:
  - Check filename ends with .lua
  - Verify file is in config/betterbuilderswands/patterns/
  - Look for syntax errors in logs

PATTERN LOOKS WRONG:
  - Test with simple return values first: return 0
  - Print-debug not available - use conditional returns
  - Check palette has enough slots for your indices

PERFORMANCE ISSUES:
  - Avoid complex loops (script timeout is 5ms)
  - Use simpler noise functions
  - Reduce noise octaves in fbm/ridged/turbulence

RANDOMNESS NOT RANDOM:
  - Use world coordinates (x, y, z) not relative for noise
  - math.random() is seeded per-pattern for consistency
  - Use noise functions for organic variation

=== MORE INFORMATION ===

Full documentation: docs/implementation/04_API_DESIGN.md
GitHub: https://github.com/GTNewHorizons/BetterBuildersWands

Happy building!
