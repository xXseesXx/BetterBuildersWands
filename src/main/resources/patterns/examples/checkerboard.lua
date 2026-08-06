--[[
    Pattern: Checkerboard
    Author: Better Builder's Wands Team
    Description: Simple alternating pattern creating a classic checkerboard look
    
    Palette Required:
        - Slot 0: First block type (e.g., White Wool)
        - Slot 1: Second block type (e.g., Black Wool)
    
    Complexity: BEGINNER
    Performance: EXCELLENT (no noise functions)
]]--

function pattern(x, y, z, relX, relY, relZ, palette, noise, seed)
    -- Simple checkerboard: alternate based on sum of coordinates
    -- When relX + relZ is even, use slot 0; when odd, use slot 1
    return (relX + relZ) % 2
end

return pattern
